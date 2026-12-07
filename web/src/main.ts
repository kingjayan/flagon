import {
    argvOf,
    bundles,
    bundleUrlOf,
    describeUnknown,
    loadApps,
    readRequest,
    runBundle,
    supportsWasmGc,
    type HostBridge,
} from './bundle';
import { element } from './dom';
import { messageOf } from './errors';
import { watchFrames, type Frames } from './frames';
import { watchStalls, type Stalls } from './stalls';
import { kindOf, Log, type Line } from './log';
import { DEMOS, isWorkbench, keyOf, SOURCE_ROOT, type Choice } from './site';
import { installStop } from './stopping';
import { loadList, store } from './storage';

type State = 'loading' | 'booting' | 'running' | 'exited' | 'failed';

interface Entry {
    id: string;
    description: string;
}

const LOG_KEY = 'flagon:log';
const KEPT_LOG_LINES = 500;
const ANY_PROGRAM = "the bundle's first program";

const ui = {
    app: element('#app'),
    state: element('#state'),
    phases: element<HTMLOListElement>('#phases'),
    bundle: element<HTMLSelectElement>('#bundle'),
    backend: element<HTMLSelectElement>('#backend'),
    program: element<HTMLSelectElement>('#program'),
    programLabel: element('label[for="program"]'),
    args: element<HTMLInputElement>('#args'),
    run: element<HTMLButtonElement>('#run'),
    stop: element<HTMLButtonElement>('#stop'),
    rate: element('#rate'),
    progress: element('#progress'),
    code: element<HTMLAnchorElement>('#code'),
    player: element<HTMLAnchorElement>('#player'),
};

const log = new Log(element<HTMLPreElement>('#log'));
const apps = await loadApps();
const workbench = isWorkbench(apps.length > 0);
let frames: Frames | undefined;
let stalls: Stalls | undefined;

const { relent } = installStop({
    button: ui.stop,
    running: () => ui.app.dataset.state === 'running',
    say: (text, kind) => log.append(text, kind),
});

function setState(state: State): void {
    ui.app.dataset.state = state;
    ui.state.textContent = state;
    ui.state.setAttribute('aria-label', `run state: ${state}`);
    ui.stop.disabled = state !== 'running';
    ui.progress.hidden = state !== 'loading' && state !== 'booting';
    if (state === 'running') {
        frames ??= watchFrames(ui.rate, 'no frames yet');
        stalls ??= watchStalls((text) => log.append(text, 'warn'));
    } else {
        relent();
        frames?.stop();
        frames = undefined;
        stalls?.stop();
        stalls = undefined;
    }
}

function fail(text: string): void {
    setState('failed');
    log.append(text, 'error');
    ui.run.disabled = false;
}

function announceDownload(url: string): void {
    const name = url.slice(url.lastIndexOf('/') + 1);
    ui.progress.textContent = `fetching ${name}`;
    fetch(url, { method: 'HEAD' })
        .then((response) => {
            const bytes = Number(response.headers.get('content-length'));
            if (bytes > 0) {
                ui.progress.textContent = `fetching ${name} — ${(bytes / 1e6).toFixed(1)} MB`;
            }
        })
        .catch((error: unknown) => {
            log.append(`no size for ${name}: ${messageOf(error)}`, 'debug');
        });
}

function restorePreviousLog(): void {
    const lines = loadList<Line>('session', LOG_KEY);
    if (lines.length === 0) {
        return;
    }
    for (const line of lines) {
        log.past(line);
    }
    log.past({ text: '— previous run above —' });
}

function addPhase(phase: string, detail: string): void {
    const item = document.createElement('li');
    item.textContent = detail ? `${phase}: ${detail}` : phase;
    item.dataset.phase = phase;
    ui.phases.append(item);
}

const programsKey = (bundle: string): string => `flagon:programs:${bundle}`;

async function fetchCatalog(bundle: string): Promise<Entry[]> {
    if (!bundles().includes(bundle)) {
        return [];
    }
    try {
        const response = await fetch(`/flagon/${bundle}.catalog.json`);
        if (!response.ok) {
            return [];
        }
        const read: unknown = await response.json();
        return Array.isArray(read) ? (read as Entry[]).filter((entry) => Boolean(entry?.id)) : [];
    } catch (error) {
        log.append(`no catalog for ${bundle}: ${messageOf(error)}`, 'debug');
        return [];
    }
}

function rememberPrograms(bundle: string, entries: Entry[]): void {
    store('session', programsKey(bundle), JSON.stringify(entries));
}

function listPrograms(entries: Entry[], selected: string): void {
    ui.program.replaceChildren(new Option(ANY_PROGRAM, ''));
    for (const entry of entries) {
        ui.program.add(new Option(`${entry.id} — ${entry.description}`, entry.id));
    }
    if (selected && !entries.some((entry) => entry.id === selected)) {
        ui.program.add(new Option(`${selected} (not in this bundle)`, selected));
    }
    ui.program.value = selected;
}

function offerPrograms(bundle: string, selected: string): void {
    listPrograms(loadList<Entry>('session', programsKey(bundle)), selected);
    void fetchCatalog(bundle).then((entries) => {
        if (entries.length > 0 && ui.bundle.value === bundle) {
            rememberPrograms(bundle, entries);
            listPrograms(entries, ui.program.value || selected);
        }
    });
}

function listDemos(current: Choice): void {
    ui.program.replaceChildren();
    for (const demo of DEMOS) {
        ui.program.add(new Option(demo.name, keyOf(demo)));
    }
    if (!DEMOS.some((demo) => keyOf(demo) === keyOf(current))) {
        ui.program.add(new Option(keyOf(current), keyOf(current)));
    }
    ui.program.value = keyOf(current);
}

function picked(): Choice {
    if (workbench) {
        return { bundle: ui.bundle.value, program: ui.program.value };
    }
    const [bundle = '', program = ''] = ui.program.value.split('/');
    return { bundle, program };
}

function showSourceLink(): void {
    const demo = DEMOS.find((entry) => keyOf(entry) === keyOf(picked()));
    ui.code.hidden = !demo;
    if (demo) {
        ui.code.href = SOURCE_ROOT + demo.source;
    }
}

function splitArgs(line: string): string[] {
    const words = line.match(/"[^"]*"|'[^']*'|\S+/g) ?? [];
    return words.map((word) => (/^(["']).*\1$/.test(word) ? word.slice(1, -1) : word));
}

function runPicked(): void {
    const choice = picked();
    const next = new URLSearchParams({ bundle: choice.bundle, backend: ui.backend.value });
    if (choice.program) {
        next.set('program', choice.program);
    }
    for (const arg of workbench ? splitArgs(ui.args.value) : []) {
        next.append('arg', arg);
    }
    const view = new URLSearchParams(location.search).get('view');
    if (view) {
        next.set('view', view);
    }
    location.search = next.toString();
}

function playerSearch(bundle: string, program: string): string {
    const params = new URLSearchParams(location.search);
    params.set('bundle', bundle);
    params.delete('preserve');
    params.delete('view');
    if (program) {
        params.set('program', program);
    } else {
        params.delete('program');
    }
    return params.toString();
}

const linked = new URLSearchParams(location.search).has('bundle');
const request = readRequest(workbench || linked ? 'sandbox' : DEMOS[0]!.bundle);
if (!workbench && !linked) {
    request.program = DEMOS[0]!.program;
}

const host: HostBridge = {
    log(level, text) {
        log.append(text, kindOf(level));
    },
    catalog(ids, descriptions) {
        const entries = ids.map((id, i) => ({ id, description: descriptions[i] ?? id }));
        rememberPrograms(request.bundle, entries);
        if (workbench && ui.bundle.value === request.bundle) {
            listPrograms(entries, request.program);
        }
    },
    status(phase, detail) {
        addPhase(phase, detail);
        setState('booting');
    },
    ready() {
        setState('running');
    },
    exited(code) {
        setState(code === 0 ? 'exited' : 'failed');
        log.append(`exit code ${code}`);
    },
    fatal(phase, message, stack) {
        setState('failed');
        log.append(`fatal in ${phase}: ${message}`, 'error');
        if (stack) {
            log.append(stack, 'error');
        }
    },
};

function start(): void {
    const url = bundleUrlOf(request.bundle, request.backend);
    if (!url) {
        fail(describeUnknown(request.bundle, request.backend));
        return;
    }
    if (request.backend === 'wasm' && !supportsWasmGc()) {
        fail('this browser has no WASM-GC support. Re-run this bundle with backend=js');
        return;
    }
    if (!request.backendChosen && request.backend !== 'wasm') {
        log.append('WASM-GC is unavailable - defaulting to JS', 'warn');
    }
    if (request.args.length > 0 && !request.program) {
        log.append('args are handed to a named program; dropped because empty', 'warn');
    }
    announceDownload(url);
    runBundle(url, host, argvOf(request), request.proxyToken)
        .catch((error: unknown) => {
            setState('failed');
            log.append(`could not start the runtime: ${String(error)}`, 'error');
        })
        .finally(() => {
            ui.run.disabled = false;
        });
}

ui.app.dataset.view = workbench ? 'workbench' : 'demos';
ui.programLabel.textContent = workbench ? 'Program' : 'Demo';
for (const app of apps) {
    ui.bundle.add(new Option(`${app} (make app)`, app));
}
ui.bundle.value = request.bundle;
ui.backend.value = request.backend;
ui.args.value = request.args.join(' ');
if (workbench) {
    offerPrograms(request.bundle, request.program);
} else {
    listDemos(request);
}
ui.player.search = playerSearch(request.bundle, request.program);
showSourceLink();

ui.program.addEventListener('change', showSourceLink);
ui.bundle.addEventListener('change', () => {
    offerPrograms(ui.bundle.value, '');
    showSourceLink();
});
ui.run.addEventListener('click', runPicked);
addEventListener('pagehide', () => {
    store('session', LOG_KEY, JSON.stringify(log.recent(KEPT_LOG_LINES)));
});

restorePreviousLog();
ui.run.disabled = true;
setState('loading');
start();
