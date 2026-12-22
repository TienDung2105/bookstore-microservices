# Deploy bản demo Bookstore lên Render và Neon

[Blueprint](../../render.yaml) dùng một Web Service Docker ở Singapore. Nginx phục vụ bản build React và chuyển tiếp các yêu cầu /api/v1 tới hai tiến trình Spring Boot. Identity và Commerce lắng nghe trên loopback, mỗi tiến trình có database Neon riêng. Compose trên máy cá nhân vẫn chạy các container tách biệt.

Đây là cấu hình dành cho nhóm nhỏ demo. Hai ứng dụng dùng chung CPU, RAM, vòng đời triển khai và hạn mức giờ chạy. Khi một tiến trình dừng, container thoát để Render có thể khởi động lại. Khi cần mở rộng từng service riêng, hãy chuyển sang các instance có mạng riêng và đủ tài nguyên.

## 1. Lấy thông tin Neon

Mở [Neon Console](https://console.neon.tech/), chọn từng project, nhấn **Connect**, chọn nhánh chứa dữ liệu muốn dùng và database đúng. Tắt **Connection pooling** để lấy kết nối trực tiếp cho Flyway. Dùng role có quyền tạo bảng trong database. Có thể giữ nguyên tên role mặc định của Neon.

Nếu Neon chỉ hiển thị chuỗi kết nối, cấu trúc của nó là:

```text
postgresql://ROLE:PASSWORD@HOST/DATABASE?sslmode=require
```

Chỉ lấy phần HOST sau dấu @ và trước dấu /, bỏ cổng nếu có. Dùng mật khẩu gốc của role, không dùng mật khẩu đăng nhập Neon hay mật khẩu đã mã hóa URL. Không gửi chuỗi kết nối qua chat, dán vào Git hoặc đặt trong biến VITE_*.

## 2. Tạo Blueprint

1. Vào [Render Dashboard](https://dashboard.render.com/), chọn **New → Blueprint**. Kết nối GitHub và cấp quyền truy cập repo TienDung2105/bookstore-microservices.
2. Chọn nhánh **feat/react-store** và đường dẫn **render.yaml** ở thư mục gốc. Nếu cần tên Blueprint, nhập `bookstore-demo`.
3. Kiểm tra bản xem trước có đúng **1 Web Service**, gói **Free**, Singapore. Không cần tạo thêm Static Site hay Render Postgres.
4. Điền 8 biến dưới đây trực tiếp trong Render. Kiểm tra kỹ role, hostname và mật khẩu thuộc cùng một project.

| Biến trên Render | Giá trị |
|---|---|
| IDENTITY_DB_HOST | Host của bookstore-identity, dạng ep-….ap-southeast-1.aws.neon.tech |
| IDENTITY_DB_USER | Role của database identity |
| IDENTITY_DB_PASSWORD | Mật khẩu role của database identity |
| COMMERCE_DB_HOST | Host của bookstore-commerce |
| COMMERCE_DB_USER | Role của database commerce |
| COMMERCE_DB_PASSWORD | Mật khẩu role của database commerce |
| ADMIN_EMAIL | Email quản trị bạn muốn dùng |
| ADMIN_PASSWORD | Mật khẩu quản trị mới, 12–72 ký tự ASCII, có chữ và số. Lưu trong trình quản lý mật khẩu |

Tên database mặc định là `identity` và `commerce`. Nếu đã dùng `neondb`, thêm biến tương ứng `IDENTITY_DB_NAME` hoặc `COMMERCE_DB_NAME` trong Environment của Web Service rồi triển khai lại. Không cần tạo lại project. Cấu hình tự ghép JDBC URL, cổng 5432, bật TLS và xác minh hostname. Render tự tạo JWT_SECRET và INTERNAL_SECRET. Không đổi hai khóa này sau mỗi lần deploy.

5. Xác nhận triển khai. Xem **Logs** và chờ trạng thái **Live**. Lần đầu Flyway tự tạo bảng và nạp danh mục mẫu do COMMERCE_PROFILE=demo. Dữ liệu từ PostgreSQL trên máy bạn không tự chuyển lên Neon. Nếu muốn database trống, đổi profile thành `prod` trong Blueprint trước lần chạy đầu tiên. Đổi profile sau đó không xóa dữ liệu đã nạp.
6. Mở URL HTTPS mà Render cấp. Đây cũng là origin được phép mặc định. Nếu thêm tên miền riêng, cấu hình lại CORS_ALLOWED_ORIGINS trong start.sh cho đúng các origin cần dùng.

## 3. Kiểm tra

| Đường dẫn trên URL Render | Kết quả mong đợi |
|---|---|
| /ready | HTTP 200 khi cả hai ứng dụng trả lời health check |
| /api/v1/books | JSON chứa các sách mẫu |
| /internal/session | HTTP 404 |
| / | Cửa hàng React |
| /admin/statistics | Đăng nhập bằng admin mới rồi xem báo cáo |

Đăng ký tài khoản khách riêng để thử giỏ hàng. Tài khoản quản trị chỉ được tạo nếu email chưa tồn tại. Thay ADMIN_PASSWORD trên Render sau đó không tự đổi mật khẩu tài khoản đã tồn tại. Dùng chức năng đổi mật khẩu trong hồ sơ.

## Xử lý lỗi

- **502 hoặc 500 khi đang khởi động**. Kiểm tra Logs và chờ cả hai ứng dụng khởi động. Free có thể mất vài phút sau khi ngủ. Nếu lỗi kéo dài, tìm lỗi đầu tiên của Flyway hoặc PostgreSQL trong log.
- **UnknownHost hoặc Expected the Neon hostname**. Dán riêng host trực tiếp, không có giao thức, khoảng trắng, cổng hay tên database.
- **Password authentication failed**. Kiểm tra role và mật khẩu của đúng project. Sửa trong Web Service → Environment rồi deploy lại.
- **Database does not exist**. Kiểm tra tên database trong Connect của Neon, không dùng tên project.
- **Out of memory**. Kiểm tra Metrics và chuyển sang instance nhiều RAM hơn nếu tải thực tế vượt hạn mức. Không có bảo đảm chạy liên tục trên Free.
- **Quên mật khẩu không gửi mail**. Render Free chặn các cổng SMTP 25, 465 và 587. Cần tích hợp nhà cung cấp email qua HTTPS hoặc đổi gói phù hợp. Giữ OTP_DEMO_LOG tắt.

[Hướng dẫn Blueprint](https://render.com/docs/infrastructure-as-code) · [Hạn mức Render Free](https://render.com/docs/free) · [Thông số CPU và RAM](https://render.com/docs/compute-plans)

## Kiểm thử local riêng biệt

Từ gốc repo, dùng Docker Desktop ở chế độ Linux containers và Python 3. Cổng 19120 phải trống. Bài test dùng hai PostgreSQL tạm, không dùng Neon hoặc database của Compose đang chạy. Bài test tải thấp có thể mất vài phút ở mức CPU 0,1.

```sh
docker build -f deploy/render/Dockerfile -t bookstore-render:check .
python -B deploy/render/check.py
```

Kiểm tra cả hai health endpoint, CORS, React khi truy cập trực tiếp đường dẫn con, chặn API nội bộ, mua và hủy đơn, phân quyền và quản trị tài khoản. Đây là kiểm tra local, không xác nhận TLS hoặc thông tin đăng nhập Neon thực tế.
