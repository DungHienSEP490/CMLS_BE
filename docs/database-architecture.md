# Kiến trúc Công nghệ & Cơ sở dữ liệu — Hệ thống CMLS

Tài liệu nền tảng cho **Hệ thống Quản lý Kinh doanh Vật liệu Xây dựng & Vận tải Thông minh (CMLS)** — mô phỏng nghiệp vụ thực tế của **Công ty TNHH Thương mại & Vận tải Dũng Hiền** (Việt Nam), tổng hợp từ `Report 1 – Project Introduction`, `Report 2 – Project Management Plan` và chuẩn hóa ranh giới trách nhiệm giữa **PostgreSQL** và **Spring Boot Services**.

---

## 1. Đề xuất Ngôn ngữ & Tech Stack

> **Lưu ý đồng bộ giữa 2 báo cáo:** Report 1 ban đầu nêu *Spring Boot 3 + MySQL + PWA*, trong khi Report 2 (Mục 2.3, 6.3) và `CMLS_BE/pom.xml` đã chốt **Java 21 + Spring Boot 4.1.1 + PostgreSQL**. Mọi điểm cần sửa cho 2 báo cáo gốc được ghi riêng tại `CMLS/Report_Amendments_Log.md`.

| Tầng hệ thống | Công nghệ đề xuất | Lý do lựa chọn |
| :--- | :--- | :--- |
| **Backend (Modular Monolith)** | **Java 21** + **Spring Boot 4.1.1**, Spring Security (JWT + RBAC), Spring Data JPA/Hibernate, Spring Validation, Springdoc OpenAPI, **Spring AI** | Khớp sẵn `CMLS_BE/pom.xml`; đảm bảo giao dịch ACID, quản lý quy trình nghiệp vụ linh hoạt, trả thông báo lỗi tiếng Việt rõ ràng và dễ viết unit test (JUnit 5 + Mockito). |
| **Database** | **PostgreSQL 16+** (`btree_gist` extension + **Flyway**) | Khớp Report 2 & `pom.xml`. Giữ vững các bất biến cấu trúc, đồng thời và kế toán (Composite FK, GiST no-overlap, Window Functions FIFO Aging, Append-only Ledger, Role AI chỉ đọc trên View sạch PII). |
| **Tiền tệ & Múi giờ chuẩn** | **VND nguyên (`NUMERIC(18,0)`)** & **`Asia/Ho_Chi_Minh` (UTC+7)** | VND không có phần thập phân; mọi hàm gộp ngày/tháng trong View ép rõ `AT TIME ZONE 'Asia/Ho_Chi_Minh'`. |
| **Web Frontend (Văn phòng)** | **React 19 + Vite 8**, Material UI (MUI), Recharts, Axios, React Hook Form, React Router, Dayjs | Khớp sẵn `CMLS_FE/package.json`. Tối ưu cho bảng đơn hàng, sổ công nợ, bảng điều phối và biểu đồ điều hành. |
| **Driver Portal (Tài xế)** | **Mobile-First Web / PWA** (mở rộng **Flutter** theo Report 2 nếu cần) | Tài xế nhận chuyến, cập nhật trạng thái (`ACCEPTED`/`IN_TRANSIT`/`DELIVERED`/`FAILED`), thu tiền COD và chụp ảnh POD tại công trình. |
| **Hạ tầng triển khai** | **Docker & Docker Compose**, Object Storage (S3/MinIO/Azure Blob) cho ảnh POD & UNC | Đóng gói đồng nhất từ dev đến VPS/Azure, tách tệp ảnh nặng khỏi DB quan hệ. |

---

## 2. Nguyên tắc Phân tầng: Ranh giới giữa Database và Backend Service

Hệ thống áp dụng nguyên tắc phân tầng rõ ràng thay vì dồn toàn bộ nghiệp vụ xuống trigger cơ sở dữ liệu:

- **Database (PostgreSQL)** chỉ giữ **những bất biến cấu trúc, đồng thời và kế toán** mà bất kỳ client/script/bug nào cũng tuyệt đối không được phép phá vỡ (đơn giản, cục bộ, ít thay đổi, nếu hỏng sẽ làm sai tiền hoặc hỏng dữ liệu không thể cứu).
- **Backend (Spring Boot Services)** giữ **quy trình và chính sách nghiệp vụ** — những quy tắc có thể thay đổi, cần ngoại lệ có người duyệt, cần trả danh sách chi tiết/thông báo lỗi tiếng Việt cho UI và cần kiểm thử bằng unit test (xem đặc tả đầy đủ tại `docs/backend-business-rules-spec.md`).

| Database (PostgreSQL — 31 bảng · 9 View · 10 hàm) giữ | Backend (Spring Boot Services) giữ |
| :--- | :--- |
| Kiểu dữ liệu, `NOT NULL`, `FK`, `CHECK`, `UNIQUE`, tiền VND `NUMERIC(18,0)` | Điều kiện điều phối: xe/tài xế khả dụng, hạn đăng kiểm/bảo hiểm/bằng lái, tải trọng (`M3`/`TON`), hạng bằng lái & ngoại lệ có lý do (`DispatchService`) |
| **3 Composite FK:** `1 chuyến = 1 vật liệu` `(order_item_id, order_id, material_id)`, giá khớp vật liệu `(material_price_id, material_id)`, địa điểm khớp khách `(delivery_site_id, customer_id)` | Máy trạng thái đơn hàng & chuyển trạng thái trung gian của chuyến bằng Java Enum (`SalesOrderService`, `DriverPortalService`) |
| **GiST no-overlap:** khoảng giá `material_prices`, kỳ kế toán `accounting_periods`, lịch xe/tài xế `delivery_trips` | Điều kiện đóng/hủy đơn (`PARTIALLY_COMPLETED`/`CANCELLED`), tự tạo kỳ & checklist đóng kỳ với `SELECT ... FOR UPDATE` (`AccountingPeriodService`) |
| **Sổ cái & lịch sử bất biến:** append-only (**5 bảng**: ledger, audit, stock_movements, credit_limit_histories, trip_reassignment_logs), `seq_no`, `chk_ledger_ref_entry_matrix`, khóa `FOR UPDATE`, `DEBIT = trip_amount`, chặn sửa tay `current_debt` | Kiểm tra rủi ro hạn mức tín dụng, đảo phiếu thu `VOIDED` nguyên tử (`PaymentService`), khóa `materials FOR UPDATE` & đồng bộ tồn kho (`InventoryService`) |
| Khóa kỳ kế toán đã chốt (`CLOSED`) với `FOR SHARE` trên bảng tiền (`debt_ledger_entries`, `payments`, `delivery_trips DELIVERED`) | Tính và đồng bộ tổng tiền & khối lượng đơn/báo giá trong cùng `@Transactional` (`QuotationService`, `SalesOrderService`, `DriverPortalService`) |
| Chuyến kết thúc (`DELIVERED`/`FAILED`/`CANCELLED`) không xóa & không đảo trạng thái; chuyến `DELIVERED` bất biến hoàn toàn (gồm cả `order_id`/`order_item_id`/`material_id`) + `ON DELETE RESTRICT` cho logs/POD | Chủ động ghi lịch sử đổi xe/tài xế (`trip_reassignment_logs`) với lý do bắt buộc & người thực hiện thật (`DispatchService`) |
| Role AI `cmls_ai_readonly` (`NOLOGIN`, chỉ `SELECT` trên 9 View sạch PII chạy bằng quyền owner — **không** bật `security_invoker`) & `fn_next_document_code()` | Thông báo nội bộ, đối chiếu lô COD (`driver_id`, `customer_id`, tổng tiền), đối chiếu công nợ, chính sách thời điểm đóng giá (`CodCollectionService`, `ReconciliationService`, `PricingService`) |

> **Lưu ý quan trọng cho JPA / Hibernate:**
> - Sử dụng `@DynamicUpdate` trên các entity cập nhật từng phần để tránh ghi đè toàn bộ cột.
> - Đánh dấu `@Column(insertable = false, updatable = false)` cho `customers.current_debt` (cột chiếu từ sổ cái) và các cột `GENERATED ALWAYS AS (...) STORED`.
> - Đối với COD: `payments.payment_date` lưu thời điểm thực tế khách trả tiền tại công trình (`collected_at`), còn `debt_ledger_entries.entry_date` lưu thời điểm ghi sổ khi bàn giao quỹ — tránh xung đột thứ tự thời gian nếu khách lẻ có nhiều chuyến giao xen giữa.

---

## 3. Sơ đồ Thực thể – Quan hệ (ERD cốt lõi)

```mermaid
erDiagram
    users ||--o{ refresh_tokens : "has"
    users ||--o{ audit_logs : "performs"
    users ||--o| drivers : "profile_of"
    users ||--o{ notifications : "receives"
    users ||--o{ ai_query_logs : "queries"

    customers ||--o{ customer_delivery_sites : "has_sites"
    customers ||--o{ customer_credit_limit_histories : "credit_changes"
    customers ||--o{ quotations : "receives"
    customers ||--o{ sales_orders : "places"
    customers ||--o{ payments : "makes"
    customers ||--o{ debt_ledger_entries : "ledger"
    customers ||--o{ debt_reconciliations : "reconciles"

    material_categories ||--o{ materials : "groups"
    materials ||--o{ material_prices : "non_overlapping_prices"
    materials ||--o{ stock_movements : "stock_audit"

    quotations ||--o{ quotation_items : "contains"
    quotations ||--o| sales_orders : "converts_to"

    sales_orders ||--o{ sales_order_items : "contains"
    sales_orders ||--o{ credit_approval_requests : "credit_override"
    sales_order_items ||--o{ delivery_trips : "composite_fk_1_material"

    vehicles ||--o{ vehicle_maintenance_logs : "maintenance"
    vehicles ||--o{ delivery_trips : "executes"
    drivers ||--o{ delivery_trips : "drives"
    drivers ||--o{ driver_cash_handovers : "hands_over_batch"
    delivery_trips ||--o{ trip_reassignment_logs : "reassignments"
    delivery_trips ||--o{ trip_pod_attachments : "has_pod"
    delivery_trips ||--o| driver_cash_collections : "cod_collection"

    driver_cash_handovers ||--o{ driver_cash_collections : "settles_batch"
    payments ||--o{ driver_cash_collections : "receipt_for"
    accounting_periods ||--o{ debt_reconciliations : "covers"
    delivery_trips ||--o| debt_ledger_entries : "posts_DEBIT"
    payments ||--o{ debt_ledger_entries : "posts_CREDIT_or_VOID"
```

---

## 4. Ánh xạ 13 Phân hệ (`FE-01` → `FE-100`) với Bảng & View

| Phân hệ (Report 1) | Bảng vật lý & View tương ứng |
| :--- | :--- |
| 1. Authentication & Profile (FE-01..07) | `users`, `refresh_tokens`, `password_reset_tokens` |
| 2. User & Audit Management (FE-08..14) | `users`, `audit_logs` (append-only), `document_sequences` |
| 3. Customer & Credit Limit (FE-15..23) | `customers`, `customer_delivery_sites`, `customer_credit_limit_histories` (append-only) |
| 4. Construction Material & Stock (FE-24..31) | `material_categories`, `materials`, `stock_movements` (append-only, `stock_delta`/`reserved_delta`), `v_material_stock_overview` |
| 5. Historical Pricing (FE-32..37) | `material_prices` (GiST no-overlap + bất biến giá đã kích hoạt) |
| 6. Quotation Management (FE-38..44) | `quotations`, `quotation_items` |
| 7. Order Lifecycle (FE-45..53) | `sales_orders` (có `payment_mode`, `chk_orders_close_audit`), `sales_order_items`, `v_order_fulfillment_summary` |
| 8. Debt Ledger, COD & Accounting (FE-54..63) | `debt_ledger_entries` (FOR UPDATE + multi-row safe + `DEBIT = trip_amount`), `payments` (`POSTED`/`VOIDED`), `driver_cash_collections`, `driver_cash_handovers`, `credit_approval_requests`, `accounting_periods`, `debt_reconciliations`, `v_customer_debt_summary`, `v_customer_debt_aging` |
| 9. Fleet & Driver Management (FE-64..72) | `vehicles` (đăng kiểm/bảo hiểm), `vehicle_maintenance_logs`, `drivers`, `v_fleet_live_status`, `v_driver_live_status`, `v_fleet_monthly_performance` |
| 10. Logistics Dispatching (FE-73..80) | `delivery_trips` (GiST overlap + composite FK + `DELIVERED` bất biến), `trip_reassignment_logs` |
| 11. Driver Portal / POD (FE-81..87) | `delivery_trips`, `trip_pod_attachments`, `driver_cash_collections` |
| 12. Dashboard & Notification (FE-88..94) | `notifications`, `v_daily_revenue_summary`, `v_customer_revenue_summary`, `v_order_fulfillment_summary`, `v_fleet_monthly_performance`, `v_customer_debt_summary`, `v_customer_debt_aging` |
| 13. AI Business Data Assistant (FE-95..100) | `ai_query_logs` + role `cmls_ai_readonly` (`NOLOGIN`, chỉ đọc 9 View sạch PII) |

---

## 5. Cách khởi chạy & Kiểm thử Database cục bộ

Các file liên quan trong workspace:
- Schema DDL: `src/main/resources/db/migration/V1__init_cmls_schema.sql`
- Mock Data Việt Nam (ẩn danh theo LI-6): `src/main/resources/db/migration/V2__seed_vietnam_mock_data.sql`
- Data Dictionary chi tiết 31 bảng & 9 View: `docs/database-data-dictionary.md`
- Đặc tả quy tắc nghiệp vụ tầng Backend Service: `docs/backend-business-rules-spec.md`
- Bộ kiểm thử SQL: `test-database.sql`
- Ghi nhận sửa đổi cho Report 1 & 2: `../CMLS/Report_Amendments_Log.md`

```powershell
cd d:\FPT\A\CMLS_BE
docker compose down -v
docker compose up -d
```
