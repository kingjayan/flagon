import { installFetch } from './fetch';
import { installGpu } from './gpu';
import { installImages } from './images';
import { isServed, loadPack } from './pack';
import { installTunnel } from './tunnel';
import { installWorkers } from './workers';

export interface HostBridge {
    log(level: string, text: string): void;
    catalog(ids: string[], descriptions: string[]): void;
    status(phase: string, detail: string): void;
    ready(): void;
    exited(code: number): void;
    fatal(phase: string, message: string, stack: string): void;
}

type ExportedMethod = (...args: number[]) => number;

declare global {
    // globalThis so workers see them
    var __flagonHost: HostBridge | undefined;
    var __flagonBundle: string | undefined;
    var __flagonProxyToken: string | undefined;
    // @Export methods
    var __flagonExports: Record<string, ExportedMethod> | undefined;

    interface Window {
        __flagonCloseRequested?: boolean;
        __flagonFrames?: number;
    }

    // jspi, missing from lib.dom
    namespace WebAssembly {
        const Suspending: unknown;
        const promising: unknown;
    }
}

const BUILT_IN = ['sandbox', 'example'];

// the programs make app built, one bundle each
let apps: string[] = [];

export async function loadApps(): Promise<string[]> {
    try {
        const response = await fetch('/flagon/apps.json');
        const read: unknown = isServed(response) ? await response.json() : [];
        apps = Array.isArray(read) ? read.filter((name) => typeof name === 'string') : [];
    } catch {
        apps = [];
    }
    return apps;
}

export function bundles(): string[] {
    return [...BUILT_IN, ...apps];
}

export const NO_APPS = "put a program's JARs in vendor/<name>/ and run 'make app'";

export type Backend = 'js' | 'wasm';

export const BACKENDS: readonly Backend[] = ['js', 'wasm'];

const WASM_LOADER = '/flagon/wasm/wasm-gc-module-runtime.js';

// minimal module with a gc struct
const GC_PROBE = new Uint8Array([0, 97, 115, 109, 1, 0, 0, 0, 1, 5, 1, 80, 0, 95, 0]);

export function isBackend(name: string): name is Backend {
    return (BACKENDS as readonly string[]).includes(name);
}

export function supportsWasmGc(): boolean {
    return typeof WebAssembly !== 'undefined' && WebAssembly.validate(GC_PROBE);
}

// jspi build skips the coroutine rewrite
export function supportsJspi(): boolean {
    return (
        typeof WebAssembly !== 'undefined' &&
        typeof WebAssembly.Suspending === 'function' &&
        typeof WebAssembly.promising === 'function'
    );
}

export function defaultBackend(): Backend {
    return supportsWasmGc() ? 'wasm' : 'js';
}

export interface Request {
    bundle: string;
    backend: string;
    backendChosen: boolean;
    program: string;
    args: string[];
    proxyToken: string | undefined;
}

export function readRequest(fallbackBundle: string): Request {
    const params = new URLSearchParams(location.search);
    const backend = params.get('backend');
    return {
        bundle: params.get('bundle') ?? fallbackBundle,
        backend: backend ?? defaultBackend(),
        backendChosen: backend !== null,
        program: params.get('program') ?? '',
        args: params.getAll('arg'),
        proxyToken: params.get('proxytoken') ?? undefined,
    };
}

export function argvOf(request: Request): string[] {
    return request.program ? [request.program, ...request.args] : [];
}

export function bundleUrlOf(bundle: string, backend: string): string | undefined {
    if (!bundles().includes(bundle) || !isBackend(backend)) {
        return undefined;
    }
    if (backend === 'js') {
        return `/flagon/js/${bundle}.js`;
    }
    return supportsJspi() ? `/flagon/jspi/${bundle}.wasm` : `/flagon/wasm/${bundle}.wasm`;
}

export function describeUnknown(bundle: string, backend: string): string {
    if (bundles().includes(bundle)) {
        return `no backend named '${backend}'; try ${BACKENDS.join(', ')}`;
    }
    const known = `no bundle named '${bundle}'; try ${bundles().join(', ')}`;
    return apps.length > 0 ? known : `${known}, or ${NO_APPS}`;
}

export class MissingBundle extends Error {}

interface JsBundle {
    main(args: string[], done: (result: unknown) => void): void;
}

interface WasmBundle {
    exports: { main(args: string[]): void };
    instance: WebAssembly.Instance;
}

interface WasmLoader {
    load(path: string, options: { onExit(code: number): void }): Promise<WasmBundle>;
}

let exited = false;

// teavm unwinds an exit by throwing past the program; the host already has the code
function isExit(error: unknown): boolean {
    return exited || (error instanceof Error && 'exitCode' in error);
}

function quietExits(): void {
    addEventListener('error', (event) => {
        if (isExit(event.error)) {
            event.preventDefault();
        }
    });
    addEventListener('unhandledrejection', (event) => {
        if (isExit(event.reason)) {
            event.preventDefault();
        }
    });
}

export async function runBundle(
    url: string,
    host: HostBridge,
    args: string[],
    proxyToken?: string,
): Promise<void> {
    globalThis.__flagonHost = host;
    globalThis.__flagonProxyToken = proxyToken;
    installTunnel();
    installFetch();
    installGpu();
    installImages();
    installWorkers();
    quietExits();
    const absolute = new URL(url, location.origin).href;
    globalThis.__flagonBundle = absolute;
    const pack = loadPack(absolute);
    try {
        if (absolute.endsWith('.wasm')) {
            await runWasm(absolute, args, pack);
        } else {
            await runJs(absolute, args, pack);
        }
    } catch (failure) {
        if (isExit(failure)) {
            return;
        }
        throw (await checkMissing(absolute)) ?? failure;
    }
}

async function runJs(url: string, args: string[], pack: Promise<void>): Promise<void> {
    const [bundle] = await Promise.all([import(/* @vite-ignore */ url) as Promise<JsBundle>, pack]);
    requireMain(bundle.main, url);
    // without this, teavm rethrows an exit from the finished main thread
    bundle.main(args, (result) => {
        if (result instanceof Error && !isExit(result)) {
            throw result;
        }
    });
}

async function runWasm(url: string, args: string[], pack: Promise<void>): Promise<void> {
    const loaderUrl = new URL(WASM_LOADER, location.origin).href;
    const loader = (await import(/* @vite-ignore */ loaderUrl)) as WasmLoader;
    if (typeof loader.load !== 'function') {
        throw new Error(`the wasm loader at ${WASM_LOADER} does not export load()`);
    }
    const [bundle] = await Promise.all([
        loader.load(url, {
            onExit() {
                exited = true;
            },
        }),
        pack,
    ]);
    requireMain(bundle.exports?.main, url);
    globalThis.__flagonExports = programExports(bundle.instance);
    bundle.exports.main(args);
}

function requireMain(main: unknown, url: string): void {
    if (typeof main !== 'function') {
        throw new Error(`bundle at ${url} does not export main()`);
    }
}

async function checkMissing(url: string): Promise<MissingBundle | undefined> {
    let response: Response;
    try {
        response = await fetch(url, { method: 'HEAD' });
    } catch {
        return undefined;
    }
    if (isServed(response)) {
        return undefined;
    }
    return new MissingBundle(`there is no bundle at ${url}: run 'make bundles'`);
}

const TEAVM_EXPORT_PREFIX = 'teavm';

// skip teavm internals and main
function programExports(instance: WebAssembly.Instance): Record<string, ExportedMethod> {
    return Object.fromEntries(
        Object.entries(instance.exports).filter(
            (entry): entry is [string, ExportedMethod] =>
                typeof entry[1] === 'function' && !entry[0].startsWith(TEAVM_EXPORT_PREFIX),
        ),
    );
}
