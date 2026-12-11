// needs a display
import { existsSync } from 'node:fs';
import { test, expect } from '@playwright/test';
import { DEMOS, SOURCE_ROOT } from '../src/site';

test.describe('public site', () => {
    test('lists demos only', async ({ page }) => {
        await page.goto('/demo/?view=demos&backend=js');

        await expect(page.locator('label[for="program"]')).toHaveText('Demo');
        await expect(page.locator('#bundle')).toBeHidden();
        await expect(page.locator('#args')).toBeHidden();
        await expect(page.locator('#program')).toHaveValue('example/blocks');
        const listed = await page
            .locator('#program option')
            .evaluateAll((options) => options.map((option) => (option as HTMLOptionElement).value));
        expect(listed).not.toContain('sandbox/selftest');
        expect(listed).not.toContain('sandbox/jdkgaps');
    });

    test('lists real programs', async ({ page }) => {
        await page.goto('/demo/?view=demos&backend=js');
        const missing = await page.locator('#program option').evaluateAll(async (options) => {
            const gone: string[] = [];
            for (const option of options as HTMLOptionElement[]) {
                const [bundle, program] = option.value.split('/');
                const catalog = (await (await fetch(`/flagon/${bundle}.catalog.json`)).json()) as {
                    id: string;
                }[];
                if (!catalog.some((entry) => entry.id === program)) {
                    gone.push(option.value);
                }
            }
            return gone;
        });
        expect(missing).toEqual([]);
    });

    test('links sources', async ({ page }) => {
        for (const demo of DEMOS) {
            expect(existsSync(new URL(`../../${demo.source}`, import.meta.url)), demo.source).toBe(
                true,
            );
        }
        await page.goto('/demo/?view=demos&backend=js');
        const code = page.locator('#code');
        await expect(code).toHaveAttribute('href', SOURCE_ROOT + DEMOS[0]!.source);
        await page.locator('#program').selectOption('sandbox/audio');
        await expect(code).toHaveAttribute('href', /AudioDemoProgram\.java$/);
    });

    test('runs linked demo', async ({ page }) => {
        await page.goto('/demo/?view=demos&backend=js');
        await page.locator('#program').selectOption('sandbox/files');
        await page.locator('#run').click();

        await expect(page).toHaveURL(/bundle=sandbox&backend=js&program=files&view=demos/);
        await expect(page.locator('#program')).toHaveValue('sandbox/files');
    });
});

test('lists all in workbench', async ({ page }) => {
    await page.goto('/demo/?bundle=sandbox&backend=js&program=hello');

    await expect(page.locator('#bundle')).toBeVisible();
    await expect(page.locator('#program option[value="selftest"]')).toHaveCount(1);
});
