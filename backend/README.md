# Backend local gồm 7 service

Mở pom.xml trong thư mục này để làm việc với bảy module ứng dụng và service-common. Đọc [hướng dẫn chạy và kiến trúc](../README.md). Từ gốc repo, chạy `./local.ps1 up` hoặc `mvn -f backend/pom.xml verify`.

Mỗi ứng dụng sở hữu database và Flyway migrations riêng. service-common chỉ chia sẻ DTO, bảo mật request nội bộ và HTTP client. Không dùng entity hoặc repository của service khác.
