-- ============================================================================
-- StockPulse - Inventory Management System
-- Supabase PostgreSQL Schema, RLS Policies, Triggers, Views, RPCs & Storage
-- ============================================================================
-- Run this entire script inside the Supabase Dashboard -> SQL Editor.
-- Safe to review section by section before executing.
-- ============================================================================

-- 1. Extensions
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 2. Custom Types (Enums)
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'user_role') THEN
        CREATE TYPE public.user_role AS ENUM ('admin', 'manager', 'staff');
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'movement_type') THEN
        CREATE TYPE public.movement_type AS ENUM ('stock_in', 'stock_out', 'adjustment', 'po_receive');
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'po_status') THEN
        CREATE TYPE public.po_status AS ENUM ('draft', 'ordered', 'received', 'cancelled');
    END IF;
END
$$;

-- 3. Core Tables

-- 3.1 Profiles (linked 1:1 with auth.users)
CREATE TABLE IF NOT EXISTS public.profiles (
    id          UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    full_name   TEXT NOT NULL DEFAULT '',
    email       TEXT NOT NULL DEFAULT '',
    role        public.user_role NOT NULL DEFAULT 'staff',
    phone       TEXT,
    avatar_url  TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3.2 Categories
CREATE TABLE IF NOT EXISTS public.categories (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        TEXT NOT NULL UNIQUE,
    description TEXT,
    color_hex   TEXT NOT NULL DEFAULT '#4F46E5',
    created_by  UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3.3 Suppliers
CREATE TABLE IF NOT EXISTS public.suppliers (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name         TEXT NOT NULL,
    contact_name TEXT,
    email        TEXT,
    phone        TEXT,
    address      TEXT,
    notes        TEXT,
    created_by   UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3.4 Products
CREATE TABLE IF NOT EXISTS public.products (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sku            TEXT NOT NULL UNIQUE CHECK (LENGTH(TRIM(sku)) > 0),
    barcode        TEXT UNIQUE,
    name           TEXT NOT NULL,
    description    TEXT,
    category_id    UUID REFERENCES public.categories(id) ON DELETE SET NULL,
    supplier_id    UUID REFERENCES public.suppliers(id) ON DELETE SET NULL,
    unit           TEXT NOT NULL DEFAULT 'pcs',
    cost_price     NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (cost_price >= 0),
    unit_price     NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (unit_price >= 0),
    quantity       INTEGER NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    reorder_level  INTEGER NOT NULL DEFAULT 10 CHECK (reorder_level >= 0),
    location_bin   TEXT,
    image_url      TEXT,
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_by     UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3.5 Stock Movements (Immutable Audit Log)
CREATE TABLE IF NOT EXISTS public.stock_movements (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id     UUID NOT NULL REFERENCES public.products(id) ON DELETE CASCADE,
    movement_type  public.movement_type NOT NULL,
    quantity_delta INTEGER NOT NULL,
    previous_qty   INTEGER NOT NULL CHECK (previous_qty >= 0),
    new_qty        INTEGER NOT NULL CHECK (new_qty >= 0),
    unit_cost      NUMERIC(12, 2),
    reason         TEXT NOT NULL DEFAULT '',
    reference_id   UUID,
    performed_by   UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3.6 Purchase Orders
CREATE TABLE IF NOT EXISTS public.purchase_orders (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    po_number     TEXT NOT NULL UNIQUE,
    supplier_id   UUID NOT NULL REFERENCES public.suppliers(id) ON DELETE RESTRICT,
    status        public.po_status NOT NULL DEFAULT 'draft',
    expected_date DATE,
    total_amount  NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (total_amount >= 0),
    notes         TEXT,
    created_by    UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    received_by   UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    received_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3.7 Purchase Order Line Items
CREATE TABLE IF NOT EXISTS public.purchase_order_items (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    purchase_order_id UUID NOT NULL REFERENCES public.purchase_orders(id) ON DELETE CASCADE,
    product_id        UUID NOT NULL REFERENCES public.products(id) ON DELETE RESTRICT,
    ordered_qty       INTEGER NOT NULL CHECK (ordered_qty > 0),
    received_qty      INTEGER NOT NULL DEFAULT 0 CHECK (received_qty >= 0),
    unit_cost         NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (unit_cost >= 0),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 4. Indexes for Fast Queries & RLS Lookups
CREATE INDEX IF NOT EXISTS idx_products_category_id   ON public.products(category_id);
CREATE INDEX IF NOT EXISTS idx_products_supplier_id   ON public.products(supplier_id);
CREATE INDEX IF NOT EXISTS idx_products_active_qty    ON public.products(is_active, quantity);
CREATE UNIQUE INDEX IF NOT EXISTS idx_products_sku_unique_ci ON public.products(LOWER(TRIM(sku)));
CREATE INDEX IF NOT EXISTS idx_products_barcode       ON public.products(barcode) WHERE barcode IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_products_name_lower    ON public.products(LOWER(name));

CREATE INDEX IF NOT EXISTS idx_movements_product_id   ON public.stock_movements(product_id);
CREATE INDEX IF NOT EXISTS idx_movements_performed_by ON public.stock_movements(performed_by);
CREATE INDEX IF NOT EXISTS idx_movements_created_at   ON public.stock_movements(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_movements_type         ON public.stock_movements(movement_type);

CREATE INDEX IF NOT EXISTS idx_po_supplier_id         ON public.purchase_orders(supplier_id);
CREATE INDEX IF NOT EXISTS idx_po_status              ON public.purchase_orders(status);
CREATE INDEX IF NOT EXISTS idx_po_created_at          ON public.purchase_orders(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_po_items_po_id         ON public.purchase_order_items(purchase_order_id);
CREATE INDEX IF NOT EXISTS idx_po_items_product_id    ON public.purchase_order_items(product_id);

-- 5. Updated-At Trigger Function
CREATE OR REPLACE FUNCTION public.handle_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_profiles_updated_at ON public.profiles;
CREATE TRIGGER trg_profiles_updated_at
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW EXECUTE FUNCTION public.handle_updated_at();

DROP TRIGGER IF EXISTS trg_categories_updated_at ON public.categories;
CREATE TRIGGER trg_categories_updated_at
    BEFORE UPDATE ON public.categories
    FOR EACH ROW EXECUTE FUNCTION public.handle_updated_at();

DROP TRIGGER IF EXISTS trg_suppliers_updated_at ON public.suppliers;
CREATE TRIGGER trg_suppliers_updated_at
    BEFORE UPDATE ON public.suppliers
    FOR EACH ROW EXECUTE FUNCTION public.handle_updated_at();

DROP TRIGGER IF EXISTS trg_products_updated_at ON public.products;
CREATE TRIGGER trg_products_updated_at
    BEFORE UPDATE ON public.products
    FOR EACH ROW EXECUTE FUNCTION public.handle_updated_at();

DROP TRIGGER IF EXISTS trg_po_updated_at ON public.purchase_orders;
CREATE TRIGGER trg_po_updated_at
    BEFORE UPDATE ON public.purchase_orders
    FOR EACH ROW EXECUTE FUNCTION public.handle_updated_at();

-- 6. Auto-Create Profile on Auth Sign-Up
-- Note: For authorization, NEVER trust user_metadata; new users always start
-- as 'staff'. An existing admin promotes users via SQL or app_metadata.
-- First user ever registered is promoted to 'admin' for easy college demo setup.
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    user_count INTEGER;
    assigned_role public.user_role := 'staff';
BEGIN
    SELECT COUNT(*) INTO user_count FROM public.profiles;
    IF user_count = 0 THEN
        assigned_role := 'admin';
    END IF;

    INSERT INTO public.profiles (id, full_name, email, role)
    VALUES (
        NEW.id,
        COALESCE(NEW.raw_user_meta_data ->> 'full_name', split_part(NEW.email, '@', 1)),
        COALESCE(NEW.email, ''),
        assigned_role
    );
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_user();

-- Keep non-exposed schema for helper functions used in RLS (defense in depth)
CREATE SCHEMA IF NOT EXISTS private;
REVOKE ALL ON SCHEMA private FROM PUBLIC;
GRANT USAGE ON SCHEMA private TO authenticated;

-- Helper: returns current authenticated user's role from public.profiles
CREATE OR REPLACE FUNCTION private.current_user_role()
RETURNS public.user_role
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = ''
AS $$
    SELECT role FROM public.profiles WHERE id = (SELECT auth.uid());
$$;

REVOKE ALL ON FUNCTION private.current_user_role() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION private.current_user_role() TO authenticated;

-- 7. Security-Invoker Reporting Views (Postgres 15+ respects RLS!)
CREATE OR REPLACE VIEW public.v_low_stock_products
WITH (security_invoker = true)
AS
SELECT
    p.id,
    p.sku,
    p.barcode,
    p.name,
    p.quantity,
    p.reorder_level,
    p.unit,
    p.unit_price,
    p.cost_price,
    p.image_url,
    c.name AS category_name,
    s.name AS supplier_name,
    CASE
        WHEN p.quantity = 0 THEN 'out_of_stock'
        ELSE 'low_stock'
    END AS stock_status
FROM public.products p
LEFT JOIN public.categories c ON c.id = p.category_id
LEFT JOIN public.suppliers  s ON s.id = p.supplier_id
WHERE p.is_active = TRUE
  AND p.quantity <= p.reorder_level
ORDER BY p.quantity ASC, p.name ASC;

CREATE OR REPLACE VIEW public.v_category_valuation
WITH (security_invoker = true)
AS
SELECT
    COALESCE(c.id::TEXT, 'uncategorized') AS category_key,
    COALESCE(c.name, 'Uncategorized')     AS category_name,
    COALESCE(c.color_hex, '#64748B')      AS color_hex,
    COUNT(p.id)::INTEGER                  AS product_count,
    COALESCE(SUM(p.quantity), 0)::INTEGER AS total_units,
    COALESCE(SUM(p.quantity * p.unit_price), 0)::NUMERIC(14, 2) AS retail_value,
    COALESCE(SUM(p.quantity * p.cost_price), 0)::NUMERIC(14, 2) AS cost_value
FROM public.products p
LEFT JOIN public.categories c ON c.id = p.category_id
WHERE p.is_active = TRUE
GROUP BY c.id, c.name, c.color_hex
ORDER BY retail_value DESC;

-- 8. Atomic RPC Functions (Concurrency-Safe with Row Locking)

-- 8.1 Adjust stock atomically (Stock In / Stock Out / Manual Adjustment)
CREATE OR REPLACE FUNCTION public.adjust_stock(
    p_product_id UUID,
    p_type       public.movement_type,
    p_quantity   INTEGER,
    p_reason     TEXT DEFAULT ''
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $$
DECLARE
    v_user_id  UUID := auth.uid();
    v_product  public.products%ROWTYPE;
    v_delta    INTEGER;
    v_new_qty  INTEGER;
    v_mov_id   UUID;
BEGIN
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Authentication required';
    END IF;

    IF p_quantity < 0 THEN
        RAISE EXCEPTION 'Quantity must be zero or positive';
    END IF;

    -- Lock row to avoid race conditions between concurrent users
    SELECT * INTO v_product
    FROM public.products
    WHERE id = p_product_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Product not found';
    END IF;

    IF p_type = 'stock_in' OR p_type = 'po_receive' THEN
        IF p_quantity <= 0 THEN
            RAISE EXCEPTION 'Stock-in quantity must be greater than zero';
        END IF;
        v_delta := p_quantity;
        v_new_qty := v_product.quantity + p_quantity;
    ELSIF p_type = 'stock_out' THEN
        IF p_quantity <= 0 THEN
            RAISE EXCEPTION 'Stock-out quantity must be greater than zero';
        END IF;
        IF v_product.quantity < p_quantity THEN
            RAISE EXCEPTION 'Insufficient stock. Available: %, Requested: %', v_product.quantity, p_quantity;
        END IF;
        v_delta := -p_quantity;
        v_new_qty := v_product.quantity - p_quantity;
    ELSIF p_type = 'adjustment' THEN
        -- For adjustment, p_quantity is the NEW counted stock level
        v_delta := p_quantity - v_product.quantity;
        v_new_qty := p_quantity;
    ELSE
        RAISE EXCEPTION 'Unsupported movement type';
    END IF;

    UPDATE public.products
    SET quantity = v_new_qty,
        updated_at = NOW()
    WHERE id = p_product_id;

    INSERT INTO public.stock_movements (
        product_id, movement_type, quantity_delta, previous_qty, new_qty,
        unit_cost, reason, performed_by
    ) VALUES (
        p_product_id, p_type, v_delta, v_product.quantity, v_new_qty,
        v_product.cost_price, COALESCE(p_reason, ''), v_user_id
    )
    RETURNING id INTO v_mov_id;

    RETURN jsonb_build_object(
        'movement_id', v_mov_id,
        'product_id', p_product_id,
        'previous_qty', v_product.quantity,
        'new_qty', v_new_qty,
        'quantity_delta', v_delta
    );
END;
$$;

-- 8.2 Receive a Purchase Order atomically
CREATE OR REPLACE FUNCTION public.receive_purchase_order(p_po_id UUID)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $$
DECLARE
    v_user_id UUID := auth.uid();
    v_po      public.purchase_orders%ROWTYPE;
    v_item    RECORD;
    v_prod    public.products%ROWTYPE;
    v_count   INTEGER := 0;
BEGIN
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Authentication required';
    END IF;

    IF private.current_user_role() NOT IN ('admin', 'manager') THEN
        RAISE EXCEPTION 'Only managers or admins can receive purchase orders';
    END IF;

    SELECT * INTO v_po
    FROM public.purchase_orders
    WHERE id = p_po_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Purchase order not found';
    END IF;

    IF v_po.status = 'received' THEN
        RAISE EXCEPTION 'Purchase order is already received';
    END IF;

    IF v_po.status = 'cancelled' THEN
        RAISE EXCEPTION 'Cannot receive a cancelled purchase order';
    END IF;

    FOR v_item IN
        SELECT * FROM public.purchase_order_items WHERE purchase_order_id = p_po_id
    LOOP
        SELECT * INTO v_prod
        FROM public.products
        WHERE id = v_item.product_id
        FOR UPDATE;

        UPDATE public.products
        SET quantity = v_prod.quantity + v_item.ordered_qty,
            updated_at = NOW()
        WHERE id = v_item.product_id;

        UPDATE public.purchase_order_items
        SET received_qty = v_item.ordered_qty
        WHERE id = v_item.id;

        INSERT INTO public.stock_movements (
            product_id, movement_type, quantity_delta, previous_qty, new_qty,
            unit_cost, reason, reference_id, performed_by
        ) VALUES (
            v_item.product_id,
            'po_receive',
            v_item.ordered_qty,
            v_prod.quantity,
            v_prod.quantity + v_item.ordered_qty,
            v_item.unit_cost,
            'Received via ' || v_po.po_number,
            p_po_id,
            v_user_id
        );

        v_count := v_count + 1;
    END LOOP;

    UPDATE public.purchase_orders
    SET status = 'received',
        received_by = v_user_id,
        received_at = NOW(),
        updated_at = NOW()
    WHERE id = p_po_id;

    RETURN jsonb_build_object(
        'po_id', p_po_id,
        'po_number', v_po.po_number,
        'items_received', v_count
    );
END;
$$;

-- 9. Explicit Grants for Supabase Data API
GRANT USAGE ON SCHEMA public TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON
    public.categories,
    public.suppliers,
    public.products,
    public.purchase_orders,
    public.purchase_order_items
TO authenticated;
GRANT SELECT, UPDATE ON public.profiles TO authenticated;
GRANT SELECT, INSERT ON public.stock_movements TO authenticated;
GRANT SELECT ON public.v_low_stock_products, public.v_category_valuation TO authenticated;
GRANT EXECUTE ON FUNCTION public.adjust_stock(UUID, public.movement_type, INTEGER, TEXT) TO authenticated;
GRANT EXECUTE ON FUNCTION public.receive_purchase_order(UUID) TO authenticated;

-- Ensure anon cannot access inventory tables
REVOKE ALL ON
    public.profiles,
    public.categories,
    public.suppliers,
    public.products,
    public.stock_movements,
    public.purchase_orders,
    public.purchase_order_items
FROM anon;

-- 10. Row Level Security (RLS) Policies
ALTER TABLE public.profiles             ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.categories           ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.suppliers            ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.products             ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.stock_movements      ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.purchase_orders      ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.purchase_order_items ENABLE ROW LEVEL SECURITY;

-- Profiles: authenticated users see team directory; update only their own profile (or admin updates any)
CREATE POLICY "profiles_select_authenticated"
    ON public.profiles FOR SELECT
    TO authenticated
    USING (true);

CREATE POLICY "profiles_update_own"
    ON public.profiles FOR UPDATE
    TO authenticated
    USING ((SELECT auth.uid()) = id)
    WITH CHECK (
        (SELECT auth.uid()) = id
        AND role = (SELECT private.current_user_role())
    );

CREATE POLICY "profiles_update_admin"
    ON public.profiles FOR UPDATE
    TO authenticated
    USING ((SELECT private.current_user_role()) = 'admin')
    WITH CHECK ((SELECT private.current_user_role()) = 'admin');

-- Categories: all authenticated can read; admin/manager can manage
CREATE POLICY "categories_select"
    ON public.categories FOR SELECT
    TO authenticated
    USING (true);

CREATE POLICY "categories_insert"
    ON public.categories FOR INSERT
    TO authenticated
    WITH CHECK ((SELECT private.current_user_role()) IN ('admin', 'manager'));

CREATE POLICY "categories_update"
    ON public.categories FOR UPDATE
    TO authenticated
    USING ((SELECT private.current_user_role()) IN ('admin', 'manager'))
    WITH CHECK ((SELECT private.current_user_role()) IN ('admin', 'manager'));

CREATE POLICY "categories_delete"
    ON public.categories FOR DELETE
    TO authenticated
    USING ((SELECT private.current_user_role()) = 'admin');

-- Suppliers: all authenticated can read; admin/manager can manage
CREATE POLICY "suppliers_select"
    ON public.suppliers FOR SELECT
    TO authenticated
    USING (true);

CREATE POLICY "suppliers_insert"
    ON public.suppliers FOR INSERT
    TO authenticated
    WITH CHECK ((SELECT private.current_user_role()) IN ('admin', 'manager'));

CREATE POLICY "suppliers_update"
    ON public.suppliers FOR UPDATE
    TO authenticated
    USING ((SELECT private.current_user_role()) IN ('admin', 'manager'))
    WITH CHECK ((SELECT private.current_user_role()) IN ('admin', 'manager'));

CREATE POLICY "suppliers_delete"
    ON public.suppliers FOR DELETE
    TO authenticated
    USING ((SELECT private.current_user_role()) = 'admin');

-- Products: all authenticated can read & update quantity via RPC;
-- admin/manager create & edit details; only admin deletes
CREATE POLICY "products_select"
    ON public.products FOR SELECT
    TO authenticated
    USING (true);

CREATE POLICY "products_insert"
    ON public.products FOR INSERT
    TO authenticated
    WITH CHECK ((SELECT private.current_user_role()) IN ('admin', 'manager'));

CREATE POLICY "products_update"
    ON public.products FOR UPDATE
    TO authenticated
    USING ((SELECT private.current_user_role()) IN ('admin', 'manager', 'staff'))
    WITH CHECK ((SELECT private.current_user_role()) IN ('admin', 'manager', 'staff'));

CREATE POLICY "products_delete"
    ON public.products FOR DELETE
    TO authenticated
    USING ((SELECT private.current_user_role()) = 'admin');

-- Stock Movements: immutable append-only audit log
CREATE POLICY "movements_select"
    ON public.stock_movements FOR SELECT
    TO authenticated
    USING (true);

CREATE POLICY "movements_insert"
    ON public.stock_movements FOR INSERT
    TO authenticated
    WITH CHECK ((SELECT auth.uid()) = performed_by);

-- Purchase Orders: all authenticated read; admin/manager create & update; admin deletes
CREATE POLICY "po_select"
    ON public.purchase_orders FOR SELECT
    TO authenticated
    USING (true);

CREATE POLICY "po_insert"
    ON public.purchase_orders FOR INSERT
    TO authenticated
    WITH CHECK ((SELECT private.current_user_role()) IN ('admin', 'manager'));

CREATE POLICY "po_update"
    ON public.purchase_orders FOR UPDATE
    TO authenticated
    USING ((SELECT private.current_user_role()) IN ('admin', 'manager'))
    WITH CHECK ((SELECT private.current_user_role()) IN ('admin', 'manager'));

CREATE POLICY "po_delete"
    ON public.purchase_orders FOR DELETE
    TO authenticated
    USING ((SELECT private.current_user_role()) = 'admin');

-- Purchase Order Items
CREATE POLICY "po_items_select"
    ON public.purchase_order_items FOR SELECT
    TO authenticated
    USING (true);

CREATE POLICY "po_items_insert"
    ON public.purchase_order_items FOR INSERT
    TO authenticated
    WITH CHECK ((SELECT private.current_user_role()) IN ('admin', 'manager'));

CREATE POLICY "po_items_update"
    ON public.purchase_order_items FOR UPDATE
    TO authenticated
    USING ((SELECT private.current_user_role()) IN ('admin', 'manager'))
    WITH CHECK ((SELECT private.current_user_role()) IN ('admin', 'manager'));

CREATE POLICY "po_items_delete"
    ON public.purchase_order_items FOR DELETE
    TO authenticated
    USING ((SELECT private.current_user_role()) = 'admin');

-- 11. Realtime Publication
-- Allows Android clients to receive live updates when stock changes on another device
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_publication_tables
        WHERE pubname = 'supabase_realtime' AND schemaname = 'public' AND tablename = 'products'
    ) THEN
        ALTER PUBLICATION supabase_realtime ADD TABLE public.products;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM pg_publication_tables
        WHERE pubname = 'supabase_realtime' AND schemaname = 'public' AND tablename = 'stock_movements'
    ) THEN
        ALTER PUBLICATION supabase_realtime ADD TABLE public.stock_movements;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM pg_publication_tables
        WHERE pubname = 'supabase_realtime' AND schemaname = 'public' AND tablename = 'purchase_orders'
    ) THEN
        ALTER PUBLICATION supabase_realtime ADD TABLE public.purchase_orders;
    END IF;
END
$$;

-- 12. Storage Bucket & Policies for Product Images
INSERT INTO storage.buckets (id, name, public)
VALUES ('product-images', 'product-images', true)
ON CONFLICT (id) DO NOTHING;

-- Upsert requires INSERT + SELECT + UPDATE policies
DROP POLICY IF EXISTS "product_images_select" ON storage.objects;
CREATE POLICY "product_images_select"
    ON storage.objects FOR SELECT
    TO public
    USING (bucket_id = 'product-images');

DROP POLICY IF EXISTS "product_images_insert" ON storage.objects;
CREATE POLICY "product_images_insert"
    ON storage.objects FOR INSERT
    TO authenticated
    WITH CHECK (bucket_id = 'product-images');

DROP POLICY IF EXISTS "product_images_update" ON storage.objects;
CREATE POLICY "product_images_update"
    ON storage.objects FOR UPDATE
    TO authenticated
    USING (bucket_id = 'product-images')
    WITH CHECK (bucket_id = 'product-images');

DROP POLICY IF EXISTS "product_images_delete" ON storage.objects;
CREATE POLICY "product_images_delete"
    ON storage.objects FOR DELETE
    TO authenticated
    USING (
        bucket_id = 'product-images'
        AND (SELECT private.current_user_role()) IN ('admin', 'manager')
    );
