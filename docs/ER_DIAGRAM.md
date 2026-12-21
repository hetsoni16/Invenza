# Database Design & ER Diagram — StockPulse

## Entity-Relationship Diagram

```mermaid
erDiagram
    AUTH_USERS ||--|| PROFILES : "1:1 trigger"
    PROFILES ||--o{ STOCK_MOVEMENTS : "performs"
    PROFILES ||--o{ PURCHASE_ORDERS : "creates / receives"
    CATEGORIES ||--o{ PRODUCTS : "classifies"
    SUPPLIERS ||--o{ PRODUCTS : "supplies"
    SUPPLIERS ||--o{ PURCHASE_ORDERS : "receives order"
    PRODUCTS ||--o{ STOCK_MOVEMENTS : "tracks"
    PURCHASE_ORDERS ||--|{ PURCHASE_ORDER_ITEMS : "contains"
    PRODUCTS ||--o{ PURCHASE_ORDER_ITEMS : "ordered as"

    PROFILES {
        uuid id PK
        text full_name
        text email
        user_role role "admin | manager | staff"
        timestamptz created_at
    }
    CATEGORIES {
        uuid id PK
        text name UK
        text description
        text color_hex
    }
    SUPPLIERS {
        uuid id PK
        text name
        text contact_name
        text email
        text phone
        text address
    }
    PRODUCTS {
        uuid id PK
        text sku UK
        text barcode UK
        text name
        uuid category_id FK
        uuid supplier_id FK
        text unit
        numeric cost_price
        numeric unit_price
        int quantity ">= 0"
        int reorder_level ">= 0"
        text location_bin
        text image_url
        bool is_active
    }
    STOCK_MOVEMENTS {
        uuid id PK
        uuid product_id FK
        movement_type movement_type "stock_in | stock_out | adjustment | po_receive"
        int quantity_delta
        int previous_qty
        int new_qty
        numeric unit_cost
        text reason
        uuid reference_id
        uuid performed_by FK
        timestamptz created_at
    }
    PURCHASE_ORDERS {
        uuid id PK
        text po_number UK
        uuid supplier_id FK
        po_status status "draft | ordered | received | cancelled"
        date expected_date
        numeric total_amount
        uuid created_by FK
        uuid received_by FK
        timestamptz received_at
    }
    PURCHASE_ORDER_ITEMS {
        uuid id PK
        uuid purchase_order_id FK
        uuid product_id FK
        int ordered_qty
        int received_qty
        numeric unit_cost
    }
```

## Reporting Views (`WITH (security_invoker = true)`)
- **`public.v_low_stock_products`** — Active products where `quantity <= reorder_level`, labeled `out_of_stock` or `low_stock`.
- **`public.v_category_valuation`** — Aggregates SKU count, total units, retail value, and cost value per category for the Dashboard bar chart.

## Row Level Security (RLS) Permission Matrix

All tables in `public` have RLS **enabled** and `anon` privileges **revoked**.

| Table | `SELECT` | `INSERT` | `UPDATE` | `DELETE` |
| --- | --- | --- | --- | --- |
| `profiles` | Authenticated | Trigger only | Own profile (role locked) or `admin` | Cascade from `auth.users` |
| `categories` | Authenticated | `admin`, `manager` | `admin`, `manager` | `admin` |
| `suppliers` | Authenticated | `admin`, `manager` | `admin`, `manager` | `admin` |
| `products` | Authenticated | `admin`, `manager` | All authenticated (for stock RPC) | `admin` |
| `stock_movements` | Authenticated | Authenticated (`performed_by = auth.uid()`) | Blocked (immutable audit log) | Blocked (immutable) |
| `purchase_orders` | Authenticated | `admin`, `manager` | `admin`, `manager` | `admin` |
| `purchase_order_items` | Authenticated | `admin`, `manager` | `admin`, `manager` | `admin` |

## Security Highlights to Mention in Viva
1. **No `service_role` key in client**: App only holds the publishable/anon key.
2. **No `user_metadata` in authorization**: Roles live in `public.profiles` and are queried via `private.current_user_role()` in a non-exposed schema.
3. **Anti-self-escalation**: Staff cannot update their own `role` column (`WITH CHECK role = current_user_role()`).
4. **Immutable audit log**: `stock_movements` has no `UPDATE` or `DELETE` policy, ensuring tamper-evident inventory history.
5. **Security-invoker views**: PostgreSQL 15+ views execute with the caller's permissions so RLS is never bypassed.
