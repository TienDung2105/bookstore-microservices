# Frontend React

Từ thư mục này, chạy `npm ci` rồi `npm run dev`. Cần Node 22.12+ hoặc 24. Vite chuyển tiếp API qua Gateway local ở cổng 8080.

Từ gốc repo, có thể chạy `docker compose --profile web up -d --build` để mở web ở http://localhost:3000 mà không cần cài Node trên máy.

Đọc [README của dự án](../README.md) để xem cấu hình API, Swagger và tài khoản quản trị. Cấu hình [Render](../deploy/render/README.md) build cả backend và frontend từ gốc repo.
