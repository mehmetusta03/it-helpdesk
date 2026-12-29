# Week 5 — UI/UX, Accessibility and Cross-Browser Test Report

**Prepared by:** Burakhan Gültoplar (Frontend / UI-UX)
**Date:** 25 December 2026
**Branch:** `feature/week5-ui-accessibility`

This report covers the three Week 5 tasks: UI/UX final adjustments, the accessibility check and
cross-browser testing. The target standard is **WCAG 2.1 AA**.

The application interface is in Turkish. Interface texts quoted below are given in Turkish with a translation.

---

## 1. UI/UX final adjustments

| Problem (before) | Fix (after) |
|---|---|
| **The logout link did not work.** `<a href="/logout">` in the menu sent a `GET` request. With CSRF enabled, Spring Security accepts logout only through `POST`. The result was a **404** page and the session stayed open (verified with curl). | Logout is now a `POST` form that carries the CSRF token. |
| Every page had a different menu. The request form and request detail showed no notifications or user information. The reports and audit pages had no "Yeni Talep" (New Request). | There is one shared menu: `fragments/layout.html`. `NavigationModelAdvice` supplies its data. The unread notification count now appears on every page. |
| Technicians and managers saw only the Kanban board on the dashboard. `assignedRequests` and `allRequests` were computed but not shown on the page. There was no pagination interface. | A request table was added for each role ("Taleplerim" / My Requests, "Bana Atanan Talepler" / Requests Assigned to Me, "Tüm Talepler" / All Requests), with "Önceki / Sonraki" (Previous / Next) pagination. |
| Empty Kanban columns appeared as an empty box. | Empty state messages such as "Açık talep yok" (No open requests) were added. |
| Comments and notifications were deleted with one click, without confirmation. | A confirmation dialog opens before deletion (`data-confirm`, `static/js/app.js`). |
| Double-clicking a form could add a comment twice. | The button is locked when the form is submitted. The lock is removed for the back button (bfcache) in Safari/Firefox. |
| The request description is `VARCHAR(255)` in the database, but the form had no limit. | `maxlength="255"` and a help text were added. |
| When a session expired, the `/login?expired` page showed no message. | The message "Oturumunuz sona erdi" (Your session has expired) was added. |
| The registration form required at least 6 characters for the password, while the profile required 8. | Both forms require at least 8 characters. |
| The request detail had no way back to the Kanban board. | A breadcrumb was added (Kanban Board / Talep #N, i.e. Request #N). |
| Pages contained many inline `style` attributes. | All were moved to CSS classes. No inline style remains except the chart widths. |

## 2. Accessibility check

### Method

1. The templates were inspected manually against WCAG 2.1 AA.
2. Color contrast was calculated (threshold: 4.5:1 for text, 3:1 for interface borders).
3. **axe-core 4.14** was used for automated scanning (`wcag2a`, `wcag2aa`, `wcag21a`, `wcag21aa` rules). The scan ran on 11 pages in 5 browser profiles.
4. A permanent regression test was written with MockMvc: `UiAccessibilityTest`.

### Findings and fixes

| WCAG | Finding | Fix |
|---|---|---|
| 1.4.3 Contrast | Colors with insufficient contrast: `badge-medium` 2.84:1, `badge-low` 3.15, `badge-high` 3.35, green button 3.30, orange button 3.19, timestamp `#9ca3af` 2.54, red "YENİ" (NEW) 3.76, Kanban column heading 4.39. | All were raised above 4.5:1. Examples: `badge-medium` 6.62, button green 5.02, orange 5.02. |
| 1.4.3 Contrast | axe found white text on a semi-transparent white background in the role label and the logout button in the menu. | The background was changed to `#1d4ed8` (6.7:1). |
| 1.4.11 Interface contrast | Form borders 1.47:1, toggle off state 1.47:1. | Border `#8a94a3` (3.07:1), toggle `#6b7280` (4.83:1). |
| 3.1.1 Language of page | `reports.html` and `audit-log.html` had no `lang`. | `lang="tr"` was added to all pages. |
| 2.4.1 Bypass blocks | There was no "İçeriğe geç" (Skip to content) link. | A skip link and `<main id="main">` were added. |
| 1.3.1 Structure | Pages had no page-level `<h1>` (the brand was used as `<h1>`) and heading levels were skipped. | Each page has a single `<h1>` and sections are `<h2>`. Request details are marked up with `<dl>`; comments and notifications are marked up as lists. |
| 1.3.1 / 4.1.2 Labels | The status and technician selections, resolution note and comment fields on the request detail had no `<label>`. | Labels were added to all form fields. |
| 4.1.2 Name | The 🔔 link on the dashboard and the ✓ / ✕ buttons in notifications had no accessible name. | Visible text and `aria-label` were added, e.g. "Sil: Yeni yorum" (Delete: New comment). |
| 1.1.1 Non-text content | Emojis (🎫 📊 💬 🔒) were read aloud by screen readers. | `aria-hidden="true"` was added. |
| 2.4.7 Focus visible | The focus ring was inconsistent. | All elements have a clear ring with `:focus-visible`. |
| 4.1.3 Status messages | Success and error messages were not announced. | `role="status"` and `role="alert"` were added. |
| 1.3.1 | Chart bars were visual only. | Text such as "OPEN: 3 talep" (OPEN: 3 requests) was added for screen readers. |
| 2.3.3 Motion | KPI animations and transitions could not be turned off. | They are turned off with `prefers-reduced-motion`. |
| 1.3.5 Input purpose | Login and registration fields had no `autocomplete`. | `username`, `current-password`, `new-password`, `name` and `email` were added. |
| 2.4.4 Link purpose | Tables had links that said only "1" and "Detay" (Detail). | `aria-label="Talep 1 detayı"` (Request 1 detail) was added. |

## 3. Cross-browser test

### Environment

- Application: `docker compose -p helpdesk-uitest up -d --build` (PostgreSQL 16 and demo users).
- Test tool: **Playwright 1.66.1**, official `mcr.microsoft.com/playwright:v1.66.1-noble` image.

| Profile | Engine | Device |
|---|---|---|
| `chromium` | Chromium (Chrome / Edge) | Desktop 1280×720 |
| `firefox` | Gecko | Desktop 1280×720 |
| `webkit` | WebKit (Safari) | Desktop 1280×720 |
| `mobile-chrome` | Chromium | Pixel 7 (touch, 412 px) |
| `mobile-safari` | WebKit | iPhone 14 (touch, 390 px) |

### Test scope (`ui-tests/`)

- **`pages.spec.ts`:** Tests 2 public pages and 9 signed-in pages across 3 roles. On each page it checks the heading and menu, runs an axe scan, and checks for horizontal overflow (sideways scrolling on mobile) and console errors. It takes a full-page screenshot of every page.
- **`flows.spec.ts`:**
  - Using the skip link with the keyboard
  - Logout
  - Creating a request, adding a comment and deleting it with confirmation (the confirmation is both declined and accepted)
  - The email switch and the password mismatch warning on the profile
  - Role-based menu

### Running the tests

```bash
docker compose -p helpdesk-uitest up -d --build --wait
docker run --rm --network container:helpdesk-app -e BASE_URL=http://localhost:8080 \
  -v "$PWD/ui-tests:/work" -w /work --ipc=host \
  mcr.microsoft.com/playwright:v1.66.1-noble sh -c "npm ci && npx playwright test"
docker compose -p helpdesk-uitest down -v
```

> The application must be accessed through `localhost`. Current Chrome and Firefox automatically upgrade
> addresses such as `http://app:8080` to HTTPS. Because the application serves only HTTP, this
> causes an `ERR_SSL_PROTOCOL_ERROR`.

### Results

**Last run: 78 tests passed, 0 failed, 2 skipped.** The 2 skipped tests are the keyboard test on the mobile profiles (no physical keyboard).

| Profile | Tests | Passed | Skipped | axe violations | Horizontal overflow | Console errors |
|---|---|---|---|---|---|---|
| chromium | 16 | 16 | 0 | 0 | none | none |
| firefox | 16 | 16 | 0 | 0 | none | none |
| webkit | 16 | 16 | 0 | 0 | none | none |
| mobile-chrome | 16 | 15 | 1 | 0 | none | none |
| mobile-safari | 16 | 15 | 1 | 0 | none | none |

Before the fixes, the tests caught these problems:

1. A contrast error in the role label and logout button (all browsers). The colors were fixed.
2. The accessible name of the "Detay" (Detail) link in the reports table did not match its visible text (WCAG 2.5.3). Screen reader text was added so that the visible text stays within the name.
3. The reports page overflowed horizontally by 46 px on mobile (Pixel 7 and iPhone 14). The cause was hidden screen reader text inside the table (`position: absolute`). `position: relative` was set on the `.table-wrapper` element.

The Maven test suite also passes: 173 tests, 0 failures. This includes the 8 new `UiAccessibilityTest` tests.

### Browser-specific measures (CSS/JS)

- `select` looked different in Safari and Firefox. It was made uniform with `appearance: none` and a custom arrow icon.
- Form fields were set to 16 px. With smaller text, iOS Safari zooms the page when a field gets focus.
- Safari and Firefox open the page from cache (bfcache) on the back button. Buttons locked after submission are re-enabled in the `pageshow` event.
- In Safari, `button`, `input`, `select` and `textarea` elements do not inherit the font by themselves. `font: inherit` was added.
- Grid columns were set to `minmax(0, 1fr)`, so long text does not overflow the column in Firefox and Safari.
- `app.js` is written in ES5 syntax and needs no compilation or polyfill.

## 4. Notes for the team (not fixed in this branch)

- **RateLimitFilter** reads the client IP directly from the `X-Forwarded-For` header. A client can bypass the limit by changing this header on every request. CSS and JS requests also count towards the limit: since a page is at least 3 requests, a user gets a 429 error after opening about 33 pages in a minute. This is within the scope of the Week 5 security task. The recommendation is to trust the header only when it comes from a trusted proxy and to exclude `/css/**` and `/js/**` from the limit.
- Enum values (OPEN, IN_PROGRESS, CRITICAL…) are shown in English in the interface. Turkish labels were left to the "Final UI polish" task in Week 6.
