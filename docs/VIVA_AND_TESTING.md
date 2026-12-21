# Viva Preparation & Test Checklist — StockPulse

## 3-Minute Live Demo Script
1. **Sign Up / Login** — Show Supabase Auth and automatic `Admin` badge on the first account.
2. **Dashboard** — Walk through the 4 KPI cards, low-stock warning banner, animated Donut chart, and Category Valuation bar chart.
3. **Products & Filtering** — Search by name/SKU, filter by `Low Stock` / `Out of Stock` / category, sort by `Lowest Qty`.
4. **Product Detail & Atomic Stock Out** — Open `Wireless Mouse M235`, perform `Stock Out` (`-3`, reason: `"Demo sale"`), show instant quantity change and new audit log entry.
5. **Barcode Scanner** — Scan a real barcode (or enter `8901234560011` manually on emulator) to jump straight to the product. Scan an unknown code to demonstrate pre-filled **Create Product**.
6. **Image Upload** — Add a new product and upload an image from Gallery → stored in Supabase Storage `product-images`.
7. **Low Stock Alerts → Purchase Order** — Open Alerts, go to Purchase Orders, tap **Mark Received** on `PO-2026-001` → show both `EL-1002` and `EL-1003` stock incremented automatically and logged as `PO Receive`.
8. **Export Reports** — From Products or More, export both **CSV** and **A4 PDF Valuation Report** and preview via Android share sheet.
9. **Realtime Demo (Bonus!)** — Edit a product's `quantity` in the Supabase Table Editor while the app is open on Dashboard/Products to show the live update without manually refreshing.

---

## Likely Viva Questions & Answers

**Q1: Why did you choose Supabase over Firebase?**
> Supabase provides a real relational **PostgreSQL** database with foreign keys, joins, constraints (`CHECK quantity >= 0`), reporting views, and **ACID transactions** (`FOR UPDATE` row locking). Inventory systems are inherently relational (products ↔ categories ↔ suppliers ↔ purchase orders ↔ movements), making SQL a stronger fit than a NoSQL document store.

**Q2: How do you prevent negative stock or race conditions when two users sell the same item at once?**
> Stock updates run inside a PostgreSQL RPC function (`adjust_stock`) that locks the target product row with `SELECT ... FOR UPDATE`, validates available quantity, updates `products.quantity`, and appends to `stock_movements` inside a single atomic transaction.

**Q3: Why is `stock_movements` separate from `products`?**
> `products.quantity` gives the fast current snapshot, while `stock_movements` is an **immutable append-only audit ledger** recording who changed stock, when, why, and the exact before/after values for accountability and reconciliation.

**Q4: How is your app secured if someone extracts the API key from the APK?**
> Only the public/publishable `anon` key is embedded in the app (never `service_role`). Every table in `public` has **Row Level Security (RLS)** enabled and `anon` grants revoked, so unauthenticated requests cannot read or modify any inventory data. Authenticated users are further restricted by role (`admin`, `manager`, `staff`).

**Q5: Why did you use OkHttp with Ktor?**
> Supabase Realtime relies on persistent WebSockets. Ktor's default `ktor-client-android` engine does not support WebSockets, whereas `ktor-client-okhttp` supports both HTTP/2 and WebSockets cleanly.

**Q6: How does the PDF report work without external paid libraries?**
> It uses Android's built-in `android.graphics.pdf.PdfDocument` API to paginate and draw formatted A4 tables and valuation summaries directly to cache storage, then shares them securely via `FileProvider`.

---

## Manual Testing Checklist

- [ ] Sign up with first email → Profile role is `Admin`.
- [ ] Sign out & sign in again → Session persists after app restart.
- [ ] Empty/invalid credentials show clear inline validation errors.
- [ ] Dashboard loads KPIs, Donut chart, Bar chart, and Recent Movements.
- [ ] Add product with image → Image uploads to `product-images` bucket and renders via Coil.
- [ ] Stock In (`+5`) updates count and adds `stock_in` row to History.
- [ ] Stock Out exceeding available stock fails cleanly with error message (no negative stock).
- [ ] Manual Adjustment sets exact counted quantity and logs delta.
- [ ] Search by SKU, name, or barcode filters immediately.
- [ ] Category & Supplier CRUD work and update dropdowns on Product form.
- [ ] Scanner finds `8901234560011` and offers "Create Product" for unknown codes.
- [ ] Receiving `PO-2026-001` changes status to `Received`, adds stock to `EL-1002` & `EL-1003`, and creates `po_receive` audit logs.
- [ ] CSV opens cleanly in Excel/Sheets; PDF opens cleanly with proper pagination and totals.
- [ ] Dark mode displays readable contrast on all screens.
- [ ] Sign in as a second (`Staff`) account → Verify Admin-only delete/archive buttons are hidden and RLS enforces permissions server-side.
