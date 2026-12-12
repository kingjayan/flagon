import { test, expect } from '@playwright/test';

test('forwards old demo links', async ({ page }) => {
    await page.goto('/?bundle=nope&backend=js#top');

    await expect(page).toHaveURL(/\/demo\/\?bundle=nope&backend=js#top$/);
    await expect(page.getByTestId('log')).toContainText("no bundle named 'nope'");
});
