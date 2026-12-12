import { test, expect } from '@playwright/test';
import { open } from './harness';

test.describe('liveness', () => {
    test('shows fetch progress', async ({ page }) => {
        await page.route('**/flagon/js/sandbox.js', async (route) => {
            await new Promise((wait) => setTimeout(wait, 2_000));
            await route.continue();
        });

        await page.goto('/demo/?backend=js&program=hello', { waitUntil: 'commit' });
        const progress = page.getByTestId('progress');

        await expect(progress).toBeVisible();
        await expect(progress).toHaveText(/fetching sandbox\.js/);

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
});
