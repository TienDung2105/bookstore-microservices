# Kết nối frontend riêng với backend 7 service

Repo này chỉ chạy backend. Lấy frontend từ repo Thiên Bảo đã dùng trước đây: [thienbao28287/Book_Store, nhánh dev](https://github.com/thienbao28287/Book_Store/tree/dev), đặt ở thư mục riêng ngoài repo backend.

## Chạy backend

Mở Docker Desktop, tại thư mục bookstore-microservices chạy:

```powershell
./local.ps1 up
```

- API: http://localhost:8080/api/v1
- Swagger của 7 service: http://localhost:8080/swagger-ui/index.html
- Trạng thái sẵn sàng: http://localhost:8080/ready

Đợi readiness trả `status=ok`. Tài khoản quản trị được cấu hình trong `.env.seven` ở backend.

## Cấu hình frontend

Trong FE, cấu hình HTTP client gọi Gateway `http://localhost:8080`. Đường dẫn API đầy đủ có tiền tố `/api/v1`; chỉ ghép tiền tố này một lần.

Bản FE từng tích hợp sử dụng `VITE_API_BASE_URL` làm host và đã có `/api/v1` trong endpoint. Nếu FE Thiên Bảo vẫn dùng cách đó, tạo `.env` tại repo FE:

```env
VITE_API_BASE_URL=http://localhost:8080
```

Kiểm tra HTTP client và `.env.example` của bản FE bạn lấy về để xác nhận tên biến và cách ghép URL. Sau đó cài dependencies và chạy lệnh dev theo README của repo FE. Khởi động lại FE sau khi đổi `.env`.

Nếu FE gọi đường dẫn tương đối `/api/v1`, có thể cấu hình dev proxy của FE chuyển `/api` tới `http://localhost:8080`.

## CORS và hợp đồng API

Backend mặc định cho phép `http://localhost:3000`, `http://localhost:5173` và `http://127.0.0.1:5173`. Nếu FE chạy origin khác, thêm origin chính xác vào `CORS_ALLOWED_ORIGINS` trong `.env.seven`, phân cách bằng dấu phẩy, rồi chạy lại `./local.ps1 up` để áp dụng.

FE gửi `Authorization: Bearer <accessToken>` cho API yêu cầu đăng nhập; API quản trị yêu cầu quyền ADMIN. Khi đặt hàng, gửi `Idempotency-Key` và giữ nguyên key nếu thử lại cùng yêu cầu chưa rõ kết quả. Xem body và response trong Swagger, đối chiếu với HTTP client của FE trước khi sử dụng.

Mã FE lấy từ GitHub có thể cần chỉnh endpoint hoặc cách đọc response để khớp BE hiện tại; chưa kiểm thử bản FE riêng trong lần tách này. Không đưa mật khẩu DB, JWT_SECRET hoặc INTERNAL_SECRET vào FE.
