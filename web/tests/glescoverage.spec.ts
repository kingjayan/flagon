// needs a display
import { test, expect } from '@playwright/test';
import { BACKENDS, open, watchForFailures } from './harness';

for (const backend of BACKENDS) {
    test(`covers gl es paths on ${backend}`, async ({ page }) => {
        const { failures } = watchForFailures(page);
        await open(page, backend, 'program=glescoverage');

        const log = page.getByTestId('log');
        await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
        for (const line of [
            'coverage: fan true, byte indices true',
            'coverage: line loop closes true, inside clear true',
            'coverage: point covers true, coordinates run right true and down true',
            'coverage: instances left true, right true, middle clear true',
            'coverage: integer texels true',
            'coverage: shadow compare behind true, in front true',
            'coverage: stencil passes true, stops true',
            'coverage: mipmaps average true',
            'coverage: float reads 0.5 0.25 2.0',
            'coverage: struct uniforms true',
            'coverage: odd buffer writes true',
            'coverage: no gl errors',
            'coverage: done',
        ]) {
            await expect(log).toContainText(line);
        }
        expect(failures).toEqual([]);
    });
}
