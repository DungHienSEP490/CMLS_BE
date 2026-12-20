# Đặc tả Nghiệp vụ Tầng Backend Service (Các Quy tắc rút từ Database)

Tài liệu này lưu trữ toàn bộ các quy tắc nghiệp vụ, máy trạng thái, kiểm tra điều phối, đồng bộ tổng hợp và lưu ý tích hợp **Hibernate/JPA** đã được rút khỏi Database Trigger (`V1__init_cmls_schema.sql`) để triển khai tại tầng **Spring Boot Service** (kèm thông báo lỗi tiếng Việt rõ ràng cho UI, khả năng cấu hình/ngoại lệ có phê duyệt và kiểm thử bằng JUnit 5 + Mockito).

---

## 1. Quy ước tích hợp Hibernate / JPA với các cột dẫn xuất từ DB

Để tránh xung đột giữa mặc định "UPDATE mọi cột" của Hibernate và các trigger bảo vệ dữ liệu ở PostgreSQL:

1. **Dùng `@DynamicUpdate`** trên các entity thường xuyên cập nhật từng phần (`Customer`, `SalesOrder`, `SalesOrderItem`, `DeliveryTrip`, `Payment`, `AccountingPeriod`).
2. **Đánh dấu `@Column(insertable = false, updatable = false)`** đối với các cột do PostgreSQL tự tính/quản lý:
   - `customers.current_debt` *(chỉ cập nhật từ `trg_debt_ledger_after_insert`, bị chặn sửa tay bởi `trg_customers_guard_debt`)*.
   - Toàn bộ cột `GENERATED ALWAYS AS (...) STORED`:
     - `quotation_items.line_total`
     - `sales_order_items.remaining_quantity`, `unscheduled_quantity`, `ordered_line_total`
     - `credit_approval_requests.projected_debt`, `exceeded_amount`
     - `delivery_trips.trip_amount`
3. **Refresh sau ghi sổ cái:** Sau khi insert `DebtLedgerEntry` trong cùng `@Transactional`, gọi `entityManager.refresh(customer)` nếu cần đọc `customer.getCurrentDebt()` ngay trong cùng transaction.

---

## 2. Danh mục 10 nhóm quy tắc nghiệp vụ triển khai tại Backend Services

### 2.1. `DispatchService` — Kiểm tra Điều kiện Điều phối (`FE-74` .. `FE-78`)
*(Thay cho `fn_validate_delivery_trip_rules` & `fn_auto_log_trip_reassignment` đã rút khỏi DB)*

Khi tạo mới hoặc gán lại xe/tài xế cho một `delivery_trip` trong `@Transactional`:
1. **Trạng thái đơn hàng:** Chỉ cho điều phối khi `sales_orders.status IN (CONFIRMED, IN_DELIVERY)`. Chặn và báo lỗi tiếng Việt nếu đơn đang `NEW`, `PENDING_APPROVAL`, `COMPLETED`, `PARTIALLY_COMPLETED`, `CANCELLED`.
2. **Khớp đơn giá:** `delivery_trips.unit_price_snapshot` phải lấy trực tiếp từ `sales_order_items.unit_price_snapshot`.
3. **Điều kiện xe tải:**
   - `vehicles.status == AVAILABLE`.
   - Đường hẻm nhỏ (`sales_orders.road_access_type == SMALL_TRUCK_ALLEY`) → chỉ chấp nhận xe `vehicle_class == SMALL` (trừ khi có cờ override + lý do của Admin nếu sau này cần).
   - Hạn đăng kiểm (`inspection_expiry_date`) và bảo hiểm (`insurance_expiry_date`) phải `>= scheduled_date` (nếu có khai báo).
   - **Kiểm tải theo ĐVT (có thể cấu hình dung sai tolerance nếu cần):**
     - `unit == M3` → `quantity <= capacity_m3`.
     - `unit == TON` → `quantity <= capacity_tons`.
     - `unit IN (BAG, PIECE, KG)` → bỏ qua kiểm tải theo `LI-3`.
4. **Điều kiện tài xế:**
   - `drivers.availability_status == AVAILABLE`.
   - `license_expiry_date >= scheduled_date` (nếu có khai báo).
   - Hạng bằng lái hợp lệ cho xe `LARGE` (cấu hình trong `application.yml`, mặc định `C, D, E, FC`).
5. **Khối lượng phân chuyến:** Kiểm tra `quantity <= order_item.unscheduled_quantity` trước khi lưu (kết hợp DB `CHECK (scheduled + delivered + released <= ordered)`).
6. **Ghi lịch sử đổi xe/tài xế (`FE-78`):**
   - Khi `vehicle_id` hoặc `driver_id` thay đổi trên chuyến chưa xuất phát (`ASSIGNED`/`ACCEPTED`), yêu cầu `reason` không rỗng từ DTO và chủ động ghi 1 bản ghi `trip_reassignment_logs` với `reassigned_by = currentAuthenticatedUserId` (không dùng `SET LOCAL`).
7. **Đồng bộ `scheduled_quantity`:**
   - Khi tạo chuyến (`ASSIGNED`): cộng `quantity` vào `sales_order_items.scheduled_quantity`, chuyển đơn `CONFIRMED -> IN_DELIVERY`.
   - Khi hủy chuyến (`CANCELLED`) hoặc giao thất bại (`FAILED`): trừ `quantity` khỏi `sales_order_items.scheduled_quantity`.

---

### 2.2. `DriverPortalService` — Máy trạng thái Chuyến & Xác nhận Giao hàng (`FE-81` .. `FE-87`)
*(Thay cho phần máy trạng thái trung gian & `fn_sync_order_item_from_trips`)*

1. **Bảng chuyển trạng thái hợp lệ (Java Enum `TripStatus.canTransitionTo(next)`):**
   - `ASSIGNED` → `ACCEPTED`, `CANCELLED`
   - `ACCEPTED` → `IN_TRANSIT`, `CANCELLED`
   - `IN_TRANSIT` → `DELIVERED`, `FAILED`
   - `DELIVERED`, `FAILED`, `CANCELLED` → **Không chuyển tiếp** *(DB cũng khóa cứng ở `fn_validate_trip_immutable_and_period`)*.
2. **Xác nhận hoàn tất giao hàng (`IN_TRANSIT -> DELIVERED`) trong cùng 1 `@Transactional`:**
   - Đặt `delivered_at = Instant.now()`.
   - Cập nhật `sales_order_items`:
     - `scheduled_quantity -= trip.quantity`
     - `delivered_quantity += trip.quantity`
     - `delivered_line_total += trip.trip_amount`
   - Cập nhật `sales_orders.delivered_total_amount = SUM(items.delivered_line_total)`.
   - Nếu mọi dòng đơn đều có `delivered_quantity == ordered_quantity`, chuyển `sales_orders.status = COMPLETED`.
   - Trừ kho vật lý & tồn giữ chỗ (`materials`), ghi `stock_movements` (`STOCK_OUT_DELIVERY`, `stock_delta = -qty`, `reserved_delta = -qty`, `reference_type = 'TRIP'`).
   - Ghi bút toán `DEBIT` vào `debt_ledger_entries` với `debit_amount = trip.trip_amount` và `entry_date = delivered_at`.
   - Gửi thông báo `TRIP_DELIVERED` cho điều phối/kinh doanh.
3. **Xác nhận giao thất bại (`IN_TRANSIT -> FAILED`):**
   - Bắt buộc `failure_reason`, set `failed_at = Instant.now()`.
   - Trừ `scheduled_quantity`, **không** trừ kho vật lý, **không** ghi sổ nợ, gửi thông báo `TRIP_FAILED`.

---

### 2.3. `SalesOrderService` & `CreditApprovalService` — Vòng đời Đơn, Hạn mức & Đồng bộ Tổng (`FE-45` .. `FE-53`, `FE-59` .. `FE-60`)
*(Thay cho `fn_sync_order_ordered_total`, `fn_validate_sales_order_transition`, `fn_guard_order_item_closed_period`)*

1. **Đồng bộ tổng giá trị đặt:** Mỗi lần thêm/sửa/xóa `sales_order_items`, tính lại `sales_orders.ordered_total_amount = SUM(ROUND(ordered_quantity * unit_price_snapshot, 0))` trong cùng transaction.
2. **Kiểm tra hạn mức tín dụng toàn diện (`FE-49`):**
   - Bỏ qua nếu `payment_mode IN (COD, PREPAID)`.
   - Với `payment_mode == CREDIT_LEDGER`:
     - `openOrdersUndelivered = SUM(ordered_total_amount - delivered_total_amount)` của các đơn `CONFIRMED` / `IN_DELIVERY` khác của cùng khách hàng.
     - `projectedDebt = customer.current_debt + openOrdersUndelivered + newOrderAmount`.
     - Nếu `projectedDebt > customer.credit_limit`: đặt `sales_orders.status = PENDING_APPROVAL`, `credit_check_exceeded = true`, tạo bản ghi `credit_approval_requests` với đủ snapshot và bắn thông báo `CREDIT_APPROVAL_REQUIRED` cho Kế toán & Admin.
3. **Điều kiện đóng/hủy đơn (Order State Machine):**
   - **`PARTIALLY_COMPLETED` (`FE-52`):** Kiểm tra không còn chuyến mở (`ASSIGNED`/`ACCEPTED`/`IN_TRANSIT`), có ít nhất 1 chuyến đã giao (`delivered_quantity > 0`), gán `released_quantity = ordered_quantity - delivered_quantity` cho từng dòng, giải phóng `materials.reserved_quantity`, ghi `stock_movements` (`RELEASE_RESERVE`, `stock_delta = 0`, `reserved_delta = -releasedQty`), bắt buộc `closed_reason`.
   - **`CANCELLED` (`FE-51`):** Chỉ cho hủy khi chưa có bất kỳ chuyến `ASSIGNED`/`ACCEPTED`/`IN_TRANSIT`/`DELIVERED` nào; giải phóng toàn bộ tồn giữ chỗ; bắt buộc `closed_reason`.
   - **`COMPLETED`:** Không còn chuyến mở và mọi dòng đạt `ordered_quantity == delivered_quantity`.
4. **Bảo vệ kỳ đã chốt trên `sales_order_items`:** Trước khi cho sửa `unit_price_snapshot`/`material_id` hoặc xóa dòng đơn, kiểm tra đơn không có chuyến `DELIVERED` nào nằm trong kỳ `accounting_periods.status == CLOSED`.

---

### 2.4. `QuotationService` — Đồng bộ Tổng Báo giá (`FE-38` .. `FE-44`)
*(Thay cho `fn_sync_quotation_total`)*

- Mỗi khi thêm/sửa/xóa `quotation_items`, tính lại `quotations.total_amount = SUM(ROUND(quantity * unit_price_snapshot, 0))` trong cùng `@Transactional`.
- Khi chuyển đổi báo giá sang đơn hàng (`FE-44`), copy y nguyên `unit_price_snapshot` và đánh dấu `quotations.status = CONVERTED`.

---

### 2.5. `PricingService` — Chính sách Thời điểm Đóng & Đặt lịch Giá (`FE-32` .. `FE-37`)
*(Bổ sung cho `fn_protect_historical_price` đã rút gọn)*

- Khi Admin ban hành giá mới có hiệu lực từ `newEffectiveFrom`:
  - Đóng dòng giá đang hiệu lực bằng `effective_to = newEffectiveFrom` trong cùng `@Transactional` trước khi `INSERT` giá mới (DB GiST constraint tự đảm bảo không chồng lấn).
  - Không bị lỗi lệch vài mili-giây giữa `Instant.now()` của JVM và `NOW()` của PostgreSQL (lỗi 3B đã xử lý).
- Chặn người dùng không phải `ADMIN` nhập `effective_from` hoặc đóng `effective_to` lùi về quá khứ; mọi thao tác đặc biệt của Admin phải ghi lý do vào `audit_logs`.

---

### 2.6. `AccountingPeriodService` & `ReconciliationService` — Khóa Kỳ, Checklist Chốt sổ & Đối chiếu (`FE-62`, `FE-63`)
*(Thay cho `fn_validate_accounting_period_transition` & `fn_guard_reconciliation_closed_period`)*

1. **Khởi tạo kỳ kế toán tự động:** Nếu tháng mới chưa có bản ghi trong `accounting_periods`, service tự tạo kỳ `OPEN` cho tháng đó trước khi ghi nhận giao dịch (DB không chặn kỳ chưa tồn tại để tránh gián đoạn đầu tháng).
2. **Quy trình chốt sổ tháng an toàn đồng thời (`OPEN -> CLOSED`) — ghép cặp với `FOR SHARE` tại DB:**
   - Mở `@Transactional`.
   - Khóa độc quyền dòng kỳ kế toán bằng **`SELECT * FROM accounting_periods WHERE id = ? FOR UPDATE`**. *(Lệnh này chờ toàn bộ transaction ghi sổ cái/phiếu thu/giao hàng đang giữ `FOR SHARE` từ `fn_assert_period_open()` hoàn tất trước khi kiểm tra checklist, triệt tiêu race condition đóng kỳ).*
   - Chạy checklist trên dữ liệu đã commit và trả về DTO chi tiết danh sách cụ thể để UI hiển thị từng mục vướng:
     - Danh sách chuyến `DELIVERED` trong kỳ chưa `pod_verified = true`.
     - Danh sách khoản thu COD (`driver_cash_collections`) trong kỳ còn `PENDING_HANDOVER`.
     - Danh sách đơn hàng tạo trong kỳ còn `PENDING_APPROVAL`.
   - Chỉ cập nhật `status = CLOSED`, `closed_by`, `closed_at` khi cả 3 danh sách trên rỗng.
3. **Mở lại kỳ đã đóng (`CLOSED -> OPEN`):**
   - Chỉ `ADMIN` hoặc `ACCOUNTANT` trưởng được phép; bắt buộc nhập `reopen_reason`, ghi `reopened_by`, `reopened_at` và ghi `audit_logs` (lưu lịch sử đầy đủ mọi lần mở/đóng kỳ mà không cần thêm bảng riêng).
4. **Biên bản đối chiếu công nợ (`debt_reconciliations`):**
   - Chặn xóa hoặc sửa `opening_balance`/`total_debit`/`total_credit`/`closing_balance`/`from_date`/`to_date` khi kỳ tương ứng đã `CLOSED` (vẫn cho phép cập nhật trạng thái khách ký xác nhận `CONFIRMED` & đính kèm `signed_document_url`).

---

### 2.7. `CodCollectionService` — Thu hộ Tiền mặt & Nộp gộp theo Lô
*(Thay cho `fn_validate_cod_collection`)*

1. **Ghi nhận thu hộ tại công trình:**
   - Kiểm tra chuyến `trip_id` phải có `status == DELIVERED`, đơn hàng phải có `payment_mode == COD`, `order_id`/`customer_id`/`driver_id` khớp tuyệt đối với chuyến và đơn, và ngày `collected_at` không thuộc kỳ đã `CLOSED`.
   - Khởi tạo `handover_status = PENDING_HANDOVER` và gửi thông báo `COD_HANDOVER_PENDING` cho Kế toán nếu hết ngày chưa nộp.
2. **Bàn giao lô tiền mặt cuối ca/ngày (`driver_cash_handovers`) trong cùng `@Transactional`:**
   - Kế toán chọn danh sách `driver_cash_collections` đang ở `PENDING_HANDOVER` của cùng 1 tài xế.
   - Xác thực bắt buộc:
     - Mọi khoản thu được chọn đều có `collection.driver_id == handover.driver_id` và `handover_status == PENDING_HANDOVER`.
     - `handover.total_amount == SUM(collection.collected_amount)` của toàn bộ lô.
   - Tạo 1 phiếu lô `driver_cash_handovers` (`NT-YYYYMM-NNNN`, `handed_over_at = Instant.now()`).
   - Nhóm các khoản thu theo từng `customer_id` để lập phiếu thu `payments` (`PT-YYYYMM-NNNN`, `payment_method = CASH`, **`payment_date = collected_at`** của khách), đảm bảo `payment.customer_id == collection.customer_id` và `payment.amount == SUM(collected_amount)` của khách đó trong lô.
   - Cập nhật `handover_status = HANDED_OVER`, gắn `handover_id` và `payment_id`; cấm chỉnh sửa `collected_amount`/`handover_id`/`payment_id` sau khi đã `HANDED_OVER`.
   - Gọi `PaymentService` ghi bút toán `CREDIT` vào `debt_ledger_entries` với **`entry_date = Instant.now()`** (thời điểm ghi sổ khi nộp quỹ — tránh xung đột thứ tự thời gian với các chuyến giao xen giữa).

---

### 2.8. `PaymentService` — Ghi nhận Phiếu thu & Hủy/Đảo Phiếu thu (`FE-57`, `FE-58`)

1. **Ghi nhận thanh toán (`POSTED`):**
   - Trong cùng 1 `@Transactional`: cấp mã `PT-YYYYMM-NNNN` qua `fn_next_document_code('PT')`, tạo `payments (status = POSTED)` và ghi ngay 1 bút toán `debt_ledger_entries` (`entry_type = CREDIT`, `reference_type = PAYMENT`, `credit_amount = payment.amount`).
2. **Hủy / Đảo phiếu thu (`POSTED -> VOIDED`):**
   - Chỉ `ACCOUNTANT` trưởng / `ADMIN` được phép, bắt buộc `void_reason`.
   - Trong cùng 1 `@Transactional`:
     1. Khóa dòng `payments` (`FOR UPDATE`), xác nhận `status == POSTED`.
     2. Cập nhật `payments.status = VOIDED`, `voided_by`, `voided_at = Instant.now()`, `void_reason`.
     3. Tìm bút toán `CREDIT` gốc trong `debt_ledger_entries` (`payment_id = payment.id AND entry_type = 'CREDIT'`).
     4. Ghi ngay bút toán đảo `debt_ledger_entries`: `entry_type = ADJUSTMENT_DEBIT`, `reference_type = PAYMENT`, `payment_id = payment.id`, `related_entry_id = originalCredit.id`, `adjustment_reason_code = 'PAYMENT_VOID'`, `approved_by = actorId`, `debit_amount = payment.amount`. *(DB `uq_debt_ledger_payment_type` chặn đảo 2 lần).*
3. **Truy vấn đối soát định kỳ (Reconciliation Audit Check):**
   - Chạy kiểm tra trước khi chốt sổ tháng: mọi phiếu thu `status = 'VOIDED'` phải tồn tại đúng 1 dòng `debt_ledger_entries (payment_id = p.id AND entry_type = 'ADJUSTMENT_DEBIT')`.

---

### 2.9. `InventoryService` — Quản lý Tồn kho, Giữ chỗ & Đồng bộ `stock_movements` (`FE-30`, `FE-31`)

Vì `stock_movements` chỉ là bảng lịch sử append-only còn `materials.stock_quantity` / `reserved_quantity` là số dư hiện tại, **mọi thao tác làm đổi tồn kho đều bắt buộc đi qua `InventoryService`** trong cùng 1 `@Transactional`:

1. **Khóa hàng vật liệu chống race condition:** `SELECT * FROM materials WHERE id = ? FOR UPDATE`.
2. **Kiểm tra quy ước dấu theo `movement_type`:**
   - `STOCK_IN`: `stock_delta > 0`, `reserved_delta = 0` (nhập bãi / nhập tồn đầu kỳ).
   - `RESERVE`: `stock_delta = 0`, `reserved_delta > 0` (**gọi ngay khi đơn hàng chuyển sang `CONFIRMED`** — kiểm tra tồn khả dụng `stock_quantity - reserved_quantity >= reserveQty`).
   - `STOCK_OUT_DELIVERY`: `stock_delta < 0`, `reserved_delta < 0` (`stock_delta == reserved_delta`, gọi khi chuyến chuyển `DELIVERED`, `reference_type = 'TRIP'`).
   - `RELEASE_RESERVE`: `stock_delta = 0`, `reserved_delta < 0` (gọi khi hủy đơn `CANCELLED` hoặc chốt đơn dở dang `PARTIALLY_COMPLETED`, `reference_type = 'ORDER'` hoặc `'PARTIAL_CLOSE'`).
   - `ADJUSTMENT`: `stock_delta` / `reserved_delta` theo biên bản kiểm kê thực tế (bắt buộc ghi `note` & `audit_logs`).
3. **Tính số dư mới & ghi nguyên tử:**
   - `newStock = material.stock_quantity + stockDelta` (bắt buộc `>= 0`).
   - `newReserved = material.reserved_quantity + reservedDelta` (bắt buộc `>= 0`).
   - Cập nhật `materials.stock_quantity = newStock`, `materials.reserved_quantity = newReserved`.
   - `INSERT` 1 dòng bất biến vào `stock_movements` với `stock_after = newStock`, `reserved_after = newReserved`.
4. **Tính tái tạo lịch sử:** Luôn đảm bảo cho mọi vật liệu: `materials.stock_quantity = SUM(stock_movements.stock_delta)` và `materials.reserved_quantity = SUM(stock_movements.reserved_delta)`.
