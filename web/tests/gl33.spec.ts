// needs a display
import { test, expect } from '@playwright/test';
import { BACKENDS, open, watchForFailures } from './harness';

for (const backend of BACKENDS) {
    test.describe(`lwjgl3 gl 3.3 on ${backend}`, () => {
        test('draws and reads back', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=gl33');

            const log = page.getByTestId('log');
            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(log).toContainText('gl33: linked true');
            await expect(log).toContainText('gl33: block 0 of size 16');
            await expect(log).toContainText('gl33: framebuffer complete true');
            await expect(log).toContainText('gl33: targets read 0 0 255 255 and 0 255 0 255');
            await expect(log).toContainText('gl33: cleared target reads 255 255 0 255');
            await expect(log).toContainText('gl33: mapped block reads 255 0 0 255');
            await expect(log).toContainText('gl33: sampler filter nearest true');
            await expect(log).toContainText('gl33: samples passed 1');
            await expect(log).toContainText('gl33: fence signaled true');
            await expect(log).toContainText('gl33: textures read 64 255 20 30');
            await expect(log).toContainText('gl33: blit reads 255 0 0 255');
            await expect(log).toContainText('gl33: no gl errors');
            await expect(log).toContainText('gl33: done');
            expect(failures).toEqual([]);
        });
    });
}
