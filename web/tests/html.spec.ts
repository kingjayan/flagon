import { test, expect } from '@playwright/test';
import { fileURLToPath } from 'node:url';

for (const backend of ['js', 'wasm', 'jspi']) {
    test(`runs the ${backend} build from one file, with no server`, async ({ page }) => {
        const requests: string[] = [];
        page.on('request', (request) => requests.push(request.url()));
        const file = new URL(`../public/flagon/html/pausing.${backend}.html`, import.meta.url);
        await page.goto(`file://${fileURLToPath(file)}`);
        await expect(page.locator('#log')).toContainText('a deep pause comes back with 17 frames');
        expect(requests.filter((url) => url.startsWith('http'))).toEqual([]);
    });
}
