export interface Choice {
    bundle: string;
    program: string;
}

export interface Demo extends Choice {
    name: string;
    // main class, repo-relative
    source: string;
}

const EXAMPLES = 'examples/app/src/main/java/org/example';

export const SOURCE_ROOT = 'https://github.com/KingJayan/flagon/blob/main/';

export const DEMOS: readonly Demo[] = [
    {
        bundle: 'example',
        program: 'blocks',
        name: 'Blocks',
        source: `${EXAMPLES}/blocks/BlocksGame.java`,
    },
    {
        bundle: 'example',
        program: 'snake',
        name: 'Snake',
        source: `${EXAMPLES}/snake/SnakeGame.java`,
    },
    {
        bundle: 'example',
        program: 'rocks',
        name: 'Rocks',
        source: `${EXAMPLES}/rocks/RocksGame.java`,
    },
    { bundle: 'example', program: 'echo', name: 'Echo', source: `${EXAMPLES}/echo/EchoGame.java` },
];

export const keyOf = (choice: Choice): string => `${choice.bundle}/${choice.program}`;

const LOOPBACK = new Set(['localhost', '127.0.0.1', '[::1]']);

export function isWorkbench(hasApps: boolean): boolean {
    const view = new URLSearchParams(location.search).get('view');
    if (view === 'all' || view === 'demos') {
        return view === 'all';
    }
    if (LOOPBACK.has(location.hostname)) {
        return true;
    }
    return hasApps;
}
