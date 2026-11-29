import { CodeJar } from 'codejar';
import { completions, highlightJava } from './java-syntax';

export interface Editor {
    value: string;
    selectLine(line: number): void;
}

export function createEditor(
    element: HTMLElement,
    list: HTMLUListElement,
    onChange: () => void,
    onRun: () => void,
): Editor {
    let shown: string[] = [];
    let chosen = 0;
    let prefixStart = 0;

    function close(): void {
        shown = [];
        list.hidden = true;
        element.removeAttribute('aria-activedescendant');
    }

    function choose(index: number): void {
        chosen = index;
        for (const [at, item] of [...list.children].entries()) {
            item.setAttribute('aria-selected', String(at === index));
        }
        element.setAttribute('aria-activedescendant', `completion-${index}`);
    }

    function open(force: boolean): void {
        const caret = jar.save();
        const source = jar.toString();
        const prefix = /[A-Za-z_$][\w$]*$/.exec(source.slice(0, caret.start))?.[0] ?? '';
        shown =
            caret.start === caret.end && (force || prefix.length >= 2)
                ? completions(source, prefix)
                : [];
        if (shown.length === 0) {
            close();
            return;
        }
        prefixStart = caret.start - prefix.length;
        list.replaceChildren(
            ...shown.map((word, at) => {
                const item = document.createElement('li');
                item.id = `completion-${at}`;
                item.role = 'option';
                item.textContent = word;
                item.addEventListener('mousedown', (event) => {
                    event.preventDefault();
                    accept(at);
                });
                return item;
            }),
        );
        const range = getSelection()!.getRangeAt(0).getClientRects()[0];
        const box = element.parentElement!.getBoundingClientRect();
        if (range) {
            list.style.left = `${range.left - box.left}px`;
            list.style.top = `${range.bottom - box.top + 2}px`;
        }
        list.hidden = false;
        choose(0);
    }

    function accept(index: number): void {
        const word = shown[index]!;
        const caret = jar.save();
        const source = jar.toString();
        jar.recordHistory();
        jar.updateCode(source.slice(0, prefixStart) + word + source.slice(caret.end));
        const end = prefixStart + word.length;
        jar.restore({ start: end, end });
        jar.recordHistory();
        close();
    }

    // before CodeJar, which skips handled events
    element.addEventListener('keydown', (event) => {
        if ((event.ctrlKey || event.metaKey) && event.key === 'Enter') {
            event.preventDefault();
            close();
            onRun();
        } else if (event.ctrlKey && event.key === ' ') {
            event.preventDefault();
            open(true);
        } else if (shown.length > 0 && (event.key === 'ArrowDown' || event.key === 'ArrowUp')) {
            event.preventDefault();
            choose((chosen + (event.key === 'ArrowDown' ? 1 : shown.length - 1)) % shown.length);
        } else if (shown.length > 0 && (event.key === 'Enter' || event.key === 'Tab')) {
            event.preventDefault();
            accept(chosen);
        } else if (event.key === 'Escape') {
            if (shown.length > 0) {
                close();
            } else {
                jar.updateOptions({ catchTab: false });
            }
        }
    });
    element.addEventListener('keyup', (event) => {
        if (event.key !== 'Escape' && event.key !== 'Tab') {
            jar.updateOptions({ catchTab: true });
        }
    });
    element.addEventListener('blur', () => {
        jar.updateOptions({ catchTab: true });
        close();
    });
    element.addEventListener('input', (event) => {
        if (event instanceof InputEvent && event.inputType === 'insertText') {
            open(false);
        } else {
            close();
        }
    });

    const jar = CodeJar(
        element,
        (editor: HTMLElement) => {
            editor.innerHTML = highlightJava(editor.textContent ?? '');
        },
        { tab: '    ', indentOn: /[({[]$/, moveToNewLine: /^[)}\]]/ },
    );
    jar.onUpdate(onChange);
    element.style.whiteSpace = 'pre';
    element.style.overflowWrap = 'normal';

    return {
        get value() {
            return jar.toString();
        },
        set value(source: string) {
            jar.updateCode(source);
        },
        selectLine(line: number): void {
            const lines = jar.toString().split('\n');
            const start = lines.slice(0, line - 1).reduce((sum, text) => sum + text.length + 1, 0);
            element.focus();
            jar.restore({ start, end: start + (lines[line - 1]?.length ?? 0) });
        },
    };
}
