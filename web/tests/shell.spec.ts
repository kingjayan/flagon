// needs a display
import { test, expect, type Locator } from '@playwright/test';
import { BACKENDS, open, programCount, watchForFailures } from './harness';

for (const backend of BACKENDS) {
    test.describe(`program picker on ${backend}`, () => {
        test('lists programs', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, '');

            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            const options = page.locator('#program option');
            await expect(options.first()).toHaveAttribute('value', '');
            await expect(options.nth(1)).toHaveAttribute('value', 'hello');
            await expect(options.nth(1)).toContainText('hello — ');
            await expect(options).toHaveCount(await programCount('sandbox'));
            expect(failures).toEqual([]);
        });

        test('drops stale program', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=hello');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });

            await page.locator('#bundle').selectOption('example');
            await expect(page.locator('#program')).toHaveValue('');
            await expect(page.locator('#program option')).toHaveCount(
                await programCount('example'),
            );

            await page.locator('#run').click();
            await expect(page.getByTestId('phases').locator('li')).toHaveText(
                ['platform: browser', 'select: spinner', 'program: spinner'],
                { timeout: 30_000 },
            );
            expect(failures).toEqual([]);
        });

        test('stops without reload', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=lwjgl');

            const stop = page.locator('#stop');
            await expect(page.getByTestId('state')).toHaveText('running', { timeout: 30_000 });
            await expect(stop).toBeEnabled();

            await stop.click();
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(page.getByTestId('log')).toContainText('exit code 0');
            await expect(stop).toBeDisabled();
            expect(failures).toEqual([]);
        });

        test('offers reload', async ({ page }) => {
            await open(page, backend, 'program=lwjgl');
            await expect(page.getByTestId('state')).toHaveText('running', { timeout: 30_000 });

            // fake a program that never polls
            await page.evaluate(() => {
                Object.defineProperty(window, '__flagonCloseRequested', {
                    get: () => false,
                    set: () => {},
                });
            });

            const stop = page.locator('#stop');
            await stop.click();
            await expect(stop).toHaveText('Reload', { timeout: 15_000 });
            await expect(stop).toBeEnabled();
            await expect(page.getByTestId('log')).toContainText('only reloading the page ends it');

            await stop.click();
            await expect(page.getByTestId('state')).toHaveText('running', { timeout: 30_000 });
            await expect(stop).toHaveText('Stop');
        });

        test('keeps previous log', async ({ page }) => {
            await open(page, backend, 'program=hello');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });

            await page.locator('#run').click();
            const log = page.getByTestId('log');
            await expect(log.locator('.past').last()).toHaveText('— previous run above —\n');
            await expect(log.locator('.past', { hasText: 'Hello, world!' })).toHaveCount(1);
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
        });

        test('shows display on open', async ({ page }) => {
            await open(page, backend, 'program=hello');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(page.locator('#display')).toBeHidden();

            await open(page, backend, 'program=lwjgl');
            await expect(page.locator('#display')).toBeVisible({ timeout: 30_000 });
            await expect(page.locator('#flagon-canvas')).toBeVisible();
        });

        test('shows fps', async ({ page }) => {
            await open(page, backend, 'program=lwjgl');
            const rate = page.getByTestId('rate');

            await expect(page.getByTestId('state')).toHaveText('running', { timeout: 30_000 });
            await expect(rate).toBeVisible();
            await expect(rate).toHaveText(/[1-9]\d* fps/, { timeout: 10_000 });

            await page.locator('#stop').click();
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(rate).toBeHidden();
        });

        test('passes args', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=hello');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });

            await page.locator('#args').fill('"a quoted name"');
            await page.locator('#run').click();

            await expect(page.getByTestId('log')).toContainText('Hello, a quoted name!', {
                timeout: 30_000,
            });
            await expect(page.locator('#args')).toHaveValue('a quoted name');
            expect(failures).toEqual([]);
        });

        test('warns on orphan args', async ({ page }) => {
            await open(page, backend, 'arg=lonely');

            await expect(page.getByTestId('log')).toContainText('dropped because empty', {
                timeout: 30_000,
            });
        });

        test('lists catalog', async ({ page }) => {
            await open(page, backend, 'bundle=example');
            await expect(page.locator('#program option')).toHaveCount(
                await programCount('example'),
            );
            await expect(page.locator('#program option').nth(1)).toContainText('spinner — ');

            await page.locator('#bundle').selectOption('sandbox');
            await expect(page.locator('#program option')).toHaveCount(
                await programCount('sandbox'),
            );
            await expect(page.locator('#program option').nth(1)).toContainText('hello — ');

            await page.locator('#bundle').selectOption('example');
            await expect(page.locator('#program option')).toHaveCount(
                await programCount('example'),
            );
        });

        test('keeps picked bundle', async ({ page }) => {
            await open(page, backend, 'bundle=example&program=spinner');
            await page.locator('#bundle').selectOption('sandbox');
            await expect(page.locator('#program option')).toHaveCount(
                await programCount('sandbox'),
            );

            // the program reports its catalog at boot
            await expect(page.getByTestId('phases').locator('li')).toHaveText(
                ['platform: browser', 'select: spinner', 'program: spinner'],
                { timeout: 30_000 },
            );

            await expect(page.locator('#program option')).toHaveCount(
                await programCount('sandbox'),
            );
            await expect(page.locator('#program option').nth(1)).toContainText('hello — ');
        });

        test('caps log', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=chatty');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 60_000 });

            const log = page.getByTestId('log');
            await expect(log).toContainText('line 2500');
            const kept = await log.evaluate((node) => node.childElementCount);
            expect(kept).toBeLessThanOrEqual(2000);
            const first = await log.evaluate((node) => node.firstElementChild?.textContent ?? '');
            expect(first.trim()).not.toBe('line 1');
            expect(failures).toEqual([]);
        });

        test('follows log', async ({ page }) => {
            await open(page, backend, 'program=chatty');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 60_000 });

            const place = await placeOf(page.getByTestId('log'));
            expect(place.top + place.shown).toBeGreaterThanOrEqual(place.height - 8);
        });

        test('keeps scroll', async ({ page }) => {
            await open(page, backend, 'program=chatty');
            const log = page.getByTestId('log');
            await expect(log).toContainText('line 1');

            await log.evaluate((node) => {
                node.scrollTop = 0;
            });
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 60_000 });

            const place = await placeOf(log);
            expect(place.top + place.shown).toBeLessThan(place.height - 100);
        });
    });
}

async function placeOf(log: Locator): Promise<{ top: number; height: number; shown: number }> {
    return log.evaluate((node) => ({
        top: node.scrollTop,
        height: node.scrollHeight,
        shown: node.clientHeight,
    }));
}

test.describe('app bundle', () => {
    test('lists app bundle', async ({ page }) => {
        await page.goto('/');
        const options = page.locator('#bundle option');

        await expect(options).toHaveCount(3);
        await expect(options.nth(2)).toHaveAttribute('value', 'app');
    });

    test('explains missing app', async ({ page }) => {
        const built = await page.request.head('/flagon/wasm/app.wasm');
        const isBundle =
            built.ok() && !(built.headers()['content-type'] ?? '').includes('text/html');
        test.skip(isBundle, 'a jar has been built here, so there is nothing to report');
        await page.goto('/?bundle=app');
        await expect(page.getByTestId('state')).toHaveText('failed', { timeout: 30_000 });

        await expect(page.getByTestId('log')).toContainText(
            "put a jar in vendor/ and run 'make app'",
        );
    });
});

test('logs failed catalog', async ({ page }) => {
    await page.route('**/flagon/sandbox.catalog.json', (route) => route.abort());
    await page.goto('/?program=hello');

    const line = page.locator('#log .debug', { hasText: 'no catalog for sandbox' });
    await expect(line).toBeVisible({ timeout: 30_000 });
});

test('warns on blocked page', async ({ page }) => {
    await open(page, 'js', 'program=lwjgl');
    await expect(page.getByTestId('state')).toHaveText('running', { timeout: 30_000 });

    await page.evaluate(() => {
        const until = performance.now() + 1_500;
        while (performance.now() < until) {
            // spin
        }
    });

    const warning = page.locator('#log .warn', { hasText: 'java threads share one core' });
    await expect(warning).toHaveCount(1);
});
