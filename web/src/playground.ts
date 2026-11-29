import { supportsWasmGc } from './bundle';
import { createEditor } from './editor';
import { EXAMPLES } from './examples';
import { element } from './dom';
import { Log } from './log';
import { COMPILER } from './playground-paths';
import type { Said } from './program.worker';
import { loadText, store } from './storage';

const MAX_SOURCE = 64 * 1024;
const RUN_LIMIT_MS = 10_000;
const LINE_LIMIT = 2000;
const SAVED = 'flagon:playground:source';
const LAUNCHER = '__FlagonRun';

// jvm-like exit: report uncaught, wait for other threads
const LAUNCHER_SOURCE = `final class ${LAUNCHER} {
    public static void main(String[] args) throws InterruptedException {
        int code = 0;
        try {
            Main.main(args);
        } catch (Throwable thrown) {
            System.err.print("Exception in thread \\"main\\" ");
            thrown.printStackTrace();
            code = 1;
        }
        // new threads count only once running
        do {
            Thread.sleep(10);
        } while (Thread.activeCount() > 1);
        System.exit(code);
    }
}
`;

type State = 'loading' | 'ready' | 'compiling' | 'running' | 'exited' | 'failed';

type FromCompiler =
    | { command: 'initialized' }
    | { command: 'ok'; id: string }
    | { command: 'error'; id: string; text: string }
    | { command: 'phase'; id: string; phase: string }
    | {
          command: 'compiler-diagnostic';
          id: string;
          severity: string;
          fileName: string;
          lineNumber: number;
          columnNumber: number;
          message: string;
      }
    | { command: 'diagnostic'; id: string; severity: string; lineNumber: number; message: string }
    | { command: 'compilation-complete'; id: string; status: string; script?: Int8Array };

const ui = {
    app: element('#app'),
    state: element('#state'),
    code: element('#code'),
    gutter: element('#gutter'),
    run: element<HTMLButtonElement>('#run'),
    stop: element<HTMLButtonElement>('#stop'),
    examples: element<HTMLSelectElement>('#example'),
    problems: element<HTMLOListElement>('#problems'),
};

const log = new Log(element<HTMLPreElement>('#log'), LINE_LIMIT);

let state: State = 'loading';
let compiler: Worker | undefined;
let program: Worker | undefined;
let runTimer: number | undefined;
let printed = 0;
let compileId = 0;
let gutterLines = 0;

const editor = createEditor(
    ui.code,
    element<HTMLUListElement>('#completions'),
    () => {
        renumberGutter();
        store('local', SAVED, editor.value);
    },
    compile,
);

function setState(next: State): void {
    state = next;
    ui.app.dataset.state = next;
    ui.state.textContent = next;
    ui.state.setAttribute('aria-label', `state: ${next}`);
    ui.run.disabled = next === 'loading' || next === 'compiling';
    ui.stop.disabled = next !== 'running';
}

function fail(text: string): void {
    log.append(text, 'error');
    setState('failed');
}

function renumberGutter(): void {
    const lines = editor.value.split('\n').length;
    if (gutterLines !== lines) {
        gutterLines = lines;
        ui.gutter.textContent = Array.from({ length: lines }, (_, i) => i + 1).join('\n');
    }
    ui.gutter.scrollTop = ui.code.scrollTop;
}

function addProblem(line: number, column: number, message: string, error: boolean): void {
    const item = document.createElement('li');
    const button = document.createElement('button');
    button.type = 'button';
    button.className = error ? 'error' : 'warn';
    button.textContent = `${line}:${column} ${message}`;
    button.addEventListener('click', () => editor.selectLine(line));
    item.append(button);
    ui.problems.append(item);
}

function dropProgram(): void {
    clearTimeout(runTimer);
    runTimer = undefined;
    program?.terminate();
    program = undefined;
}

function stopProgram(why?: string): void {
    if (!program) {
        return;
    }
    dropProgram();
    if (why) {
        log.append(why, 'warn');
    }
    setState('exited');
}

function runProgram(script: Int8Array): void {
    setState('running');
    printed = 0;
    const worker = new Worker(new URL('./program.worker.ts', import.meta.url), { type: 'module' });
    program = worker;
    runTimer = window.setTimeout(
        () => stopProgram(`stopped after ${RUN_LIMIT_MS / 1000} s`),
        RUN_LIMIT_MS,
    );
    worker.addEventListener('message', (event: MessageEvent<Said>) => {
        if (program !== worker) {
            return;
        }
        const said = event.data;
        if (said.kind === 'lines') {
            for (const line of said.lines) {
                log.append(line.text, line.error ? 'error' : undefined);
            }
            printed += said.lines.length;
            if (printed >= LINE_LIMIT) {
                stopProgram(`stopped after ${LINE_LIMIT} lines`);
            }
        } else if (said.kind === 'exited') {
            stopProgram(said.code === 0 ? undefined : `exit code ${said.code}`);
        } else {
            dropProgram();
            fail(said.message);
        }
    });
    worker.addEventListener('error', (event) => {
        dropProgram();
        fail(event.message || 'the program could not start');
    });
    worker.postMessage({ code: script.slice().buffer }, []);
}

function compile(): void {
    if (!compiler || state === 'loading' || state === 'compiling') {
        return;
    }
    if (editor.value.length > MAX_SOURCE) {
        fail(`the source is over ${MAX_SOURCE / 1024} KB`);
        return;
    }
    stopProgram();
    log.clear();
    ui.problems.replaceChildren();
    setState('compiling');
    compileId += 1;
    compiler.postMessage(
        {
            id: String(compileId),
            command: 'compile',
            files: [
                { path: 'Main.java', content: editor.value },
                { path: `${LAUNCHER}.java`, content: LAUNCHER_SOURCE },
            ],
            options: { outputName: 'app', mainClass: LAUNCHER },
        },
        [],
    );
}

function onCompilerMessage(message: FromCompiler): void {
    switch (message.command) {
        case 'initialized':
            compiler!.postMessage(
                {
                    id: 'classlib',
                    command: 'load-classlib',
                    url: `${COMPILER}compile-classlib-teavm.bin`,
                    runtimeUrl: `${COMPILER}runtime-classlib-teavm.bin`,
                },
                [],
            );
            return;
        case 'ok':
            setState('ready');
            return;
        case 'error':
            fail(message.text);
            return;
        case 'compiler-diagnostic':
        case 'diagnostic': {
            const error = message.severity.toLowerCase() === 'error';
            if (message.command === 'compiler-diagnostic' && message.fileName.includes(LAUNCHER)) {
                log.append('Main.java needs a class named Main with a main method', 'error');
                return;
            }
            const column = message.command === 'compiler-diagnostic' ? message.columnNumber : 0;
            if (message.lineNumber > 0) {
                addProblem(message.lineNumber, column, message.message, error);
            }
            log.append(
                message.lineNumber > 0
                    ? `Main.java:${message.lineNumber}: ${message.message}`
                    : message.message,
                error ? 'error' : 'warn',
            );
            return;
        }
        case 'compilation-complete':
            if (message.status === 'successful' && message.script) {
                runProgram(message.script);
            } else {
                setState('failed');
            }
            return;
        default:
    }
}

function startCompiler(): void {
    if (!supportsWasmGc()) {
        fail('this browser has no WASM-GC support, which the compiler needs');
        return;
    }
    log.append('loading javac and TeaVM');
    compiler = new Worker(new URL('./compiler.worker.ts', import.meta.url), { type: 'module' });
    compiler.addEventListener('message', (event: MessageEvent<FromCompiler>) =>
        onCompilerMessage(event.data),
    );
    compiler.addEventListener('error', (event) =>
        fail(event.message || 'the compiler could not start'),
    );
}

for (const [index, example] of EXAMPLES.entries()) {
    ui.examples.add(new Option(example.name, String(index)));
}
ui.examples.addEventListener('change', () => {
    const example = EXAMPLES[Number(ui.examples.value)];
    if (example) {
        editor.value = example.code;
    }
    ui.examples.value = '';
});

ui.code.addEventListener('scroll', () => {
    ui.gutter.scrollTop = ui.code.scrollTop;
});

ui.run.addEventListener('click', compile);
ui.stop.addEventListener('click', () => stopProgram('stopped'));

editor.value = loadText('local', SAVED) ?? EXAMPLES[0]!.code;
setState('loading');
startCompiler();
