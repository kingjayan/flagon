// only a request: programs that never poll isCloseRequested() need a reload
const GRACE_MS = 4000;

export interface Stopping {
    button: HTMLButtonElement;
    running: () => boolean;
    say: (text: string, kind?: 'warn') => void;
}

export function installStop(options: Stopping): { relent: () => void } {
    const { button, running, say } = options;
    let forceTimer: number | undefined;

    function relent(): void {
        clearTimeout(forceTimer);
        forceTimer = undefined;
        delete button.dataset.force;
        button.textContent = 'Stop';
    }

    button.addEventListener('click', () => {
        if (button.dataset.force === 'true') {
            location.reload();
            return;
        }
        window.__flagonCloseRequested = true;
        say(
            'close requested; a program that polls Display.isCloseRequested() stops at its next frame',
        );
        forceTimer = window.setTimeout(() => {
            if (!running()) {
                return;
            }
            button.dataset.force = 'true';
            button.textContent = 'Reload';
            say(
                'the program has not taken the close request; only reloading the page ends it',
                'warn',
            );
        }, GRACE_MS);
    });

    return { relent };
}
