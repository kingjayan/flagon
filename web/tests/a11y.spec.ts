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
