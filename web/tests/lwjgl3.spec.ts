import { test, expect } from '@playwright/test';
import { BACKENDS, open, watchForFailures } from './harness';

for (const backend of BACKENDS) {
    test.describe(`lwjgl3 memory on ${backend}`, () => {
        test('resolves addr', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=lwjgl3');

            const log = page.getByTestId('log');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(log).toContainText('lwjgl3: address reads back 42');
            await expect(log).toContainText('lwjgl3: address plus four reads back 0');
            await expect(log).toContainText('lwjgl3: nothing has address 0');
            await expect(log).toContainText('lwjgl3: text round trips as flagon');
            expect(failures).toEqual([]);
        });

        test('rejects unknown addr', async ({ page }) => {
            await open(page, backend, 'program=lwjgl3');

            const log = page.getByTestId('log');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(log).toContainText('lwjgl3: an invented address is refused');
            await expect(log).not.toContainText('an invented address was followed');
        });

        test('frees native memory', async ({ page }) => {
            await open(page, backend, 'program=lwjgl3');

            const log = page.getByTestId('log');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            // js buffers are not in one memory, so there is nothing to reuse
            await expect(log).toContainText(
                `lwjgl3: freed memory is used again ${backend !== 'js'}`,
            );
            await expect(log).toContainText('lwjgl3: freeing twice frees once true');
            await expect(log).toContainText('lwjgl3: copied 1020304 and wrote 1090304');
        });

        test('frees stack frame', async ({ page }) => {
            await open(page, backend, 'program=lwjgl3');

            const log = page.getByTestId('log');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(log).toContainText(
                'lwjgl3: the stack holds 854x480, reached again as 854',
            );
            await expect(log).toContainText('lwjgl3: the frame gave back every byte');
        });
    });
}
