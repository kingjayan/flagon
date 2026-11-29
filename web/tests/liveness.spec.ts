import { test, expect } from '@playwright/test';
import { open } from './harness';

test.describe('liveness', () => {
    test('shows fetch progress', async ({ page }) => {
        await page.route('**/flagon/js/sandbox.js', async (route) => {
            await new Promise((wait) => setTimeout(wait, 2_000));
            await route.continue();
        });

        await page.goto('/?backend=js&program=hello', { waitUntil: 'commit' });
        const progress = page.getByTestId('progress');

        await expect(progress).toBeVisible();
        await expect(progress).toHaveText(/fetching sandbox\.js/);
        expect(
            await progress.evaluate((node) => getComputedStyle(node, '::after').animationName),
        ).toBe('sweep');

        await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
        await expect(progress).toBeHidden();
    });

    test('shows bundle size', async ({ page }) => {
        await open(page, 'js', 'program=hello');
        await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });

        expect(await page.getByTestId('progress').textContent()).toMatch(
            /fetching sandbox\.js — \d+\.\d MB/,
        );
    });

    test('styles run states', async ({ page }) => {
        await open(page, 'js', 'program=hello');
        await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });

        const looks: string[] = [];
        for (const state of ['loading', 'booting', 'running', 'exited', 'failed']) {
            await page.evaluate((next) => {
                document.querySelector<HTMLElement>('#app')!.dataset.state = next;
            }, state);
            await page.waitForTimeout(400);
            looks.push(
                await page.evaluate(() => {
                    const badge = document.querySelector('#state')!;
                    const style = getComputedStyle(badge);
                    return [
                        style.color,
                        style.backgroundColor,
                        getComputedStyle(badge, '::before').animationName,
                    ].join(' ');
                }),
            );
        }

        expect(new Set(looks).size).toBe(looks.length);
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
});
