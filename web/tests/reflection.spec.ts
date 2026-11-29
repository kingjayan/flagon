// needs a display
import { test, expect } from '@playwright/test';
import { BACKENDS, open, watchForFailures } from './harness';

for (const backend of BACKENDS) {
    test.describe(`stripped reflection on ${backend}`, () => {
        test('warns with fix', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=selftest');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 60_000 });

            const warning = page.getByTestId('log').locator('.warn', { hasText: 'flagon:' });
            await expect(warning.first()).toContainText('kept no members for it');
            await expect(warning.first()).toContainText('flagon.reflect.classes');
            expect(failures).toEqual([]);
        });

        test('warns once', async ({ page }) => {
            await open(page, backend, 'program=selftest');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 60_000 });

            const said = page.getByTestId('log').locator('.warn', { hasText: 'Square reports no' });
            await expect(said).toHaveCount(1);
        });

        test('skips kept class', async ({ page }) => {
            await open(page, backend, 'program=selftest');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 60_000 });

            const log = page.getByTestId('log');
            await expect(log).toContainText('reflection: Reflected');
            await expect(log.locator('.warn', { hasText: 'Reflected reports no' })).toHaveCount(0);
        });
    });
}
