# Frontend React cho 7 service local

Chạy backend bằng `docker compose --env-file .env.seven up -d --build` ở gốc repo sau khi dùng `./local.ps1 setup`. Trong thư mục frontend, chạy `npm ci` rồi `npm run dev`. Cần Node 24 khi phát triển.

Vite gọi Gateway local tại cổng 8080. Docker chạy cả web bằng `./local.ps1 up` và mở ở http://localhost:3000. Swagger ở /swagger-ui/index.html. Đọc [README](../README.md) để xem cách cấu hình.

Đặt hàng gửi Idempotency-Key và giữ key khi thử lại sau lỗi mạng. Không đưa bí mật backend vào frontend.
