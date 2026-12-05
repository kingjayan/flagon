import { test, expect } from '@playwright/test';
import { BACKENDS, open, readPixels, watchForFailures } from './harness';

for (const backend of BACKENDS) {
    test.describe(`vulkan on ${backend}`, () => {
        test('falls back without webgpu', async ({ page }, info) => {
            test.skip(info.project.name === 'webgpu', 'this project has a webgpu adapter');
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=vulkan');

            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            const log = page.getByTestId('log');
            for (const line of [
                'vulkan: supported false',
                'vulkan: glfw says Vulkan: this page has no WebGPU device',
                'vulkan: surface extensions null',
                'vulkan: instance version 1.3',
                'vulkan: 0 instance extensions',
                'vulkan: create instance has no driver',
                'vulkan: falling back to opengl',
            ]) {
                await expect(log).toContainText(line);
            }
            expect(failures).toEqual([]);
        });

        test('draws, computes and presents on webgpu', async ({ page }, info) => {
            test.skip(info.project.name !== 'webgpu', 'needs a webgpu adapter');
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=vulkan');

            const log = page.getByTestId('log');
            for (const line of [
                'vulkan: supported true',
                'vulkan: device WebGPU 1.3',
                'vulkan: compute true',
                'vulkan: scene true',
                'vulkan: dynamic rendering true',
                'vulkan: blit true',
                'vulkan: clear attachments true',
                'vulkan: occlusion true',
                'vulkan: multisample true',
                'vulkan: presenting',
            ]) {
                await expect(log).toContainText(line, { timeout: 30_000 });
            }
            // rows count up from the bottom
            const [red, green, blue, white, yellow] = await readPixels(page, [
                [80, 300],
                [240, 300],
                [80, 100],
                [240, 100],
                [480, 200],
            ]);
            expect(red.slice(0, 3)).toEqual([255, 0, 0]);
            expect(green.slice(0, 3)).toEqual([0, 255, 0]);
            expect(blue.slice(0, 3)).toEqual([0, 0, 255]);
            expect(white.slice(0, 3)).toEqual([255, 255, 255]);
            expect(yellow.slice(0, 3)).toEqual([255, 255, 0]);

            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            await expect(log).toContainText('vulkan: presented true');
            await expect(log).toContainText('vulkan: done');
            expect(failures).toEqual([]);
        });
    });
}
