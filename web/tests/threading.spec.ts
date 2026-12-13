// needs a display
import { test, expect } from '@playwright/test';
import { BACKENDS, open, watchForFailures } from './harness';

for (const backend of BACKENDS) {
    test.describe(`threading on ${backend}`, () => {
        test('draws while worker sleeps', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=threading');

            const log = page.getByTestId('log');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(log).toContainText(
                'threading: worker ticked 5 over true frames drawn beside it',
            );
            await expect(log).toContainText('threading: done');
            expect(failures).toEqual([]);
        });

        test('runs executor', async ({ page }) => {
            await open(page, backend, 'program=threading');

            const log = page.getByTestId('log');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(log).toContainText('threading: pool summed 55, terminated true');
        });

        test('chains futures', async ({ page }) => {
            await open(page, backend, 'program=threading');

            const log = page.getByTestId('log');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(log).toContainText('threading: chain produced chunk 42');
            await expect(log).toContainText('threading: combined 5');
            await expect(log).toContainText('threading: allOf waited for 4');
            await expect(log).toContainText('threading: a failed stage recovered');
        });

        test('uses latch and lock', async ({ page }) => {
            await open(page, backend, 'program=threading');

            const log = page.getByTestId('log');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(log).toContainText('threading: latch opened true with 3 under a lock');
        });

        test('uses conditions and pools', async ({ page }) => {
            await open(page, backend, 'program=threading');

            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            const log = page.getByTestId('log');
            await expect(log).toContainText('threading: a condition woke the waiter true');
            await expect(log).toContainText('threading: a future task answers from a future task');
            await expect(log).toContainText('threading: a scheduled task answers after a delay');
            await expect(log).toContainText(
                'threading: a slot swaps only from what it held true false second',
            );
        });

        test('uses rw lock', async ({ page }) => {
            await open(page, backend, 'program=threading');

            const log = page.getByTestId('log');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(log).toContainText('threading: 2 readers hold the lock');
            await expect(log).toContainText('threading: the writer finished true and left 7');
            await expect(log).toContainText(
                'threading: upgrading a read lock is refused rather than hung',
            );
        });

        test('drains chunks', async ({ page }) => {
            await open(page, backend, 'program=threading');

            const log = page.getByTestId('log');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(log).toContainText('threading: drained 12 of 12 chunks');
            await expect(log).toContainText('threading: the loop kept drawing while empty true');
        });

        test('switches threads without timers', async ({ page }) => {
            await page.addInitScript(() => {
                const later = window.setTimeout;
                const counts = window as unknown as { dueTimers: number };
                counts.dueTimers = 0;
                window.setTimeout = ((run: () => void, delay?: number) => {
                    if (delay === 0) {
                        counts.dueTimers++;
                    }
                    return later(run, delay);
                }) as typeof window.setTimeout;
            });
            await open(page, backend, 'program=threading');

            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            expect(
                await page.evaluate(() => (window as unknown as { dueTimers: number }).dueTimers),
            ).toBe(0);
        });
    });
}

test.describe('no jspi', () => {
    test.beforeEach(async ({ page }) => {
        await page.addInitScript(() => {
            Object.defineProperty(WebAssembly, 'Suspending', { value: undefined });
        });
    });

    test('draws while worker sleeps', async ({ page }) => {
        const { failures } = watchForFailures(page);
        await open(page, 'wasm', 'program=threading');

        const log = page.getByTestId('log');
        await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
        await expect(log).toContainText(
            'threading: worker ticked 5 over true frames drawn beside it',
        );
        await expect(log).toContainText('threading: entered a held monitor 1');
        await expect(log).toContainText('threading: done');
        expect(failures).toEqual([]);
    });
});
