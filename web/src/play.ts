import {
    argvOf,
    bundleUrlOf,
    describeUnknown,
    loadApps,
    MissingBundle,
    NO_APPS,
    readRequest,
    runBundle,
    supportsWasmGc,
    type HostBridge,
} from './bundle';
import { element } from './dom';
import { watchFrames, type Frames } from './frames';
import { watchStalls, type Stalls } from './stalls';
import { kindOf, Log } from './log';
import { installStop } from './stopping';

type Veil = 'starting' | 'exited' | 'failed';

const CONTROLS_LINGER_MS = 2500;

const ui = {
    canvas: element<HTMLCanvasElement>('#flagon-canvas'),
    veil: element('#veil'),
    headline: element('#headline'),
    detail: element('#detail'),
    controls: element('#controls'),
    stop: element<HTMLButtonElement>('#stop'),
    fullscreen: element<HTMLButtonElement>('#fullscreen'),
    output: element<HTMLButtonElement>('#output'),
    rate: element('#rate'),
    log: element<HTMLPreElement>('#log'),
    hint: element('#hint'),
};

const log = new Log(ui.log);
const apps = await loadApps();
const request = readRequest(apps[0] ?? '');
let running = false;
let frames: Frames | undefined;
let stalls: Stalls | undefined;
let hideTimer: number | undefined;

const { relent } = installStop({
    button: ui.stop,
    running: () => running,
    say: (text, kind) => log.append(text, kind),
});

function showVeil(kind: Veil, headline: string, detail = ''): void {
    ui.veil.hidden = false;
    ui.veil.dataset.kind = kind;
    ui.headline.textContent = headline;
    ui.detail.textContent = detail;
}

function revealControls(): void {
    ui.controls.dataset.shown = 'true';
    clearTimeout(hideTimer);
    hideTimer = window.setTimeout(() => {
        if (running && !ui.controls.matches(':hover, :focus-within')) {
            ui.controls.dataset.shown = 'false';
        }
    }, CONTROLS_LINGER_MS);
}

function toggleOutput(): void {
    const showing = ui.log.hidden;
    ui.log.hidden = !showing;
    ui.output.setAttribute('aria-expanded', String(showing));
    revealControls();
}

function toggleFullscreen(): void {
    if (document.fullscreenElement) {
        void document.exitFullscreen();
    } else {
        document.documentElement.requestFullscreen().catch(() => {
            log.append('this browser would not go fullscreen', 'warn');
        });
    }
    ui.canvas.focus();
}

function ended(): void {
    running = false;
    ui.stop.disabled = true;
    frames?.stop();
    frames = undefined;
    stalls?.stop();
    stalls = undefined;
    relent();
    ui.controls.dataset.shown = 'true';
}

function consoleFor(level: string): (text: string) => void {
    if (level === 'ERROR') {
        return console.error;
    }
    return level === 'WARN' ? console.warn : console.log;
}

const host: HostBridge = {
    log(level, text) {
        consoleFor(level)(text);
        log.append(text, kindOf(level));
    },
    catalog() {},
    status(phase, detail) {
        showVeil('starting', 'Starting', detail ? `${phase}: ${detail}` : phase);
    },
    ready() {
        ui.veil.hidden = true;
        running = true;
        ui.stop.disabled = false;
        ui.canvas.focus();
        frames ??= watchFrames(ui.rate, '');
        stalls ??= watchStalls((text) => log.append(text, 'warn'));
        revealControls();
    },
    exited(code) {
        ended();
        showVeil(
            code === 0 ? 'exited' : 'failed',
            code === 0 ? 'The program exited' : `The program exited with code ${code}`,
            'Reload to run it again.',
        );
    },
    fatal(phase, message, stack) {
        ended();
        showVeil('failed', `Stopped in ${phase}`, message);
        log.append(`fatal in ${phase}: ${message}`, 'error');
        if (stack) {
            console.error(stack);
            log.append(stack, 'error');
        }
    },
};

async function start(): Promise<void> {
    if (!request.bundle) {
        showVeil(
            'failed',
            'Nothing to run',
            `No application has been built yet: ${NO_APPS}. See /docs/?page=packaging.`,
        );
        return;
    }
    const url = bundleUrlOf(request.bundle, request.backend);
    if (!url) {
        showVeil('failed', 'Nothing to run', describeUnknown(request.bundle, request.backend));
        return;
    }
    if (request.backend === 'wasm' && !supportsWasmGc()) {
        showVeil(
            'failed',
            'This browser cannot run the WebAssembly build',
            'Add ?backend=js to the address to run the JavaScript one instead.',
        );
        return;
    }
    if (!request.backendChosen && request.backend !== 'wasm') {
        console.warn('WebAssembly GC is unavailable here, so the javascript bundle is running');
    }
    showVeil('starting', 'Starting', 'loading the bundle');
    try {
        await runBundle(url, host, argvOf(request), request.proxyToken);
    } catch (failure) {
        if (!(failure instanceof MissingBundle)) {
            throw failure;
        }
        showVeil(
            'failed',
            'Nothing to run',
            `The bundle at ${url} is not being served. Run make bundles.`,
        );
    }
}

ui.canvas.tabIndex = 0;
ui.canvas.addEventListener('contextmenu', (event) => event.preventDefault());
ui.output.addEventListener('click', toggleOutput);
ui.fullscreen.addEventListener('click', toggleFullscreen);
document.addEventListener('fullscreenchange', () => {
    ui.fullscreen.textContent = document.fullscreenElement ? 'Leave fullscreen' : 'Fullscreen';
});
document.addEventListener('pointerlockchange', () => {
    const locked = document.pointerLockElement === ui.canvas;
    ui.hint.hidden = !locked;
    ui.hint.textContent = locked ? 'Press Esc to release the pointer' : '';
});
for (const signal of ['pointermove', 'pointerdown', 'keydown'] as const) {
    window.addEventListener(signal, revealControls, { passive: true });
}

start().catch((error: unknown) => {
    showVeil('failed', 'The runtime could not start', String(error));
});
