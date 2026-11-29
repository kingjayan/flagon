// needs a display
import { test, expect, type Page } from '@playwright/test';
import {
    BACKENDS,
    expectChanging,
    expectColor,
    open,
    readPixel,
    watchForFailures,
    type Backend,
} from './harness';

const GREEN = [0, 204, 51];
const RED = [230, 51, 26];
const CLEAR = [26, 38, 77];

async function runDemo(page: Page, backend: Backend): Promise<void> {
    await open(page, backend, 'program=arrays');
    await expect(page.getByTestId('state')).toHaveText('running', { timeout: 30_000 });
    await expect(page.getByTestId('log')).toContainText('vertex buffer');
}

for (const backend of BACKENDS) {
    test.describe(`vertex arrays on ${backend}`, () => {
        /**
     all four corners are covered only if both indexed triangles were issued
     */
        test('draws indexed quad from vbo', async ({ page }) => {
            await runDemo(page, backend);

            expectColor(await readPixel(page, 176, 180), GREEN, 'vbo quad center');
            expectColor(await readPixel(page, 70, 95), GREEN, 'bottom-left corner');
            expectColor(await readPixel(page, 282, 95), GREEN, 'bottom-right corner');
            expectColor(await readPixel(page, 70, 265), GREEN, 'top-left corner');
            expectColor(await readPixel(page, 282, 265), GREEN, 'top-right corner');
        });

        /**
     the vertex colors are unsigned bytes
     */
        test('normalizes byte colors', async ({ page }) => {
            await runDemo(page, backend);
            expect((await readPixel(page, 176, 180))[1]).toBeGreaterThan(200);
        });

        test('falls back to current color', async ({ page }) => {
            await runDemo(page, backend);
            expectColor(await readPixel(page, 460, 220), RED, 'client array quad');
        });

        test('keeps gap between quads', async ({ page }) => {
            await runDemo(page, backend);
            expectColor(await readPixel(page, 320, 180), CLEAR, 'between the quads');
            expectColor(await readPixel(page, 5, 5), CLEAR, 'clear color');
        });

        /** the pointer is set over one buffer whose contents change every frame. */
        test('rereads client array', async ({ page }) => {
            await runDemo(page, backend);

            await expectChanging(
                () =>
                    page.evaluate(() => {
                        const canvas = document.getElementById(
                            'flagon-canvas',
                        ) as HTMLCanvasElement;
                        const gl = canvas.getContext('webgl2')!;
                        const pixels = new Uint8Array(360 * 4);
                        gl.readPixels(460, 0, 1, 360, gl.RGBA, gl.UNSIGNED_BYTE, pixels);
                        let covered = 0;
                        for (let y = 0; y < 360; y++) {
                            if (pixels[y * 4] > 128) {
                                covered++;
                            }
                        }
                        return covered;
                    }),
                'the client array quad never changed size',
            );
        });

        /** the handle table has to hand a deleted name back, or a long session grows it forever */
        test('reuses deleted buf name', async ({ page }) => {
            await runDemo(page, backend);

            await expect(page.getByTestId('log')).toContainText(
                'buffer names reused across 257 rebuilds: true',
            );
        });

        test('runs demo cleanly', async ({ page }) => {
            const { failures } = watchForFailures(page);

            await runDemo(page, backend);
            await page.waitForTimeout(1500);

            expect(failures).toEqual([]);
        });
    });
}
