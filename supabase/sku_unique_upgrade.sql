-- Run this once in Supabase Dashboard -> SQL Editor on an existing database
-- to enforce case-insensitive unique SKUs and prevent blank SKUs.

CREATE UNIQUE INDEX IF NOT EXISTS idx_products_sku_unique_ci
    ON public.products (LOWER(TRIM(sku)));

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_products_sku_not_blank'
    ) THEN
        ALTER TABLE public.products
            ADD CONSTRAINT chk_products_sku_not_blank
            CHECK (LENGTH(TRIM(sku)) > 0);
    END IF;
END
$$;
