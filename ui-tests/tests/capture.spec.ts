import { devices, Page, BrowserContext } from '@playwright/test';
import { test, expect, PASSWORD, USERS, Role } from './helpers';

/**
 * Kullanıcı rehberi ve sunum için ekran görüntüleri.
 * Boş bir veritabanında örnek talepler oluşturur, sonra ekranları docs/images/guide altına kaydeder.
 * Normal test çalıştırmasında atlanır: CAPTURE=1 npx playwright test capture --project=chromium
 */
const OUT = process.env.CAPTURE_DIR ?? '../docs/images/guide';

test.skip(!process.env.CAPTURE, 'Yalnızca CAPTURE=1 ile çalışır');
test.setTimeout(240_000);

let ip = 0;
// RateLimitFilter IP başına dakikada 100 istek sınırlar; her adımda farklı bir test IP'si kullan.
async function fresh(page: Page) {
  ip += 1;
  await page.setExtraHTTPHeaders({ 'X-Forwarded-For': `10.200.${Math.floor(ip / 250)}.${ip % 250}` });
}

async function signIn(page: Page, role: Role) {
  await fresh(page);
  await page.context().clearCookies();
  await page.goto('/login');
  await page.getByLabel('Kullanıcı Adı').fill(USERS[role].username);
  await page.getByLabel('Şifre').fill(PASSWORD);
  await page.getByRole('button', { name: 'Giriş Yap' }).click();
  await expect(page).toHaveURL(/\/dashboard/);
}

async function create(page: Page, category: string, priority: RegExp, description: string) {
  await fresh(page);
  await page.goto('/requests/new');
  await page.getByLabel('Kategori').selectOption({ label: category });
  const option = page.getByLabel('Öncelik').locator('option', { hasText: priority });
  await page.getByLabel('Öncelik').selectOption({ label: (await option.textContent())!.trim() });
  await page.getByLabel('Açıklama').fill(description);
  await page.getByRole('button', { name: 'Talep Oluştur' }).click();
  await expect(page.getByRole('status')).toContainText('Talep başarıyla oluşturuldu');
}

async function open(page: Page, description: string) {
  await fresh(page);
  await page.goto('/kanban');
  await page.locator('.kanban-card', { hasText: description.slice(0, 30) }).first().click();
  await expect(page).toHaveURL(/\/requests\/\d+$/);
}

async function setStatus(page: Page, label: string) {
  await fresh(page);
  await page.getByLabel('Yeni durum').selectOption({ label });
  await page.getByRole('button', { name: 'Güncelle' }).first().click();
}

async function assign(page: Page, technician: string) {
  await fresh(page);
  await page.getByLabel('Teknisyen', { exact: true }).selectOption({ label: technician });
  await page.getByRole('button', { name: 'Ata' }).click();
}

async function comment(page: Page, text: string, internal = false) {
  await fresh(page);
  await page.getByLabel('Yeni yorum').fill(text);
  if (internal) await page.getByLabel(/Dahili not/).check();
  await page.getByRole('button', { name: 'Yorum Ekle' }).click();
}

async function shot(page: Page, name: string, fullPage = false) {
  await fresh(page);
  await page.reload();
  await page.screenshot({ path: `${OUT}/${name}.png`, fullPage });
}

const PRINTER = 'Muhasebe katındaki yazıcı sürekli kağıt sıkıştırıyor';
const VPN = 'Evden çalışırken VPN bağlantısı 10 dakikada bir kopuyor';
const EXCEL = 'Excel lisansının süresi dolmuş, dosyalar salt okunur açılıyor';
const ACCESS = 'Yeni başlayan çalışan için ortak klasör erişimi gerekiyor';
const OUTLOOK = 'Outlook açılırken donuyor ve yanıt vermiyor';

test('ekran görüntüleri', async ({ page, browser }) => {
  await page.setViewportSize({ width: 1280, height: 800 });

  // --- Giriş ekranı ---
  await fresh(page);
  await page.goto('/login');
  await page.screenshot({ path: `${OUT}/01-login.png` });

  // --- Çalışan talepleri oluşturur ---
  await signIn(page, 'employee');
  await create(page, 'Donanım', /^Yüksek/, PRINTER);
  await create(page, 'Ağ', /^Kritik/, VPN);
  await create(page, 'Yazılım', /^Orta/, EXCEL);
  await create(page, 'Erişim / Yetki', /^Düşük/, ACCESS);
  await create(page, 'Yazılım', /^Yüksek/, OUTLOOK);

  // --- Yönetici atar ---
  await signIn(page, 'manager');
  await open(page, PRINTER); await assign(page, 'Elif Demir');
  await open(page, VPN); await assign(page, 'Can Öztürk');
  await open(page, OUTLOOK); await assign(page, 'Elif Demir');

  // --- Teknisyenler çalışır ---
  await signIn(page, 'technician');
  await open(page, PRINTER);
  await setStatus(page, 'Devam Ediyor');
  await comment(page, 'Yazıcının silindiri aşınmış görünüyor, yedek parça sipariş edildi. Yarın değiştireceğim.');
  await comment(page, 'Parça stokta yok, tedarikçiden 2 gün içinde gelecek.', true);
  await open(page, OUTLOOK);
  await setStatus(page, 'Devam Ediyor');
  await fresh(page);
  await page.getByRole('textbox', { name: 'Çözüm notu' }).fill('Outlook profili yeniden oluşturuldu ve eklentiler kapatıldı.');
  await page.getByRole('button', { name: 'Kaydet' }).click();
  await setStatus(page, 'Çözüldü');

  await signIn(page, 'manager');
  await open(page, VPN);
  await setStatus(page, 'Devam Ediyor');
  await page.setViewportSize({ width: 1280, height: 1250 });
  await shot(page, '13-request-manager');
  await page.setViewportSize({ width: 1280, height: 800 });

  // --- Çalışan ekranları ---
  await signIn(page, 'employee');
  await open(page, OUTLOOK);
  await comment(page, 'Teşekkürler, şu an sorunsuz çalışıyor.');
  await open(page, PRINTER);
  await page.setViewportSize({ width: 1280, height: 1000 });
  await shot(page, '05-request-detail', true);
  await page.setViewportSize({ width: 1280, height: 800 });
  await fresh(page); await page.goto('/dashboard'); await shot(page, '02-dashboard-employee', true);
  await fresh(page); await page.goto('/requests/new');
  await page.getByLabel('Kategori').selectOption({ label: 'Donanım' });
  await page.getByLabel('Açıklama').fill('Toplantı odasındaki projektör görüntü vermiyor');
  await page.screenshot({ path: `${OUT}/03-new-request.png` });
  await fresh(page); await page.goto('/notifications'); await shot(page, '06-notifications', true);
  await fresh(page); await page.goto('/profile'); await shot(page, '07-profile');

  // --- Teknisyen dashboard ---
  await signIn(page, 'technician');
  await fresh(page); await page.goto('/dashboard'); await shot(page, '08-dashboard-technician', true);

  // --- Yönetici ekranları ---
  await signIn(page, 'manager');
  await fresh(page); await page.goto('/kanban'); await shot(page, '04-kanban');
  await fresh(page); await page.goto('/manager/reports'); await shot(page, '09-reports', true);
  await fresh(page); await page.goto('/manager/reports/audit'); await shot(page, '10-audit-log');
  await fresh(page); await page.goto('/manager/users'); await shot(page, '14-users');

  // --- Mobil görünüm ---
  const mobile: BrowserContext = await browser.newContext({ ...devices['iPhone 14'], locale: 'tr-TR',
    reducedMotion: 'reduce' });
  const phone = await mobile.newPage();
  await signIn(phone, 'employee');
  await fresh(phone); await phone.goto('/dashboard');
  await phone.screenshot({ path: `${OUT}/11-mobile-dashboard.png` });
  await mobile.close();
});
