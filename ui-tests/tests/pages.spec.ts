import { test, expect, login, expectNoA11yViolations, expectNoHorizontalOverflow, Role } from './helpers';

const PAGES: { role: Role; path: string; heading: RegExp }[] = [
  { role: 'employee', path: '/dashboard', heading: /Hoş geldin/ },
  { role: 'technician', path: '/dashboard', heading: /Hoş geldin/ },
  { role: 'manager', path: '/dashboard', heading: /Hoş geldin/ },
  { role: 'employee', path: '/kanban', heading: /Kanban Board/ },
  { role: 'employee', path: '/requests/new', heading: /Yeni Servis Talebi/ },
  { role: 'employee', path: '/notifications', heading: /Bildirimler/ },
  { role: 'employee', path: '/profile', heading: /Ahmet Yılmaz/ },
  { role: 'manager', path: '/manager/reports', heading: /Raporlar ve Metrikler/ },
  { role: 'manager', path: '/manager/reports/audit', heading: /Denetim Kayıtları/ },
  { role: 'manager', path: '/manager/users', heading: /Kullanıcılar/ },
];

test.describe('Herkese açık sayfalar', () => {
  for (const path of ['/login', '/register']) {
    test(`${path} erişilebilir ve taşmıyor`, async ({ page, consoleErrors }) => {
      await page.goto(path);
      await expect(page.locator('h1')).toHaveCount(1);
      await expectNoA11yViolations(page, path);
      await expectNoHorizontalOverflow(page, path);
      expect(consoleErrors).toEqual([]);
    });
  }
});

test.describe('Oturum açmış sayfalar', () => {
  for (const { role, path, heading } of PAGES) {
    test(`${role} ${path}`, async ({ page, consoleErrors }, testInfo) => {
      await login(page, role);
      await page.goto(path);
      await expect(page.getByRole('heading', { level: 1 })).toHaveText(heading);
      await expect(page.getByRole('navigation', { name: 'Ana menü' })).toBeVisible();
      await expectNoA11yViolations(page, `${role} ${path}`);
      await expectNoHorizontalOverflow(page, `${role} ${path}`);
      expect(consoleErrors).toEqual([]);
      await page.screenshot({
        path: testInfo.outputPath(`${role}${path.replace(/\//g, '_')}.png`),
        fullPage: true,
      });
    });
  }
});
