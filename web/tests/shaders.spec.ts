// needs a display
import { test, expect, type Page } from '@playwright/test';
import {
    BACKENDS,
    expectChanging,
    open,
    readPixel,
    watchForFailures,
    type Backend,
} from './harness';

const CLEAR = [15, 15, 26];

async function runDemo(page: Page, backend: Backend): Promise<void> {
    await open(page, backend, 'program=shaders');
    await expect(page.getByTestId('state')).toHaveText('running', { timeout: 30_000 });
    await expect(page.getByTestId('log')).toContainText('program ');
}

for (const backend of BACKENDS) {
    test.describe(`shaders on ${backend}`, () => {
        test('links glsl 120', async ({ page }) => {
            const { failures } = watchForFailures(page);

            await runDemo(page, backend);

            // a uniform the shader does not declare is -1, and writing to it is allowed
            await expect(page.getByTestId('log')).toContainText('missing uniform reports -1');
            await expect(page.getByTestId('log')).toContainText('a program is a shader false');
            expect(failures).toEqual([]);
        });

        test('ignores comments', async ({ page }) => {
            const { failures } = watchForFailures(page);

            await runDemo(page, backend);

            expect(failures).toEqual([]);
        });

        test('draws shaded tri', async ({ page }) => {
            await runDemo(page, backend);

            const inside = await readPixel(page, 320, 153);
            expect(
                inside.slice(0, 3).some((channel) => channel > 60),
                `center was ${inside}`,
            ).toBe(true);

            const outside = await readPixel(page, 620, 340);
            for (let channel = 0; channel < 3; channel++) {
                expect(Math.abs(outside[channel] - CLEAR[channel])).toBeLessThanOrEqual(2);
            }
        });

        test('normalizes byte attrib', async ({ page }) => {
            await runDemo(page, backend);

            const nearApex = await readPixel(page, 320, 270);
            expect(nearApex[0], `apex was ${nearApex}`).toBeGreaterThan(nearApex[2]);

            const nearRight = await readPixel(page, 480, 90);
            expect(nearRight[2], `right corner was ${nearRight}`).toBeGreaterThan(nearRight[0]);
        });

        test('updates uniform', async ({ page }) => {
            await runDemo(page, backend);

            const signature = async (): Promise<string> =>
                page.evaluate(() => {
                    const canvas = document.getElementById('flagon-canvas') as HTMLCanvasElement;
                    const gl = canvas.getContext('webgl2')!;
                    const pixels = new Uint8Array(360 * 4);
                    gl.readPixels(320, 0, 1, 360, gl.RGBA, gl.UNSIGNED_BYTE, pixels);
                    let bits = '';
                    for (let y = 250; y < 320; y += 4) {
                        bits += pixels[y * 4] > 40 ? '1' : '0';
                    }
                    return bits;
                });

            await expectChanging(signature, 'the scale uniform never changed the triangle');
        });

        test('restores fixed fn', async ({ page }) => {
            await runDemo(page, backend);

            const marker = await readPixel(page, 12, 12);
            for (let channel = 0; channel < 3; channel++) {
                expect(marker[channel], `marker was ${marker}`).toBeGreaterThan(200);
            }
        });
    });
}
