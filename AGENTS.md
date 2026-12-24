# Quy ước phát triển Bookstore local

## Ranh giới dịch vụ
- Identity sở hữu tài khoản và xác thực. Catalog sở hữu metadata/giá sách, danh mục, bộ sưu tập. Cart sở hữu giỏ/yêu thích. Order sở hữu đơn và nhật ký checkout. Inventory sở hữu tồn kho/reservation. Promotion sở hữu ưu đãi/lượt dùng. Review sở hữu đánh giá.
- Mỗi service có PostgreSQL và Flyway riêng. Controller gọi Service. Repository/JdbcTemplate chỉ truy vấn DB của service sở hữu. Không join/khóa ngoại xuyên database. service-common không chứa entity dùng chung.
- Giao tiếp nội bộ qua HTTP có timeout và X-Bookstore-Internal-Key. Gateway không công khai /internal.
- Giữ hợp đồng /api/v1 để React tương thích. Giá/tồn kho/điểm đánh giá tổng hợp qua API.
- Checkout và hủy đơn phải có quyết định bền vững, idempotency và retry/compensation. Không gỡ reservation hoặc journal chỉ vì lỗi mạng.
- Nhánh này chạy local, không thêm cấu hình deploy vào Render. Không thay nhánh feat/react-store hoặc main khi chưa có yêu cầu.

## Kiểm thử
- Chạy mvn -f backend/pom.xml verify. Test JUnit/Mockito cho logic đơn vị.
- Chạy seven_smoke.py và recovery_smoke.py trên Compose local riêng, không dùng dữ liệu production.
- Không commit .env, .env.seven, token, mật khẩu hoặc output chứa bí mật.
