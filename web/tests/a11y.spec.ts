// needs a display
import { test, expect } from '@playwright/test';
import { open } from './harness';

test.describe('keyboard nav', () => {
    test('shows focus rings', async ({ page }) => {
        await open(page, 'js', 'program=hello');
        await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });

        const outlined = () =>
            page.evaluate(() => {
                const focused = document.activeElement as HTMLElement | null;
                if (!focused || focused === document.body) {
                    return null;
                }
                const style = getComputedStyle(focused);
                return {
                    id: focused.id,
                    shown: style.outlineStyle !== 'none' && parseFloat(style.outlineWidth) > 0,
                };
            });

        // stop disables on exit, so the console follows run
        for (const id of [
            'home',
            'demos',
            'playground',
            'docs',
            'source',
            'bundle',
            'program',
            'backend',
            'args',
            'run',
            'log',
        ]) {
            await page.keyboard.press('Tab');
            expect(await outlined()).toEqual({ id, shown: true });
        }
    });

    test('scrolls console by key', async ({ page }) => {
        await open(page, 'js', 'program=hello');
        await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });

        const log = page.locator('#log');
        expect(await log.evaluate((node) => getComputedStyle(node).overflowY)).toBe('auto');

        await log.focus();
        await log.evaluate((node) => node.append('filler\n'.repeat(400)));
        await expect
            .poll(() => log.evaluate((node) => node.scrollHeight > node.clientHeight))
            .toBe(true);

        await page.keyboard.press('PageDown');
        await expect.poll(() => log.evaluate((node) => node.scrollTop)).toBeGreaterThan(0);
    });
});

test.describe('screen reader', () => {
    test('announces output', async ({ page }) => {
        await open(page, 'js', 'program=hello');

        const log = page.locator('#log');
        await expect(log).toHaveAttribute('role', 'log');
        await expect(log).toHaveAttribute('aria-live', 'polite');
        await expect(page.locator('.console')).toHaveAccessibleName('Console');
    });

    test('announces phases', async ({ page }) => {
        await open(page, 'js', 'program=hello');

        const phases = page.getByTestId('phases');
        await expect(phases).toHaveAttribute('aria-live', 'polite');
        await expect(phases).toHaveAccessibleName('boot phases');
    });

    test('announces play output', async ({ page }) => {
        await page.goto('/play/?backend=js&program=hello');

        await expect(page.getByTestId('veil')).toHaveAttribute('role', 'status');
        await expect(page.getByTestId('log')).toHaveAttribute('role', 'log');
    });

    test('announces run state', async ({ page }) => {
        await open(page, 'js', 'program=hello');
        const state = page.getByTestId('state');

        await expect(state).toHaveAttribute('role', 'status');
        await expect(state).toHaveAccessibleName('run state: exited', { timeout: 30_000 });
    });

    test('labels canvas', async ({ page }) => {
        await open(page, 'js', 'program=lwjgl');
        const canvas = page.locator('#flagon-canvas');

        await expect(canvas).toBeVisible({ timeout: 30_000 });
        await expect(canvas).toHaveAccessibleName("the program's display");
        await expect(canvas).toContainText('unable to show its display');
    });
});
