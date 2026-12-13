import { test, expect, type Page } from '@playwright/test';
import { BACKENDS, open, watchForFailures, type Backend } from './harness';

async function runDemo(page: Page, backend: Backend): Promise<void> {
    await open(page, backend, 'program=files');
    await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
    await expect(page.getByTestId('log')).toContainText('files: done');
}

for (const backend of BACKENDS) {
    test.describe(`files on ${backend}`, () => {
        test('uses opfs', async ({ page }) => {
            const { failures } = watchForFailures(page);

            await runDemo(page, backend);

            await expect(page.getByTestId('log')).toContainText('file store: opfs');
            expect(failures).toEqual([]);
        });

        test('round-trips streams', async ({ page }) => {
            await runDemo(page, backend);

            await expect(page.getByTestId('log')).toContainText(
                'wrote /flagon/notes.txt (18 bytes)',
            );
            await expect(page.getByTestId('log')).toContainText('read back: hello from java.io');
        });

        test('overwrites via raf', async ({ page }) => {
            await runDemo(page, backend);

            await expect(page.getByTestId('log')).toContainText('after seek: hello java.io says');
            await expect(page.getByTestId('log')).toContainText(
                'a missing file opened to write is made: true, holding 8192',
            );
        });

        test('seeks via channels', async ({ page }) => {
            await runDemo(page, backend);

            await expect(page.getByTestId('log')).toContainText('channel read: java.io');
            await expect(page.getByTestId('log')).toContainText('lock held: true, 6 bytes');
        });

        test('manages files', async ({ page }) => {
            await runDemo(page, backend);

            await expect(page.getByTestId('log')).toContainText('renamed: true');
            await expect(page.getByTestId('log')).toContainText('saves holds [kept.dat]');
            await expect(page.getByTestId('log')).toContainText('scratch is gone: true');
            await expect(page.getByTestId('log')).toContainText('deleted kept.dat: true');
        });

        test('persists across reload', async ({ page }) => {
            await runDemo(page, backend);
            await expect(page.getByTestId('log')).toContainText('run 1');

            await page.reload();
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(page.getByTestId('log')).toContainText('run 2');
        });

        test('saves changed ranges in a worker', async ({ page }) => {
            await page.addInitScript(() => {
                const create = FileSystemFileHandle.prototype.createWritable;
                FileSystemFileHandle.prototype.createWritable = function (options) {
                    if (options?.keepExistingData) {
                        console.error('copied a file to change it');
                    }
                    return create.call(this, options);
                };
            });
            const { failures } = watchForFailures(page);
            await runDemo(page, backend);
            for (const run of [1, 2]) {
                await page.reload();
                await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
                await expect(page.getByTestId('log')).toContainText(
                    `the chunk was saved by run ${run} of 200000 bytes`,
                );
            }
            expect(failures).toEqual([]);
        });
    });
}
