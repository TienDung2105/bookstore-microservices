# Backend Spring Boot

Mở pom.xml trong thư mục này bằng IntelliJ IDEA để làm việc với cả ba module Maven. Identity sở hữu tài khoản và xác thực. Commerce sở hữu nghiệp vụ bán sách. service-common chứa DTO và cấu hình dùng chung. gateway chứa cấu hình Nginx cho môi trường Compose.

Từ gốc repo, chạy kiểm thử Java bằng `mvn -f backend/pom.xml verify`. Chạy `docker compose --profile web up -d --build` để mở cả frontend và backend. File .env và Compose nằm ở gốc repo.

Đọc [README của dự án](../README.md) để xem danh sách API, Swagger, cách cấu hình database và môi trường. Hướng dẫn [Render](../deploy/render/README.md) áp dụng cho cả hai phần.
