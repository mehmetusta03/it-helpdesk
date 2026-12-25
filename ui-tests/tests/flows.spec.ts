import { test, expect, login, expectNoA11yViolations, USERS } from './helpers';

test('klavye: ilk Tab "İçeriğe geç" bağlantısına gider ve içeriğe atlar', async ({ page, browserName, isMobile }) => {
  test.skip(isMobile, 'Mobilde fiziksel klavye yok');
  await login(page, 'employee');
  await page.goto('/kanban');
  // Safari varsayılan olarak Tab ile bağlantılara gitmez (Option+Tab); WebKit'te Alt+Tab kullanılır.
  await page.keyboard.press(browserName === 'webkit' ? 'Alt+Tab' : 'Tab');
  const skip = page.getByRole('link', { name: 'İçeriğe geç' });
  await expect(skip).toBeFocused();
  await expect(skip).toBeInViewport();
  await page.keyboard.press('Enter');
  await expect(page).toHaveURL(/#main$/);
  await expect(page.locator('main')).toBeFocused();
});

test('çıkış düğmesi oturumu kapatır', async ({ page }) => {
  await login(page, 'employee');
  await page.getByRole('button', { name: 'Çıkış' }).click();
  await expect(page).toHaveURL(/\/login\?logout/);
  await expect(page.getByRole('status')).toContainText('Başarıyla çıkış yaptınız');
  await page.goto('/dashboard');
  await expect(page).toHaveURL(/\/login/);
});

test('talep oluşturma, yorum ekleme ve onaylı silme', async ({ page, consoleErrors }, testInfo) => {
  await login(page, 'employee');
  await page.getByRole('navigation', { name: 'Ana menü' }).getByRole('link', { name: '+ Yeni Talep' }).click();
  // Kanban kartı açıklamayı 40 karakterde kısalttığı için kısa ve benzersiz tutulur.
  const description = `UI ${testInfo.project.name} ${Date.now()}`;
  await page.getByLabel('Kategori').selectOption({ index: 1 });
  await page.getByLabel('Öncelik').selectOption({ index: 1 });
  await page.getByLabel('Açıklama').fill(description);
  await page.getByRole('button', { name: 'Talep Oluştur' }).click();

  // Uygulama talep oluşunca dashboard'a döner ve başarı mesajı gösterir.
  await expect(page).toHaveURL(/\/dashboard/);
  await expect(page.getByRole('status')).toContainText('Talep başarıyla oluşturuldu');

  await page.goto('/kanban');
  await page.locator('.kanban-card', { hasText: description }).click();
  await expect(page).toHaveURL(/\/requests\/\d+$/);
  await expect(page.getByText(description)).toBeVisible();

  const comment = `Yorum ${Date.now()}`;
  await page.getByLabel('Yeni yorum').fill(comment);
  await page.getByRole('button', { name: 'Yorum Ekle' }).click();
  await expect(page.locator('.comment-content', { hasText: comment })).toBeVisible();
  await expectNoA11yViolations(page, 'talep detayı (yorumlu)');

  // İlk denemede onay penceresini reddet: yorum kalmalı.
  page.once('dialog', (d) => d.dismiss());
  await page.getByRole('button', { name: new RegExp(`Yorumu sil: ${USERS.employee.fullName}`) }).click();
  await expect(page.locator('.comment-content', { hasText: comment })).toBeVisible();

  // Sonra onayla: yorum silinmeli.
  page.once('dialog', (d) => d.accept());
  await page.getByRole('button', { name: new RegExp(`Yorumu sil: ${USERS.employee.fullName}`) }).click();
  await expect(page.locator('.comment-content', { hasText: comment })).toHaveCount(0);
  expect(consoleErrors).toEqual([]);
});

test('profil: e-posta anahtarı ve şifre eşleşme uyarısı', async ({ page }) => {
  await login(page, 'technician');
  await page.goto('/profile');
  const toggle = page.getByRole('switch', { name: 'E-posta bildirimleri' });
  await expect(toggle).toBeVisible();

  await page.getByLabel('Yeni şifre', { exact: true }).fill('yenisifre1');
  await page.getByLabel('Yeni şifre (tekrar)').fill('farkli');
  await expect(page.locator('#confirm-help')).toHaveText('Yeni şifreler eşleşmiyor.');
  await page.getByLabel('Yeni şifre (tekrar)').fill('yenisifre1');
  await expect(page.locator('#confirm-help')).toHaveText('');
});

test('yönetici menüsü yalnızca yöneticide görünür', async ({ page }) => {
  await login(page, 'employee');
  await expect(page.getByRole('link', { name: 'Raporlar' })).toHaveCount(0);
  await page.getByRole('button', { name: 'Çıkış' }).click();
  await login(page, 'manager');
  await expect(page.getByRole('link', { name: 'Raporlar' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Denetim Kayıtları' })).toBeVisible();
});
