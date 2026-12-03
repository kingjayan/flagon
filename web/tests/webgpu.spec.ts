// needs a display
import { test, expect } from '@playwright/test';
import { BACKENDS, open, readPixel, watchForFailures } from './harness';

// runs under the webgpu project, where chromium exposes an adapter
for (const backend of BACKENDS) {
    test(`draws with webgpu on ${backend}`, async ({ page }) => {
        const { failures } = watchForFailures(page);
        await open(page, backend, 'program=fixedfunction');
        await expect(page.getByTestId('state')).toHaveText('running', { timeout: 30_000 });
        // the device opens after the runtime reports running
        const graphics = await page.waitForFunction(() => globalThis.__flagonGraphics);
        expect(await graphics.jsonValue()).toBe('webgpu');

        const middle = await readPixel(page, 320, 200);
        expect(middle[0] + middle[1] + middle[2]).toBeGreaterThan(60);
        expect(failures).toEqual([]);
    });
}
