# System Architecture — StockPulse

StockPulse follows the **MVVM (Model–View–ViewModel)** architectural pattern recommended by Google for Jetpack Compose, paired with **Dagger Hilt** dependency injection and a **Repository Layer** backed by **Supabase**.

## High-Level Architecture Diagram

```mermaid
flowchart TD
    subgraph UI["Presentation Layer (Jetpack Compose + Material 3)"]
        Screens["Screens: Auth, Dashboard, Products,\nScanner, History, Categories, Suppliers, POs"]
        Charts["Custom Canvas Charts\n(Donut + Bar)"]
        Nav["AppNavHost\n(Auth Gate + Bottom Bar)"]
    end

    subgraph VM["State Management Layer"]
        ViewModels["Hilt ViewModels\n(StateFlow + Coroutines)"]
    end

    subgraph Data["Data Layer"]
        Repos["Repositories:\nAuth, Inventory, PurchaseOrder"]
        DTO["@Serializable Models / DTOs"]
        Util["CSV & PDF Exporters\n(FileProvider)"]
    end

    subgraph Cloud["Supabase Backend (Cloud)"]
        Auth["Supabase Auth (JWT)"]
        PG["PostgreSQL + PostgREST\n(RLS + RPCs + Views)"]
        RT["Supabase Realtime\n(WebSockets via OkHttp)"]
        Storage["Supabase Storage\n(product-images bucket)"]
    end

    Nav --> Screens
    Screens --> Charts
    Screens <--> ViewModels
    Screens --> Util
    ViewModels <--> Repos
    Repos --> DTO
    Repos <--> Auth
    Repos <--> PG
    Repos <--> RT
    Repos <--> Storage
```

## Atomic Stock Adjustment Flow (Concurrency Safety)

```mermaid
sequenceDiagram
    actor User
    participant App as ProductDetailScreen
    participant VM as ProductsViewModel
    participant Repo as InventoryRepository
    participant RPC as Postgres adjust_stock()
    participant RT as Supabase Realtime

    User->>App: Tap "Stock Out" (qty = 5, reason = "Sale")
    App->>VM: adjustStock(id, STOCK_OUT, 5, "Sale")
    VM->>Repo: rpc("adjust_stock", params)
    Repo->>RPC: BEGIN TRANSACTION
    RPC->>RPC: SELECT * FROM products WHERE id = ... FOR UPDATE
    RPC->>RPC: Validate qty >= 5
    RPC->>RPC: UPDATE products SET quantity = qty - 5
    RPC->>RPC: INSERT INTO stock_movements (audit row)
    RPC-->>Repo: COMMIT + JSON result
    RPC-->>RT: Broadcast row update
    RT-->>VM: Live refresh signal on other devices
    VM-->>App: Updated quantity & history
```

## Package Organization

| Package | Responsibility |
| --- | --- |
| `di` | Hilt `@SingletonComponent` module providing `SupabaseClient` (OkHttp engine) and `Json`. |
| `data.model` | `@Serializable` DTOs mapped 1:1 to PostgreSQL tables, enums, views, and RPC payloads. |
| `data.remote` | Reads `BuildConfig.SUPABASE_URL` & `SUPABASE_KEY` sourced from gitignored `local.properties`. |
| `data.repository` | Encapsulates Auth, PostgREST CRUD, RPC calls, Realtime subscriptions, and Storage uploads. |
| `util` | Indian Rupee currency formatting, date formatting, CSV writer, and A4 PDF report generator. |
| `ui.theme` | Material 3 Light & Dark color schemes and typography. |
| `ui.components` | Shared KPI cards, status pills, dialogs, empty/error states, and animated Canvas charts. |
| `ui.*` | Feature packages (`auth`, `dashboard`, `products`, `scanner`, `stock`, `manage`, `orders`). |

## Why Key Technical Choices Were Made
1. **Ktor OkHttp engine instead of `ktor-client-android`**: Supabase Realtime uses persistent WebSockets. `ktor-client-android` lacks WebSocket capability, so OkHttp prevents runtime crashes.
2. **Postgres RPC with `FOR UPDATE`**: Prevents lost updates if two staff members decrement stock for the same SKU simultaneously.
3. **KSP instead of `kapt`**: Compatible with AGP 9 built-in Kotlin and significantly faster annotation processing for Hilt.
4. **Native Compose `Canvas` charts**: Zero third-party version conflicts, full dark-mode support, and smooth entrance animations.
