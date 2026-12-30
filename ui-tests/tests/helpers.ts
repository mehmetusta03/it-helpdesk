import { test as base, expect, Page } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

export const PASSWORD = 'password123';
export const USERS = {
  employee: { username: 'ahmet.yilmaz', fullName: 'Ahmet Yılmaz' },
  technician: { username: 'elif.demir', fullName: 'Elif Demir' },
  manager: { username: 'zeynep.kaya', fullName: 'Zeynep Kaya' },
} as const;
export type Role = keyof typeof USERS;

let ipCounter = 0;

/**
 * Her test kendi X-Forwarded-For adresiyle gelir: RateLimitFilter IP başına dakikada 100 istek
 * sınırlar ve 5 tarayıcı aynı makineden çalışır. Uygulama HELPDESK_TRUSTED_PROXIES ile başlatılmalıdır (bkz. ci.yml). Ayrıca konsol hatalarını toplar.
 */
export const test = base.extend<{ consoleErrors: string[] }>({
  // auto: also for tests that do not name the fixture; otherwise they share one address and get HTTP 429.
  consoleErrors: [async ({ page }, use, testInfo) => {
    ipCounter += 1;
    await page.setExtraHTTPHeaders({
      'X-Forwarded-For': `10.${testInfo.workerIndex % 250}.${Math.floor(ipCounter / 250) % 250}.${ipCounter % 250}`,
    });
    const errors: string[] = [];
    page.on('console', (msg) => { if (msg.type() === 'error') errors.push(msg.text()); });
    page.on('pageerror', (err) => errors.push(err.message));
    await use(errors);
  }, { auto: true }],
});
export { expect };

export async function login(page: Page, role: Role) {
  await page.goto('/login');
  await page.getByLabel('Kullanıcı Adı').fill(USERS[role].username);
  await page.getByLabel('Şifre').fill(PASSWORD);
  await page.getByRole('button', { name: 'Giriş Yap' }).click();
  await expect(page).toHaveURL(/\/dashboard/);
}

/** WCAG 2.1 A/AA kurallarıyla axe taraması; ihlal yoksa geçer. */
export async function expectNoA11yViolations(page: Page, context: string) {
  const results = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
    .analyze();
  const summary = results.violations.map((v) =>
    `${v.id} (${v.impact}): ${v.help}\n    ${v.nodes.slice(0, 3).map((n) => n.target.join(' ')).join('\n    ')}`);
  expect(summary, `${context}: erişilebilirlik ihlalleri`).toEqual([]);
}

/** Sayfa yatayda taşmamalı (mobilde yana kaydırma olmamalı). */
export async function expectNoHorizontalOverflow(page: Page, context: string) {
  const overflow = await page.evaluate(() =>
    document.documentElement.scrollWidth - document.documentElement.clientWidth);
  expect(overflow, `${context}: yatay taşma (px)`).toBeLessThanOrEqual(1);
}
