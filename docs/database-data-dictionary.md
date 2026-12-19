# Báo cáo Chi tiết Cơ sở dữ liệu (Data Dictionary) — Hệ thống CMLS

- **Hệ thống:** Smart Construction Material Business & Logistics Management System (CMLS)
- **Doanh nghiệp mục tiêu:** Công ty TNHH Thương mại & Vận tải Dũng Hiền (Việt Nam)
- **Hệ quản trị CSDL:** PostgreSQL 16+ (extension `btree_gist`)
- **Chuẩn tiền tệ & múi giờ:** VND nguyên (`NUMERIC(18, 0)`), múi giờ Việt Nam `Asia/Ho_Chi_Minh` (UTC+7)
- **File nguồn schema:** `src/main/resources/db/migration/V1__init_cmls_schema.sql`
- **Quy mô:** **31 bảng vật lý**, **9 View phân tích/AI sạch PII**, **10 hàm Trigger/Tiện ích cốt lõi tại DB** *(các quy trình nghiệp vụ khác lưu tại `docs/backend-business-rules-spec.md`)*, bao phủ đầy đủ 13 phân hệ (`FE-01` → `FE-100`).

---

## Mục lục nhanh

| Nhóm phân hệ | Danh sách bảng |
| :--- | :--- |
| **0. Hạ tầng Chứng từ** | 1. `document_sequences` |
| **I. Xác thực, Người dùng & Kiểm toán** | 2. `users` · 3. `refresh_tokens` · 4. `password_reset_tokens` · 5. `audit_logs` |
| **II. Khách hàng & Hạn mức Công nợ** | 6. `customers` · 7. `customer_delivery_sites` · 8. `customer_credit_limit_histories` |
| **III. Vật liệu Xây dựng & Tồn kho** | 9. `material_categories` · 10. `materials` · 11. `stock_movements` |
| **IV. Bảng giá Lịch sử & Đặt trước** | 12. `material_prices` |
| **V. Báo giá (Quotation)** | 13. `quotations` · 14. `quotation_items` |
| **VI. Đơn hàng & Duyệt Hạn mức** | 15. `sales_orders` · 16. `sales_order_items` · 17. `credit_approval_requests` |
| **VII. Đội xe & Tài xế** | 18. `vehicles` · 19. `vehicle_maintenance_logs` · 20. `drivers` |
| **VIII. Kỳ Kế toán** | 21. `accounting_periods` |
| **IX. Điều phối Chuyến, Đổi xe & POD** | 22. `delivery_trips` · 23. `trip_reassignment_logs` · 24. `trip_pod_attachments` |
| **X. Thu tiền, Nộp lô COD, Sổ cái & Đối chiếu** | 25. `payments` · 26. `driver_cash_handovers` · 27. `driver_cash_collections` · 28. `debt_ledger_entries` · 29. `debt_reconciliations` |
| **XI. Thông báo & Trợ lý AI Text-to-SQL** | 30. `notifications` · 31. `ai_query_logs` |
| **XII. 9 View Phân tích & AI sạch PII** | `v_customer_debt_aging` · `v_customer_debt_summary` · `v_material_stock_overview` · `v_order_fulfillment_summary` · `v_fleet_live_status` · `v_driver_live_status` · `v_fleet_monthly_performance` · `v_daily_revenue_summary` · `v_customer_revenue_summary` |

---

# 0. Hạ tầng Sinh mã Chứng từ Đồng thời

## 1. Bảng `document_sequences`
- **Tác dụng:** Quản lý bộ đếm số thứ tự chứng từ theo từng tháng (`YYYYMM`) và tiền tố (`DH`, `BG`, `CH`, `PT`, `NT`, `BBDC`) cho hàm atomic `fn_next_document_code()`, chống trùng mã khi nhiều người thao tác đồng thời.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `prefix` | `VARCHAR(16)` | `PK` (composite) | Tiền tố loại chứng từ (`DH`, `BG`, `CH`, `PT`, `NT`, `BBDC`). |
| `period_ym` | `CHAR(6)` | `PK` (composite), `CHECK (~ '^[0-9]{6}$')` | Chuỗi năm-tháng `YYYYMM` (VD: `202612`). |
| `last_value` | `BIGINT` | `NOT NULL`, Default `0`, `CHECK (>= 0)` | Số thứ tự gần nhất đã cấp trong tháng. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tăng bộ đếm gần nhất. |

---

# I. Nhóm Xác thực, Người dùng & Kiểm toán (`FE-01` .. `FE-14`)

## 2. Bảng `users`
- **Tác dụng:** Tài khoản nhân sự nội bộ và tài xế theo 5 vai trò RBAC (`ADMIN`, `SALES`, `DISPATCHER`, `ACCOUNTANT`, `DRIVER`). Là nguồn duy nhất của `phone` cho cả nhân viên và tài xế.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính người dùng. |
| `username` | `VARCHAR(64)` | `NOT NULL`, `UNIQUE` | Tên đăng nhập duy nhất (`FE-01`). |
| `email` | `VARCHAR(150)` | `NOT NULL`, `UNIQUE` | Email công việc, dùng đăng nhập & đặt lại mật khẩu (`FE-04`). |
| `password_hash` | `VARCHAR(255)` | `NOT NULL` | Mật khẩu băm BCrypt. |
| `full_name` | `VARCHAR(150)` | `NOT NULL` | Họ tên hiển thị trên hệ thống và chứng từ. |
| `phone` | `VARCHAR(20)` | `NULL` | Số điện thoại liên hệ duy nhất (tài xế dùng trực tiếp cột này). |
| `avatar_url` | `TEXT` | `NULL` | Ảnh đại diện (`FE-06`). |
| `role` | `VARCHAR(20)` | `NOT NULL`, `CHECK` | Vai trò RBAC: `ADMIN`, `SALES`, `DISPATCHER`, `ACCOUNTANT`, `DRIVER`. |
| `status` | `VARCHAR(20)` | `NOT NULL`, Default `'ACTIVE'`, `CHECK` | `ACTIVE`, `LOCKED` (`FE-12`), `INACTIVE`. |
| `last_login_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm đăng nhập gần nhất. |
| `created_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người tạo tài khoản. |
| `updated_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người cập nhật gần nhất. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật (`trg_users_updated_at`). |

---

## 3. Bảng `refresh_tokens`
- **Tác dụng:** Quản lý vòng đời JWT Refresh Token để gia hạn Access Token (`FE-03`) và thu hồi phiên khi đăng xuất/khóa tài khoản (`FE-02`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính bản ghi token. |
| `user_id` | `BIGINT` | `NOT NULL`, `FK -> users(id) ON DELETE CASCADE` | Người sở hữu phiên. |
| `token_hash` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE` | Giá trị hash của Refresh Token. |
| `expires_at` | `TIMESTAMPTZ` | `NOT NULL`, `CHECK (> created_at)` | Thời điểm hết hạn. |
| `revoked_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm thu hồi (`NULL` = đang hiệu lực). |
| `device_info` | `VARCHAR(255)` | `NULL` | Thiết bị / trình duyệt đăng nhập. |
| `ip_address` | `VARCHAR(64)` | `NULL` | Địa chỉ IP nguồn. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm phát hành. |

---

## 4. Bảng `password_reset_tokens`
- **Tác dụng:** Mã xác thực dùng một lần cho luồng quên mật khẩu qua email (`FE-04`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính bản ghi. |
| `user_id` | `BIGINT` | `NOT NULL`, `FK -> users(id) ON DELETE CASCADE` | Tài khoản yêu cầu đặt lại mật khẩu. |
| `token_hash` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE` | Hash mã xác thực gửi email. |
| `expires_at` | `TIMESTAMPTZ` | `NOT NULL`, `CHECK (> created_at)` | Thời điểm hết hạn. |
| `used_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm đã sử dụng. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo yêu cầu. |

---

## 5. Bảng `audit_logs`
- **Tác dụng:** Nhật ký kiểm toán **bất biến (Append-Only)** (`FE-13`, `FE-14`) được khóa bởi trigger `trg_audit_logs_append_only` cấm `UPDATE`/`DELETE`.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính dòng log. |
| `actor_user_id` | `BIGINT` | `FK -> users(id)`, `NULL` | Người thực hiện thao tác. |
| `module` | `VARCHAR(40)` | `NOT NULL`, `CHECK` | Phân hệ: `AUTH`, `USER`, `CUSTOMER`, `MATERIAL`, `PRICING`, `QUOTATION`, `ORDER`, `DEBT`, `FLEET`, `DISPATCH`, `DRIVER_PORTAL`, `REPORTING`, `AI_ASSISTANT`. |
| `action` | `VARCHAR(60)` | `NOT NULL` | Hành động nghiệp vụ cụ thể. |
| `entity_type` | `VARCHAR(60)` | `NOT NULL` | Thực thể bị tác động. |
| `entity_id` | `BIGINT` | `NULL` | ID bản ghi bị tác động. |
| `old_values` | `JSONB` | `NULL` | Giá trị trước thay đổi. |
| `new_values` | `JSONB` | `NULL` | Giá trị sau thay đổi. |
| `reason` | `TEXT` | `NULL` | Lý do nghiệp vụ đi kèm. |
| `ip_address` | `VARCHAR(64)` | `NULL` | Địa chỉ IP nguồn. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm ghi nhận. |

---

# II. Nhóm Khách hàng & Hạn mức Công nợ (`FE-15` .. `FE-23`)

## 6. Bảng `customers`
- **Tác dụng:** Hồ sơ khách hàng 3 phân hạng (`RETAIL`, `CONTRACTOR`, `AGENT`), hạn mức trần công nợ, kỳ hạn thanh toán (`payment_term_days`) và số dư nợ hiện tại (bị chặn sửa trực tiếp bởi `trg_customers_guard_debt`, chỉ tự đồng bộ từ `debt_ledger_entries`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính khách hàng. |
| `customer_code` | `VARCHAR(32)` | `NOT NULL`, `UNIQUE` | Mã khách hàng duy nhất (VD: `KH-NT01`). |
| `name` | `VARCHAR(180)` | `NOT NULL` | Tên giao dịch khách hàng / nhà thầu. |
| `company_name` | `VARCHAR(200)` | `NULL` | Tên pháp nhân công ty (khách B2B). |
| `tax_code` | `VARCHAR(32)` | `NULL` | Mã số thuế doanh nghiệp (ẩn khỏi View AI). |
| `tier` | `VARCHAR(20)` | `NOT NULL`, `CHECK` | Phân hạng giá trọn gói: `RETAIL`, `CONTRACTOR`, `AGENT`. |
| `phone` | `VARCHAR(20)` | `NOT NULL` | SĐT liên hệ chính (ẩn khỏi View AI). |
| `email` | `VARCHAR(150)` | `NULL` | Email nhận báo giá / biên bản đối chiếu (ẩn khỏi View AI). |
| `contact_person` | `VARCHAR(120)` | `NULL` | Người đại diện làm việc trực tiếp. |
| `billing_address` | `TEXT` | `NULL` | Địa chỉ xuất chứng từ / trụ sở chính. |
| `credit_limit` | `NUMERIC(18,0)` | `NOT NULL`, Default `0`, `CHECK (>= 0)` | Trần công nợ tối đa (VND). Khách lẻ = `0` (giao dịch qua `COD`/`PREPAID`). |
| `current_debt` | `NUMERIC(18,0)` | `NOT NULL`, Default `0` | Bản chiếu số dư công nợ hiện tại; **chặn sửa tay bởi `trg_customers_guard_debt`**, chỉ cập nhật qua `trg_debt_ledger_after_insert`. |
| `payment_term_days` | `INTEGER` | `NOT NULL`, Default `30`, `CHECK (>= 0)` | Kỳ hạn thanh toán (ngày) làm mốc tính công nợ quá hạn FIFO (`FE-61`). |
| `status` | `VARCHAR(20)` | `NOT NULL`, Default `'ACTIVE'`, `CHECK` | `ACTIVE` / `INACTIVE`. |
| `notes` | `TEXT` | `NULL` | Ghi chú đặc thù giao dịch. |
| `created_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người tạo. |
| `updated_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người cập nhật. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 7. Bảng `customer_delivery_sites`
- **Tác dụng:** Quản lý nhiều địa chỉ công trình cho mỗi khách hàng kèm thẻ đường xe lớn/hẻm nhỏ (`FE-20`, `FE-76`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity, `UNIQUE (id, customer_id)` | Khóa chính địa điểm công trình (làm đích cho Composite FK từ `quotations` & `sales_orders`). |
| `customer_id` | `BIGINT` | `NOT NULL`, `FK -> customers(id) ON DELETE CASCADE` | Khách hàng sở hữu công trình. |
| `site_name` | `VARCHAR(160)` | `NOT NULL` | Tên gợi nhớ công trình. |
| `address` | `TEXT` | `NOT NULL` | Địa chỉ chi tiết công trình / kiệt hẻm. |
| `ward` | `VARCHAR(100)` | `NULL` | Phường / Xã. |
| `district` | `VARCHAR(100)` | `NULL` | Quận / Huyện. |
| `province` | `VARCHAR(100)` | `NULL` | Tỉnh / Thành phố. |
| `contact_name` | `VARCHAR(120)` | `NULL` | Chỉ huy trưởng / người nhận hàng tại bãi. |
| `contact_phone` | `VARCHAR(20)` | `NULL` | SĐT người nhận hàng tại công trình. |
| `road_access_type` | `VARCHAR(24)` | `NOT NULL`, `CHECK` | `LARGE_TRUCK` (đường lớn) hoặc `SMALL_TRUCK_ALLEY` (hẻm nhỏ, bắt buộc xe `SMALL`). |
| `is_default` | `BOOLEAN` | `NOT NULL`, Default `FALSE` | Địa điểm mặc định (tối đa 1 địa điểm active/khách qua `uq_customer_default_site`). |
| `is_active` | `BOOLEAN` | `NOT NULL`, Default `TRUE` | `FALSE` khi công trình đã hoàn công. |
| `notes` | `TEXT` | `NULL` | Lưu ý giao hàng (giờ cấm tải, vị trí đổ). |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 8. Bảng `customer_credit_limit_histories`
- **Tác dụng:** Sổ lịch sử **bất biến (Append-Only)** ghi nhận mọi lần tăng/giảm hạn mức công nợ (`FE-21`), được khóa bởi trigger `trg_credit_limit_hist_append_only` cấm `UPDATE`/`DELETE`.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính lịch sử điều chỉnh. |
| `customer_id` | `BIGINT` | `NOT NULL`, `FK -> customers(id) ON DELETE CASCADE` | Khách hàng được điều chỉnh hạn mức. |
| `old_credit_limit` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (>= 0)` | Hạn mức cũ (VND). |
| `new_credit_limit` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (>= 0)` | Hạn mức mới (VND). |
| `reason` | `TEXT` | `NOT NULL` | Lý do điều chỉnh hạn mức (bắt buộc). |
| `changed_by` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Giám đốc / Kế toán thực hiện thay đổi. |
| `changed_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm áp dụng hạn mức mới. |

---

# III. Nhóm Vật liệu Xây dựng & Tồn kho (`FE-24` .. `FE-31`)

## 9. Bảng `material_categories`
- **Tác dụng:** Nhóm danh mục vật liệu xây dựng (`FE-24`, `FE-25`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính danh mục. |
| `code` | `VARCHAR(32)` | `NOT NULL`, `UNIQUE` | Mã danh mục (VD: `CAT-SAND`). |
| `name` | `VARCHAR(120)` | `NOT NULL`, `UNIQUE` | Tên nhóm vật liệu. |
| `description` | `TEXT` | `NULL` | Mô tả nhóm vật liệu. |
| `is_active` | `BOOLEAN` | `NOT NULL`, Default `TRUE` | Trạng thái kinh doanh. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 10. Bảng `materials`
- **Tác dụng:** Danh mục vật liệu kinh doanh, ĐVT chuẩn, tồn kho vật lý và lượng đang giữ chỗ (`FE-26` .. `FE-30`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính vật liệu. |
| `category_id` | `BIGINT` | `NOT NULL`, `FK -> material_categories(id)` | Nhóm vật liệu. |
| `sku` | `VARCHAR(40)` | `NOT NULL`, `UNIQUE` | Mã vật liệu nội bộ duy nhất (VD: `VL-CAT-VANG`). |
| `name` | `VARCHAR(160)` | `NOT NULL` | Tên thương mại vật liệu. |
| `specification` | `TEXT` | `NULL` | Quy cách kỹ thuật. |
| `unit` | `VARCHAR(20)` | `NOT NULL`, `CHECK` | ĐVT chuẩn: `M3` (kiểm tải theo `capacity_m3`), `TON` (kiểm tải theo `capacity_tons`), và `BAG`, `PIECE`, `KG` (**không kiểm tải trọng xe** do không quy đổi mật độ theo `LI-3`). |
| `stock_quantity` | `NUMERIC(14,3)` | `NOT NULL`, Default `0.000`, `CHECK (>= 0)` | Tồn kho vật lý tại bãi. |
| `reserved_quantity` | `NUMERIC(14,3)` | `NOT NULL`, Default `0.000`, `CHECK (>= 0)` | Khối lượng giữ chỗ cho đơn đã xác nhận chưa giao hết. |
| `min_stock_threshold` | `NUMERIC(14,3)` | `NOT NULL`, Default `0.000`, `CHECK (>= 0)` | Ngưỡng cảnh báo tồn kho thấp. |
| `is_active` | `BOOLEAN` | `NOT NULL`, Default `TRUE` | `FALSE` khi ngừng kinh doanh (`FE-29`). |
| `created_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người tạo. |
| `updated_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người cập nhật. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 11. Bảng `stock_movements`
- **Tác dụng:** Nhật ký biến động kho **bất biến (Append-Only)** (`FE-31`), tách tường minh biến động tồn vật lý (`stock_delta`) và biến động tồn giữ chỗ (`reserved_delta`), được khóa bởi trigger `trg_stock_movements_append_only`.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính biến động kho. |
| `material_id` | `BIGINT` | `NOT NULL`, `FK -> materials(id)` | Vật liệu phát sinh biến động. |
| `movement_type` | `VARCHAR(30)` | `NOT NULL`, `CHECK` | `STOCK_IN`, `STOCK_OUT_DELIVERY`, `RESERVE`, `RELEASE_RESERVE`, `ADJUSTMENT`. |
| `stock_delta` | `NUMERIC(14,3)` | `NOT NULL`, Default `0.000` | Biến động lên tồn vật lý `stock_quantity` (VD: `-10` khi xuất giao chuyến, `0` khi chỉ giải phóng giữ chỗ). |
| `reserved_delta` | `NUMERIC(14,3)` | `NOT NULL`, Default `0.000` | Biến động lên tồn giữ chỗ `reserved_quantity` (VD: `-30` khi giải phóng phần chưa giao lúc chốt đơn dở dang). `CHECK (stock_delta <> 0 OR reserved_delta <> 0)`. |
| `stock_after` | `NUMERIC(14,3)` | `NOT NULL`, `CHECK (>= 0)` | Tồn vật lý ngay sau giao dịch. |
| `reserved_after` | `NUMERIC(14,3)` | `NOT NULL`, `CHECK (>= 0)` | Tồn giữ chỗ ngay sau giao dịch. |
| `reference_type` | `VARCHAR(30)` | `NOT NULL`, `CHECK` | Chứng từ gốc: `ORDER`, `TRIP` (chuẩn cho mọi lệnh xuất giao chuyến), `MANUAL`, `PARTIAL_CLOSE`. |
| `reference_id` | `BIGINT` | `NULL` | ID chứng từ gốc. |
| `note` | `TEXT` | `NULL` | Diễn giải lý do. |
| `created_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người thực hiện. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm ghi nhận. |

---

# IV. Nhóm Bảng giá Lịch sử Bất biến & Đặt trước (`FE-32` .. `FE-37`)

## 12. Bảng `material_prices`
- **Tác dụng:** Quản lý đơn giá bán trọn gói theo `(vật liệu, hạng khách)` hỗ trợ lịch giá quá khứ, hiện hành và đặt lịch tương lai (`FE-33`). `excl_material_prices_no_overlap` chặn chồng lấn thời gian `[effective_from, effective_to)`. Trigger `trg_material_prices_immutable` cấm xóa/sửa đơn giá hoặc ngày bắt đầu của giá đã kích hoạt (`effective_from <= NOW()`); chính sách không đóng lùi thời điểm `effective_to` được quản lý tại `PricingService` để tránh lệch đồng hồ giữa JVM và DB.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity, `UNIQUE (id, material_id)` | Khóa chính bản ghi giá (làm đích cho Composite FK từ `quotation_items` & `sales_order_items`). |
| `material_id` | `BIGINT` | `NOT NULL`, `FK -> materials(id)` | Vật liệu được định giá. |
| `customer_tier` | `VARCHAR(20)` | `NOT NULL`, `CHECK` | `RETAIL`, `CONTRACTOR`, `AGENT`. |
| `all_in_unit_price` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (> 0)` | Đơn giá trọn gói đã gồm vận chuyển (VND nguyên). |
| `effective_from` | `TIMESTAMPTZ` | `NOT NULL` | Thời điểm bắt đầu áp dụng. |
| `effective_to` | `TIMESTAMPTZ` | `NULL`, `CHECK (> effective_from)` | Thời điểm kết thúc (nửa khoảng mở bên phải, `NULL` = vô thời hạn). |
| `note` | `TEXT` | `NULL` | Lý do điều chỉnh giá. |
| `created_by` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Người thiết lập giá. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo bản ghi. |

---

# V. Nhóm Báo giá (`FE-38` .. `FE-44`)

## 13. Bảng `quotations`
- **Tác dụng:** Quản lý báo giá gửi khách hàng (`FE-38` .. `FE-44`). Cột `total_amount` được `QuotationService` tính và đồng bộ trong cùng `@Transactional` khi thêm/sửa/xóa `quotation_items`.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính báo giá. |
| `quotation_code` | `VARCHAR(32)` | `NOT NULL`, `UNIQUE` | Mã báo giá (`fn_next_document_code('BG')`). |
| `customer_id` | `BIGINT` | `NOT NULL`, `FK -> customers(id)` | Khách hàng nhận báo giá. |
| `delivery_site_id` | `BIGINT` | Composite `FK (delivery_site_id, customer_id)`, `NULL` | Công trình dự kiến giao (bắt buộc thuộc đúng `customer_id`; cho phép `NULL`). |
| `customer_tier_snapshot` | `VARCHAR(20)` | `NOT NULL`, `CHECK` | Snapshot hạng khách lúc báo giá. |
| `road_access_type` | `VARCHAR(24)` | `NOT NULL`, `CHECK` | Điều kiện đường vào (`LARGE_TRUCK` / `SMALL_TRUCK_ALLEY`). |
| `status` | `VARCHAR(20)` | `NOT NULL`, Default `'DRAFT'`, `CHECK` | `DRAFT`, `SENT`, `APPROVED`, `CONVERTED`, `EXPIRED`, `CANCELLED`. |
| `valid_from` | `DATE` | `NOT NULL` | Ngày bắt đầu hiệu lực. |
| `valid_until` | `DATE` | `NOT NULL`, `CHECK (>= valid_from)` | Ngày hết hiệu lực. |
| `total_amount` | `NUMERIC(18,0)` | `NOT NULL`, Default `0`, `CHECK (>= 0)` | Tổng giá trị báo giá (duy trì trong transaction bởi `QuotationService` = tổng `line_total`). |
| `delivery_notes` | `TEXT` | `NULL` | Ghi chú giao hàng in trên PDF gửi khách. |
| `internal_notes` | `TEXT` | `NULL` | Ghi chú nội bộ. |
| `created_by` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Người lập báo giá. |
| `updated_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người cập nhật gần nhất. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 14. Bảng `quotation_items`
- **Tác dụng:** Chi tiết vật liệu và đơn giá trọn gói được khóa trên báo giá (`FE-39`, `FE-40`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính dòng báo giá. |
| `quotation_id` | `BIGINT` | `NOT NULL`, `FK -> quotations(id) ON DELETE CASCADE` | Báo giá cha. |
| `material_id` | `BIGINT` | `NOT NULL`, `FK -> materials(id)` | Vật liệu chào bán (`UNIQUE (quotation_id, material_id)`). |
| `material_price_id` | `BIGINT` | Composite `FK (material_price_id, material_id)`, `NULL` | Tham chiếu lịch giá gốc (bắt buộc thuộc đúng `material_id`; cho phép `NULL`). |
| `unit_snapshot` | `VARCHAR(20)` | `NOT NULL` | Snapshot ĐVT tại thời điểm báo giá. |
| `quantity` | `NUMERIC(14,3)` | `NOT NULL`, `CHECK (> 0)` | Khối lượng chào bán. |
| `unit_price_snapshot` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (>= 0)` | Đơn giá trọn gói khóa cho báo giá (VND). |
| `line_total` | `NUMERIC(18,0)` | `GENERATED ALWAYS AS (ROUND(quantity * unit_price_snapshot, 0)) STORED` | Thành tiền dòng tự động tính. |
| `notes` | `TEXT` | `NULL` | Ghi chú dòng hàng. |

---

# VI. Nhóm Đơn hàng & Duyệt Hạn mức Công nợ (`FE-45` .. `FE-53`, `FE-59` .. `FE-60`)

## 15. Bảng `sales_orders`
- **Tác dụng:** Quản lý vòng đời đơn hàng 7 trạng thái, tách rõ phương thức thanh toán (`CREDIT_LEDGER` / `COD` / `PREPAID`) và ép buộc lý do đóng (`chk_orders_close_audit`). Máy trạng thái chuyển đổi đơn, điều kiện đóng `PARTIALLY_COMPLETED`/`CANCELLED` và đồng bộ `ordered_total_amount`/`delivered_total_amount` do `SalesOrderService` & `DriverPortalService` quản lý trong `@Transactional`.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính đơn hàng. |
| `order_code` | `VARCHAR(32)` | `NOT NULL`, `UNIQUE` | Mã đơn hàng duy nhất (`fn_next_document_code('DH')`). |
| `quotation_id` | `BIGINT` | `FK -> quotations(id)`, `NULL`, Partial `UNIQUE` | Báo giá gốc (nếu chuyển đổi từ báo giá). |
| `customer_id` | `BIGINT` | `NOT NULL`, `FK -> customers(id)` | Khách hàng đặt mua. |
| `delivery_site_id` | `BIGINT` | Composite `FK (delivery_site_id, customer_id)`, `NULL` | Công trình giao hàng đã chọn (bắt buộc thuộc đúng `customer_id`; cho phép `NULL` với địa chỉ phát sinh). |
| `delivery_address_snapshot` | `TEXT` | `NOT NULL` | Snapshot địa chỉ giao bất biến. |
| `delivery_contact_name` | `VARCHAR(120)` | `NULL` | Người nhận hàng tại công trình. |
| `delivery_contact_phone` | `VARCHAR(20)` | `NULL` | SĐT người nhận hàng tại công trình. |
| `road_access_type` | `VARCHAR(24)` | `NOT NULL`, `CHECK` | `LARGE_TRUCK` / `SMALL_TRUCK_ALLEY`. |
| `customer_tier_snapshot` | `VARCHAR(20)` | `NOT NULL`, `CHECK` | Snapshot hạng khách lúc lên đơn. |
| `payment_mode` | `VARCHAR(20)` | `NOT NULL`, Default `'CREDIT_LEDGER'`, `CHECK` | `CREDIT_LEDGER` (ghi nợ, áp dụng kiểm tra hạn mức), `COD` (thu tiền khi giao, bỏ qua chặn `credit_limit = 0`), `PREPAID` (trả trước). |
| `status` | `VARCHAR(24)` | `NOT NULL`, Default `'NEW'`, `CHECK` | `NEW`, `PENDING_APPROVAL`, `CONFIRMED`, `IN_DELIVERY`, `COMPLETED`, `PARTIALLY_COMPLETED`, `CANCELLED`. |
| `ordered_total_amount` | `NUMERIC(18,0)` | `NOT NULL`, Default `0`, `CHECK (>= 0)` | Tổng giá trị đặt (duy trì trong transaction bởi `SalesOrderService` từ `sales_order_items`). |
| `delivered_total_amount` | `NUMERIC(18,0)` | `NOT NULL`, Default `0`, `CHECK (>= 0)` | Tổng giá trị thực giao (duy trì trong transaction bởi `DriverPortalService` = tổng `trip_amount` các chuyến `DELIVERED`). |
| `credit_check_exceeded` | `BOOLEAN` | `NOT NULL`, Default `FALSE` | Cờ đánh dấu vượt hạn mức rủi ro tín dụng. |
| `expected_delivery_date` | `DATE` | `NULL` | Ngày khách hẹn bắt đầu giao. |
| `notes` | `TEXT` | `NULL` | Ghi chú đơn hàng. |
| `closed_reason` | `TEXT` | `NULL` | Lý do chốt đơn dở dang / hủy đơn (**bắt buộc không rỗng** khi `CANCELLED`/`PARTIALLY_COMPLETED` qua `chk_orders_close_audit`). |
| `closed_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người đóng/hủy đơn (bắt buộc khi `CANCELLED`/`PARTIALLY_COMPLETED`). |
| `closed_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm đóng/hủy đơn (bắt buộc khi `CANCELLED`/`PARTIALLY_COMPLETED`). |
| `created_by` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Người tạo đơn. |
| `updated_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người cập nhật gần nhất. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 16. Bảng `sales_order_items`
- **Tác dụng:** Theo dõi chi tiết khối lượng `Đặt` – `Đang điều xe` – `Đã giao` – `Đã giải phóng` – `Còn lại` cho từng loại vật liệu (`FE-46`, `FE-52`). Ràng buộc DB `CHECK (scheduled + delivered + released <= ordered)` bảo vệ không giao vượt số đặt; việc cập nhật `scheduled_quantity`, `delivered_quantity`, `delivered_line_total` và khóa sửa kỳ đóng do `DispatchService`/`DriverPortalService`/`SalesOrderService` quản lý trong cùng transaction.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính dòng đơn hàng (cùng `(id, order_id, material_id)` là đích Composite FK từ `delivery_trips`). |
| `order_id` | `BIGINT` | `NOT NULL`, `FK -> sales_orders(id) ON DELETE CASCADE` | Đơn hàng cha. |
| `material_id` | `BIGINT` | `NOT NULL`, `FK -> materials(id)` | Vật liệu đặt mua (`UNIQUE (order_id, material_id)`). |
| `material_price_id` | `BIGINT` | Composite `FK (material_price_id, material_id)`, `NULL` | Tham chiếu lịch giá gốc (bắt buộc thuộc đúng `material_id`; cho phép `NULL`). |
| `unit_snapshot` | `VARCHAR(20)` | `NOT NULL` | Snapshot ĐVT của mặt hàng. |
| `ordered_quantity` | `NUMERIC(14,3)` | `NOT NULL`, `CHECK (> 0)` | Khối lượng đặt ban đầu. |
| `scheduled_quantity` | `NUMERIC(14,3)` | `NOT NULL`, Default `0.000`, `CHECK (>= 0)` | Tổng khối lượng các chuyến mở (`ASSIGNED`/`ACCEPTED`/`IN_TRANSIT`) — duy trì bởi `DispatchService`. |
| `delivered_quantity` | `NUMERIC(14,3)` | `NOT NULL`, Default `0.000`, `CHECK (>= 0)` | Tổng khối lượng các chuyến `DELIVERED` — duy trì bởi `DriverPortalService`. |
| `released_quantity` | `NUMERIC(14,3)` | `NOT NULL`, Default `0.000`, `CHECK (>= 0)` | Khối lượng giải phóng về kho khi chốt đơn dở dang (`PARTIALLY_COMPLETED`). |
| `remaining_quantity` | `NUMERIC(14,3)` | `GENERATED ALWAYS AS (ordered_quantity - delivered_quantity - released_quantity) STORED` | Khối lượng còn lại chưa hoàn tất giao. |
| `unscheduled_quantity` | `NUMERIC(14,3)` | `GENERATED ALWAYS AS (ordered_quantity - scheduled_quantity - delivered_quantity - released_quantity) STORED` | Khối lượng chưa phân chuyến hiển thị trên hàng chờ điều phối (`FE-73`). |
| `unit_price_snapshot` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (>= 0)` | Đơn giá trọn gói khóa cứng cho dòng đơn. |
| `ordered_line_total` | `NUMERIC(18,0)` | `GENERATED ALWAYS AS (ROUND(ordered_quantity * unit_price_snapshot, 0)) STORED` | Thành tiền đặt ban đầu. |
| `delivered_line_total` | `NUMERIC(18,0)` | `NOT NULL`, Default `0`, `CHECK (>= 0)` | Tổng tiền thực giao (duy trì bởi `DriverPortalService` = `SUM(trip_amount)` của các chuyến `DELIVERED`). |
| `notes` | `TEXT` | `NULL` | Ghi chú riêng mặt hàng. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 17. Bảng `credit_approval_requests`
- **Tác dụng:** Quản lý phê duyệt vượt hạn mức tín dụng (`FE-49`, `FE-59`, `FE-60`) tính đủ rủi ro tổng (công nợ hiện tại + hàng đã đặt chưa giao của các đơn mở + đơn mới).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính phiếu duyệt. |
| `order_id` | `BIGINT` | `NOT NULL`, `FK -> sales_orders(id) ON DELETE CASCADE` | Đơn hàng `PENDING_APPROVAL` (tối đa 1 phiếu `PENDING`/đơn). |
| `current_debt_snapshot` | `NUMERIC(18,0)` | `NOT NULL` | Công nợ hiện tại trên sổ cái lúc tạo yêu cầu. |
| `open_orders_amount_snapshot` | `NUMERIC(18,0)` | `NOT NULL`, Default `0`, `CHECK (>= 0)` | Tổng giá trị hàng chưa giao của các đơn `CONFIRMED`/`IN_DELIVERY` khác của cùng khách hàng. |
| `order_amount_snapshot` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (>= 0)` | Giá trị đơn hàng mới. |
| `projected_debt` | `NUMERIC(18,0)` | `GENERATED ALWAYS AS (current_debt_snapshot + open_orders_amount_snapshot + order_amount_snapshot) STORED` | Tổng rủi ro công nợ dự kiến. |
| `credit_limit_snapshot` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (>= 0)` | Hạn mức trần lúc gửi duyệt. |
| `exceeded_amount` | `NUMERIC(18,0)` | `GENERATED ALWAYS AS (GREATEST(projected_debt - credit_limit_snapshot, 0)) STORED` | Số tiền vượt hạn mức. |
| `status` | `VARCHAR(20)` | `NOT NULL`, Default `'PENDING'`, `CHECK` | `PENDING`, `APPROVED`, `REJECTED`. |
| `requested_by` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Nhân viên kinh doanh gửi yêu cầu. |
| `requested_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm gửi yêu cầu. |
| `reviewed_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Kế toán / Giám đốc duyệt. |
| `reviewed_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm ra quyết định. |
| `decision_reason` | `TEXT` | `NULL` | Lý do duyệt/từ chối (**bắt buộc không rỗng** khi không còn `PENDING`). |

---

# VII. Nhóm Đội xe & Tài xế (`FE-64` .. `FE-72`)

## 18. Bảng `vehicles`
- **Tác dụng:** Quản lý đội xe tải nội bộ phân hạng `LARGE` / `SMALL`, thông số tải trọng theo đăng kiểm (`capacity_m3`, `capacity_tons`), hạn đăng kiểm & bảo hiểm (`FE-64` .. `FE-68`). Cả 2 cột tải trọng đều `NOT NULL` vì xe ben luôn có đủ thể tích thùng (`M3`) lẫn tải trọng (`TON`); `DispatchService` chỉ kiểm tải khi ĐVT vật liệu là `M3` hoặc `TON` (**không kiểm tải với `BAG`/`PIECE`/`KG`** theo `LI-3`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính phương tiện. |
| `license_plate` | `VARCHAR(24)` | `NOT NULL`, `UNIQUE` | Biển số xe (VD: `43C-112.88`). |
| `vehicle_class` | `VARCHAR(16)` | `NOT NULL`, `CHECK` | `LARGE` (đường lớn), `SMALL` (vào kiệt/hẻm nhỏ). |
| `brand_model` | `VARCHAR(120)` | `NOT NULL` | Hãng và dòng xe. |
| `capacity_m3` | `NUMERIC(10,2)` | `NOT NULL`, `CHECK (> 0)` | Dung tích thùng xe (m³) — kiểm tải với vật liệu `M3`. |
| `capacity_tons` | `NUMERIC(10,2)` | `NOT NULL`, `CHECK (> 0)` | Tải trọng đăng kiểm (tấn) — kiểm tải với vật liệu `TON`. |
| `inspection_expiry_date` | `DATE` | `NULL` | Hạn đăng kiểm xe (`DispatchService` kiểm tra trước khi phân chuyến). |
| `insurance_expiry_date` | `DATE` | `NULL` | Hạn bảo hiểm TNDS (`DispatchService` kiểm tra trước khi phân chuyến). |
| `status` | `VARCHAR(20)` | `NOT NULL`, Default `'AVAILABLE'`, `CHECK` | Trạng thái thủ công: `AVAILABLE`, `MAINTENANCE`, `INACTIVE` (`BUSY` tính động qua `v_fleet_live_status`). |
| `notes` | `TEXT` | `NULL` | Ghi chú kỹ thuật. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm thêm xe. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 19. Bảng `vehicle_maintenance_logs`
- **Tác dụng:** Nhật ký bảo dưỡng, sửa chữa, đăng kiểm và chi phí bảo trì phương tiện (`FE-69`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính phiếu bảo dưỡng. |
| `vehicle_id` | `BIGINT` | `NOT NULL`, `FK -> vehicles(id) ON DELETE CASCADE` | Xe được bảo dưỡng. |
| `maintenance_type` | `VARCHAR(24)` | `NOT NULL`, `CHECK` | `ROUTINE`, `REPAIR`, `INSPECTION`, `TIRE`, `OTHER`. |
| `title` | `VARCHAR(180)` | `NOT NULL` | Tiêu đề công việc. |
| `description` | `TEXT` | `NULL` | Chi tiết sửa chữa / phụ tùng. |
| `maintenance_date` | `DATE` | `NOT NULL` | Ngày bắt đầu bảo dưỡng. |
| `completed_date` | `DATE` | `NULL`, `CHECK (>= maintenance_date)` | Ngày hoàn tất. |
| `odometer_km` | `INTEGER` | `NULL` | Số công-tơ-mét lúc bảo dưỡng. |
| `cost_amount` | `NUMERIC(18,0)` | `NOT NULL`, Default `0`, `CHECK (>= 0)` | Chi phí sửa chữa/bảo dưỡng (VND). |
| `service_provider` | `VARCHAR(160)` | `NULL` | Gara / trung tâm đăng kiểm. |
| `status` | `VARCHAR(20)` | `NOT NULL`, Default `'SCHEDULED'`, `CHECK` | `SCHEDULED`, `IN_PROGRESS`, `COMPLETED`. |
| `recorded_by` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Người ghi nhận. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 20. Bảng `drivers`
- **Tác dụng:** Hồ sơ chuyên môn của tài xế gắn 1-1 với `users` (`FE-70` .. `FE-72`). Dùng `users.phone` làm nguồn SĐT duy nhất; trạng thái `ON_TRIP` tính động qua `v_driver_live_status`.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính tài xế. |
| `user_id` | `BIGINT` | `NOT NULL`, `UNIQUE`, `FK -> users(id)` | Tài khoản đăng nhập tương ứng. |
| `driver_code` | `VARCHAR(32)` | `NOT NULL`, `UNIQUE` | Mã tài xế nội bộ (VD: `TX-001`). |
| `license_number` | `VARCHAR(40)` | `NOT NULL`, `UNIQUE` | Số giấy phép lái xe (ẩn khỏi View AI). |
| `license_class` | `VARCHAR(16)` | `NOT NULL`, `CHECK` | `B2`, `C`, `D`, `E`, `FC` (`DispatchService` kiểm tra hạng bằng hợp lệ theo loại xe). |
| `license_expiry_date` | `DATE` | `NULL` | Ngày hết hạn bằng lái (`DispatchService` kiểm tra trước khi phân chuyến). |
| `default_vehicle_id` | `BIGINT` | `FK -> vehicles(id)`, `NULL` | Xe phụ trách mặc định. |
| `availability_status` | `VARCHAR(20)` | `NOT NULL`, Default `'AVAILABLE'`, `CHECK` | Trạng thái thủ công: `AVAILABLE`, `OFF_DUTY`, `INACTIVE`. |
| `notes` | `TEXT` | `NULL` | Ghi chú thêm. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

# VIII. Nhóm Kỳ Kế toán (`FE-62`, `FE-63`)

## 21. Bảng `accounting_periods`
- **Tác dụng:** Quản lý kỳ chốt sổ tháng (`OPEN` / `CLOSED`) với GiST constraint chặn các kỳ chồng lấn. DB khóa các thao tác ghi sổ cái, phiếu thu và chuyến `DELIVERED` vào kỳ `CLOSED` (`fn_assert_period_open`); checklist chi tiết trước khi chốt kỳ (POD chưa duyệt, COD chờ nộp, đơn chờ duyệt) và quy trình mở lại kỳ có lý do do `AccountingPeriodService` quản lý để trả thông báo cụ thể cho UI.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính kỳ kế toán. |
| `period_code` | `VARCHAR(16)` | `NOT NULL`, `UNIQUE` | Mã kỳ (VD: `2026-11`, `2026-12`). |
| `period_start` | `DATE` | `NOT NULL` | Ngày đầu kỳ. |
| `period_end` | `DATE` | `NOT NULL`, `CHECK (>= period_start)` | Ngày cuối kỳ (không chồng lấn qua `excl_accounting_periods_no_overlap`). |
| `status` | `VARCHAR(16)` | `NOT NULL`, Default `'OPEN'`, `CHECK` | `OPEN` / `CLOSED`. |
| `closed_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người thực hiện chốt sổ (bắt buộc khi `CLOSED`). |
| `closed_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm chốt sổ. |
| `reopened_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người mở lại kỳ đã chốt (bắt buộc khi chuyển `CLOSED -> OPEN`). |
| `reopened_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm mở lại kỳ. |
| `reopen_reason` | `TEXT` | `NULL` | Lý do mở lại kỳ đã chốt (bắt buộc không rỗng khi mở lại). |
| `notes` | `TEXT` | `NULL` | Ghi chú kỳ kế toán. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

# IX. Nhóm Điều phối Chuyến, Đổi xe & Chứng từ POD (`FE-73` .. `FE-87`, `FE-63`)

## 22. Bảng `delivery_trips`
- **Tác dụng:** Bảng lõi của Logistics & Driver Portal. DB giữ các bất biến cấu trúc: `1 chuyến = 1 vật liệu` (Composite FK), chống trùng khung giờ xe/tài xế (GiST), cấm xóa & đảo trạng thái kết thúc (`DELIVERED`/`FAILED`/`CANCELLED`), khóa bất biến toàn bộ trường liên kết & tài chính của chuyến `DELIVERED` (gồm cả `order_id`, `order_item_id`, `material_id`) và khóa kỳ kế toán (`fn_validate_trip_immutable_and_period`). Các chính sách điều phối do `DispatchService` & `DriverPortalService` quản lý.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính chuyến giao hàng. |
| `trip_code` | `VARCHAR(32)` | `NOT NULL`, `UNIQUE` | Mã chuyến duy nhất (`fn_next_document_code('CH')`). |
| `order_id` | `BIGINT` | `NOT NULL`, Composite `FK` | Đơn hàng gốc (`DispatchService` kiểm tra đơn phải `CONFIRMED` hoặc `IN_DELIVERY`). |
| `order_item_id` | `BIGINT` | `NOT NULL`, Composite `FK` | Dòng vật liệu duy nhất của chuyến (`1 chuyến = 1 vật liệu`). |
| `material_id` | `BIGINT` | `NOT NULL`, Composite `FK` | Vật liệu chở trên chuyến (khớp cứng với `order_item` qua Composite FK). |
| `vehicle_id` | `BIGINT` | `NOT NULL`, `FK -> vehicles(id)` | Xe được điều động (bất biến sau khi `DELIVERED`). |
| `driver_id` | `BIGINT` | `NOT NULL`, `FK -> drivers(id)` | Tài xế phụ trách (bất biến sau khi `DELIVERED`). |
| `quantity` | `NUMERIC(14,3)` | `NOT NULL`, `CHECK (> 0)` | Khối lượng chở của chuyến (`DispatchService` kiểm tải với `M3`/`TON`; bất biến sau khi `DELIVERED`). |
| `unit_price_snapshot` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (>= 0)` | Đơn giá trọn gói (`DispatchService` sao chép từ `sales_order_items`; bất biến sau khi `DELIVERED`). |
| `trip_amount` | `NUMERIC(18,0)` | `GENERATED ALWAYS AS (ROUND(quantity * unit_price_snapshot, 0)) STORED` | Thành tiền của chuyến (nguồn duy nhất cho doanh thu & `DEBIT` sổ cái). |
| `status` | `VARCHAR(20)` | `NOT NULL`, Default `'ASSIGNED'`, `CHECK` | `ASSIGNED`, `ACCEPTED`, `IN_TRANSIT`, `DELIVERED`, `FAILED`, `CANCELLED` (chuyển trạng thái trung gian do Service quản lý; DB khóa cứng 3 trạng thái kết thúc). |
| `scheduled_date` | `DATE` | `NOT NULL` | Ngày điều phối. |
| `scheduled_start_at` | `TIMESTAMPTZ` | `NOT NULL` | Giờ bắt đầu dự kiến (khóa GiST chống trùng lịch). |
| `scheduled_end_at` | `TIMESTAMPTZ` | `NOT NULL`, `CHECK (> scheduled_start_at)` | Giờ kết thúc dự kiến (khóa GiST chống trùng lịch). |
| `accepted_at` | `TIMESTAMPTZ` | `NULL` | Mốc tài xế nhận chuyến (`FE-83`). |
| `departed_at` | `TIMESTAMPTZ` | `NULL` | Mốc xe xuất bãi (`FE-84`). |
| `delivered_at` | `TIMESTAMPTZ` | `NULL`, `CHECK` | Mốc hoàn tất giao hàng (bắt buộc khi `DELIVERED`, bị khóa khi kỳ đã đóng). |
| `failed_at` | `TIMESTAMPTZ` | `NULL`, `CHECK` | Mốc giao thất bại (bắt buộc khi `FAILED`). |
| `failure_reason` | `TEXT` | `NULL`, `CHECK` | Lý do giao thất bại (bắt buộc khi `FAILED`). |
| `cancelled_at` | `TIMESTAMPTZ` | `NULL`, `CHECK` | Mốc hủy chuyến trước xuất phát (bắt buộc khi `CANCELLED`). |
| `cancel_reason` | `TEXT` | `NULL`, `CHECK` | Lý do hủy chuyến (bắt buộc khi `CANCELLED`). |
| `dispatcher_notes` | `TEXT` | `NULL` | Ghi chú điều phối. |
| `driver_notes` | `TEXT` | `NULL` | Ghi chú tài xế tại hiện trường. |
| `pod_verified` | `BOOLEAN` | `NOT NULL`, Default `FALSE` | Kế toán đã đối soát ảnh POD hợp lệ (`FE-63`; bắt buộc `TRUE` mới cho đóng kỳ kế toán). |
| `pod_verified_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Kế toán đối soát POD. |
| `pod_verified_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm đối soát POD. |
| `pod_verification_note` | `TEXT` | `NULL` | Ghi chú đối soát POD. |
| `dispatched_by` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Điều phối viên lập chuyến. |
| `updated_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người cập nhật chuyến gần nhất. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo chuyến. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 23. Bảng `trip_reassignment_logs`
- **Tác dụng:** Lịch sử **bất biến (Append-Only)** đổi xe/đổi tài xế (`FE-78`), được `DispatchService` ghi chủ động với lý do bắt buộc (`chk_reassign_reason_non_empty`), khóa `UPDATE`/`DELETE` bằng `trg_trip_reassignment_append_only` và bảo vệ chuyến gốc bằng `ON DELETE RESTRICT`.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính lịch sử điều chuyển. |
| `trip_id` | `BIGINT` | `NOT NULL`, `FK -> delivery_trips(id) ON DELETE RESTRICT` | Chuyến bị thay đổi phân công (không thể xóa chuyến khi đã có lịch sử). |
| `old_vehicle_id` | `BIGINT` | `NOT NULL`, `FK -> vehicles(id)` | Xe cũ. |
| `new_vehicle_id` | `BIGINT` | `NOT NULL`, `FK -> vehicles(id)` | Xe mới. |
| `old_driver_id` | `BIGINT` | `NOT NULL`, `FK -> drivers(id)` | Tài xế cũ. |
| `new_driver_id` | `BIGINT` | `NOT NULL`, `FK -> drivers(id)` | Tài xế mới (`CHECK` phải thay đổi ít nhất xe hoặc tài xế). |
| `reason` | `TEXT` | `NOT NULL`, `CHECK (LENGTH(TRIM(reason)) > 0)` | Lý do điều chuyển bắt buộc từ điều phối viên. |
| `reassigned_by` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Điều phối viên thực hiện thay đổi. |
| `reassigned_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm điều chuyển. |

---

## 24. Bảng `trip_pod_attachments`
- **Tác dụng:** Lưu ảnh chứng từ giao hàng tại bãi và phiếu ký nhận (POD) tải lên từ Driver Portal (`FE-85`, `FE-63`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính tệp POD. |
| `trip_id` | `BIGINT` | `NOT NULL`, `FK -> delivery_trips(id) ON DELETE RESTRICT` | Chuyến giao tương ứng (bảo toàn lịch sử chứng từ POD). |
| `file_url` | `TEXT` | `NOT NULL` | Đường dẫn ảnh trên Object Storage. |
| `file_name` | `VARCHAR(255)` | `NOT NULL` | Tên tệp ảnh. |
| `mime_type` | `VARCHAR(100)` | `NULL` | Định dạng tệp. |
| `file_size_bytes` | `BIGINT` | `NULL`, `CHECK (>= 0)` | Dung lượng tệp (byte). |
| `attachment_type` | `VARCHAR(24)` | `NOT NULL`, Default `'DELIVERY_PHOTO'`, `CHECK` | `DELIVERY_PHOTO`, `SIGNED_RECEIPT`, `OTHER`. |
| `captured_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm chụp ảnh tại công trình. |
| `uploaded_by` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Người tải lên. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm lưu. |

---

# X. Nhóm Thu tiền, Nộp lô COD, Sổ cái Công nợ & Đối chiếu (`FE-54` .. `FE-63`)

## 25. Bảng `payments`
- **Tác dụng:** Phiếu thu tiền mặt hoặc chuyển khoản (`FE-57`, `FE-58`) hỗ trợ thanh toán gộp tổng công nợ, đính kèm ảnh UNC/biên lai và quy trình hủy/đảo phiếu thu (`POSTED -> VOIDED`). Với đơn COD, `payment_date` lưu **thời điểm khách trả tiền cho tài xế (`collected_at`)** để biên bản đối chiếu cuối tháng của khách luôn chính xác.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính phiếu thu. |
| `receipt_code` | `VARCHAR(32)` | `NOT NULL`, `UNIQUE` | Số phiếu thu (`fn_next_document_code('PT')`). |
| `customer_id` | `BIGINT` | `NOT NULL`, `FK -> customers(id)` | Khách hàng thanh toán. |
| `amount` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (> 0)` | Số tiền thực thu (VND). |
| `payment_method` | `VARCHAR(20)` | `NOT NULL`, `CHECK` | `CASH` / `BANK_TRANSFER`. |
| `payment_date` | `TIMESTAMPTZ` | `NOT NULL` | Ngày giờ thực tế khách trả tiền (với COD = `collected_at`). |
| `bank_reference_no` | `VARCHAR(100)` | `NULL` | Mã giao dịch / sao kê ngân hàng. |
| `payer_name` | `VARCHAR(150)` | `NULL` | Tên người nộp / chủ tài khoản. |
| `receipt_attachment_url` | `TEXT` | `NULL` | Đường dẫn ảnh biên lai / UNC chuyển khoản. |
| `status` | `VARCHAR(16)` | `NOT NULL`, Default `'POSTED'`, `CHECK` | `POSTED` / `VOIDED` (không cho sửa số tiền sau khi lập; hủy phải đi kèm bút toán đảo). |
| `voided_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người hủy phiếu thu. |
| `voided_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm hủy phiếu thu. |
| `void_reason` | `TEXT` | `NULL` | Lý do hủy bắt buộc khi `VOIDED`. |
| `note` | `TEXT` | `NULL` | Diễn giải thanh toán. |
| `recorded_by` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Kế toán lập phiếu. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 26. Bảng `driver_cash_handovers`
- **Tác dụng:** Bảng **lô nộp tiền mặt** của tài xế về quỹ kế toán cuối ca/cuối ngày. Cho phép 1 tài xế bàn giao gộp nhiều chuyến COD trong một lần nộp duy nhất (`1 handover -> N driver_cash_collections`), tách biệt hoàn toàn thời điểm nộp quỹ (`handed_over_at`) với thời điểm khách trả tiền (`collected_at`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính phiếu bàn giao lô tiền mặt. |
| `handover_code` | `VARCHAR(32)` | `NOT NULL`, `UNIQUE` | Mã lô nộp tiền (`fn_next_document_code('NT')`, VD: `NT-202612-0001`). |
| `driver_id` | `BIGINT` | `NOT NULL`, `FK -> drivers(id)` | Tài xế bàn giao tiền mặt. |
| `handed_over_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm kế toán kiểm đếm và nhận tiền vào quỹ. |
| `total_amount` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (> 0)` | Tổng tiền mặt tài xế nộp trong lô này (VND). |
| `received_by` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Kế toán nhận quỹ. |
| `note` | `TEXT` | `NULL` | Ghi chú kiểm đếm / biên bản bàn giao. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 27. Bảng `driver_cash_collections`
- **Tác dụng:** Ghi nhận từng khoản tiền mặt tài xế thu hộ tại công trình cho các chuyến thuộc đơn **`COD`** và liên kết với lô nộp quỹ (`driver_cash_handovers`) + phiếu thu (`payments`). DB ép buộc `HANDED_OVER` phải gắn đủ `handover_id` & `payment_id` (`chk_cod_handover_links`); các kiểm tra điều kiện COD (chuyến `DELIVERED`, đơn `COD`, kỳ mở) do `CodCollectionService` thực hiện.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính bản ghi thu hộ COD. |
| `trip_id` | `BIGINT` | `NOT NULL`, `UNIQUE`, `FK -> delivery_trips(id)` | Chuyến giao COD (bắt buộc `DELIVERED`). |
| `order_id` | `BIGINT` | `NOT NULL`, `FK -> sales_orders(id)` | Đơn hàng COD (bắt buộc `payment_mode = 'COD'`). |
| `customer_id` | `BIGINT` | `NOT NULL`, `FK -> customers(id)` | Khách hàng trả tiền mặt tại công trình. |
| `driver_id` | `BIGINT` | `NOT NULL`, `FK -> drivers(id)` | Tài xế thu tiền và chịu trách nhiệm giữ tiền cho tới khi bàn giao. |
| `expected_amount` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (>= 0)` | Số tiền phải thu theo chuyến. |
| `collected_amount` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (>= 0)` | Số tiền mặt thực tế tài xế thu của khách. |
| `collected_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm thực tế khách trả tiền cho tài xế. |
| `handover_status` | `VARCHAR(24)` | `NOT NULL`, Default `'PENDING_HANDOVER'`, `CHECK` | `PENDING_HANDOVER` (tài xế đang giữ — chặn đóng kỳ tháng), `HANDED_OVER` (đã nộp quỹ), `DISCREPANCY` (chênh lệch chờ xử lý). |
| `handover_id` | `BIGINT` | `FK -> driver_cash_handovers(id)`, `NULL` | Lô nộp tiền mặt chứa chuyến này (**bắt buộc** khi `HANDED_OVER`). |
| `payment_id` | `BIGINT` | `FK -> payments(id)`, `NULL` | Phiếu thu chính thức cho khách (**bắt buộc** khi `HANDED_OVER`; không `UNIQUE` để hỗ trợ gộp nhiều chuyến COD của cùng 1 khách vào 1 phiếu thu). |
| `note` | `TEXT` | `NULL` | Ghi chú thu hộ / chênh lệch. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

## 28. Bảng `debt_ledger_entries`
- **Tác dụng:** Sổ cái công nợ lũy kế **an toàn đồng thời, đa dòng (multi-row safe) & Append-Only** (`FE-55`, `FE-56`, `FE-62`). Ràng buộc `chk_ledger_ref_entry_matrix` khóa chặt ma trận tổ hợp hợp lệ giữa `reference_type` × `entry_type` (`DELIVERY_TRIP`→`DEBIT`, `PAYMENT`→`CREDIT`/`ADJUSTMENT_DEBIT`, `MANUAL_ADJUSTMENT`→`ADJUSTMENT_*`, `OPENING_BALANCE`→`DEBIT`/`CREDIT`). Trigger `trg_debt_ledger_before_insert` khóa dòng `customers ... FOR UPDATE`, đọc số dư nguồn sự thật từ **dòng ledger cuối cùng**, xác thực `DELIVERY_TRIP`/`PAYMENT` khớp số tiền, giữ khóa `FOR SHARE` trên kỳ mở; trigger `AFTER INSERT` tự cập nhật `customers.current_debt`.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính bút toán sổ cái. |
| `customer_id` | `BIGINT` | `NOT NULL`, `FK -> customers(id)` | Khách hàng sở hữu sổ công nợ. |
| `seq_no` | `BIGINT` | `NOT NULL`, `UNIQUE (customer_id, seq_no)`, `CHECK (> 0)` | Số thứ tự bút toán liên tiếp theo khách (tự cấp bởi trigger). |
| `entry_type` | `VARCHAR(24)` | `NOT NULL`, `CHECK` | `DEBIT`, `CREDIT`, `ADJUSTMENT_DEBIT`, `ADJUSTMENT_CREDIT`. |
| `debit_amount` | `NUMERIC(18,0)` | `NOT NULL`, Default `0` | Số tiền ghi Nợ (tăng phải thu). |
| `credit_amount` | `NUMERIC(18,0)` | `NOT NULL`, Default `0` | Số tiền ghi Có (giảm phải thu). |
| `balance_before` | `NUMERIC(18,0)` | `NOT NULL` | Số dư trước bút toán (đối chiếu với `balance_after` dòng liền trước). |
| `balance_after` | `NUMERIC(18,0)` | `NOT NULL` | Số dư sau bút toán (`CHECK balance_after = balance_before ± amount`). |
| `reference_type` | `VARCHAR(24)` | `NOT NULL`, `CHECK` | `DELIVERY_TRIP`, `PAYMENT`, `MANUAL_ADJUSTMENT`, `OPENING_BALANCE`. |
| `delivery_trip_id` | `BIGINT` | `FK -> delivery_trips(id)`, `NULL`, Partial `UNIQUE` | Chuyến giao hàng (trigger ép chuyến phải `DELIVERED` và `debit_amount = trip_amount`). |
| `payment_id` | `BIGINT` | `FK -> payments(id)`, `NULL`, Partial `UNIQUE (payment_id, entry_type)` | Phiếu thu (trigger ép khớp số tiền & trạng thái `POSTED`/`VOIDED`). |
| `order_id` | `BIGINT` | `FK -> sales_orders(id)`, `NULL` | Đơn hàng nguồn phục vụ bảng kê chi tiết. |
| `related_entry_id` | `BIGINT` | `FK -> debt_ledger_entries(id)`, `NULL` | Bút toán gốc bị đảo / điều chỉnh. |
| `adjustment_reason_code` | `VARCHAR(32)` | `NULL`, `CHECK` | Mã lý do điều chỉnh (**bắt buộc** cho `ADJUSTMENT_*`): `PAYMENT_VOID`, `DISPUTE_RESOLUTION`, `PRICE_CORRECTION`, `BAD_DEBT_WRITEOFF`, `OTHER`. |
| `approved_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người phê duyệt bút toán điều chỉnh (**bắt buộc** cho `ADJUSTMENT_*`). |
| `description` | `TEXT` | `NOT NULL` | Diễn giải kế toán. |
| `entry_date` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm ghi sổ kế toán (ngày khách thực trả đối với COD lưu tại `payments.payment_date`). |
| `created_by` | `BIGINT` | `FK -> users(id)`, `NULL` | Người thực hiện / kích hoạt bút toán. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm ghi sổ. |

---

## 29. Bảng `debt_reconciliations`
- **Tác dụng:** Lưu trữ chính thức **Biên bản đối chiếu công nợ** định kỳ gửi khách hàng ký xác nhận (`FE-62`). Chính sách chặn sửa số liệu tài chính khi kỳ kế toán đã đóng do `ReconciliationService` kiểm soát.

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính biên bản đối chiếu. |
| `statement_code` | `VARCHAR(32)` | `NOT NULL`, `UNIQUE` | Số biên bản (`fn_next_document_code('BBDC')`). |
| `customer_id` | `BIGINT` | `NOT NULL`, `FK -> customers(id)` | Khách hàng đối chiếu. |
| `period_id` | `BIGINT` | `FK -> accounting_periods(id)`, `NULL` | Kỳ kế toán tương ứng (có thể `NULL` nếu đối chiếu khoảng ngày lẻ). |
| `from_date` | `DATE` | `NOT NULL` | Ngày đầu kỳ đối chiếu. |
| `to_date` | `DATE` | `NOT NULL`, `CHECK (>= from_date)` | Ngày cuối kỳ đối chiếu. |
| `opening_balance` | `NUMERIC(18,0)` | `NOT NULL` | Dư nợ đầu kỳ. |
| `total_debit` | `NUMERIC(18,0)` | `NOT NULL`, Default `0`, `CHECK (>= 0)` | Tổng phát sinh tăng nợ trong kỳ. |
| `total_credit` | `NUMERIC(18,0)` | `NOT NULL`, Default `0`, `CHECK (>= 0)` | Tổng thanh toán trong kỳ. |
| `closing_balance` | `NUMERIC(18,0)` | `NOT NULL`, `CHECK (= opening + debit - credit)` | Dư nợ cuối kỳ. |
| `status` | `VARCHAR(20)` | `NOT NULL`, Default `'DRAFT'`, `CHECK` | `DRAFT`, `SENT`, `CONFIRMED`, `DISPUTED`. |
| `confirmed_by_customer_name` | `VARCHAR(150)` | `NULL` | Đại diện phía khách hàng ký xác nhận (bắt buộc khi `CONFIRMED`). |
| `confirmed_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm khách xác nhận. |
| `signed_document_url` | `TEXT` | `NULL` | File PDF/ảnh biên bản đã ký đóng dấu hai bên. |
| `note` | `TEXT` | `NULL` | Ghi chú đối chiếu / khiếu nại. |
| `created_by` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Kế toán lập biên bản. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm cập nhật. |

---

# XI. Nhóm Thông báo & Trợ lý AI Text-to-SQL (`FE-93` .. `FE-100`)

## 30. Bảng `notifications`
- **Tác dụng:** Thông báo nội bộ thời gian thực (`FE-93`, `FE-94`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính thông báo. |
| `recipient_user_id` | `BIGINT` | `NOT NULL`, `FK -> users(id) ON DELETE CASCADE` | Người nhận. |
| `type` | `VARCHAR(40)` | `NOT NULL`, `CHECK` | `CREDIT_APPROVAL_REQUIRED`, `CREDIT_APPROVED`, `CREDIT_REJECTED`, `TRIP_ASSIGNED`, `TRIP_ACCEPTED`, `TRIP_DELIVERED`, `TRIP_FAILED`, `ORDER_PARTIALLY_CLOSED`, `CREDIT_LIMIT_WARNING`, `COD_HANDOVER_PENDING`, `SYSTEM`. |
| `title` | `VARCHAR(200)` | `NOT NULL` | Tiêu đề ngắn gọn. |
| `message` | `TEXT` | `NOT NULL` | Nội dung chi tiết. |
| `reference_type` | `VARCHAR(40)` | `NULL` | Loại đối tượng điều hướng. |
| `reference_id` | `BIGINT` | `NULL` | ID đối tượng điều hướng. |
| `is_read` | `BOOLEAN` | `NOT NULL`, Default `FALSE` | Trạng thái đã đọc. |
| `read_at` | `TIMESTAMPTZ` | `NULL` | Thời điểm đọc. |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm tạo. |

---

## 31. Bảng `ai_query_logs`
- **Tác dụng:** Lịch sử hỏi – đáp của **Spring AI Text-to-SQL** (`FE-95` .. `FE-100`).

| Tên cột | Kiểu dữ liệu | Ràng buộc / Mặc định | Tác dụng & Nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, Identity | Khóa chính lịch sử truy vấn AI. |
| `user_id` | `BIGINT` | `NOT NULL`, `FK -> users(id)` | Người hỏi (`ADMIN` / `ACCOUNTANT`). |
| `natural_language_query` | `TEXT` | `NOT NULL` | Câu hỏi ngôn ngữ tự nhiên. |
| `generated_sql` | `TEXT` | `NULL` | Câu SQL sinh ra trên 9 View phân tích. |
| `sql_validation_status` | `VARCHAR(24)` | `NOT NULL`, `CHECK` | `VALID_READ_ONLY`, `BLOCKED_UNSAFE`, `INVALID_SYNTAX`, `LLM_ERROR`. |
| `execution_status` | `VARCHAR(24)` | `NOT NULL`, `CHECK` | `SUCCESS`, `FAILED`, `BLOCKED`, `FALLBACK`. |
| `row_count` | `INTEGER` | `NULL` | Số dòng dữ liệu trả về. |
| `execution_time_ms` | `INTEGER` | `NULL` | Thời gian chạy truy vấn (ms). |
| `ai_summary_response` | `TEXT` | `NULL` | Diễn giải kết quả bằng ngôn ngữ tự nhiên. |
| `error_message` | `TEXT` | `NULL` | Thông báo lỗi kỹ thuật (nếu có). |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL`, Default `NOW()` | Thời điểm đặt câu hỏi. |

---

# XII. 9 View Phân tích, Dashboard & Ngữ nghĩa AI sạch PII (`FE-88` .. `FE-100`)

Tất cả 9 View đều dùng rõ `AT TIME ZONE 'Asia/Ho_Chi_Minh'`, không lộ dữ liệu PII (`phone`, `email`, `tax_code`, `license_number`, `address`, `password_hash`) và là **phạm vi `SELECT` duy nhất** của role `cmls_ai_readonly`:

1. **`v_customer_debt_aging`** — *Tuổi nợ FIFO & Nợ quá hạn (loại trừ khoản COD khách đã trả tài xế đang chờ nộp quỹ)*
   - Cột: `customer_id`, `customer_code`, `customer_name`, `tier`, `payment_term_days`, `current_debt`, `pending_cod_handover_amount`, `bucket_0_30_days`, `bucket_31_60_days`, `bucket_61_90_days`, `bucket_over_90_days`, `overdue_amount`, `oldest_unpaid_debit_date`, `max_overdue_days`, `is_overdue`.
2. **`v_customer_debt_summary`** — *Tổng hợp Công nợ, Rủi ro Đơn mở & Cảnh báo Hạn mức (`FE-54`, `FE-61`)*
   - Cột: `customer_id`, `customer_code`, `customer_name`, `company_name`, `tier`, `payment_term_days`, `credit_limit`, `current_debt`, `pending_cod_handover_amount`, `open_orders_undelivered_amount`, `total_credit_exposure`, `credit_utilization_pct`, `credit_risk_status`, `overdue_amount`, `max_overdue_days`, `is_overdue`, `last_payment_date`, `status`.
3. **`v_material_stock_overview`** — *Tồn kho & Giá hiện hành chính xác theo `NOW()` (`FE-30`, `FE-32`, `FE-33`, `FE-36`)*
   - Cột: `material_id`, `sku`, `material_name`, `category_name`, `unit`, `stock_quantity`, `reserved_quantity`, `available_quantity`, `min_stock_threshold`, `is_low_stock`, `retail_price`, `contractor_price`, `agent_price`, `is_active`.
4. **`v_order_fulfillment_summary`** — *Tiến độ Giao hàng theo Đơn & Đơn vị tính (`FE-46`, `FE-50`, `FE-88` — tách nhóm theo `unit` để không bao giờ cộng lẫn m³, bao, viên)*
   - Cột: `order_id`, `order_code`, `customer_id`, `customer_name`, `customer_tier`, `payment_mode`, `road_access_type`, `status`, `unit`, `ordered_total_amount`, `delivered_total_amount`, `unit_ordered_amount`, `unit_delivered_amount`, `total_ordered_qty`, `total_scheduled_qty`, `total_delivered_qty`, `total_released_qty`, `total_remaining_qty`, `fulfillment_pct`, `expected_delivery_date`, `created_at`.
5. **`v_fleet_live_status`** — *Trạng thái đội xe trực tiếp (suy ra `BUSY` từ chuyến `IN_TRANSIT`)*
   - Cột: `vehicle_id`, `license_plate`, `vehicle_class`, `brand_model`, `capacity_m3`, `capacity_tons`, `operational_status`, `effective_status`, `today_active_trip_count`, `inspection_expiry_date`, `insurance_expiry_date`.
6. **`v_driver_live_status`** — *Trạng thái tài xế trực tiếp & tiền COD tài xế đang giữ (suy ra `ON_TRIP` từ chuyến `IN_TRANSIT`, sạch PII)*
   - Cột: `driver_id`, `driver_code`, `driver_name`, `license_class`, `license_expiry_date`, `default_vehicle_plate`, `manual_status`, `effective_status`, `today_active_trip_count`, `pending_cod_cash_in_hand`.
7. **`v_fleet_monthly_performance`** — *Hiệu suất Xe & Tài xế theo Tháng giờ VN (`FE-72`, `FE-91`)*
   - Cột: `report_month`, `vehicle_id`, `license_plate`, `vehicle_class`, `driver_id`, `driver_code`, `driver_name`, `completed_trips`, `total_delivered_quantity`, `total_delivered_revenue`.
8. **`v_daily_revenue_summary`** — *Doanh thu & Sản lượng Thực giao theo Ngày giờ VN & Vật liệu (`FE-89`, `FE-90`)*
   - Cột: `delivery_date`, `material_id`, `sku`, `material_name`, `unit`, `delivered_trip_count`, `order_count`, `total_quantity_delivered`, `total_revenue`.
9. **`v_customer_revenue_summary`** — *Doanh thu theo Khách hàng & Tháng cho biểu đồ Top khách hàng (`FE-90`)*
   - Cột: `report_month`, `customer_id`, `customer_code`, `customer_name`, `tier`, `delivered_order_count`, `delivered_trip_count`, `total_quantity_delivered`, `total_revenue`.

---

# XIII. Tổng hợp 10 Hàm Trigger, Tiện ích & Bảo mật Tầng Database

*(Các quy trình nghiệp vụ khác — điều phối, máy trạng thái trung gian, đồng bộ tổng tiền/khối lượng, checklist đóng kỳ, kiểm tra COD, ghi lịch sử đổi xe — đã chuyển sang tầng Backend Service, xem chi tiết tại `docs/backend-business-rules-spec.md`.)*

| # | Thành phần tại DB | Phạm vi áp dụng | Bất biến cốt lõi được bảo vệ |
| :---: | :--- | :--- | :--- |
| 1 | `fn_set_updated_at()` | Các bảng có `updated_at` | Tự động cập nhật `updated_at = NOW()`. |
| 2 | `fn_prevent_mutation()` | `debt_ledger_entries`, `audit_logs`, `stock_movements`, `customer_credit_limit_histories`, `trip_reassignment_logs` | Khóa **append-only** tuyệt đối cho 5 bảng lịch sử (cấm `UPDATE`/`DELETE`). |
| 3 | `fn_next_document_code()` | `document_sequences` | Cấp mã chứng từ `DH/BG/CH/PT/NT/BBDC-YYYYMM-NNNN` atomic không trùng khi đồng thời. |
| 4 | `fn_guard_customer_debt()` | `customers` | Chặn mọi lệnh sửa tay `customers.current_debt` (`pg_trigger_depth() < 2`). |
| 5 | `fn_protect_historical_price()` | `material_prices` | Cấm xóa/sửa đơn giá & ngày bắt đầu của bảng giá đã kích hoạt (`effective_from <= NOW()`). |
| 6 | `fn_assert_period_open()` | `delivery_trips`, `payments`, `debt_ledger_entries` | Khóa `FOR SHARE` trên kỳ kế toán (chống race khi chốt kỳ) và chặn ghi vào kỳ `CLOSED`. |
| 7 | `fn_validate_trip_immutable_and_period()` | `delivery_trips` | Cấm xóa & đảo trạng thái kết thúc (`DELIVERED`/`FAILED`/`CANCELLED`), khóa bất biến toàn bộ trường lõi (`order_id`/`order_item_id`/`material_id`/tiền/xe/tài xế) của chuyến `DELIVERED` và khóa kỳ đóng. |
| 8 | `fn_validate_payment_rules()` | `payments` | Cấm sửa trường lõi của phiếu thu đã lập; chỉ cho hủy `POSTED -> VOIDED` trong kỳ mở. |
| 9 | `fn_debt_ledger_before_insert()` | `debt_ledger_entries` | Khóa `customers ... FOR UPDATE`, đọc số dư từ dòng ledger cuối (an toàn multi-row INSERT), ép `DEBIT = trip_amount` & `CREDIT/VOID = payments.amount`, kiểm tra kỳ mở. |
| 10 | `fn_debt_ledger_after_insert()` | `debt_ledger_entries` → `customers` | Tự động đồng bộ `customers.current_debt = NEW.balance_after`. |
| — | Role `cmls_ai_readonly` | Kết nối Spring AI | Tạo dạng `NOLOGIN` (không hardcode mật khẩu), `default_transaction_read_only = on`, `statement_timeout = '5s'`, chỉ `SELECT` trên 9 View sạch PII. |
