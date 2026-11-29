import { test, expect, type Page } from '@playwright/test';
import { BACKENDS, open, watchForFailures, type Backend } from './harness';

function hostOf(baseURL: string | undefined): string {
    return new URL(baseURL ?? 'http://127.0.0.1:5273').host;
}

async function runDemo(page: Page, backend: Backend, host: string): Promise<void> {
    await open(page, backend, `program=net&arg=${host}`);
    await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 60_000 });
    await expect(page.getByTestId('log')).toContainText('net: done');
}

for (const backend of BACKENDS) {
    test.describe(`sockets on ${backend}`, () => {
        test('opens tcp', async ({ page, baseURL }) => {
            const host = hostOf(baseURL);
            const { failures } = watchForFailures(page);

            await runDemo(page, backend, host);

            await expect(page.getByTestId('log')).toContainText('network: websocket proxy');
            await expect(page.getByTestId('log')).toContainText(`connected to ${host}`);
            expect(failures).toEqual([]);
        });

        test('round-trips request', async ({ page, baseURL }) => {
            const host = hostOf(baseURL);
            await runDemo(page, backend, host);

            await expect(page.getByTestId('log')).toContainText('status: HTTP/1.1 200 OK');
            await expect(page.getByTestId('log')).toContainText(
                'body: flagon reached this server through a socket it could not open',
            );
            await expect(page.getByTestId('log')).toContainText('closed: true');
        });

        test('carries java.net.Socket', async ({ page, baseURL }) => {
            const host = hostOf(baseURL);
            await runDemo(page, backend, host);

            await expect(page.getByTestId('log')).toContainText(
                `socket: connected true to ${host}`,
            );
            await expect(page.getByTestId('log')).toContainText(
                'socket body: flagon reached this server through a socket it could not open',
            );
            await expect(page.getByTestId('log')).toContainText('socket timeout kept: 30000');
        });

        test('rejects listen', async ({ page, baseURL }) => {
            const host = hostOf(baseURL);
            await runDemo(page, backend, host);

            await expect(page.getByTestId('log')).toContainText(
                'socket listen refused: nothing can connect in to a page, so it cannot listen',
            );
        });

        test('takes proxy and auth', async ({ page, baseURL }) => {
            const host = hostOf(baseURL);
            await runDemo(page, backend, host);

            await expect(page.getByTestId('log')).toContainText(
                'proxy: SOCKS @ localhost:1080, direct: DIRECT, same twice: true',
            );
            await expect(page.getByTestId('log')).toContainText(
                'proxy: a direct proxy has no address',
            );
            await expect(page.getByTestId('log')).toContainText('auth: who for the proxy');
        });

        test('joins frames', async ({ page, baseURL }) => {
            const host = hostOf(baseURL);
            await runDemo(page, backend, host);

            await expect(page.getByTestId('log')).toContainText('bulk: 262144 bytes in order');
        });

        test('carries java.net.URL', async ({ page, baseURL }) => {
            const host = hostOf(baseURL);
            await runDemo(page, backend, host);

            await expect(page.getByTestId('log')).toContainText('url type: text/plain');
            await expect(page.getByTestId('log')).toContainText(
                'url body: flagon reached this server through a socket it could not open',
            );
        });

        test('pauses slow reader', async ({ page, baseURL }) => {
            const host = hostOf(baseURL);
            await runDemo(page, backend, host);

            await expect(page.getByTestId('log')).toContainText('capped: true');
            await expect(page.getByTestId('log')).toContainText('paced: sending resumed: true');
        });

        test('waits on large write', async ({ page, baseURL }) => {
            const host = hostOf(baseURL);
            await runDemo(page, backend, host);

            await expect(page.getByTestId('log')).toContainText('paced: whole write arrived: true');
        });

        test('reports closed port', async ({ page, baseURL }) => {
            const host = hostOf(baseURL);
            await runDemo(page, backend, host);

            const name = new URL(baseURL ?? 'http://127.0.0.1:5273').hostname;
            await expect(page.getByTestId('log')).toContainText(`refused: ${name}:1`);
        });

        test('rejects unlisted host', async ({ page, baseURL }) => {
            const host = hostOf(baseURL);
            await runDemo(page, backend, host);

            await expect(page.getByTestId('log')).toContainText(
                "not allowed: example.com:80 is not in this proxy's allow list",
            );
        });
    });
}

test('passes proxy token', async ({ page, baseURL }) => {
    const host = hostOf(baseURL);
    const opened: string[] = [];
    page.on('websocket', (socket) => opened.push(socket.url()));

    await open(page, 'js', `program=net&arg=${host}&proxytoken=hunter2`);
    await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 60_000 });

    await expect(page.getByTestId('log')).toContainText(`connected to ${host}`);
    const sockets = opened.filter((url) => url.includes('/__flagon/tcp'));
    expect(sockets.length).toBeGreaterThan(0);
    expect(sockets.every((url) => url.includes('token=hunter2'))).toBe(true);
});

test('reports missing proxy', async ({ page }) => {
    await open(page, 'js', 'program=hello');
    await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 60_000 });

    const failure = await page.evaluate(
        () =>
            new Promise<string>((resolve) => {
                const net = (
                    window as unknown as {
                        __flagonNet: { open(url: string, done: Function): void };
                    }
                ).__flagonNet;
                net.open('ws://localhost:65533/__flagon/tcp', (error: string) =>
                    resolve(String(error)),
                );
            }),
    );

    expect(failure).toContain('flagon tcp proxy');
});
