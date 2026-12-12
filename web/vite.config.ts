import { defineConfig, type Plugin, type ViteDevServer } from 'vite';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { tcpProxy } from './tcp-proxy';
import { answerNetProbe } from './net-probes';

const here = dirname(fileURLToPath(import.meta.url));

// 1: closed port for net.spec
const DEV_ALLOW = ['localhost', '127.0.0.1'].flatMap((host) =>
    [1, 4273, 5273].map((port) => `${host}:${port}`),
);

type Serving = { middlewares: ViteDevServer['middlewares'] };

function attachProbes(server: Serving): void {
    server.middlewares.use((asked, answer, next) => {
        if (!answerNetProbe(asked, answer)) {
            next();
        }
    });
}

function netProbes(): Plugin {
    return {
        name: 'flagon-net-probes',
        configureServer: attachProbes,
        configurePreviewServer: attachProbes,
    };
}

export default defineConfig({
    plugins: [tcpProxy({ allow: DEV_ALLOW }), netProbes()],
    server: {
        host: '127.0.0.1',
        port: 5273,
        strictPort: true,
        watch: { ignored: ['**/playground/{build,compiler,javac,gradle}/**', '**/.gradle/**'] },
    },
    optimizeDeps: {
        entries: [
            'index.html',
            'demo/index.html',
            'play/index.html',
            'playground/index.html',
            'docs/index.html',
        ],
    },
    preview: {
        host: '127.0.0.1',
        port: 4273,
        strictPort: true,
    },
    worker: {
        format: 'es',
    },
    build: {
        target: 'es2022',
        sourcemap: true,
        rollupOptions: {
            input: {
                landing: resolve(here, 'index.html'),
                shell: resolve(here, 'demo/index.html'),
                play: resolve(here, 'play/index.html'),
                playground: resolve(here, 'playground/index.html'),
                docs: resolve(here, 'docs/index.html'),
            },
        },
    },
});
