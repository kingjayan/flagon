// needs a display
import { test, expect } from '@playwright/test';
import { BACKENDS } from './harness';

for (const backend of BACKENDS) {
    test.describe(`play on ${backend}`, () => {
        test('fills viewport', async ({ page }) => {
            const logged: string[] = [];
            page.on('console', (message) => logged.push(message.text()));

            await page.goto(`/play/?bundle=sandbox&backend=${backend}&program=hello`);

            await expect(page.getByTestId('headline')).toHaveText('The program exited', {
                timeout: 30_000,
            });
            // the output panel keeps a copy, and the console still gets one for devtools
            expect(logged.some((line) => line.includes('Hello, world!'))).toBe(true);

            const canvas = page.locator('#flagon-canvas');
            const box = (await canvas.boundingBox())!;
            const viewport = page.viewportSize()!;
            expect(box.width).toBe(viewport.width);
            expect(box.height).toBe(viewport.height);
        });

        test('hides veil', async ({ page }) => {
            await page.goto(
                `/play/?bundle=example&backend=${backend}&program=spinner&arg=--frames&arg=90`,
            );

            await expect(page.getByTestId('veil')).toBeHidden({ timeout: 30_000 });
            await expect(page.locator('#flagon-canvas')).toBeFocused();
        });
    });
}

test('explains missing app', async ({ page }) => {
    await page.route('**/flagon/*/app.*', (route) => route.fulfill({ status: 404 }));
    await page.goto('/play/');

    await expect(page.getByTestId('headline')).toHaveText('Nothing to run', { timeout: 30_000 });
    await expect(page.getByTestId('detail')).toContainText('Put a jar in vendor/');
});

test('runs vendor jar', async ({ page, request }) => {
    // a served page is not a bundle: the server answers an unknown path with html
    const built = await request.head('/flagon/js/app.js');
    const html = built.headers()['content-type']?.includes('text/html') ?? false;
    const empty = built.headers()['content-length'] === '0';
    test.skip(
        !built.ok() || html || empty,
        "no app bundle — put a jar in vendor/ and run 'make app'",
    );

    const logged: string[] = [];
    page.on('console', (message) => logged.push(message.text()));
    await page.goto('/play/?backend=js');

    await expect(page.getByTestId('veil')).toBeHidden({ timeout: 30_000 });
    expect(logged.some((line) => line.includes('platform'))).toBe(true);
});

test('lists bundles on unknown', async ({ page }) => {
    await page.goto('/play/?bundle=nonesuch');

    await expect(page.getByTestId('headline')).toHaveText('Nothing to run');
    await expect(page.getByTestId('detail')).toContainText('sandbox, example, app');
});

test('rejects unknown backend', async ({ page }) => {
    await page.goto('/play/?bundle=sandbox&backend=asm');

    await expect(page.getByTestId('headline')).toHaveText('Nothing to run');
    await expect(page.getByTestId('detail')).toContainText('js, wasm');
});

test.describe('shared url', () => {
    const asked = 'bundle=nope&backend=js';

    test('share unknown-bundle text', async ({ page }) => {
        await page.goto(`/?${asked}`);
        await expect(page.getByTestId('log')).toContainText("no bundle named 'nope'");

        await page.goto(`/play/?${asked}`);
        await expect(page.getByTestId('detail')).toContainText("no bundle named 'nope'");
    });

    test('share bundle list', async ({ page }) => {
        await page.goto('/');
        const offered = await page
            .locator('#bundle option')
            .evaluateAll((nodes) => nodes.map((node) => (node as HTMLOptionElement).value));

        for (const bundle of offered) {
            await page.goto(`/play/?bundle=${bundle}&backend=js`);
            await expect(page.getByTestId('detail')).not.toContainText('no bundle named');
        }
    });
});

// needs a display
test.describe('play controls', () => {
    const running = '/play/?bundle=sandbox&backend=js&program=lwjgl';

    test('auto-hide', async ({ page }) => {
        await page.goto(running);
        const controls = page.getByTestId('controls');
        await expect(page.getByTestId('stop')).toBeEnabled({ timeout: 30_000 });

        await expect(controls).toHaveCSS('opacity', '1');
        await page.waitForTimeout(3500);
        await expect(controls).toHaveCSS('opacity', '0');

        await page.mouse.move(300, 300);
        await expect(controls).toHaveCSS('opacity', '1');
    });

    test('show output', async ({ page }) => {
        await page.goto(running);
        const log = page.getByTestId('log');
        await expect(log).toBeHidden();

        await page.getByTestId('output').click();
        await expect(log).toBeVisible();
        await expect(log).toContainText('Flagon runtime starting');
        await expect(page.getByTestId('output')).toHaveAttribute('aria-expanded', 'true');
    });

    test('show fps', async ({ page }) => {
        await page.goto(running);
        const rate = page.getByTestId('rate');

        await expect(rate).toHaveText(/[1-9]\d* fps/, { timeout: 30_000 });
    });

    test('stop program', async ({ page }) => {
        await page.goto(running);
        const stop = page.getByTestId('stop');
        await expect(stop).toBeEnabled({ timeout: 30_000 });

        await stop.click();
        await expect(page.getByTestId('headline')).toHaveText('The program exited', {
            timeout: 30_000,
        });
        await expect(stop).toBeDisabled();
    });

    test('toggle fullscreen', async ({ page }) => {
        await page.goto(running);
        const button = page.getByTestId('fullscreen');
        await expect(page.getByTestId('stop')).toBeEnabled({ timeout: 30_000 });

        await button.click();
        await expect(button).toHaveText('Leave fullscreen');
        await button.click();
        await expect(button).toHaveText('Fullscreen');
    });

    test('link to shell', async ({ page }) => {
        await page.goto('/play/?bundle=nonesuch');

        await expect(page.locator('.away')).toHaveAttribute('href', '/');
    });
});
