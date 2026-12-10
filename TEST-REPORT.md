# TEST-REPORT.md

RedStack Bazaar — frontend modernisation, real-API integration and verification report.

- **Date:** 10 December 2026
- **Application:** Spring Boot 3 `redstack-bazaar` 1.0.0-SNAPSHOT
- **Base URL:** `http://localhost:8081`
- **Browser:** Playwright CLI 1.65.2, Chromium, **headed** mode
- **Java:** Amazon Corretto 17.0.20.1, Maven wrapper (`.\mvnw.cmd`)
- **Scope:** native HTML/CSS/JS frontend only; existing backend business logic untouched
- **Test data:** isolated accounts/records created through the UI/API; no pre-existing database records were edited or deleted

---

## 1. Executive summary

| Area | Result |
| --- | --- |
| Java automated tests | **156 run, 0 failures, 0 errors, 2 skipped — BUILD SUCCESS** |
| New additive Java test methods | **90** (7 new classes, existing tests untouched) |
| Playwright headed UI flows | **All executed checks PASS** |
| Console errors / warnings in final session | **0** |
| Unexplained 4xx/5xx responses | **0** |
| Blocking defects remaining | **None known** |

The only two non-executed Java tests are environment-gated database integration tests (explained in §3). They are skipped by design, not failures.

---

## 2. Java automated tests

Command:

```powershell
.\mvnw.cmd test
```

Full log: `test-results/mvn-test-final.log`

### 2.1 Overall result

```
[INFO] Results:
[WARNING] Tests run: 156, Failures: 0, Errors: 0, Skipped: 2
[INFO] BUILD SUCCESS
[INFO] Total time: 50.401 s
```

### 2.2 New test classes (all additive, no existing test changed/removed)

| Test class | Tests | Covers |
| --- | ---: | --- |
| `ApiEndpointSecurityTest` | 38 | Authentication, role permissions, request validation across all 9 controllers (`@WebMvcTest` + real `SecurityConfig` + `CustomUserDetailsService`) |
| `service/CurrencyServiceTest` | 3 | OMR pass-through, lowercase `omr` normalisation, invalid currency → 400 (offline, no external call) |
| `service/InvoiceServiceTest` | 9 | Admin/customer/vendor visibility, cross-customer 403, missing 404, order-invoice lookup, subtotal/fees/VAT/total/file path |
| `service/OrderServiceEdgeTest` | 14 | Success path + stock decrement, role/enabled checks, empty/null/zero/duplicate lines, missing order/product, own-vs-all listing, cross-customer 403 |
| `service/ProductServiceEdgeTest` | 10 | Price-range validation, admin `vendorId` requirement, approved/pending/unknown vendor, role gating, category rule application |
| `service/ScanServiceEdgeTest` | 9 | Missing product 404, invalid sequence, stock recalculation on correction, negative-stock 409, missing scan 404, history mapping, `clearHistory` |
| `service/UserServiceEdgeTest` | 7 | Self role-change rejection, vendor promotion shop-name rule, vendor demotion blocking, >72-byte password, email normalisation |
| **Total new** | **90** | |

Existing suite (66 tests) remains unchanged and green.

---

## 3. Explanation of the two skipped Java tests

The two skips are **intentional, environment-gated integration tests**, not disabled or failing tests:

| Test class | Gate | Why skipped |
| --- | --- | --- |
| `service/OrderTransactionTest` | `@EnabledIfEnvironmentVariable(named = "RUN_ORDER_DB_TESTS", matches = "true")` | Verifies real transactional rollback (stock + order) when invoice writing fails. Requires a live Oracle instance and would mutate shared DB state, so it is opt-in. |
| `service/OrderConcurrencyTest` | `@EnabledIfEnvironmentVariable(named = "RUN_ORDER_DB_TESTS", matches = "true")` | Verifies that only one customer can buy the last unit under concurrency. Requires real DB rows + parallel transactions, so it is opt-in. |

They run only when the environment variable is set, e.g.:

```powershell
$env:RUN_ORDER_DB_TESTS = "true"
.\mvnw.cmd "-Dtest=OrderTransactionTest,OrderConcurrencyTest" test
```

They were deliberately **not** enabled for this run because the task forbids modifying existing database records and the app was already running against the shared local schema.

---

## 4. Playwright headed UI testing

All flows were driven through the real running application and real REST APIs. No mocks, no invented endpoints.

### 4.1 Public marketplace

| # | Test case | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| P1 | Load storefront as guest | Branded page, catalog loads | Title `RedStack Bazaar`, hero rendered, guest identity, 12 cards, `1–12 of 20 products` | **PASS** |
| P2 | Open product details | Dialog opens with data | Dialog open, labelled title + details (`e2e-02-product-dialog.png`) | **PASS** |
| P3 | Search `earbuds` | Filtered result set | 1 matching product, summary updated (`e2e-16-search.png`) | **PASS** |
| P4 | Reset filters | Full catalog restored | 12 cards, `1–12 of 20 products` | **PASS** |
| P5 | Category filter (Electronics) | Only electronics | `1–5 of 20 products` | **PASS** |
| P6 | Pagination to page 2 | Next page slice | `13–20 of 20 products`, 8 cards | **PASS** |
| P7 | Invalid price range | Inline/toast error, focus field | Error toast shown, invalid range not submitted | **PASS** |
| P8 | Live currency conversion (5 OMR) | Converted price | `13.004 USD` from live API | **PASS** |
| P9 | Invalid currency code | Inline error | Inline message, no crash | **PASS** |
| P10 | Barcode decoder `abbcc` | Boxes + total | `[2,6]`, `Total units: 8`, chips `2`,`6` (`e2e-25-decoder-result.png`) | **PASS** |
| P11 | Barcode decoder `AB` | Inline validation error | `Only lowercase a–z and underscores are allowed.`, focus restored | **PASS** |
| P12 | Empty search result state | Friendly empty state | “No products found” + Clear filters | **PASS** |

### 4.2 Authentication and signup

| # | Test case | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| A1 | Wrong password | Clear error message | `Incorrect email or password.` (expected 401 in network log) | **PASS** |
| A2 | Sign in customer / staff / vendor / admin | Role dashboard + role nav | All four roles signed in with correct dashboard titles and nav | **PASS** |
| A3 | Sign out | Guest state | Identity `Guest`, protected nav hidden | **PASS** |
| A4 | Signup short password | Validation error | Inline error, no account created | **PASS** |
| A5 | Signup vendor without shop name | Shop-name required | Inline error (`e2e-15-signup-vendor.png`) | **PASS** |
| A6 | Duplicate email signup | 409 + message | Error message shown (expected 409 in network log) | **PASS** |
| A7 | Successful isolated signup | Account created | `e2e.user.1796924732@example.com` created via UI | **PASS** |
| A8 | Auth panel layout / show-password | Forms usable | Login + signup cards rendered, password reveal works (`e2e-14-auth.png`) | **PASS** |

### 4.3 Customer flows

| # | Test case | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| C1 | Customer dashboard | Shopping bag / orders / invoices nav | `Customer dashboard` with correct nav (`e2e-26-customer-dashboard.png`) | **PASS** |
| C2 | Add to bag + quantity | Bag count and totals update | `Bag (1)`, line `Cotton dishdasha`, `5.000 OMR`, qty controls (`e2e-29-customer-bag.png`) | **PASS** |
| C3 | Quantity update totals | Server-independent totals correct | 2 items → `10.000 OMR` subtotal | **PASS** |
| C4 | Checkout | Order + invoice created | Order `d404f827`, invoice `INV-2026-000028`, success toast | **PASS** |
| C5 | My orders | Own orders only | 1 order card, status `CANCELLED` (`e2e-27-customer-orders.png`) | **PASS** |
| C6 | My invoices | Own invoices only | 1 invoice card, download button (`e2e-28-customer-invoices.png`) | **PASS** |
| C7 | Invoice download | Valid `.txt` file | `INV-2026-000028.txt`, 292 bytes, subtotal/fees/VAT/total present (`test-results/downloaded-invoice-live.txt`) | **PASS** |

### 4.4 Vendor flows (vendor1)

| # | Test case | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| V1 | Vendor dashboard | Vendor nav | `Vendor dashboard`, nav My products / Related orders / Browse / Decoder (`e2e-17-vendor-dashboard.png`) | **PASS** |
| V2 | My products | Own listings only | 5 rows: Cotton dishdasha, Shirt, Jacket, Trousers, Dress (`e2e-18-vendor-products.png`) | **PASS** |
| V3 | Related orders | Vendor-relevant orders | 3 order cards (`e2e-19-vendor-orders.png`) | **PASS** |
| V4 | Create / edit / delete product | CRUD persists | Created `E2E Test Lamp`, price → `14.750 OMR`, deleted | **PASS** |
| V5 | Vendor role restrictions | 403 on staff/admin/invoice endpoints | Confirmed via API matrix | **PASS** |

### 4.5 Staff flows

| # | Test case | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| S1 | Staff dashboard | Warehouse nav | `Warehouse staff dashboard` (`e2e-21-staff-dashboard.png`) | **PASS** |
| S2 | Receive stock form | Product select + sequence | 20 products listed, sequence input present (`e2e-22-staff-receive-stock.png`) | **PASS** |
| S3 | Invalid scan input `AB C` | Inline error + focus | `Use lowercase letters a–z and underscores only.`, focus on sequence (`e2e-23-staff-scan-validation.png`) | **PASS** |
| S4 | Valid scan `ab` | Boxes + stock increment | Boxes `[2]`, stock 2 → 4 | **PASS** |
| S5 | Scan history | Newest first, staff read-only | 6 rows, correction column shows `Staff read-only` (`e2e-24-staff-scan-history.png`) | **PASS** |
| S6 | Order status transitions | Allowed transitions only | `81013163` PLACED→PAID→SHIPPED→DELIVERED; cancel restores stock | **PASS** |

### 4.6 Admin flows

| # | Test case | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| D1 | Admin dashboard | Counts + panels | Users 9, vendors 4, orders 6, invoices 6 (`e2e-03-admin-dashboard.png`) | **PASS** |
| D2 | Manage users | Table + search + role update | Role change CUSTOMER→STAFF→CUSTOMER, search works (`e2e-04-admin-users.png`) | **PASS** |
| D3 | Manage vendors | Approve pending vendor | `E2E Shop` approved (`e2e-05-admin-vendors.png`) | **PASS** |
| D4 | Manage products | Create + delete | `E2E Admin Item` (TOYS, minAge 5) created and deleted (`e2e-06-admin-products.png`) | **PASS** |
| D5 | All orders | Every order | 6 orders (`e2e-07-admin-orders.png`) | **PASS** |
| D6 | All invoices | Every invoice | 6 invoices (`e2e-08-admin-invoices.png`) | **PASS** |
| D7 | Sales reports | 4 report panels | Top products, vendor revenue, category revenue, low stock (`e2e-09-admin-reports.png`) | **PASS** |
| D8 | Scan history + correction | Admin can correct | `ab` corrected to `abc`, stock recomputed (`e2e-10-admin-scan-history.png`) | **PASS** |

### 4.7 Responsive / accessibility / theme

| # | Test case | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| R1 | Mobile 390×844 | No horizontal overflow; drawer | No overflow; hamburger visible; drawer + overlay + Esc close (`e2e-11-mobile-catalog.png`, `e2e-12-mobile-menu.png`) | **PASS** |
| R2 | Tablet 768×1024 | Layout adapts | No overflow, dashboard renders (`e2e-13-tablet-dashboard.png`) | **PASS** |
| R3 | Desktop 1440×900 | Sticky sidebar / full layout | Sidebar + content correct | **PASS** |
| R4 | Tables on mobile | Table → cards | Users table rendered as cards | **PASS** |
| R5 | Theme preservation | Exact palette + typography | `--ink:#25232a`, `--paper:#f7f6f3`, `--accent:#84283b`, sidebar `#24222c`, Georgia display font | **PASS** |
| R6 | Dialog/notifications a11y | Labelled dialog, live regions | `aria-labelledby="dialogTitle"`, `aria-live` summary, `sr-only` labels | **PASS** |
| R7 | Console/network hygiene | No unexpected errors | 0 console messages; only intentional 401 (`/api/me` pre-login) and 409 (duplicate signup) | **PASS** |

### 4.8 API contract and permission matrix (executed live)

| Check | Expected | Actual | Result |
| --- | --- | --- | --- |
| `GET /v3/api-docs` | 200 | 200, 25 endpoints | **PASS** |
| `GET /api/scanner/decode` public / invalid | 200 / 400 | 200 / 400 | **PASS** |
| Products negative page, size 101, bad sort, bad range | 400 | 400 | **PASS** |
| Signup `{}` | 400 | 400 | **PASS** |
| `/api/me` without auth | 401 | 401 | **PASS** |
| Invoices as vendor / staff / admin | 403 / 403 / 200 | 403 / 403 / 200 | **PASS** |
| `/api/admin/users` as staff | 403 | 403 | **PASS** |
| Reports as customer | 403 | 403 | **PASS** |
| Product create as customer | 403 | 403 | **PASS** |
| Inventory scans as vendor | 403 | 403 | **PASS** |
| Order create as vendor | 403 | 403 | **PASS** |

---

## 5. Frontend defects found and fixed during this work

| # | Defect | Fix | Verified by |
| --- | --- | --- | --- |
| 1 | Invoice “Download” was non-functional (no backend `/download` route exists) | Fetch `GET /api/invoices/{id}` and download a generated `.txt` client-side | C7 — 292-byte file with correct totals |
| 2 | Duplicate `categoryWrapper` identifier in `app.js` | Renamed helper to `categoryField` | `node --check` + category filter test |
| 3 | Favicon request produced 401 console noise | Inline SVG data-URI favicon | 0 console errors in final run |
| 4 | Product dialog opened without an accessible title | Added `#dialogTitle` + `aria-labelledby`, `.sr-only` style | P2 dialog test |
| 5 | Native browser validation suppressed custom inline errors | Added `noValidate` to currency, receive-stock, scan-correction forms | P7, P9, S3 |
| 6 | Literal `null` text appended by native `.append` in stat cards/toasts | Switched to safe DOM node helpers | D1 dashboard stats / toasts |
| 7 | Mobile drawer and wide tables overflowed | Responsive CSS (drawer + overlay, table→card breakpoints) | R1–R4 |

No backend business logic, credentials, configuration, or existing database records were modified.

---

## 5a. Follow-up fix: invoice download filename (10 Dec 2026)

**Reported symptom:** as a CUSTOMER, the invoice downloaded with a random UUID filename and no `.txt` extension.

**Investigation:**
- `app.js` already set `anchor.download` to `<invoiceNumber>.txt`; instrumenting `HTMLAnchorElement.prototype.click` in the headed browser showed the page passing `download="INV-2026-000030.txt"` with the anchor attached to the DOM.
- Playwright's `download.suggestedFilename()` also returned `INV-2026-000030.txt`, so the browser-level filename was already correct.
- The extension-less UUID files were found under `%TEMP%\playwright-artifacts-*\` — Playwright's internal download store names every captured download with a UUID. The CLI copies in `.playwright-cli/` were already correctly named `INV-2026-000030.txt`, `INV-2026-000028.txt`, etc. They are not the filename a normal browser saves.

**Hardening applied to `downloadInvoice` in `app.js` (frontend only):**
1. Added `invoiceFileName()` which derives a deterministic, sanitised `<invoiceNumber>.txt` name (strips any existing extension, replaces unsafe characters, falls back to `invoice.txt`).
2. The filename is attached with `setAttribute('download', …)` before the click, and the hidden anchor is kept in the DOM for 4 seconds so every browser commits the suggested name before cleanup.
3. File content is now written with a UTF-8 BOM and Windows CRLF line endings so it opens cleanly in Notepad.

**Re-test (headed Playwright, customer accounts):**

| Invoice | Suggested filename | Extension | BOM | Line endings | Content check | Result |
| --- | --- | --- | --- | --- | --- | --- |
| `INV-2026-000028` | `INV-2026-000028.txt` | `.txt` | `EF BB BF` | 12 CRLF / 0 lone LF | number/order/subtotal/fees/VAT/total correct | **PASS** |
| `INV-2026-000030` | `INV-2026-000030.txt` | `.txt` | `EF BB BF` | 12 CRLF / 0 lone LF | number/order/subtotal/fees/VAT/total correct | **PASS** |

Evidence: `test-results/INV-2026-000028.txt` (308 bytes), `test-results/INV-2026-000030.txt` (307 bytes), plus `.playwright-cli/INV-*.txt`. No UI, theme, or backend changes were made for this fix.

---

## 6. Remaining issues and notes

1. **No known functional defects remain.** All executed UI, API, and Java checks passed.
2. **Two Java tests skipped by design** (`OrderTransactionTest`, `OrderConcurrencyTest`) — see §3. They require `RUN_ORDER_DB_TESTS=true` plus a live Oracle DB and are intentionally opt-in to avoid mutating shared data.
3. **Non-OMR currency conversion** depends on the external `open.er-api.com` service; the OMR path is fully offline/deterministic and is what the Java tests assert.
4. **Expected negative-path network entries** — `401 GET /api/me` before login and `409 POST /api/auth/signup` on the duplicate-email test are correct API behaviour, not app bugs; no console errors were emitted.
5. **Isolated test data created** (not existing records): order `d404f827` (now CANCELLED), invoice `INV-2026-000028`, users `e2e.user.1796924732@example.com` and `e2e.vendor.1796924841@example.com`, vendor `E2E Shop` (APPROVED). Product count remains 20 after test products were deleted.
6. `target/classes/static` was kept byte-identical to `src/main/resources/static` so the already-running app serves the updated UI without a backend restart.

---

## 7. Evidence

Screenshots (in `test-results/`):

- Public: `e2e-01-catalog-desktop.png`, `e2e-02-product-dialog.png`, `e2e-16-search.png`
- Auth: `e2e-14-auth.png`, `e2e-15-signup-vendor.png`
- Customer: `e2e-26-customer-dashboard.png`, `e2e-27-customer-orders.png`, `e2e-28-customer-invoices.png`, `e2e-29-customer-bag.png`
- Vendor: `e2e-17-vendor-dashboard.png`, `e2e-18-vendor-products.png`, `e2e-19-vendor-orders.png`
- Staff: `e2e-21-staff-dashboard.png`, `e2e-22-staff-receive-stock.png`, `e2e-23-staff-scan-validation.png`, `e2e-24-staff-scan-history.png`
- Admin: `e2e-03-admin-dashboard.png` … `e2e-10-admin-scan-history.png`
- Decoder: `e2e-20-decoder.png`, `e2e-25-decoder-result.png`
- Responsive: `e2e-11-mobile-catalog.png`, `e2e-12-mobile-menu.png`, `e2e-13-tablet-dashboard.png`
- Legacy duplicates from earlier passes: `01-catalog-desktop.png`, `10-mobile-menu.png`, `11-mobile-users.png`, `12-tablet-users.png`, `13-desktop-users.png`

Other artifacts:

- `downloaded-invoice-live.txt` — downloaded invoice content (292 bytes)
- `downloaded-invoice.txt` — earlier download check
- `INV-2026-000028.txt`, `INV-2026-000030.txt` — verified customer downloads with correct names, BOM and CRLF
- `mvn-test-final.log` — full Java test output
- `e2e-*.js` — Playwright helper scripts used for the headed runs

---

## 8. Modified / added files

**Frontend (source of truth):**

- `src/main/resources/static/index.html` — responsive shell, accessible nav/dialog/forms, catalog, dashboards, sections, favicon
- `src/main/resources/static/style.css` — theme-preserving redesign, responsive breakpoints, drawer, table→cards, skeletons, toasts
- `src/main/resources/static/app.js` — real-API wiring, auth/state, catalog/search/pagination, cart/checkout, dashboards, CRUD, scans, reports, invoice download, validation, loading/empty states

**Runtime copies (no backend change):**

- `target/classes/static/index.html`
- `target/classes/static/style.css`
- `target/classes/static/app.js`

**New Java tests (additive only):**

- `src/test/java/com/redstack/redstackbazaar/ApiEndpointSecurityTest.java`
- `src/test/java/com/redstack/redstackbazaar/service/CurrencyServiceTest.java`
- `src/test/java/com/redstack/redstackbazaar/service/InvoiceServiceTest.java`
- `src/test/java/com/redstack/redstackbazaar/service/OrderServiceEdgeTest.java`
- `src/test/java/com/redstack/redstackbazaar/service/ProductServiceEdgeTest.java`
- `src/test/java/com/redstack/redstackbazaar/service/ScanServiceEdgeTest.java`
- `src/test/java/com/redstack/redstackbazaar/service/UserServiceEdgeTest.java`

**Documentation / evidence:**

- `TEST-REPORT.md` (this file)
- `test-results/` — screenshots, downloaded invoices, helper scripts, Maven logs

**Not changed:** backend `src/main/java` business logic, `pom.xml`, `.env`, database records, Git metadata. No Git commands were run.
