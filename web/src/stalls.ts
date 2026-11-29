const TICK_MS = 250;
const STALL_MS = 1000;

export interface Stalls {
    stop(): void;
}

// once per run: a busy app would flood the log
export function watchStalls(say: (text: string) => void): Stalls {
    let last = performance.now();
    const ticker = window.setInterval(() => {
        const now = performance.now();
        const blocked = now - last - TICK_MS;
        last = now;
        if (blocked > STALL_MS && !document.hidden) {
            say(
                `page blocked for ${(blocked / 1000).toFixed(1)} s: java threads share one core,` +
                    ' see /docs/?page=compatibility#threads',
            );
            clearInterval(ticker);
        }
    }, TICK_MS);
    const restart = (): void => {
        last = performance.now();
    };
    document.addEventListener('visibilitychange', restart);
    return {
        stop(): void {
            clearInterval(ticker);
            document.removeEventListener('visibilitychange', restart);
        },
    };
}
