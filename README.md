# Bookstore Microservices

Mã nguồn được chia thành hai thư mục để các thành viên làm FE và BE dễ tìm.

```text
bookstore-microservices/
├── backend/
│   ├── identity-service/
│   ├── commerce-service/
│   ├── service-common/
│   ├── gateway/
│   ├── scripts/
│   ├── Dockerfile
│   └── pom.xml
├── frontend/
├── deploy/render/
├── compose.yaml
├── render.yaml
└── .env.example
```

Chạy Docker Compose tại thư mục gốc repo. Nếu mở IDE để làm Java, mở `backend/pom.xml`. Để làm React, mở `frontend/`. File `.env` local đặt tại gốc repo.

## Swagger cho frontend

Mở [Swagger dùng chung của Identity và Commerce](https://bookstore-nhom5.onrender.com/swagger-ui/index.html). Tất cả API được gom vào cùng một danh sách, có tìm kiếm, mô tả tiếng Việt và schema JSON sinh từ DTO. Hai đặc tả gốc ở `/openapi/identity` và `/openapi/commerce`. API nội bộ không được công bố.

Trong Swagger, mở `POST /api/v1/auth/login`, chọn **Try it out**, nhập `identifier` và `password`, rồi **Execute**. Copy `data.accessToken`, nhấn **Authorize** và dán token (không thêm chữ Bearer). Token không được lưu qua lần tải lại trang. API admin cần tài khoản ADMIN. Các thao tác ghi chạy trên database thật.

Local Docker dùng `http://localhost:3000/swagger-ui/index.html` hoặc `http://localhost:8080/swagger-ui/index.html`. Render Free có thể mất vài phút để khởi động. Swagger không tự refresh token, hãy đăng nhập lại khi token hết hạn.

**Deploy bản demo** — [Hướng dẫn Render Free và hai database Neon](deploy/render/README.md). Chọn nhánh `feat/react-store` và [render.yaml](render.yaml) khi tạo Blueprint.

Bản backend mới dựa trên thư mục `Backend` của `Nhom5-UngDungBanSach-main.zip`. Giữ các tuyến REST `/api/v1`, trường dữ liệu cũ và luồng COD cho ứng dụng Android hiện tại. Nếu bạn đang làm web React, xem [Hướng dẫn chạy cho frontend React](#hướng-dẫn-chạy-cho-frontend-react) và [Danh mục API](#danh-mục-api).

```mermaid
flowchart LR
    A[React, Android hoặc REST client] --> G[Nginx gateway :8080]
    G --> I[Identity Service :8081]
    G --> C[Commerce Service :8082]
    I --> DBI[(Identity PostgreSQL)]
    C --> DBC[(Commerce PostgreSQL)]
    C -->|Xác thực phiên, hồ sơ và số khách mới| I
    I -->|Đếm đơn theo tài khoản| C
```

- **Identity** quản lý đăng ký, đăng nhập, refresh/logout, OTP, hồ sơ và quản trị tài khoản.
- **Commerce** quản lý danh mục, sách, bộ sưu tập, yêu thích, giỏ hàng, đặt COD, đánh giá, quản trị đơn, khuyến mãi, tồn kho và thống kê.
- **Gateway** là cổng công khai duy nhất trong Compose. API nội bộ yêu cầu khóa riêng và hoạt động trên mạng dịch vụ. Mỗi PostgreSQL có volume và mạng lưu trữ riêng.
- **service-common** là thư viện DTO, lỗi, cấu hình thời gian và HTTP nội bộ. Hai service build thành hai JAR và có thể triển khai riêng.

## Chạy với Docker Compose

Yêu cầu Docker Desktop (Linux containers) hoặc Docker Engine có Compose v2.

```powershell
if (!(Test-Path .env)) { Copy-Item .env.example .env }
```

Đặt mật khẩu riêng cho hai PostgreSQL và tạo hai chuỗi ngẫu nhiên riêng biệt cho `JWT_SECRET` và `INTERNAL_SECRET`, mỗi chuỗi ít nhất 32 ký tự. Điền `ADMIN_EMAIL` và `ADMIN_PASSWORD` nếu cần dùng chức năng quản trị. Service tạo quản trị viên lần đầu khi email chưa tồn tại.

```powershell
docker compose up --build -d
docker compose ps
Invoke-RestMethod http://localhost:8080/api/v1/health
python backend/scripts/smoke.py
```

Smoke test dùng thư viện chuẩn Python và tạo tài khoản cùng đơn hủy trong **cơ sở dữ liệu demo**. Nó kiểm tra đăng ký, đăng nhập, JWT xuyên hai dịch vụ, lưu hồ sơ, đọc sách, giỏ, từ chối tổng tiền thay đổi, đặt COD, xem đơn, hủy và chặn tuyến nội bộ ở gateway.
Với tài khoản quản trị demo, chạy `python backend/scripts/smoke.py --admin-env .env` để kiểm tra thêm thông tin khách trong đơn, số đơn trên hồ sơ quản trị, thống kê và hiệu lực khóa tài khoản.

Dữ liệu mẫu được nạp khi `COMMERCE_PROFILE=demo`. Đặt `COMMERCE_PROFILE=production` trước lần khởi động đầu tiên nếu cần lược đồ trống. Từ máy ảo Android, giữ cấu hình app trỏ đến `http://10.0.2.2:8080/api/v1/` nếu base URL của app bao gồm tiền tố API. Compose mặc định chỉ bind gateway trên loopback.

## Hướng dẫn chạy cho frontend React

Backend và React nằm ở hai thư mục hoặc hai repo riêng. React gọi **Nginx gateway**, với tiền tố `/api/v1` cho tất cả API công khai.

| Cách làm việc | Địa chỉ gateway |
|---|---|
| React và Docker chạy trên cùng máy | `http://127.0.0.1:8080` |
| React chạy trên máy của thành viên khác | Thành viên đó chạy Docker trên máy của mình và dùng `http://127.0.0.1:8080`, hoặc dùng URL dev HTTPS do nhóm cung cấp |
| Web React đã được triển khai | URL HTTPS của gateway dev, hoặc đường dẫn tương đối `/api/v1` nếu máy chủ web đã proxy cùng origin |

### 1. Chạy backend local

1. Mở Docker Desktop ở chế độ Linux containers, rồi mở terminal tại thư mục chứa `compose.yaml`.
2. Nếu chưa có `.env`, tạo từ `.env.example` theo [phần Docker Compose](#chạy-với-docker-compose). Điền hai mật khẩu database và hai khóa riêng đủ độ dài. Giữ `COMMERCE_PROFILE=demo` để có sách mẫu. Nếu cần test màn quản trị, điền `ADMIN_EMAIL` và `ADMIN_PASSWORD` trước lần khởi động đầu tiên.
3. Trong **`.env` của backend**, cho phép origin React. Nếu Vite dùng cổng khác, thêm đúng URL hiện trong terminal Vite, gồm cả cổng và giao thức.

   ```dotenv
   CORS_ALLOWED_ORIGINS=http://localhost:3000,http://localhost:5173,http://127.0.0.1:5173
   ```

4. Build và chạy stack. Hai lệnh cuối giúp kiểm tra gateway và dữ liệu trước khi mở React.

   ```powershell
   docker compose up -d --build
   docker compose ps
   curl.exe -fS http://127.0.0.1:8080/api/v1/health
   curl.exe -fS "http://127.0.0.1:8080/api/v1/books?page=0&size=1"
   ```

`/health` trả `{"status":"ok"}`. Với `/books`, danh sách nằm trong `data.content`. Lần khởi động đầu có thể cần chờ Spring Boot và Flyway hoàn tất. Nếu sửa biến môi trường backend sau khi chạy, dùng `docker compose up -d` để Compose áp dụng cấu hình mới.

### 2. Chạy giao diện React có sẵn

Cách nhanh nhất trên máy dùng Docker Desktop là chạy từ thư mục chứa `compose.yaml` sau khi cấu hình `.env`. Nếu đã build backend, chạy:

```powershell
docker compose --profile web up -d --build frontend --no-deps
```

Lệnh trên cần gateway đang chạy. Khi khởi động toàn bộ dự án từ đầu, dùng `docker compose --profile web up -d --build`. Mở [cửa hàng](http://localhost:3000) hoặc [trang quản trị](http://localhost:3000/admin/statistics) và đăng nhập bằng tài khoản admin đã cấu hình. Web chạy bằng Nginx, chuyển tiếp `/api/v1` tới gateway. Tắt cả web và backend bằng `docker compose --profile web down`.

Khi phát triển UI, dùng Node.js 22.12+ hoặc 24 và Chrome. Chạy backend theo mục 1 rồi mở terminal thứ hai từ gốc repo.

```powershell
cd frontend
npm ci
npm run dev
```

Mở [Vite](http://127.0.0.1:5173). Nếu đổi cổng gateway, đặt `$env:GATEWAY_URL="http://127.0.0.1:8081"` với cổng thực tế trước khi chạy Vite. Khi gặp 403 ở đăng nhập, kiểm tra đúng origin trong `CORS_ALLOWED_ORIGINS` rồi chạy lại `docker compose up -d` từ thư mục gốc. Không sao chép file .env của backend vào frontend.

### 3. Kiến trúc và kiểm thử

React là một ứng dụng web triển khai độc lập. [identity.jsx](frontend/src/identity.jsx) quản lý xác thực và hồ sơ. [catalog.jsx](frontend/src/catalog.jsx) cùng [orders.jsx](frontend/src/orders.jsx) phục vụ mua hàng. [admin.jsx](frontend/src/admin.jsx) được tải khi vào quản trị. [gateway.js](frontend/src/gateway.js) là nơi gọi API chung, lưu phiên trong sessionStorage của tab và chỉ gửi một yêu cầu refresh khi nhiều request cùng nhận 401. Phân quyền thực tế do backend kiểm tra. Trình duyệt không gọi /internal.

Tại frontend, chạy `npm run build` để tạo dist. Khi Vite và backend demo đang chạy, dùng `npm test` để kiểm tra trang chủ ở 2 kích thước, tìm Mắt biếc và chuyển tới đăng nhập. Bài kiểm thử mở rộng sau chỉ dành cho database demo riêng vì sẽ tạo một tài khoản, đặt và hủy một đơn hàng, để lại lịch sử.

```powershell
$env:TEST_DEMO="1"
npm test
Remove-Item Env:TEST_DEMO
```

Phản hồi nghiệp vụ thường có dạng `{ success, message, data }`. API phân trang trả `data.content`, `data.totalElements` và `data.totalPages`, với trang đầu tiên là `page=0`. Login trả `accessToken`, `refreshToken`, `expiresIn` tính theo giây và `user.role` trong `data`. Với yêu cầu cần đăng nhập bị `401`, có thể dùng `POST /auth/refresh` với `{ refreshToken }`, cập nhật **cả hai token** rồi thử lại một lần. Nếu refresh thất bại, đưa người dùng về màn đăng nhập.

### 4. Nối các màn hình chính

Các route trong bảng nằm sau tiền tố `/api/v1`.

| Màn hình | API | Dữ liệu và lưu ý |
|---|---|---|
| Trang sách, danh mục | `GET /books`, `GET /books/{id}`, `GET /categories` | Công khai. Danh sách sách hỗ trợ `q`, `categoryId`, `minPrice`, `maxPrice`, `inStock`, `sort`, `page`, `size` |
| Đăng ký, đăng nhập | `POST /auth/register`, `POST /auth/login` | Đăng ký gửi `{ email, password, confirmPassword }` và nhận HTTP 201. Đăng nhập gửi `{ identifier, password }` |
| Hồ sơ | `GET /me`, `PUT /me` | Khi sửa gửi `{ fullName, email, phone, address }`. Bỏ trường `address` để giữ giá trị cũ |
| Giỏ hàng | `GET /cart`, `POST /cart/items`, `PUT /cart/items/{bookId}`, `DELETE /cart/items/{bookId}` | Khi thêm, gửi `{ bookId, quantity }`. Khi sửa, gửi `{ quantity }`. Lấy `bookId` từ danh sách sách và dùng số lượng 1–99 |
| Xem trước và đặt COD | `POST /orders/preview`, `POST /orders` | Xem trước gửi `{}` hoặc `{ promotionCode }`. Khi khách xác nhận, gửi thông tin nhận hàng và `expectedTotal` bằng tổng tiền vừa hiển thị |
| Theo dõi đơn | `GET /orders`, `GET /orders/{id}`, `POST /orders/{id}/cancel` | Dùng `id` của đơn trong URL. Khách có thể hủy đơn đang chờ xác nhận |
| Quản trị | Các API dưới `/admin/**` | Dùng token từ tài khoản vai trò `ADMIN` |

Body mẫu khi xác nhận đơn COD nằm bên dưới. Thay `expectedTotal` bằng `total` từ kết quả xem trước mà khách vừa xác nhận.

```json
{
  "recipientName": "Nguyen Van A",
  "recipientPhone": "0901234567",
  "shippingAddress": "10 Pho Sach, Ha Noi",
  "paymentMethod": "COD",
  "expectedTotal": 190000
}
```

Nếu khách dùng mã giảm giá, gửi cùng `promotionCode` ở cả hai lần gọi. Trước khi cho xác nhận, kiểm tra `preview.problems` và trạng thái áp mã nếu có. Khi API xác nhận trả `409`, hiển thị thông báo của backend và tải lại bản xem trước để kiểm tra giá hoặc tồn kho. Cho khách xác nhận lại khi dữ liệu đã thay đổi.

### 5. Xử lý lỗi khi chạy thử

| Hiện tượng | Kiểm tra hoặc xử lý |
|---|---|
| `Failed to fetch` hoặc không kết nối được | Gọi `/api/v1/health` trực tiếp ở gateway. Kiểm tra Docker đang chạy, cổng `GATEWAY_PORT` trong `.env` và đích proxy Vite |
| HTTP `502` | Gateway đã nhận yêu cầu nhưng chưa kết nối được service. Xem `docker compose ps` và `docker compose logs --tail=100 gateway identity-service commerce-service` |
| Trình duyệt báo CORS | Đối chiếu origin gồm giao thức, hostname và cổng với `CORS_ALLOWED_ORIGINS`, rồi áp dụng lại Compose |
| HTTP `400` khi gửi form | Hiển thị `message`. Nếu `data` chứa lỗi theo từng trường, gắn lỗi vào input tương ứng |
| HTTP `401` hoặc `403` | Với `401`, kiểm tra access token hoặc đăng nhập lại. Với `403`, kiểm tra quyền của tài khoản và thông báo từ backend |
| HTTP `404` hoặc nhận HTML thay vì JSON | Kiểm tra URL trong tab Network, tiền tố `/api/v1` và việc Vite có chuyển yêu cầu đến gateway |

## Danh mục API

Có **56 API qua gateway**, tính theo cặp phương thức HTTP và đường dẫn. Tất cả route trong bảng công khai bên dưới ghép với tiền tố `/api/v1`. Ví dụ `GET /books` được gọi thành `GET /api/v1/books`. Route yêu cầu đăng nhập nhận Bearer token. Route dưới `/admin` yêu cầu tài khoản `ADMIN`.

### Identity Service — Tài khoản và hồ sơ

| API | Quyền | Chức năng và dữ liệu chính |
|---|---|---|
| `POST /auth/register` | Công khai | Tạo khách hàng từ `email`, `password`, `confirmPassword` |
| `POST /auth/login` | Công khai | Dùng `identifier`, `password` để lấy token và thông tin người dùng |
| `POST /auth/refresh` | Refresh token | Nhận `{ refreshToken }` và trả cặp token mới |
| `POST /auth/logout` | Refresh token | Nhận `{ refreshToken }`. Gửi thêm Bearer access token để thu hồi cả hai |
| `POST /auth/forgot-password` | Công khai | Yêu cầu OTP bằng `{ email }` |
| `POST /auth/reset-password` | OTP | Đặt mật khẩu mới bằng `{ email, otp, newPassword }` |
| `GET /me` | Đăng nhập | Đọc hồ sơ người dùng hiện tại |
| `PUT /me` | Đăng nhập | Sửa hồ sơ bằng `{ fullName, email, phone, address }` |
| `PUT /me/password` | Đăng nhập | Đổi mật khẩu bằng `{ currentPassword, newPassword }` |
| `GET /admin/users` | Admin | Tìm tài khoản theo `q`, `role`, `active` và phân trang |
| `GET /admin/users/{id}` | Admin | Xem thông tin tài khoản và số đơn của người dùng |
| `PATCH /admin/users/{id}/status` | Admin | Khóa hoặc mở khóa bằng `{ active }` |

### Commerce Service — Sách, danh mục và yêu thích

| API | Quyền | Chức năng và dữ liệu chính |
|---|---|---|
| `GET /health` | Công khai | Kiểm tra gateway tới Commerce. Trả `{"status":"ok"}` |
| `GET /categories` | Công khai | Liệt kê danh mục công khai |
| `GET /collections` | Công khai | Liệt kê bộ sưu tập sách |
| `GET /collections/{id}/books` | Công khai | Lấy sách theo bộ sưu tập, có phân trang |
| `GET /books` | Công khai | Tìm, lọc và phân trang sách theo `q`, `categoryId`, `minPrice`, `maxPrice`, `inStock`, `sort`, `page`, `size` |
| `GET /books/{id}` | Công khai | Xem chi tiết sách |
| `GET /favorites` | Đăng nhập | Liệt kê sách yêu thích, có phân trang |
| `GET /favorites/{bookId}` | Đăng nhập | Kiểm tra đã yêu thích một cuốn sách chưa |
| `POST /favorites/{bookId}` | Đăng nhập | Thêm sách yêu thích |
| `DELETE /favorites/{bookId}` | Đăng nhập | Bỏ sách yêu thích |

### Commerce Service — Giỏ, đơn COD và đánh giá

| API | Quyền | Chức năng và dữ liệu chính |
|---|---|---|
| `GET /cart` | Đăng nhập | Lấy giỏ hàng và tiền tạm tính |
| `POST /cart/items` | Đăng nhập | Thêm sách bằng `{ bookId, quantity }` |
| `PUT /cart/items/{bookId}` | Đăng nhập | Đổi số lượng bằng `{ quantity }` |
| `DELETE /cart/items/{bookId}` | Đăng nhập | Xóa một mục giỏ hàng |
| `POST /orders/preview` | Đăng nhập | Xem phí, giảm giá, tổng tiền và trạng thái tồn kho. Body là `{}` hoặc `{ promotionCode }` |
| `POST /orders` | Đăng nhập | Tạo đơn COD từ thông tin nhận hàng. Gửi `expectedTotal` bằng tổng tiền vừa xác nhận |
| `GET /orders` | Đăng nhập | Xem các đơn của mình, lọc theo `status` và phân trang |
| `GET /orders/{id}` | Đăng nhập | Xem chi tiết đơn của mình |
| `POST /orders/{id}/cancel` | Đăng nhập | Hủy đơn của mình đang chờ xác nhận. Có thể gửi `{ reason }` |
| `GET /books/{bookId}/reviews` | Công khai | Xem đánh giá, lọc số sao bằng `rating` và phân trang |
| `GET /reviews/eligibility` | Đăng nhập | Kiểm tra quyền đánh giá qua query `bookId` |
| `POST /reviews` | Đăng nhập | Gửi hoặc cập nhật đánh giá bằng `{ bookId, rating, content }` sau khi nhận sách |

### Commerce Service — Quản trị cửa hàng

Các API trong bảng này yêu cầu quyền `ADMIN`.

| API | Phần | Chức năng và dữ liệu chính |
|---|---|---|
| `GET /admin/books` | Sách | Tìm theo `q`, `categoryId`, `status` và phân trang |
| `GET /admin/books/{id}` | Sách | Xem chi tiết sách để quản trị |
| `POST /admin/books` | Sách | Tạo sách. Các trường bắt buộc gồm `title`, `author`, `price`, `stock` |
| `PUT /admin/books/{id}` | Sách | Cập nhật dữ liệu sách |
| `DELETE /admin/books/{id}` | Sách | Xóa hoặc chuyển ngừng kinh doanh nếu sách có đơn tham chiếu |
| `GET /admin/categories` | Danh mục | Liệt kê danh mục để quản trị |
| `POST /admin/categories` | Danh mục | Tạo danh mục với `name`, `description`, `active` |
| `PUT /admin/categories/{id}` | Danh mục | Cập nhật danh mục |
| `DELETE /admin/categories/{id}` | Danh mục | Xóa danh mục theo ID |
| `GET /admin/orders` | Đơn hàng | Tìm hoặc lọc theo `q`, `status` và phân trang |
| `GET /admin/orders/counts` | Đơn hàng | Đếm số đơn theo trạng thái |
| `GET /admin/orders/{id}` | Đơn hàng | Xem chi tiết đơn và các trạng thái chuyển tiếp được phép |
| `PATCH /admin/orders/{id}/status` | Đơn hàng | Chuyển trạng thái bằng `{ status, reason }` |
| `GET /admin/promotions` | Khuyến mãi | Tìm theo `q`, lọc theo `state` và phân trang |
| `POST /admin/promotions` | Khuyến mãi | Tạo mã. Các trường bắt buộc gồm `code`, `name`, `discountType`, `amount`, `startsAt`, `endsAt` |
| `PUT /admin/promotions/{id}` | Khuyến mãi | Cập nhật mã và điều kiện sử dụng |
| `DELETE /admin/promotions/{id}` | Khuyến mãi | Xóa hoặc vô hiệu hóa mã |
| `GET /admin/inventory` | Tồn kho | Tìm và lọc theo `q`, `level` và phân trang |
| `GET /admin/inventory/summary` | Tồn kho | Xem tổng hợp tình trạng tồn kho |
| `GET /admin/inventory/isbn/{isbn}` | Tồn kho | Tra cứu sách theo ISBN |
| `PATCH /admin/inventory/{bookId}` | Tồn kho | Chỉnh tồn bằng `stock` hoặc `adjustment`. Có thể chỉnh `price`, `listPrice`, `lowStockThreshold` |
| `GET /admin/statistics` | Thống kê | Tổng hợp báo cáo theo `from`, `to` định dạng `YYYY-MM-DD` |

### API nội bộ giữa service

| API | Service nhận | Chức năng |
|---|---|---|
| `GET /internal/session` | Identity | Xác thực phiên từ access token |
| `POST /internal/accounts` | Identity | Lấy thông tin tài khoản theo danh sách ID |
| `GET /internal/customers/count` | Identity | Đếm khách hàng mới theo khoảng thời gian |
| `GET /internal/users/{userId}/order-count` | Commerce | Đếm số đơn của một tài khoản |

## Kiểm thử

```powershell
mvn -f backend/pom.xml verify
```

Dự án target Java 17. Bản này dùng **Spring Boot 3.5.15** và **Nimbus JOSE + JWT 10.2**. Hai dependency này có sẵn trong môi trường build để xác minh được dự án. Token được phát hành bởi Identity và không cần chia sẻ khóa ký với Commerce. Ứng dụng cần đăng nhập lại khi chuyển từ backend cũ sang hệ thống mới.

## Thay đổi so với bản gốc

- `PUT /me` nhận thêm `address`. Bỏ trường này sẽ giữ địa chỉ cũ. Gửi chuỗi rỗng sẽ xóa địa chỉ hồ sơ. Checkout xem trước ưu tiên địa chỉ hồ sơ rồi mới dùng địa chỉ của đơn gần nhất.
- `POST /orders` nhận tùy chọn `expectedTotal` lấy từ `POST /orders/preview`. Backend trả HTTP 409 nếu tổng đã thay đổi và không lưu đơn. Client cũ bỏ qua trường này vẫn đặt hàng theo giá hiện hành.
- Khóa tài khoản ngăn access token được chấp nhận trong những yêu cầu kế tiếp. Refresh token được xoay vòng bằng thao tác ghi nguyên tử trong PostgreSQL.
- Đặt lại mật khẩu hỗ trợ SMTP qua `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM`. Mặc định dùng SMTP auth với STARTTLS. Chỉ dùng `OTP_DEMO_LOG=true` cho demo cục bộ nếu chưa cấu hình SMTP.
- Dữ liệu cũ cần được chuyển riêng sang hai lược đồ khi nâng cấp từ hệ thống đã có đơn. Compose khởi tạo cơ sở dữ liệu mới. Thanh toán hiện là COD. Bài viết giữ mô hình dữ liệu gốc.
- `AGENTS.md` áp dụng các quy ước phù hợp với Bookstore. `AGENTS.learnflow.reference.md` giữ nguyên file nguồn đã gửi.
