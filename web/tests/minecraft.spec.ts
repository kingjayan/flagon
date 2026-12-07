// needs a display
// needs the game in vendor/1.8.9/
import { test, expect } from '@playwright/test';
import type { LooseFiles } from '../src/pack';

for (const backend of ['wasm', 'js']) {
    test(`1.8.9 menu on ${backend}`, async ({ page, request, browserName }) => {
        test.skip(browserName !== 'chromium', 'the milestone is chromium');
        const catalog = await request.get('/flagon/1.8.9.catalog.json');
        const minecraft =
            catalog.ok() && (await catalog.text()).includes('net.minecraft.client.main.Main');
        test.skip(!minecraft, "no 1.8.9 bundle; run 'make minecraft app'");
        test.setTimeout(180_000);

        const logged: string[] = [];
        page.on('console', (message) => logged.push(message.text()));
        // music loads loose when the menu plays it
        const music: number[] = [];
        page.on('response', (response) => {
            if (response.url().includes('/1.8.9.files/')) {
                music.push(response.status());
            }
        });
        // a track that starts before its loose file arrives fails by design
        await page.addInitScript(() => {
            let loose: LooseFiles | undefined;
            Object.defineProperty(globalThis, '__flagonApart', {
                configurable: true,
                get: () => loose,
                set(files: LooseFiles | undefined) {
                    loose = files;
                    if (files) {
                        const take = files.take.bind(files);
                        files.take = (hash: string) =>
                            take(hash) ?? (console.log('loose miss'), null);
                    }
                },
            });
        });
        await page.goto(`/play/?bundle=1.8.9&backend=${backend}&program=main`);

        await expect
            .poll(() => logged.some((line) => line.includes('Sound engine started')), {
                timeout: 120_000,
            })
            .toBe(true);
        await page.waitForTimeout(10_000);
        expect(logged.filter((line) => line.includes('Game crashed'))).toEqual([]);
        await expect.poll(() => music.length, { timeout: 60_000 }).toBeGreaterThan(0);
        expect(music.every((status) => status === 200)).toBe(true);
        // paulscode logs undecodable tracks as codec errors
        await page.waitForTimeout(3_000);
        const misses = logged.filter((line) => line === 'loose miss').length;
        const undecoded = logged.filter(
            (line) => !line.startsWith('[flagon]') && line.includes("Error in class 'CodecJOrbis'"),
        );
        expect(undecoded.length).toBeLessThanOrEqual(misses);
        expect(
            logged.filter(
                (line) =>
                    /Error in class/.test(line) && !/CodecJOrbis|SourceLWJGL OpenAL/.test(line),
            ),
        ).toEqual([]);
        // assets come through the index as files
        expect(logged.filter((line) => line.includes('resource index file'))).toEqual([]);
        await expect(page.getByTestId('headline')).not.toHaveText('The program exited');

        // logo, buttons, text: not one flat color
        const shot = (await page.locator('#flagon-canvas').screenshot()).toString('base64');
        const shades = await page.evaluate(async (png) => {
            const image = new Image();
            image.src = `data:image/png;base64,${png}`;
            await image.decode();
            const copy = document.createElement('canvas');
            copy.width = 64;
            copy.height = 36;
            const context = copy.getContext('2d')!;
            context.drawImage(image, 0, 0, 64, 36);
            const pixels = context.getImageData(0, 0, 64, 36).data;
            const seen = new Set<string>();
            for (let at = 0; at < pixels.length; at += 4) {
                seen.add(`${pixels[at] >> 4},${pixels[at + 1] >> 4},${pixels[at + 2] >> 4}`);
            }
            return seen.size;
        }, shot);
        expect(shades).toBeGreaterThan(20);
    });
}
