# Phần A - Báo cáo Thiết kế Kiến trúc (Flash Sale & Voucher Engine)

## 1. Thiết kế CSDL (ERD)

### Bảng User
- id (PK)
- username
- email
- status

### Bảng Voucher
- id (PK)
- code (unique)
- discountAmount / discountPercent
- quantity (số lượt còn lại)
- startDate
- endDate
- status (ACTIVE / INACTIVE)
- version (dùng cho Optimistic Locking)

### Bảng User_Voucher (bảng trung gian)
- id (PK)
- user_id (FK -> User)
- voucher_id (FK -> Voucher)
- usedAt (thời điểm sử dụng)

### Quan hệ
- User 1 - N User_Voucher
- Voucher 1 - N User_Voucher
- User và Voucher là quan hệ N - N thông qua bảng User_Voucher

---

## 2. Phân tích lỗi Race Condition

### Nguyên nhân
Khi nhiều user cùng apply voucher:
- Tất cả cùng đọc quantity = 1
- Tất cả đều thấy "còn lượt"
- Cùng thực hiện giảm quantity xuống
- Không có cơ chế lock → dẫn đến nhiều user cùng thành công

=> Đây là lỗi **Race Condition (lost update)**

---

## 3. Chiến lược xử lý Concurrency

### So sánh 2 hướng

#### Optimistic Locking (@Version)
- Dựa vào version để kiểm soát xung đột
- Khi update:
    - Nếu version thay đổi → throw OptimisticLockException
- Không lock DB → hiệu năng cao

#### Pessimistic Locking (@Lock)
- Lock trực tiếp row trong DB (SELECT ... FOR UPDATE)
- Các transaction khác phải chờ
- An toàn cao nhưng giảm hiệu năng

---

## 4. Lựa chọn giải pháp

### Chọn: **Pessimistic Locking (LockModeType.PESSIMISTIC_WRITE)**

### Lý do:
- Flash sale có **cạnh tranh cực cao (high contention)**
- Số lượng rất nhỏ (ví dụ: 10 lượt)
- Yêu cầu **độ chính xác tuyệt đối (không được oversell)**

### Cách hoạt động:
- Khi 1 user apply voucher:
    - Hệ thống lock row voucher
    - Các request khác phải chờ
- Đảm bảo:
    - Chỉ 1 transaction được giảm quantity tại 1 thời điểm

---

## 5. Luồng xử lý tổng thể

1. User gửi request apply voucher
2. Service gọi repository:
    - SELECT voucher với PESSIMISTIC_WRITE
3. Kiểm tra:
    - Voucher tồn tại không
    - status = ACTIVE
    - còn hạn sử dụng
    - quantity > 0
4. Kiểm tra user đã dùng chưa:
    - Query bảng User_Voucher
5. Nếu hợp lệ:
    - Giảm quantity (quantity - 1)
    - Lưu vào bảng User_Voucher
6. Commit transaction → release lock

---

## 6. Xử lý các bẫy dữ liệu

### Bẫy 1: Race Condition
- Giải quyết bằng PESSIMISTIC_WRITE lock

### Bẫy 2: User dùng nhiều lần
- Check tồn tại trong User_Voucher trước khi insert

### Bẫy 3: Voucher không hợp lệ
- status != ACTIVE → reject
- hết hạn → reject
- quantity <= 0 → reject

### Bẫy 4: UX không crash
- Bọc toàn bộ logic trong try-catch tại Controller
- Trả message thân thiện thay vì lỗi 500

---

## 7. Kết luận

Thiết kế sử dụng:
- ERD chuẩn hóa với bảng trung gian User_Voucher
- Pessimistic Locking để đảm bảo không oversell
- Validation đầy đủ tại Service

=> Đáp ứng:
- Tính đúng đắn dữ liệu (consistency)
- Xử lý concurrency an toàn
- Trải nghiệm người dùng ổn định