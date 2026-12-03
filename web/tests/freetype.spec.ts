import { test, expect } from '@playwright/test';
import { BACKENDS, open, watchForFailures } from './harness';

for (const backend of BACKENDS) {
    test.describe(`freetype on ${backend}`, () => {
        test('renders glyphs', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=freetype');

            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            const log = page.getByTestId('log');
            await expect(log).toContainText(
                'freetype: opened true, Flagon Test Bold with 5 glyphs',
            );
            await expect(log).toContainText('freetype: H is 5x7 at 1,7, covered 100%, advance 7');
            await expect(log).toContainText('freetype: O has a hole true and a solid edge true');
            await expect(log).toContainText('freetype: H to O kerns -50 units');
            await expect(log).toContainText('freetype: mono H row reads 11111000');
            await expect(log).toContainText('freetype: sdf H is 21x23 with 78 and 88 at its edge');
            await expect(log).toContainText('freetype: cff A has 5 points, cubic true, advance 7');
            await expect(log).toContainText('freetype: hinting moves a 454 edge to 448');
            await expect(log).toContainText('freetype: bdf A is 5x7, mono true, advance 5');
            expect(failures).toEqual([]);
        });
    });
}
