# Quy ước phát triển Bookstore

File gốc được lưu trong `AGENTS.learnflow.reference.md`. Các quy ước dưới đây áp dụng cho Bookstore.

## Ranh giới dịch vụ

- Identity sở hữu tài khoản, hồ sơ, mật khẩu, token và trạng thái tài khoản. Commerce sở hữu danh mục, sách, đơn hàng, ưu đãi, đánh giá và tồn kho.
- Controller gọi Service. Service giao tiếp với dịch vụ khác qua HTTP nội bộ có thời hạn chờ. Repository chỉ truy cập cơ sở dữ liệu của dịch vụ sở hữu. Không tạo khóa ngoại hoặc join SQL qua dịch vụ.
- Gateway công khai các tuyến `/api/v1`. Các tuyến `/internal` chỉ dùng trong mạng giữa các dịch vụ.

## API và cơ sở dữ liệu

- Giữ hợp đồng `/api/v1` và envelope hiện tại để tương thích với ứng dụng Android. Dùng Java record và Bean Validation cho DTO. Dùng camelCase và ISO-8601 cho JSON.
- Flyway quản lý schema theo từng dịch vụ. Thêm migration mới khi đổi schema đã áp dụng. Dùng `ddl-auto=validate`, `open-in-view=false`, SQL snake_case, khóa BIGSERIAL và TIMESTAMPTZ cho thời gian.
- Inject Clock vào Service có logic dựa trên thời gian. Dùng Clock cố định trong test nghiệp vụ cần kiểm soát thời gian.

## Kiểm thử và Git

- Chạy `mvn -f backend/pom.xml verify` ở thư mục gốc. Test đơn vị dùng JUnit 5 và Mockito. Dùng smoke test qua gateway khi Compose đã chạy.
- Khi dự án được đưa vào Git, dùng nhánh riêng, Conventional Commits và PR vào dev. Thêm migration trước khi đổi entity, sau đó cập nhật repository, service, API và test.
