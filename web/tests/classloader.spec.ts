import { test, expect } from '@playwright/test';
import { BACKENDS, open, watchForFailures } from './harness';

for (const backend of BACKENDS) {
    test.describe(`classloader on ${backend}`, () => {
        test('finds kept class', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=classloader');

            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            const log = page.getByTestId('log');
            await expect(log).toContainText(
                'classloader: loaded dev.jayanpatel.flagon.sandbox.Reflected',
            );
            await expect(log).toContainText(
                'classloader: a class nobody compiled is refused by name',
            );
            expect(failures).toEqual([]);
        });

        test('rejects getResources', async ({ page }) => {
            await open(page, backend, 'program=classloader');

            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            const log = page.getByTestId('log');
            await expect(log).toContainText('classloader: scanning found any resource false');
            await expect(log).toContainText('this bundle packs no such file');
        });
    });
}
