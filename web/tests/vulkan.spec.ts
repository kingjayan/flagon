import { test, expect } from '@playwright/test';
import { BACKENDS, open, watchForFailures } from './harness';

for (const backend of BACKENDS) {
    test.describe(`vulkan on ${backend}`, () => {
        test('reports no driver', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=vulkan');

            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            const log = page.getByTestId('log');
            await expect(log).toContainText('vulkan: supported false');
            await expect(log).toContainText(
                'vulkan: glfw says Vulkan: the browser has no window surface extension',
            );
            await expect(log).toContainText('vulkan: surface extensions null');
            await expect(log).toContainText('vulkan: instance version 1.0');
            await expect(log).toContainText('vulkan: 0 instance extensions');
            await expect(log).toContainText('vulkan: create instance has no driver');
            await expect(log).toContainText('vulkan: falling back to opengl');
            expect(failures).toEqual([]);
        });
    });
}
