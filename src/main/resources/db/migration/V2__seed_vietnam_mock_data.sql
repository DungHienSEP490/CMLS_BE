-- =============================================================================
-- CMLS - Anonymized Vietnamese Mock Seed Data (LI-6 Compliance)
-- Migration: V2__seed_vietnam_mock_data.sql
-- Populates realistic operational snapshots consistent with Backend Services:
--   - Explicit totals/quantities normally maintained transactionally by Services
--   - Historical, active, and future-scheduled prices (FE-33)
--   - Multi-trip single-material dispatching, FAILED trip & explicit reassignment log
--   - Partial order completion (50m3 ordered -> 20m3 delivered, 30m3 released)
--   - Retail COD: payments.payment_date = collected_at (09:08), ledger entry_date =
--     handover posting time (11:30), batch handover via driver_cash_handovers
--   - Multi-row ledger INSERT proving sequential running balance & current_debt sync
--   - Monthly accounting close (2026-11 CLOSED, 2026-12 OPEN) & reconciliation
-- =============================================================================

-- 1. USERS (5 RBAC Roles; demo BCrypt hash for "Password@123")
INSERT INTO users (username, email, password_hash, full_name, phone, role, status) VALUES
('admin',       'admin@dunghien-vlxd.vn',      '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Nguyễn Văn Dũng',   '0905100001', 'ADMIN',      'ACTIVE'),
('sales01',     'sales01@dunghien-vlxd.vn',    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Lê Thị Minh Anh',   '0905100002', 'SALES',      'ACTIVE'),
('dispatch01',  'dispatch01@dunghien-vlxd.vn', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Trần Quốc Bảo',     '0905100003', 'DISPATCHER', 'ACTIVE'),
('accountant01','ketoan@dunghien-vlxd.vn',     '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Phạm Thị Thu Hiền', '0905100004', 'ACCOUNTANT', 'ACTIVE'),
('driver01',    'driver01@dunghien-vlxd.vn',   '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Võ Văn Thành',      '0905100005', 'DRIVER',     'ACTIVE'),
('driver02',    'driver02@dunghien-vlxd.vn',   '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Đặng Minh Tuấn',    '0905100006', 'DRIVER',     'ACTIVE');

-- 2. CUSTOMERS & DELIVERY SITES (current_debt starts at 0; auto-projected by ledger trigger)
INSERT INTO customers (customer_code, name, company_name, tax_code, tier, phone, email, contact_person, billing_address, credit_limit, payment_term_days, status, created_by) VALUES
('KH-NT01', 'Nhà thầu Xây dựng Minh Phát', 'Công ty TNHH Xây dựng Minh Phát', '0401999001', 'CONTRACTOR', '0913222333', 'ketoan@minhphat-xd.vn',  'Nguyễn Minh Phát', '128 Nguyễn Hữu Thọ, Cẩm Lệ, Đà Nẵng', 300000000, 30, 'ACTIVE', (SELECT id FROM users WHERE username = 'sales01')),
('KH-DL01', 'Đại lý VLXD Hòa Xuân',        'Hộ KD VLXD Hòa Xuân',             '0401999002', 'AGENT',      '0914555666', 'vlxd.hoaxuan@gmail.com', 'Trần Văn Hòa',     '45 Võ Chí Công, Cẩm Lệ, Đà Nẵng',     500000000, 30, 'ACTIVE', (SELECT id FROM users WHERE username = 'sales01')),
('KH-KL01', 'Anh Nguyễn Văn Hùng',         NULL,                              NULL,         'RETAIL',     '0905777888', NULL,                     'Nguyễn Văn Hùng',  'K42/18 Ngô Quyền, Sơn Trà, Đà Nẵng',  0,         0,  'ACTIVE', (SELECT id FROM users WHERE username = 'sales01'));

INSERT INTO customer_delivery_sites (customer_id, site_name, address, ward, district, province, contact_name, contact_phone, road_access_type, is_default) VALUES
((SELECT id FROM customers WHERE customer_code = 'KH-NT01'), 'Công trình Khu đô thị Nam Hòa Xuân', 'Lô B2-15 Đường Minh Mạng', 'Hòa Quý',    'Ngũ Hành Sơn', 'Đà Nẵng', 'Anh Sơn (Chỉ huy trưởng)', '0935111222', 'LARGE_TRUCK',       TRUE),
((SELECT id FROM customers WHERE customer_code = 'KH-NT01'), 'Công trình nhà phố Kiệt 112 Lê Duẩn', 'K112/14 Lê Duẩn',          'Thạch Thang','Hải Châu',     'Đà Nẵng', 'Anh Nam (Giám sát)',       '0935111333', 'SMALL_TRUCK_ALLEY', FALSE),
((SELECT id FROM customers WHERE customer_code = 'KH-DL01'), 'Bãi tập kết VLXD Hòa Xuân',           '45 Võ Chí Công',           'Hòa Xuân',   'Cẩm Lệ',       'Đà Nẵng', 'Anh Hòa',                  '0914555666', 'LARGE_TRUCK',       TRUE),
((SELECT id FROM customers WHERE customer_code = 'KH-KL01'), 'Nhà riêng anh Hùng (Hẻm 3m)',         'K42/18 Ngô Quyền',         'An Hải Bắc', 'Sơn Trà',      'Đà Nẵng', 'Anh Hùng',                 '0905777888', 'SMALL_TRUCK_ALLEY', TRUE);

-- 3. MATERIAL CATEGORIES & CONSTRUCTION MATERIALS
INSERT INTO material_categories (code, name, description) VALUES
('CAT-SAND',   'Cát xây dựng', 'Cát vàng đổ bê tông, cát tô, cát san lấp'),
('CAT-STONE',  'Đá xây dựng',  'Đá 1x2, đá 4x6, đá mi bụi, đá mi sàng'),
('CAT-CEMENT', 'Xi măng',      'Xi măng PCB40 các hãng'),
('CAT-BRICK',  'Gạch xây',     'Gạch ống tuynel, gạch thẻ');

INSERT INTO materials (category_id, sku, name, specification, unit, stock_quantity, reserved_quantity, min_stock_threshold, created_by) VALUES
((SELECT id FROM material_categories WHERE code = 'CAT-SAND'),   'VL-CAT-VANG', 'Cát vàng đổ bê tông',      'Cát sông sạch hạt lớn, ít tạp chất', 'M3',    650.000,   0.000, 100.000, (SELECT id FROM users WHERE username = 'admin')),
((SELECT id FROM material_categories WHERE code = 'CAT-STONE'),  'VL-DA-1X2',   'Đá 1x2 xanh',              'Đá dăm tiêu chuẩn đổ bê tông',       'M3',    480.000,   3.000,  80.000, (SELECT id FROM users WHERE username = 'admin')),
((SELECT id FROM material_categories WHERE code = 'CAT-CEMENT'), 'VL-XM-SGH40', 'Xi măng Sông Gianh PCB40', 'Bao 50kg chính hãng',                'BAG',  1200.000,   0.000, 200.000, (SELECT id FROM users WHERE username = 'admin')),
((SELECT id FROM material_categories WHERE code = 'CAT-BRICK'),  'VL-GACH-6L',  'Gạch ống 6 lỗ Tuynel',     'Kích thước chuẩn 80x110x170mm',      'PIECE',45000.000,  0.000,5000.000, (SELECT id FROM users WHERE username = 'admin'));

-- 4. IMMUTABLE HISTORICAL + ACTIVE + FUTURE-SCHEDULED ALL-IN PRICING (FE-33)
INSERT INTO material_prices (material_id, customer_tier, all_in_unit_price, effective_from, effective_to, note, created_by) VALUES
((SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'), 'CONTRACTOR', 405000, '2026-10-01 00:00:00+07', '2026-12-01 00:00:00+07', 'Bảng giá tháng 10-11/2026', (SELECT id FROM users WHERE username = 'admin')),
((SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'), 'CONTRACTOR', 420000, '2026-12-01 00:00:00+07', '2027-01-01 00:00:00+07', 'Giá trọn gói tháng 12/2026 - Nhà thầu', (SELECT id FROM users WHERE username = 'admin')),
((SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'), 'CONTRACTOR', 435000, '2027-01-01 00:00:00+07', NULL,                     'Lịch tăng giá đầu năm 2027 (đặt trước FE-33)', (SELECT id FROM users WHERE username = 'admin')),

((SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'), 'RETAIL',     450000, '2026-12-01 00:00:00+07', NULL, 'Giá trọn gói tháng 12/2026 - Khách lẻ', (SELECT id FROM users WHERE username = 'admin')),
((SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'), 'AGENT',      400000, '2026-12-01 00:00:00+07', NULL, 'Giá trọn gói tháng 12/2026 - Đại lý',   (SELECT id FROM users WHERE username = 'admin')),

((SELECT id FROM materials WHERE sku = 'VL-DA-1X2'),   'RETAIL',     390000, '2026-12-01 00:00:00+07', NULL, 'Giá trọn gói tháng 12/2026 - Khách lẻ', (SELECT id FROM users WHERE username = 'admin')),
((SELECT id FROM materials WHERE sku = 'VL-DA-1X2'),   'CONTRACTOR', 340000, '2026-12-01 00:00:00+07', NULL, 'Giá trọn gói tháng 12/2026 - Nhà thầu', (SELECT id FROM users WHERE username = 'admin')),
((SELECT id FROM materials WHERE sku = 'VL-DA-1X2'),   'AGENT',      300000, '2026-12-01 00:00:00+07', NULL, 'Giá trọn gói tháng 12/2026 - Đại lý',   (SELECT id FROM users WHERE username = 'admin')),

((SELECT id FROM materials WHERE sku = 'VL-XM-SGH40'), 'RETAIL',      92000, '2026-12-01 00:00:00+07', NULL, 'Giá bao giao tận chân công trình',      (SELECT id FROM users WHERE username = 'admin')),
((SELECT id FROM materials WHERE sku = 'VL-XM-SGH40'), 'CONTRACTOR',  87000, '2026-12-01 00:00:00+07', NULL, 'Giá nhà thầu',                          (SELECT id FROM users WHERE username = 'admin')),
((SELECT id FROM materials WHERE sku = 'VL-XM-SGH40'), 'AGENT',       84000, '2026-12-01 00:00:00+07', NULL, 'Giá đại lý',                            (SELECT id FROM users WHERE username = 'admin'));

-- 5. FLEET & DRIVERS
INSERT INTO vehicles (license_plate, vehicle_class, brand_model, capacity_m3, capacity_tons, inspection_expiry_date, insurance_expiry_date, status, notes) VALUES
('43C-112.88', 'LARGE', 'Howo 3 chân ben tự đổ',  10.00, 15.00, '2027-08-15', '2027-08-15', 'AVAILABLE',   'Chuyên chạy công trình đường lớn'),
('43C-225.66', 'LARGE', 'Thaco Forland 4 chân',   12.00, 18.00, '2027-10-20', '2027-10-20', 'AVAILABLE',   'Chở cát đá khối lượng lớn'),
('43C-309.15', 'SMALL', 'Hyundai Porter H150 Ben', 3.00,  2.50, '2027-06-30', '2027-06-30', 'AVAILABLE',   'Xe nhỏ chuyên vào kiệt/hẻm nội thành'),
('43C-418.22', 'SMALL', 'Thaco Towner Ben nhỏ',    2.50,  2.00, '2027-05-01', '2027-05-01', 'MAINTENANCE', 'Đang bảo dưỡng hệ thống thủy lực ben');

INSERT INTO vehicle_maintenance_logs (vehicle_id, maintenance_type, title, description, maintenance_date, odometer_km, cost_amount, service_provider, status, recorded_by) VALUES
((SELECT id FROM vehicles WHERE license_plate = '43C-418.22'), 'REPAIR', 'Thay phốt ty ben thủy lực', 'Xử lý rò dầu ty ben và thay nhớt định kỳ', '2026-12-18', 68450, 4200000, 'Gara Ô tô Hòa Khánh', 'IN_PROGRESS', (SELECT id FROM users WHERE username = 'dispatch01'));

INSERT INTO drivers (user_id, driver_code, license_number, license_class, license_expiry_date, default_vehicle_id, availability_status) VALUES
((SELECT id FROM users WHERE username = 'driver01'), 'TX-001', '430180012345', 'C',  '2029-06-30', (SELECT id FROM vehicles WHERE license_plate = '43C-112.88'), 'AVAILABLE'),
((SELECT id FROM users WHERE username = 'driver02'), 'TX-002', '430190067890', 'B2', '2030-03-15', (SELECT id FROM vehicles WHERE license_plate = '43C-309.15'), 'AVAILABLE');

-- 6. ACCOUNTING PERIODS (2026-11 opened for historical posting, then closed below)
INSERT INTO accounting_periods (period_code, period_start, period_end, status, notes) VALUES
('2026-11', '2026-11-01', '2026-11-30', 'OPEN', 'Kỳ kế toán tháng 11/2026'),
('2026-12', '2026-12-01', '2026-12-31', 'OPEN', 'Kỳ kế toán tháng 12/2026 (đang mở)');

-- 7. QUOTATION (total_amount maintained by QuotationService)
INSERT INTO quotations (quotation_code, customer_id, delivery_site_id, customer_tier_snapshot, road_access_type, status, valid_from, valid_until, total_amount, delivery_notes, created_by) VALUES
('BG-202612-0001',
 (SELECT id FROM customers WHERE customer_code = 'KH-NT01'),
 (SELECT id FROM customer_delivery_sites WHERE site_name = 'Công trình Khu đô thị Nam Hòa Xuân'),
 'CONTRACTOR', 'LARGE_TRUCK', 'CONVERTED', '2026-12-10', '2026-12-20',
 21000000, 'Giao theo tiến độ đổ móng của chỉ huy trưởng',
 (SELECT id FROM users WHERE username = 'sales01'));

INSERT INTO quotation_items (quotation_id, material_id, material_price_id, unit_snapshot, quantity, unit_price_snapshot) VALUES
((SELECT id FROM quotations WHERE quotation_code = 'BG-202612-0001'),
 (SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'),
 (SELECT id FROM material_prices WHERE material_id = (SELECT id FROM materials WHERE sku = 'VL-CAT-VANG') AND customer_tier = 'CONTRACTOR' AND effective_from = '2026-12-01 00:00:00+07'),
 'M3', 50.000, 420000);

-- 8. SALES ORDERS & ITEMS (totals & fulfillment quantities maintained by Backend Services)

-- Case A: PARTIALLY_COMPLETED (Ordered 50m3 -> Delivered 20m3 -> Released 30m3)
INSERT INTO sales_orders (
    order_code, quotation_id, customer_id, delivery_site_id,
    delivery_address_snapshot, delivery_contact_name, delivery_contact_phone,
    road_access_type, customer_tier_snapshot, payment_mode, status,
    ordered_total_amount, delivered_total_amount, credit_check_exceeded,
    expected_delivery_date, closed_reason, closed_by, closed_at, created_by
) VALUES (
    'DH-202612-0001',
    (SELECT id FROM quotations WHERE quotation_code = 'BG-202612-0001'),
    (SELECT id FROM customers WHERE customer_code = 'KH-NT01'),
    (SELECT id FROM customer_delivery_sites WHERE site_name = 'Công trình Khu đô thị Nam Hòa Xuân'),
    'Lô B2-15 Đường Minh Mạng, Hòa Quý, Ngũ Hành Sơn, Đà Nẵng', 'Anh Sơn (Chỉ huy trưởng)', '0935111222',
    'LARGE_TRUCK', 'CONTRACTOR', 'CREDIT_LEDGER', 'PARTIALLY_COMPLETED',
    21000000, 8400000, FALSE,
    '2026-12-12', 'Công trình tạm dừng thi công do mưa kéo dài, khách chốt khối lượng thực giao 20 m3',
    (SELECT id FROM users WHERE username = 'sales01'), '2026-12-15 16:30:00+07',
    (SELECT id FROM users WHERE username = 'sales01')
);

INSERT INTO sales_order_items (
    order_id, material_id, material_price_id, unit_snapshot,
    ordered_quantity, scheduled_quantity, delivered_quantity, released_quantity,
    unit_price_snapshot, delivered_line_total
) VALUES (
    (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0001'),
    (SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'),
    (SELECT id FROM material_prices WHERE material_id = (SELECT id FROM materials WHERE sku = 'VL-CAT-VANG') AND customer_tier = 'CONTRACTOR' AND effective_from = '2026-12-01 00:00:00+07'),
    'M3', 50.000, 0.000, 20.000, 30.000, 420000, 8400000
);

-- Case B: IN_DELIVERY (Retail COD narrow-alley order: 6m3 ordered, 3m3 delivered, 3m3 in-transit)
INSERT INTO sales_orders (
    order_code, customer_id, delivery_site_id,
    delivery_address_snapshot, delivery_contact_name, delivery_contact_phone,
    road_access_type, customer_tier_snapshot, payment_mode, status,
    ordered_total_amount, delivered_total_amount, credit_check_exceeded,
    expected_delivery_date, notes, created_by
) VALUES (
    'DH-202612-0002',
    (SELECT id FROM customers WHERE customer_code = 'KH-KL01'),
    (SELECT id FROM customer_delivery_sites WHERE site_name = 'Nhà riêng anh Hùng (Hẻm 3m)'),
    'K42/18 Ngô Quyền, An Hải Bắc, Sơn Trà, Đà Nẵng', 'Anh Hùng', '0905777888',
    'SMALL_TRUCK_ALLEY', 'RETAIL', 'COD', 'IN_DELIVERY',
    2340000, 1170000, FALSE,
    '2026-12-19', 'Đơn COD khách lẻ: bắt buộc xe nhỏ 3m3 vào kiệt, tài xế thu tiền mặt giao về kế toán',
    (SELECT id FROM users WHERE username = 'sales01')
);

INSERT INTO sales_order_items (
    order_id, material_id, material_price_id, unit_snapshot,
    ordered_quantity, scheduled_quantity, delivered_quantity, released_quantity,
    unit_price_snapshot, delivered_line_total
) VALUES (
    (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0002'),
    (SELECT id FROM materials WHERE sku = 'VL-DA-1X2'),
    (SELECT id FROM material_prices WHERE material_id = (SELECT id FROM materials WHERE sku = 'VL-DA-1X2') AND customer_tier = 'RETAIL' AND effective_to IS NULL),
    'M3', 6.000, 3.000, 3.000, 0.000, 390000, 1170000
);

-- Case C: PENDING_APPROVAL (Credit limit exceeded: 430M debt + 0 open + 95M new = 525M > 500M)
INSERT INTO sales_orders (
    order_code, customer_id, delivery_site_id,
    delivery_address_snapshot, delivery_contact_name, delivery_contact_phone,
    road_access_type, customer_tier_snapshot, payment_mode, status,
    ordered_total_amount, delivered_total_amount, credit_check_exceeded,
    expected_delivery_date, notes, created_by
) VALUES (
    'DH-202612-0003',
    (SELECT id FROM customers WHERE customer_code = 'KH-DL01'),
    (SELECT id FROM customer_delivery_sites WHERE site_name = 'Bãi tập kết VLXD Hòa Xuân'),
    '45 Võ Chí Công, Hòa Xuân, Cẩm Lệ, Đà Nẵng', 'Anh Hòa', '0914555666',
    'LARGE_TRUCK', 'AGENT', 'CREDIT_LEDGER', 'PENDING_APPROVAL',
    95000000, 0, TRUE,
    '2026-12-21', 'Đơn nhập hàng cuối tháng của đại lý Hòa Xuân - chờ Kế toán/Giám đốc duyệt vượt hạn mức',
    (SELECT id FROM users WHERE username = 'sales01')
);

INSERT INTO sales_order_items (
    order_id, material_id, material_price_id, unit_snapshot,
    ordered_quantity, scheduled_quantity, delivered_quantity, released_quantity,
    unit_price_snapshot, delivered_line_total
) VALUES
((SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0003'),
 (SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'),
 (SELECT id FROM material_prices WHERE material_id = (SELECT id FROM materials WHERE sku = 'VL-CAT-VANG') AND customer_tier = 'AGENT' AND effective_to IS NULL),
 'M3', 200.000, 0.000, 0.000, 0.000, 400000, 0),
((SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0003'),
 (SELECT id FROM materials WHERE sku = 'VL-DA-1X2'),
 (SELECT id FROM material_prices WHERE material_id = (SELECT id FROM materials WHERE sku = 'VL-DA-1X2') AND customer_tier = 'AGENT' AND effective_to IS NULL),
 'M3', 50.000, 0.000, 0.000, 0.000, 300000, 0);

INSERT INTO credit_approval_requests (
    order_id, current_debt_snapshot, open_orders_amount_snapshot, order_amount_snapshot,
    credit_limit_snapshot, status, requested_by
) VALUES (
    (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0003'),
    430000000, 0, 95000000, 500000000, 'PENDING',
    (SELECT id FROM users WHERE username = 'sales01')
);

-- 9. DELIVERY TRIPS, EXPLICIT REASSIGNMENT LOG & POD ATTACHMENTS
INSERT INTO delivery_trips (
    trip_code, order_id, order_item_id, material_id, vehicle_id, driver_id,
    quantity, unit_price_snapshot, status,
    scheduled_date, scheduled_start_at, scheduled_end_at,
    accepted_at, departed_at, delivered_at, failed_at, failure_reason,
    pod_verified, pod_verified_by, pod_verified_at, dispatched_by
) VALUES
('CH-202612-0001',
 (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0001'),
 (SELECT oi.id FROM sales_order_items oi JOIN sales_orders o ON o.id = oi.order_id WHERE o.order_code = 'DH-202612-0001'),
 (SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'),
 (SELECT id FROM vehicles WHERE license_plate = '43C-112.88'),
 (SELECT id FROM drivers WHERE driver_code = 'TX-001'),
 10.000, 420000, 'DELIVERED',
 '2026-12-12', '2026-12-12 07:00:00+07', '2026-12-12 09:30:00+07',
 '2026-12-12 07:15:00+07', '2026-12-12 07:30:00+07', '2026-12-12 08:45:00+07', NULL, NULL,
 TRUE, (SELECT id FROM users WHERE username = 'accountant01'), '2026-12-12 17:00:00+07',
 (SELECT id FROM users WHERE username = 'dispatch01')),

('CH-202612-0002',
 (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0001'),
 (SELECT oi.id FROM sales_order_items oi JOIN sales_orders o ON o.id = oi.order_id WHERE o.order_code = 'DH-202612-0001'),
 (SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'),
 (SELECT id FROM vehicles WHERE license_plate = '43C-112.88'),
 (SELECT id FROM drivers WHERE driver_code = 'TX-001'),
 10.000, 420000, 'DELIVERED',
 '2026-12-12', '2026-12-12 13:00:00+07', '2026-12-12 15:30:00+07',
 '2026-12-12 13:10:00+07', '2026-12-12 13:25:00+07', '2026-12-12 14:40:00+07', NULL, NULL,
 TRUE, (SELECT id FROM users WHERE username = 'accountant01'), '2026-12-12 17:05:00+07',
 (SELECT id FROM users WHERE username = 'dispatch01')),

('CH-202612-0003',
 (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0002'),
 (SELECT oi.id FROM sales_order_items oi JOIN sales_orders o ON o.id = oi.order_id WHERE o.order_code = 'DH-202612-0002'),
 (SELECT id FROM materials WHERE sku = 'VL-DA-1X2'),
 (SELECT id FROM vehicles WHERE license_plate = '43C-309.15'),
 (SELECT id FROM drivers WHERE driver_code = 'TX-002'),
 3.000, 390000, 'FAILED',
 '2026-12-19', '2026-12-19 06:30:00+07', '2026-12-19 07:30:00+07',
 '2026-12-19 06:35:00+07', '2026-12-19 06:45:00+07', NULL, '2026-12-19 07:15:00+07', 'Đầu kiệt K42 có xe rác chắn ngang, khách hẹn giao lại lúc 8h',
 FALSE, NULL, NULL,
 (SELECT id FROM users WHERE username = 'dispatch01')),

('CH-202612-0004',
 (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0002'),
 (SELECT oi.id FROM sales_order_items oi JOIN sales_orders o ON o.id = oi.order_id WHERE o.order_code = 'DH-202612-0002'),
 (SELECT id FROM materials WHERE sku = 'VL-DA-1X2'),
 (SELECT id FROM vehicles WHERE license_plate = '43C-309.15'),
 (SELECT id FROM drivers WHERE driver_code = 'TX-002'),
 3.000, 390000, 'DELIVERED',
 '2026-12-19', '2026-12-19 08:00:00+07', '2026-12-19 09:30:00+07',
 '2026-12-19 08:00:00+07', '2026-12-19 08:15:00+07', '2026-12-19 09:05:00+07', NULL, NULL,
 FALSE, NULL, NULL,
 (SELECT id FROM users WHERE username = 'dispatch01')),

('CH-202612-0005',
 (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0002'),
 (SELECT oi.id FROM sales_order_items oi JOIN sales_orders o ON o.id = oi.order_id WHERE o.order_code = 'DH-202612-0002'),
 (SELECT id FROM materials WHERE sku = 'VL-DA-1X2'),
 (SELECT id FROM vehicles WHERE license_plate = '43C-309.15'),
 (SELECT id FROM drivers WHERE driver_code = 'TX-002'),
 3.000, 390000, 'IN_TRANSIT',
 '2026-12-19', '2026-12-19 10:00:00+07', '2026-12-19 11:30:00+07',
 '2026-12-19 10:00:00+07', '2026-12-19 10:15:00+07', NULL, NULL, NULL,
 FALSE, NULL, NULL,
 (SELECT id FROM users WHERE username = 'dispatch01'));

-- Explicitly written by DispatchService with mandatory reason & real actor (FE-78)
INSERT INTO trip_reassignment_logs (trip_id, old_vehicle_id, new_vehicle_id, old_driver_id, new_driver_id, reason, reassigned_by, reassigned_at) VALUES
((SELECT id FROM delivery_trips WHERE trip_code = 'CH-202612-0002'),
 (SELECT id FROM vehicles WHERE license_plate = '43C-225.66'),
 (SELECT id FROM vehicles WHERE license_plate = '43C-112.88'),
 (SELECT id FROM drivers WHERE driver_code = 'TX-001'),
 (SELECT id FROM drivers WHERE driver_code = 'TX-001'),
 'Điều chuyển sang xe 43C-112.88 vì xe 43C-225.66 ưu tiên chuyến cát khối lượng 12m3',
 (SELECT id FROM users WHERE username = 'dispatch01'), '2026-12-12 12:30:00+07');

INSERT INTO trip_pod_attachments (trip_id, file_url, file_name, mime_type, file_size_bytes, attachment_type, captured_at, uploaded_by) VALUES
((SELECT id FROM delivery_trips WHERE trip_code = 'CH-202612-0001'), 'https://storage.dunghien-vlxd.vn/pod/ch-202612-0001-receipt.jpg', 'ch-202612-0001-receipt.jpg', 'image/jpeg', 428150, 'SIGNED_RECEIPT', '2026-12-12 08:42:00+07', (SELECT id FROM users WHERE username = 'driver01')),
((SELECT id FROM delivery_trips WHERE trip_code = 'CH-202612-0002'), 'https://storage.dunghien-vlxd.vn/pod/ch-202612-0002-receipt.jpg', 'ch-202612-0002-receipt.jpg', 'image/jpeg', 395400, 'SIGNED_RECEIPT', '2026-12-12 14:38:00+07', (SELECT id FROM users WHERE username = 'driver01')),
((SELECT id FROM delivery_trips WHERE trip_code = 'CH-202612-0004'), 'https://storage.dunghien-vlxd.vn/pod/ch-202612-0004-site.jpg',    'ch-202612-0004-site.jpg',    'image/jpeg', 512000, 'DELIVERY_PHOTO', '2026-12-19 09:03:00+07', (SELECT id FROM users WHERE username = 'driver02'));

-- 10. PAYMENTS & BATCH DRIVER COD HANDOVER
-- payments.payment_date = customer payment time (09:08); driver_cash_handovers.handed_over_at = office handover (11:30)
INSERT INTO payments (receipt_code, customer_id, amount, payment_method, payment_date, bank_reference_no, payer_name, receipt_attachment_url, status, note, recorded_by) VALUES
('PT-202612-0001', (SELECT id FROM customers WHERE customer_code = 'KH-NT01'), 50000000, 'BANK_TRANSFER', '2026-12-16 10:20:00+07', 'VCB-20261216-889912', 'Công ty TNHH XD Minh Phát',       'https://storage.dunghien-vlxd.vn/payments/unc-pt-202612-0001.jpg', 'POSTED', 'Thanh toán gộp công nợ định kỳ đợt 1 tháng 12', (SELECT id FROM users WHERE username = 'accountant01')),
('PT-202612-0002', (SELECT id FROM customers WHERE customer_code = 'KH-KL01'),  1170000, 'CASH',          '2026-12-19 09:08:00+07', NULL,                  'Anh Nguyễn Văn Hùng (TX-002 thu)', NULL,                                                              'POSTED', 'Thu tiền mặt COD chuyến CH-202612-0004 (nộp theo lô NT-202612-0001)', (SELECT id FROM users WHERE username = 'accountant01'));

INSERT INTO driver_cash_handovers (handover_code, driver_id, handed_over_at, total_amount, received_by, note) VALUES
('NT-202612-0001', (SELECT id FROM drivers WHERE driver_code = 'TX-002'), '2026-12-19 11:30:00+07', 1170000, (SELECT id FROM users WHERE username = 'accountant01'), 'Tài xế Đặng Minh Tuấn bàn giao tiền mặt COD ca sáng');

INSERT INTO driver_cash_collections (trip_id, order_id, customer_id, driver_id, expected_amount, collected_amount, collected_at, handover_status, handover_id, payment_id, note) VALUES
((SELECT id FROM delivery_trips WHERE trip_code = 'CH-202612-0004'),
 (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0002'),
 (SELECT id FROM customers WHERE customer_code = 'KH-KL01'),
 (SELECT id FROM drivers WHERE driver_code = 'TX-002'),
 1170000, 1170000, '2026-12-19 09:08:00+07', 'HANDED_OVER',
 (SELECT id FROM driver_cash_handovers WHERE handover_code = 'NT-202612-0001'),
 (SELECT id FROM payments WHERE receipt_code = 'PT-202612-0002'),
 'Đã thu đủ tiền mặt tại công trình và nộp quỹ theo lô NT-202612-0001');

-- 11. CUMULATIVE DEBT LEDGER (Multi-row INSERT safe: NT01=78.4M, DL01=430M, KL01=0)
-- Note: For COD receipt PT-202612-0002, ledger entry_date = posting time at handover (11:30),
-- while customer's actual payment date (09:08) is recorded on payments.payment_date.
INSERT INTO debt_ledger_entries (customer_id, entry_type, debit_amount, credit_amount, reference_type, delivery_trip_id, payment_id, order_id, description, entry_date, created_by) VALUES
((SELECT id FROM customers WHERE customer_code = 'KH-NT01'), 'DEBIT',  120000000, 0,        'OPENING_BALANCE', NULL, NULL, NULL, 'Phát sinh giao hàng cuối tháng 11/2026 nhập sổ đầu kỳ khi triển khai hệ thống', '2026-11-25 17:00:00+07', (SELECT id FROM users WHERE username = 'accountant01')),
((SELECT id FROM customers WHERE customer_code = 'KH-NT01'), 'DEBIT',    4200000, 0,        'DELIVERY_TRIP',   (SELECT id FROM delivery_trips WHERE trip_code = 'CH-202612-0001'), NULL, (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0001'), 'Ghi nợ chuyến CH-202612-0001: 10 m3 Cát vàng', '2026-12-12 08:45:00+07', (SELECT id FROM users WHERE username = 'driver01')),
((SELECT id FROM customers WHERE customer_code = 'KH-NT01'), 'DEBIT',    4200000, 0,        'DELIVERY_TRIP',   (SELECT id FROM delivery_trips WHERE trip_code = 'CH-202612-0002'), NULL, (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0001'), 'Ghi nợ chuyến CH-202612-0002: 10 m3 Cát vàng', '2026-12-12 14:40:00+07', (SELECT id FROM users WHERE username = 'driver01')),
((SELECT id FROM customers WHERE customer_code = 'KH-NT01'), 'CREDIT',         0, 50000000, 'PAYMENT',         NULL, (SELECT id FROM payments WHERE receipt_code = 'PT-202612-0001'), NULL, 'Thu chuyển khoản gộp theo phiếu thu PT-202612-0001', '2026-12-16 10:20:00+07', (SELECT id FROM users WHERE username = 'accountant01'));

INSERT INTO debt_ledger_entries (customer_id, entry_type, debit_amount, credit_amount, reference_type, description, entry_date, created_by) VALUES
((SELECT id FROM customers WHERE customer_code = 'KH-DL01'), 'DEBIT', 430000000, 0, 'OPENING_BALANCE', 'Dư nợ giao hàng đợt đầu tháng 11/2026 (quá hạn 30 ngày)', '2026-11-05 16:00:00+07', (SELECT id FROM users WHERE username = 'accountant01'));

INSERT INTO debt_ledger_entries (customer_id, entry_type, debit_amount, credit_amount, reference_type, delivery_trip_id, payment_id, order_id, description, entry_date, created_by) VALUES
((SELECT id FROM customers WHERE customer_code = 'KH-KL01'), 'DEBIT',  1170000, 0,       'DELIVERY_TRIP', (SELECT id FROM delivery_trips WHERE trip_code = 'CH-202612-0004'), NULL, (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0002'), 'Ghi nhận giá trị chuyến COD CH-202612-0004: 3 m3 Đá 1x2 xanh', '2026-12-19 09:05:00+07', (SELECT id FROM users WHERE username = 'driver02')),
((SELECT id FROM customers WHERE customer_code = 'KH-KL01'), 'CREDIT',       0, 1170000, 'PAYMENT',       NULL, (SELECT id FROM payments WHERE receipt_code = 'PT-202612-0002'), NULL, 'Ghi nhận thu tiền mặt COD theo phiếu thu PT-202612-0002 (lô NT-202612-0001)', '2026-12-19 11:30:00+07', (SELECT id FROM users WHERE username = 'accountant01'));

-- 12. FORMAL DEBT RECONCILIATION STATEMENT & CLOSE NOVEMBER PERIOD (FE-62, FE-63)
INSERT INTO debt_reconciliations (
    statement_code, customer_id, period_id, from_date, to_date,
    opening_balance, total_debit, total_credit, closing_balance,
    status, confirmed_by_customer_name, confirmed_at, signed_document_url, note, created_by
) VALUES (
    'BBDC-202611-0001',
    (SELECT id FROM customers WHERE customer_code = 'KH-NT01'),
    (SELECT id FROM accounting_periods WHERE period_code = '2026-11'),
    '2026-11-01', '2026-11-30',
    0, 120000000, 0, 120000000,
    'CONFIRMED', 'Nguyễn Minh Phát', '2026-12-02 15:00:00+07',
    'https://storage.dunghien-vlxd.vn/reconciliations/bbdc-202611-0001-signed.pdf',
    'Biên bản đối chiếu công nợ tháng 11/2026 đã ký xác nhận hai bên',
    (SELECT id FROM users WHERE username = 'accountant01')
);

UPDATE accounting_periods
   SET status = 'CLOSED',
       closed_by = (SELECT id FROM users WHERE username = 'accountant01'),
       closed_at = '2026-12-03 17:30:00+07',
       notes = 'Đã hoàn tất kiểm tra POD và chốt sổ tháng 11/2026'
 WHERE period_code = '2026-11';

-- Sync document_sequences with seeded codes
INSERT INTO document_sequences (prefix, period_ym, last_value) VALUES
('BG',   '202612', 1),
('DH',   '202612', 3),
('CH',   '202612', 5),
('PT',   '202612', 2),
('NT',   '202612', 1),
('BBDC', '202611', 1);

-- 13. STOCK MOVEMENTS (Complete opening + reserve + delivery chain: SUM(delta) = materials balance for every SKU)
INSERT INTO stock_movements (material_id, movement_type, stock_delta, reserved_delta, stock_after, reserved_after, reference_type, reference_id, note, created_by, created_at) VALUES
-- Opening stock-in balances on 2026-12-01 (reconstructible from zero)
((SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'), 'STOCK_IN',  670.000,   0.000,   670.000,  0.000, 'MANUAL', NULL, 'Nhập tồn kho đầu kỳ tháng 12/2026 (Cát vàng)',      (SELECT id FROM users WHERE username = 'admin'), '2026-12-01 07:00:00+07'),
((SELECT id FROM materials WHERE sku = 'VL-DA-1X2'),   'STOCK_IN',  483.000,   0.000,   483.000,  0.000, 'MANUAL', NULL, 'Nhập tồn kho đầu kỳ tháng 12/2026 (Đá 1x2 xanh)',   (SELECT id FROM users WHERE username = 'admin'), '2026-12-01 07:05:00+07'),
((SELECT id FROM materials WHERE sku = 'VL-XM-SGH40'), 'STOCK_IN', 1200.000,   0.000,  1200.000,  0.000, 'MANUAL', NULL, 'Nhập tồn kho đầu kỳ tháng 12/2026 (Xi măng PCB40)', (SELECT id FROM users WHERE username = 'admin'), '2026-12-01 07:10:00+07'),
((SELECT id FROM materials WHERE sku = 'VL-GACH-6L'),  'STOCK_IN',45000.000,   0.000, 45000.000,  0.000, 'MANUAL', NULL, 'Nhập tồn kho đầu kỳ tháng 12/2026 (Gạch ống 6 lỗ)', (SELECT id FROM users WHERE username = 'admin'), '2026-12-01 07:15:00+07'),

-- DH-202612-0001 (Cat vang): Reserve 50 -> Deliver 10 -> Deliver 10 -> Release 30 => final 650 / 0
((SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'), 'RESERVE',             0.000,  50.000, 670.000, 50.000, 'ORDER',         (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0001'),  'Giữ chỗ 50 m3 Cát vàng khi xác nhận đơn DH-202612-0001',         (SELECT id FROM users WHERE username = 'sales01'),  '2026-12-11 09:00:00+07'),
((SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'), 'STOCK_OUT_DELIVERY', -10.000, -10.000, 660.000, 40.000, 'TRIP',          (SELECT id FROM delivery_trips WHERE trip_code = 'CH-202612-0001'), 'Xuất 10 m3 Cát vàng chuyến CH-202612-0001',                       (SELECT id FROM users WHERE username = 'driver01'), '2026-12-12 08:45:00+07'),
((SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'), 'STOCK_OUT_DELIVERY', -10.000, -10.000, 650.000, 30.000, 'TRIP',          (SELECT id FROM delivery_trips WHERE trip_code = 'CH-202612-0002'), 'Xuất 10 m3 Cát vàng chuyến CH-202612-0002',                       (SELECT id FROM users WHERE username = 'driver01'), '2026-12-12 14:40:00+07'),
((SELECT id FROM materials WHERE sku = 'VL-CAT-VANG'), 'RELEASE_RESERVE',      0.000, -30.000, 650.000,  0.000, 'PARTIAL_CLOSE', (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0001'),  'Giải phóng 30 m3 tồn giữ chỗ do chốt đơn dở dang DH-202612-0001', (SELECT id FROM users WHERE username = 'sales01'),  '2026-12-15 16:30:00+07'),

-- DH-202612-0002 (Da 1x2): Reserve 6 -> Deliver 3 => final 480 / 3
((SELECT id FROM materials WHERE sku = 'VL-DA-1X2'),   'RESERVE',              0.000,   6.000, 483.000,  6.000, 'ORDER',         (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0002'),  'Giữ chỗ 6 m3 Đá 1x2 khi xác nhận đơn DH-202612-0002',            (SELECT id FROM users WHERE username = 'sales01'),  '2026-12-18 16:00:00+07'),
((SELECT id FROM materials WHERE sku = 'VL-DA-1X2'),   'STOCK_OUT_DELIVERY',  -3.000,  -3.000, 480.000,  3.000, 'TRIP',          (SELECT id FROM delivery_trips WHERE trip_code = 'CH-202612-0004'), 'Xuất 3 m3 Đá 1x2 chuyến CH-202612-0004 (còn 3 m3 đang giao)',     (SELECT id FROM users WHERE username = 'driver02'), '2026-12-19 09:05:00+07');

-- 14. NOTIFICATIONS & AI QUERY LOG SAMPLE
INSERT INTO notifications (recipient_user_id, type, title, message, reference_type, reference_id) VALUES
((SELECT id FROM users WHERE username = 'accountant01'), 'CREDIT_APPROVAL_REQUIRED',
 'Yêu cầu duyệt vượt hạn mức: DH-202612-0003',
 'Đại lý VLXD Hòa Xuân tạo đơn DH-202612-0003 (95.000.000đ). Tổng rủi ro công nợ dự kiến 525.000.000đ vượt hạn mức 500.000.000đ (đang quá hạn 15 ngày).',
 'SALES_ORDER', (SELECT id FROM sales_orders WHERE order_code = 'DH-202612-0003'));

INSERT INTO ai_query_logs (user_id, natural_language_query, generated_sql, sql_validation_status, execution_status, row_count, execution_time_ms, ai_summary_response) VALUES
((SELECT id FROM users WHERE username = 'admin'),
 'Khách hàng nào đang có công nợ quá hạn thanh toán?',
 'SELECT customer_code, customer_name, current_debt, payment_term_days, overdue_amount, max_overdue_days FROM v_customer_debt_aging WHERE is_overdue = TRUE ORDER BY overdue_amount DESC;',
 'VALID_READ_ONLY', 'SUCCESS', 1, 11,
 'Hiện có 1 khách hàng đang quá hạn thanh toán: Đại lý VLXD Hòa Xuân (KH-DL01) với số nợ quá hạn 430.000.000 VND (quá hạn 15 ngày so với kỳ hạn 30 ngày).');
