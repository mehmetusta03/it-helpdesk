# Week 5 — UI/UX, Accessibility and Cross-Browser Test Report

**Prepared by:** Burakhan Gültoplar (Frontend / UI-UX)
**Date:** 25 December 2026
**Branch:** `feature/week5-ui-accessibility`

This report covers three tasks for Week 5: UI/UX final adjustments, accessibility audit, and
cross-browser testing. Target standard: **WCAG 2.1 AA**.

---

## 1. UI/UX Final Adjustments

| Issue (before) | Fix (after) |
|---|---|
| **Logout link was not working.** The menu's `<a href="/logout">` was sending a `GET` request. With CSRF enabled, Spring Security only accepts logout via `POST`. The result was a **404** page and the session remained open (verified with curl). | Logout is now a `POST` form carrying the CSRF token. |
| Each page had a different menu. The request form and request detail had no notifications or user info. The reports and audit pages were missing "New Request". | A single shared menu exists: `fragments/layout.html`. Data is provided by `NavigationModelAdvice`. Unread notification count is now visible on every page. |
| Technician and manager dashboards only showed the kanban. `assignedRequests` and `allRequests` were calculated but not displayed on the page. No pagination UI existed. | Role-based request table added ("My Requests", "Assigned to Me", "All Requests") and "Previous / Next" pagination added. |
| Empty kanban columns appeared as blank boxes. | Empty state messages like "No open requests" were added. |
| Comments and notifications could be deleted with a single click, without confirmation. | Confirmation dialog appears before deletion (`data-confirm`, `static/js/app.js`). |
| Clicking the form submit button twice could add a comment twice. | Button is disabled after submission. Lock is released on back navigation (bfcache) for Safari/Firefox. |
| Request description was `VARCHAR(255)` in the database but the form had no limit. | `maxlength="255"` and helper text added. |
| When session expired, the `/login?expired` page showed no message. | "Your session has expired" message added. |
| Registration form required minimum 6 characters for password, but profile required 8. | Both forms now require minimum 8 characters. |
| Request detail had no way to navigate back to the kanban. | Breadcrumb added (Kanban Board / Request #N). |
| Pages had many inline `style` attributes. | All moved to CSS classes. No inline styles remain except for chart widths. |

## 2. Accessibility Audit

### Methodology

1. Templates were manually reviewed against WCAG 2.1 AA.
2. Color contrasts were calculated (thresholds: 4.5:1 for text, 3:1 for UI boundaries).
3. Automated scanning was performed with **axe-core 4.14** (`wcag2a`, `wcag2aa`, `wcag21a`, `wcag21aa` rules). Scanning ran on 11 pages across 5 browser profiles.
4. A persistent regression test was written with MockMvc: `UiAccessibilityTest`.

### Findings and Fixes

| WCAG | Finding | Fix |
|---|---|---|
| 1.4.3 Contrast | Insufficient contrast colors: `badge-medium` 2.84:1, `badge-low` 3.15, `badge-high` 3.35, green button 3.30, orange button 3.19, timestamp `#9ca3af` 2.54, red "NEW" 3.76, kanban column header 4.39. | All raised above 4.5:1. Examples: `badge-medium` 6.62, button green 5.02, orange 5.02. |
| 1.4.3 Contrast | axe found white text on a semi-transparent white background in the menu's role label and Logout button. | Background changed to `#1d4ed8` (6.7:1). |
| 1.4.11 UI contrast | Form borders 1.47:1, toggle off state 1.47:1. | Border `#8a94a3` (3.07:1), toggle `#6b7280` (4.83:1). |
| 3.1.1 Page language | `reports.html` and `audit-log.html` pages were missing `lang`. | `lang="tr"` added to all pages. |
| 2.4.1 Bypass blocks | No "Skip to content" link existed. | Skip link and `<main id="main">` added. |
| 1.3.1 Structure | Pages had no `<h1>` (the brand was used as `<h1>`) and heading levels were skipped. | Each page has a single `<h1>`, sections use `<h2>`. Request details use `<dl>`, comments and notifications are marked up as lists. |
| 1.3.1 / 4.1.2 Labels | Status and technician selects, resolution note and comment fields in request detail had no `<label>`. | Labels added to all form fields. |
| 4.1.2 Name | The 🔔 link on the dashboard and the ✓ / ✕ buttons on notifications had no accessible name. | Visible text and `aria-label` added, e.g. "Delete: New comment". |
| 1.1.1 Non-text content | Emojis (🎫 📊 💬 🔒) were read aloud by screen readers. | `aria-hidden="true"` added. |
| 2.4.7 Focus visibility | Focus ring was inconsistent. | All elements have a prominent ring via `:focus-visible`. |
| 4.1.3 Status messages | Success and error messages were not announced. | `role="status"` and `role="alert"` added. |
| 1.3.1 | Chart bars were visual only. | Screen reader text added like "OPEN: 3 requests". |
| 2.3.3 Motion | KPI animations and transitions could not be disabled. | Disabled via `prefers-reduced-motion`. |
| 1.3.5 Input purpose | Login and registration fields had no `autocomplete`. | `username`, `current-password`, `new-password`, `name` and `email` added. |
| 2.4.4 Link purpose | Tables had links showing only "1" and "Detail". | `aria-label="Request 1 detail"` added. |

## 3. Cross-Browser Test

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

### Test Coverage (`ui-tests/`)

- **`pages.spec.ts`:** 2 public pages and 9 authenticated pages across 3 roles are tested. Each page checks title and menu, runs an axe scan, and checks for horizontal overflow (mobile scrolling) and console errors. Full-page screenshots are captured for each page.
- **`flows.spec.ts`:**
  - Keyboard skip link usage
  - Logout
  - Request creation, comment adding, and confirmed deletion (confirmation is both rejected and accepted)
  - Profile email toggle and password mismatch warning
  - Role-based menu

### Running

```bash
docker compose -p helpdesk-uitest up -d --build --wait
docker run --rm --network container:helpdesk-app -e BASE_URL=http://localhost:8080 \
  -v "$PWD/ui-tests:/work" -w /work --ipc=host \
  mcr.microsoft.com/playwright:v1.66.1-noble sh -c "npm ci && npx playwright test"
docker compose -p helpdesk-uitest down -v
```

> The application must be accessed via `localhost`. Current Chrome and Firefox automatically upgrade
> `http://app:8080` style addresses to HTTPS. Since the application only serves HTTP, this results
> in an `ERR_SSL_PROTOCOL_ERROR` error.

### Results

**Latest run: 78 tests passed, 0 failed, 2 skipped.** The 2 skipped tests are keyboard tests on mobile profiles (no physical keyboard).

| Profile | Tests | Passed | Skipped | axe violations | Horizontal overflow | Console errors |
|---|---|---|---|---|---|---|
| chromium | 16 | 16 | 0 | 0 | none | none |
| firefox | 16 | 16 | 0 | 0 | none | none |
| webkit | 16 | 16 | 0 | 0 | none | none |
| mobile-chrome | 16 | 15 | 1 | 0 | none | none |
| mobile-safari | 16 | 15 | 1 | 0 | none | none |

Tests caught the following issues before the fixes were applied:

1. Contrast error in the role label and Logout button (all browsers). Colors were fixed.
2. The accessible name of the "Detail" link in the reports table did not match its visible text (WCAG 2.5.3). Screen reader text was added so the visible text remains within the name.
3. The reports page overflowed horizontally by 46 px on mobile (Pixel 7 and iPhone 14). The cause was hidden screen reader text (`position: absolute`) inside a table. `position: relative` was added to the `.table-wrapper` element.

The Maven test suite also passes: 173 tests, 0 failures. This includes 8 new `UiAccessibilityTest` tests.

### Browser-Specific Measures (CSS/JS)

- `select` appearance differed in Safari and Firefox. Unified with `appearance: none` and a custom arrow icon.
- Form fields set to 16 px. Smaller font causes iOS Safari to zoom the page when focusing a field.
- Safari and Firefox open pages from cache on back navigation (bfcache). Buttons disabled after submission are re-enabled on the `pageshow` event.
- `button`, `input`, `select`, and `textarea` elements do not inherit font in Safari by default. `font: inherit` added.
- Grid columns set to `minmax(0, 1fr)`. This prevents long text from overflowing columns in Firefox and Safari.
- `app.js` is written in ES5 syntax, requiring no compilation or polyfills.

## 4. Notes for the Team (not fixed in this branch)

- **RateLimitFilter** reads the client IP directly from the `X-Forwarded-For` header. A client can bypass the limit by changing this header on each request. Additionally, CSS and JS requests count toward the limit: since a page makes at least 3 requests, users get a 429 error after opening approximately 33 pages per minute. This is within the scope of the Week 5 security task. It is recommended to trust the header only when it comes from a trusted proxy and to exclude `/css/**` and `/js/**` paths from the limit.
- Enum values (OPEN, IN_PROGRESS, CRITICAL...) are displayed in English in the UI. Turkish labels were deferred to the "Final UI polish" task in Week 6.
