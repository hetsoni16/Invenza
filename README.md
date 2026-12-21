# StockPulse — Inventory Management System (Kotlin + Supabase)

A modern Android **Inventory Management System** built as a final-year college project using **Kotlin**, **Jetpack Compose (Material 3)**, **Hilt**, **MVVM**, **CameraX + ML Kit**, and **Supabase** (PostgreSQL, Auth, Realtime, Storage, RLS, and atomic RPCs).

---

## Key Features

| Module | What It Does |
| --- | --- |
| **Authentication & RBAC** | Email/password sign-up & sign-in via Supabase Auth. Roles: `Admin`, `Manager`, `Staff` (first registered user automatically becomes `Admin`). |
| **Dashboard & Analytics** | Live KPI cards (Total SKUs, Inventory Value, Low/Out Stock, Open POs), animated Stock Health Donut Chart & Category Valuation Bar Chart (native Compose `Canvas`). |
| **Products CRUD + Images** | Add/edit/archive products with SKU, barcode, pricing, reorder level, bin location, category, supplier, and photo upload to Supabase Storage. |
| **Atomic Stock Operations** | Stock In, Stock Out, and Manual Count Adjustment executed via PostgreSQL RPC (`adjust_stock`) with `FOR UPDATE` row locking to prevent race conditions. |
| **Audit Log (Stock History)** | Immutable movement log tracking quantity before/after, delta, timestamp, reason, and user. |
| **Barcode / QR Scanner** | CameraX + ML Kit live scanning with manual barcode fallback (ideal for emulators during viva). |
| **Low-Stock Alerts** | Dedicated screen listing items below or equal to `reorder_level` with one-tap PO creation. |
| **Purchase Orders (POs)** | Create multi-item POs for suppliers and atomically **Mark Received** via RPC (`receive_purchase_order`) to increment stock and record audit movements. |
| **Categories & Suppliers** | Color-coded categories and vendor directory with full role-based CRUD. |
| **Realtime Sync** | Subscribes to Supabase Realtime `products` changes over Ktor OkHttp WebSockets. |
| **CSV & PDF Exports** | Generates Excel-ready CSV files and formatted A4 PDF valuation reports using Android `PdfDocument` + `FileProvider` share sheet. |

---

## Quick Setup (5 Minutes)

### 1. Configure Supabase Database
1. Open your project in the [Supabase Dashboard](https://supabase.com/dashboard).
2. Go to **SQL Editor** → **New Query**.
3. Copy and run [supabase/schema.sql](supabase/schema.sql).
4. *(Optional demo data)* Run [supabase/seed.sql](supabase/seed.sql).
5. *(Recommended for college demo)* Under **Authentication → Providers → Email**, you can disable **Confirm email** temporarily so newly signed-up accounts log in instantly.

### 2. Add Your Supabase Keys to Android
1. Open `local.properties` in the project root (gitignored).
2. Fill in your **Project URL** and **publishable / anon key** from **Supabase Dashboard → Project Settings → API**:
   ```properties
   SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
   SUPABASE_KEY=YOUR_PUBLISHABLE_OR_ANON_KEY
   ```
   > **Security Warning:** Never place your `service_role` or secret key inside the Android app.

### 3. Open & Run in Android Studio
1. Open `d:\InventoryManagement` in **Android Studio**.
2. Let Gradle sync (uses Gradle 9.2.1, AGP 9.0.1, Built-in Kotlin, KSP, and Hilt).
3. Run on an Android device or emulator (`minSdk 26`).
4. Sign up — the **first account automatically receives the `Admin` role**.

---

## Project Documentation (For Final-Year Report & Viva)
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — Clean MVVM architecture, layer responsibilities & data flow diagrams
- [docs/ER_DIAGRAM.md](docs/ER_DIAGRAM.md) — Database ER diagram, table dictionary & RLS security matrix
- [docs/VIVA_AND_TESTING.md](docs/VIVA_AND_TESTING.md) — Live demo script, likely viva Q&A, and manual test checklist

---

## Tech Stack
- **Language:** Kotlin (with Coroutines & `StateFlow`)
- **UI:** Jetpack Compose, Material 3, Custom Compose Canvas Charts, Dark/Light Theme
- **DI:** Dagger Hilt (via KSP — no `kapt`)
- **Navigation:** Navigation Compose
- **Backend:** Supabase (`auth-kt`, `postgrest-kt`, `realtime-kt`, `storage-kt` v3.1.4)
- **Networking:** Ktor 3 + OkHttp Engine (for WebSocket Realtime support)
- **Serialization:** `kotlinx.serialization`
- **Images:** Coil 3 (`coil-network-okhttp`)
- **Scanning:** CameraX + Google ML Kit Barcode Scanning
- **Exports:** Android `PdfDocument` API + RFC-4180 CSV via `FileProvider`
