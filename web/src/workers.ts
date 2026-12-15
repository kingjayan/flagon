type Received = (text: string | null, data: Int8Array | null, ended: boolean) => void;

interface Mail {
    text: string | null;
    data: Int8Array | null;
}

export type Letter =
    | { kind: 'start'; bundle: string; args: string[]; token: string | null }
    | { kind: 'message'; text: string | null; data: ArrayBuffer | null }
    | { kind: 'closed' }
    | { kind: 'log'; level: string; text: string }
    | { kind: 'exited'; code: number }
    | { kind: 'fatal'; phase: string; message: string; stack: string };

interface Target {
    postMessage(letter: Letter, transfer: Transferable[]): void;
}

export interface WorkerApi {
    available(): boolean;
    spawn(program: string, args: string[]): number;
    parent(): number;
    send(id: number, text: string | null, data: Int8Array | null): void;
    receive(id: number, done: Received): void;
    take(id: number): Mail | null;
    isOpen(id: number): boolean;
    close(id: number): void;
}

declare global {
    var __flagonWorkers: WorkerApi | undefined;
}

class Channel {
    readonly queue: Mail[] = [];
    waiting: Received | null = null;
    open = true;

    constructor(
        readonly target: Target,
        readonly stop: () => void,
    ) {}

    deliver(arrived: Mail): void {
        const waiting = this.waiting;
        if (waiting === null) {
            this.queue.push(arrived);
        } else {
            this.waiting = null;
            waiting(arrived.text, arrived.data, false);
        }
    }

    end(): void {
        this.open = false;
        const waiting = this.waiting;
        this.waiting = null;
        waiting?.(null, null, true);
    }
}

const channels = new Map<number, Channel>();
let nextId = 1;
// inside a worker, the spawner's channel
export const PARENT = 0;
// stands in for channels that ended and drained
const GONE = new Channel({ postMessage: () => {} }, () => {});
GONE.open = false;

function channel(id: number): Channel {
    const found = channels.get(id);
    if (found !== undefined) {
        return found;
    }
    if (id < 0 || id >= nextId) {
        throw new Error(`no worker channel ${id}`);
    }
    return GONE;
}

// the parent channel stays, since parent() reports it
function forgetDrained(id: number): void {
    const port = id === PARENT ? undefined : channels.get(id);
    if (port !== undefined && !port.open && port.queue.length === 0) {
        channels.delete(id);
    }
}

// copy, so the java array stays intact
function letter(text: string | null, data: Int8Array | null): [Letter, Transferable[]] {
    const buffer = data === null ? null : data.slice().buffer;
    return [{ kind: 'message', text, data: buffer }, buffer === null ? [] : [buffer]];
}

function mail(text: string | null, data: ArrayBuffer | null): Mail {
    return { text, data: data === null ? null : new Int8Array(data) };
}

function report(program: string, level: string, text: string): void {
    globalThis.__flagonHost?.log(level, `[${program}] ${text}`);
    if (globalThis.__flagonHost === undefined) {
        console.info(`[${program}] ${text}`);
    }
}

function spawn(program: string, args: string[]): number {
    const bundle = globalThis.__flagonBundle;
    if (bundle === undefined) {
        throw new Error('no bundle is running here to start a worker from');
    }
    const worker = new Worker(new URL('./bundle.worker.ts', import.meta.url), { type: 'module' });
    const id = nextId++;
    const port = new Channel(worker, () => worker.terminate());
    channels.set(id, port);
    worker.addEventListener('message', (event: MessageEvent<Letter>) => {
        const said = event.data;
        switch (said.kind) {
            case 'message':
                port.deliver(mail(said.text, said.data));
                break;
            case 'log':
                report(program, said.level, said.text);
                break;
            case 'closed':
                port.end();
                forgetDrained(id);
                break;
            case 'exited':
                port.end();
                worker.terminate();
                forgetDrained(id);
                break;
            case 'fatal':
                report(program, 'error', `${said.phase}: ${said.message}\n${said.stack}`);
                port.end();
                worker.terminate();
                forgetDrained(id);
                break;
            default:
                break;
        }
    });
    worker.addEventListener('error', (event) => {
        report(program, 'error', event.message);
        port.end();
        worker.terminate();
        forgetDrained(id);
    });
    const token = globalThis.__flagonProxyToken ?? null;
    worker.postMessage(
        { kind: 'start', bundle, args: [program, ...args], token } satisfies Letter,
        [],
    );
    return id;
}

function api(): WorkerApi {
    return {
        available: () => typeof Worker !== 'undefined' && globalThis.__flagonBundle !== undefined,
        spawn,
        parent: () => (channels.has(PARENT) ? PARENT : -1),
        send(id, text, data): void {
            const port = channel(id);
            if (port.open) {
                port.target.postMessage(...letter(text, data));
            }
        },
        receive(id, done): void {
            const port = channel(id);
            const next = port.queue.shift();
            forgetDrained(id);
            if (next !== undefined) {
                done(next.text, next.data, false);
            } else if (!port.open) {
                done(null, null, true);
            } else {
                port.waiting = done;
            }
        },
        take(id): Mail | null {
            const next = channel(id).queue.shift() ?? null;
            forgetDrained(id);
            return next;
        },
        isOpen: (id) => channel(id).open,
        close(id): void {
            const port = channel(id);
            if (port.open) {
                port.stop();
                port.end();
                forgetDrained(id);
            }
        },
    };
}

export function installWorkers(): void {
    globalThis.__flagonWorkers ??= api();
}

export function adoptParent(scope: Target & EventTarget): void {
    const parent = new Channel(scope, () => scope.postMessage({ kind: 'closed' }, []));
    channels.set(PARENT, parent);
    scope.addEventListener('message', (event) => {
        const said = (event as MessageEvent<Letter>).data;
        if (said.kind === 'message') {
            parent.deliver(mail(said.text, said.data));
        }
    });
}
