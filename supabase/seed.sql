-- ============================================================================
-- StockPulse - Sample Seed Data for Final-Year Demo
-- Run AFTER schema.sql in Supabase Dashboard -> SQL Editor.
-- ============================================================================

-- 1. Categories
INSERT INTO public.categories (name, description, color_hex) VALUES
    ('Electronics',    'Laptops, peripherals, cables, and smart devices', '#4F46E5'),
    ('Office Supplies','Stationery, paper, markers, and desk essentials', '#0D9488'),
    ('Packaging',      'Boxes, tape, bubble wrap, and shipping labels',   '#F59E0B'),
    ('Networking',     'Routers, switches, Ethernet cables, and racks',   '#EC4899'),
    ('Hardware Tools', 'Screwdrivers, drills, testers, and fasteners',    '#8B5CF6')
ON CONFLICT (name) DO NOTHING;

-- 2. Suppliers
INSERT INTO public.suppliers (name, contact_name, email, phone, address, notes) VALUES
    ('Apex Tech Distributors',  'Rohan Mehta',   'orders@apextech.example',     '+91 98200 11223', 'Andheri East, Mumbai, MH',      'Net-30 credit, fast dispatch'),
    ('Metro Office Mart',       'Priya Sharma',  'sales@metrooffice.example',   '+91 98111 44556', 'Connaught Place, New Delhi',    'Bulk stationery discounts'),
    ('PackRight Solutions',     'Karan Patel',   'supply@packright.example',    '+91 98790 77889', 'SG Highway, Ahmedabad, GJ',     'Minimum order 50 boxes'),
    ('NetWave Systems',         'Ananya Nair',   'b2b@netwave.example',         '+91 98450 33445', 'Indiranagar, Bengaluru, KA',    'Authorized router reseller'),
    ('PrimeTool Industrial',    'Vikram Rao',    'support@primetool.example',   '+91 98490 66778', 'Hitech City, Hyderabad, TS',    '2-year warranty on tools');

-- 3. Products (mix of In Stock, Low Stock, and Out of Stock for rich demo!)
WITH
    cat_elec AS (SELECT id FROM public.categories WHERE name = 'Electronics' LIMIT 1),
    cat_off  AS (SELECT id FROM public.categories WHERE name = 'Office Supplies' LIMIT 1),
    cat_pack AS (SELECT id FROM public.categories WHERE name = 'Packaging' LIMIT 1),
    cat_net  AS (SELECT id FROM public.categories WHERE name = 'Networking' LIMIT 1),
    cat_tool AS (SELECT id FROM public.categories WHERE name = 'Hardware Tools' LIMIT 1),
    sup_apex AS (SELECT id FROM public.suppliers WHERE name = 'Apex Tech Distributors' LIMIT 1),
    sup_met  AS (SELECT id FROM public.suppliers WHERE name = 'Metro Office Mart' LIMIT 1),
    sup_pack AS (SELECT id FROM public.suppliers WHERE name = 'PackRight Solutions' LIMIT 1),
    sup_net  AS (SELECT id FROM public.suppliers WHERE name = 'NetWave Systems' LIMIT 1),
    sup_tool AS (SELECT id FROM public.suppliers WHERE name = 'PrimeTool Industrial' LIMIT 1)
INSERT INTO public.products (sku, barcode, name, description, category_id, supplier_id, unit, cost_price, unit_price, quantity, reorder_level, location_bin)
VALUES
    ('EL-1001', '8901234560011', 'Wireless Mouse M235',       'Ergonomic 2.4GHz optical wireless mouse',          (SELECT id FROM cat_elec), (SELECT id FROM sup_apex), 'pcs',  420.00,   699.00, 48, 12, 'A-01'),
    ('EL-1002', '8901234560028', 'Mechanical Keyboard K84',   'RGB tactile mechanical keyboard (USB-C)',          (SELECT id FROM cat_elec), (SELECT id FROM sup_apex), 'pcs', 2100.00,  3299.00,  7, 10, 'A-02'),
    ('EL-1003', '8901234560035', 'USB-C 7-in-1 Hub',          'HDMI 4K, 3x USB 3.0, SD & PD charging hub',        (SELECT id FROM cat_elec), (SELECT id FROM sup_apex), 'pcs', 1150.00,  1899.00,  0,  8, 'A-03'),
    ('EL-1004', '8901234560042', '27" IPS Monitor',           'Full HD 100Hz borderless office monitor',          (SELECT id FROM cat_elec), (SELECT id FROM sup_apex), 'pcs', 8900.00, 12499.00, 14,  5, 'A-04'),
    ('OF-2001', '8901234560059', 'A4 Copier Paper (500 sh)',  '75 GSM bright white multi-purpose paper ream',     (SELECT id FROM cat_off),  (SELECT id FROM sup_met),  'ream', 210.00,   320.00, 85, 25, 'B-01'),
    ('OF-2002', '8901234560066', 'Whiteboard Marker Set',     'Pack of 4 low-odor chisel tip markers',            (SELECT id FROM cat_off),  (SELECT id FROM sup_met),  'set',   95.00,   160.00,  6, 15, 'B-02'),
    ('OF-2003', '8901234560073', 'Ballpoint Pens (Box/50)',   'Blue quick-dry gel-ink ballpoint pens',            (SELECT id FROM cat_off),  (SELECT id FROM sup_met),  'box',  180.00,   299.00, 32, 10, 'B-03'),
    ('PK-3001', '8901234560080', 'Corrugated Box 12x10x8',    '3-ply kraft cardboard shipping carton',            (SELECT id FROM cat_pack), (SELECT id FROM sup_pack), 'pcs',   28.00,    49.00, 180, 50, 'C-01'),
    ('PK-3002', '8901234560097', 'Bubble Wrap Roll (50m)',    '10mm protective air-cushion packaging roll',       (SELECT id FROM cat_pack), (SELECT id FROM sup_pack), 'roll', 380.00,   599.00,  4,  8, 'C-02'),
    ('PK-3003', '8901234560103', 'Thermal Shipping Labels',   '4x6 inch roll of 500 waterproof labels',           (SELECT id FROM cat_pack), (SELECT id FROM sup_pack), 'roll', 240.00,   399.00,  0, 10, 'C-03'),
    ('NW-4001', '8901234560110', 'Dual-Band Wi-Fi 6 Router',  'AX1800 gigabit mesh-ready wireless router',        (SELECT id FROM cat_net),  (SELECT id FROM sup_net),  'pcs', 2450.00,  3799.00, 16,  6, 'D-01'),
    ('NW-4002', '8901234560127', 'Cat6 Patch Cable (5m)',     'Shielded gigabit Ethernet RJ45 cable',             (SELECT id FROM cat_net),  (SELECT id FROM sup_net),  'pcs',  140.00,   260.00, 62, 20, 'D-02'),
    ('NW-4003', '8901234560134', '8-Port Gigabit Switch',     'Unmanaged metal-body desktop network switch',      (SELECT id FROM cat_net),  (SELECT id FROM sup_net),  'pcs', 1200.00,  1850.00,  5,  6, 'D-03'),
    ('HT-5001', '8901234560141', 'Precision Screwdriver Kit', '64-in-1 magnetic repair tool kit with case',       (SELECT id FROM cat_tool), (SELECT id FROM sup_tool), 'kit',  680.00,  1099.00, 21,  8, 'E-01'),
    ('HT-5002', '8901234560158', 'Digital Multimeter Pro',    'Auto-ranging AC/DC voltage & continuity tester',   (SELECT id FROM cat_tool), (SELECT id FROM sup_tool), 'pcs',  920.00,  1499.00,  9, 10, 'E-02')
ON CONFLICT (sku) DO NOTHING;

-- 4. Sample Purchase Order (Ordered, ready to demonstrate "Receive PO" live in viva!)
WITH
    sup_apex AS (SELECT id FROM public.suppliers WHERE name = 'Apex Tech Distributors' LIMIT 1),
    new_po AS (
        INSERT INTO public.purchase_orders (po_number, supplier_id, status, expected_date, total_amount, notes)
        VALUES ('PO-2026-001', (SELECT id FROM sup_apex), 'ordered', CURRENT_DATE + INTERVAL '3 days', 32500.00, 'Urgent restock for USB-C hubs and keyboards')
        ON CONFLICT (po_number) DO NOTHING
        RETURNING id
    )
INSERT INTO public.purchase_order_items (purchase_order_id, product_id, ordered_qty, unit_cost)
SELECT
    (SELECT id FROM new_po),
    p.id,
    CASE p.sku
        WHEN 'EL-1002' THEN 10
        WHEN 'EL-1003' THEN 10
    END,
    p.cost_price
FROM public.products p
WHERE (SELECT id FROM new_po) IS NOT NULL
  AND p.sku IN ('EL-1002', 'EL-1003');
