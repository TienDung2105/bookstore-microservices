# Bookstore — 7 Microservice chạy local

Repo này chỉ chứa backend 7 service. Frontend chạy riêng từ repo Thiên Bảo; xem [hướng dẫn kết nối FE với BE](FRONTEND_INTEGRATION.md).

[Báo cáo kiểm thử chức năng và hướng dẫn chạy lại trên stack QA riêng](TEST_REPORT.md).

Repo nhóm dùng nhánh `main` cho bản local gồm bảy ứng dụng Spring Boot và bảy PostgreSQL độc lập. Trong repo cá nhân, phiên bản này nằm trên `feat/seven-services-local`. Bản Render trên `feat/react-store` của repo cá nhân vẫn có cấu hình hai service riêng. Phiên bản local không có Blueprint hoặc Dockerfile Render.

## Cấu trúc

```text
backend/
├── identity-service/     # Tài khoản, xác thực, OTP, hồ sơ
├── catalog-service/      # Metadata sách, giá, danh mục, bộ sưu tập
├── cart-service/         # Giỏ hàng, yêu thích, phiên checkout
├── order-service/        # Đơn COD, điều phối checkout, thống kê
├── inventory-service/    # Tồn kho, ngưỡng cảnh báo, giữ/hoàn hàng
├── promotion-service/    # Mã giảm giá, điều kiện và lượt sử dụng
├── review-service/       # Đánh giá và điểm tổng hợp
├── service-common/       # DTO và HTTP nội bộ, không chứa entity dùng chung
├── gateway/              # Nginx
├── scripts/              # Kiểm thử tích hợp
├── Dockerfile
└── pom.xml
compose.yaml              # 7 ứng dụng + 7 DB + Gateway
local.ps1
```

## Chạy nhanh trên Windows

Cài Git và Docker Desktop, dùng Linux containers. Docker Desktop nên được cấp khoảng 6 GB RAM trở lên cho stack demo. Mỗi ứng dụng Java có heap tối đa 256 MB và giới hạn container 640 MB. Máy 16 GB RAM sẽ thuận tiện hơn khi mở IDE cùng lúc. Không cần cài PostgreSQL, Java hoặc Maven để chạy Docker.

```powershell
git clone https://github.com/nhom5-bookstore/bookstore-microservices.git
cd bookstore-microservices
./local.ps1 setup
./local.ps1 up
```

Script setup chỉ tạo `.env.seven` khi file chưa tồn tại, sinh mật khẩu riêng cho bảy DB và hai khóa nội bộ. Mở file này để đọc ADMIN_EMAIL và ADMIN_PASSWORD, hoặc đặt tài khoản quản trị riêng trước lần chạy đầu. File .env cũ không bị thay đổi. Đổi ADMIN_PASSWORD trong cấu hình không tự đổi tài khoản đã tồn tại.

Swagger UI riêng cho từng service (giao diện chuẩn của springdoc, đi qua Gateway):

| Service | Swagger UI | API nghiệp vụ |
|---|---|---:|
| Identity | http://localhost:8080/swagger-ui/identity/index.html | 12 |
| Catalog | http://localhost:8080/swagger-ui/catalog/index.html | 14 |
| Cart | http://localhost:8080/swagger-ui/cart/index.html | 8 |
| Order | http://localhost:8080/swagger-ui/order/index.html | 10 |
| Inventory | http://localhost:8080/swagger-ui/inventory/index.html | 4 |
| Promotion | http://localhost:8080/swagger-ui/promotion/index.html | 4 |
| Review | http://localhost:8080/swagger-ui/review/index.html | 3 |

Mỗi trang chỉ tải OpenAPI của đúng service, không gộp schema hoặc operation. Mỗi tài liệu còn có một GET /api/v1/health, nên số operation lần lượt là 13, 15, 9, 11, 5, 5, 4 (tổng 62 nếu đếm cả health lặp ở bảy tài liệu; 56 cặp method/path duy nhất). Gateway chuyển Try it out đến API qua /api/v1 như trước. /swagger-ui/index.html mở trang Identity mặc định. Các API nội bộ không được công khai trong Swagger.

- API gốc tại http://localhost:8080/api/v1
- Kiểm tra 7 service tại http://localhost:8080/ready

Lần đầu cần tải image và build các module. Gateway có thể trả 502 trong lúc Java đang khởi động. Đợi /ready trả `status=ok`. Cả catalog và promotion chạy profile demo mặc định, Flyway tự tạo bảng. Catalog có dữ liệu sách mẫu, Inventory lấy số lượng khởi tạo từ Catalog đúng một lần cho mỗi mã sách. Sau đó chỉ Inventory lưu số tồn hiện hành. Không tự nhập dữ liệu từ hai database cũ.

Các lệnh tương đương, dùng được trên hệ điều hành khác sau khi tự điền .env.seven từ .env.example:

```sh
docker compose --env-file .env.seven up -d --build
docker compose --env-file .env.seven ps
docker compose --env-file .env.seven logs --tail 100
docker compose --env-file .env.seven down
```

Lệnh down giữ dữ liệu. Chỉ dùng down -v nếu muốn xóa dữ liệu local của cả bảy database. Project Compose tên `bookstore-seven-local`, dùng volume riêng với bản hai service. Nếu bản cũ đang chạy trên cổng 8080, dừng bản cũ trước hoặc đổi cổng trong cấu hình.

## Phát triển và kết nối frontend riêng

Chạy `./local.ps1 up` để khởi động backend. Frontend Thiên Bảo chạy trong repo riêng và gọi API tại `http://localhost:8080/api/v1`. Xem [hướng dẫn cấu hình URL và CORS](FRONTEND_INTEGRATION.md).

Nếu sửa Java bằng IDE, mở backend/pom.xml. Với Java 17 và Maven, chạy `mvn -f backend/pom.xml verify`. Giữ các service trong Docker là cách đơn giản nhất vì các URL nội bộ dùng tên service trên mạng Compose. Khi chạy Java trực tiếp ngoài Docker, phải tự ánh xạ cổng DB và cấu hình URL của tất cả service liên quan.

## Ranh giới dữ liệu và luồng checkout

Mỗi service chỉ truy vấn database của mình. Các ID sách và người dùng trong Cart, Order, Inventory, Promotion, Review là tham chiếu qua API. Không có join hay khóa ngoại xuyên database. Giá bán thuộc Catalog. Tồn kho thuộc Inventory. API quản trị tồn kho có thể gọi Catalog để đổi giá cho tương thích frontend cũ.

1. FE gửi Idempotency-Key khi đặt hàng. Cùng người dùng và cùng key phải có cùng body. Retry giữ nguyên key. Khách cũ không gửi header được cấp key tự động nhưng không có bảo đảm chống lặp khi gửi lại HTTP.
2. Order ghi checkout_attempts trước khi gọi service khác. Cart khóa phiên checkout, giữ nguyên các dòng và chặn sửa giỏ trong lúc đặt.
3. Order chụp giá từ Catalog, Inventory trừ số khả dụng và ghi reservation theo key trong một giao dịch. Promotion giữ lượt dùng mã theo cùng key.
4. Nếu giá khác expectedTotal hoặc bất kỳ bước chuẩn bị thất bại, Order ghi ABORT rồi hoàn hàng, hoàn lượt mã và mở khóa giỏ. Các bước này có thể lặp lại mà không hoàn hai lần.
5. Sau quyết định COMMIT được lưu, Order tạo đơn duy nhất theo workflow_key và yêu cầu Cart tiêu thụ phiên. Khi crash hoặc mất kết nối sau COMMIT, bộ phục hồi tiếp tục hoàn tất đơn.
6. Hủy đơn ghi CANCELLING cùng ý định CANCEL trong database Order, sau đó hoàn kho và mã. Nếu service phụ thuộc đang tắt, API có thể trả 503. Bộ phục hồi sẽ thử lại, cuối cùng chuyển CANCELLED. Không tự sửa database để bỏ qua trạng thái này.

Cứ 5 giây Order kiểm tra các journal chưa xong. Phiên PREPARING còn lại sau crash được hoàn tác. PostgreSQL advisory lock theo người dùng ngăn bộ phục hồi đụng vào thao tác đang chạy. Inventory khóa dòng theo mã sách tăng dần, không bán vượt số lượng. Các lệnh release tạo dấu đã hủy ngay cả khi reserve chưa tới, ngăn yêu cầu giữ hàng đến muộn làm trừ kho.

API đánh giá gọi Order để kiểm tra đã nhận sách ở trạng thái COMPLETED. Catalog đọc điểm đánh giá qua Review. Thống kê nằm trong Order, tổng hợp tồn kho từ Inventory và khách mới từ Identity.

## Phạm vi của bản local

Inventory đồng bộ số tồn khởi tạo trong tác vụ nền, chỉ thêm mã chưa có và không ghi đè số tồn hiện hành. /ready đợi lần đồng bộ đầu tiên thành công. Đường đọc số tồn không gọi ngược Catalog. Order giới hạn hai checkout đồng thời trong mỗi tiến trình để chừa kết nối cho các giao dịch và phục hồi, trả 409 khi đang bận.

- Dùng HTTP đồng bộ có timeout và nhật ký checkout bền vững. Chưa thêm Kafka, Redis hoặc Kubernetes.
- Tìm sách còn hàng và tra cứu tồn kho quản trị tổng hợp dữ liệu qua API trong bộ nhớ. Phù hợp danh mục nhỏ phục vụ đồ án, cần thiết kế phân trang/projection khác khi dữ liệu lớn.
- Chỉnh metadata/giá và tồn kho qua form quản trị là các thao tác trên hai service, không có transaction nguyên tử chung. Nếu lỗi giữa chừng, đọc lại dữ liệu và gửi lại thao tác quản trị.
- Xóa sách chuyển sang INACTIVE để các service khác vẫn giữ lịch sử. FE vẫn nhận envelope và đường dẫn /api/v1 cũ.
- Auth và hồ sơ tiếp tục hỗ trợ SMTP, cần cấu hình SMTP trong .env.seven để thật sự gửi OTP. OTP không được ghi log.
- Không public cổng database hoặc ứng dụng Java. Chỉ Gateway được bind vào loopback máy local. API /internal bị Gateway chặn và các service yêu cầu khóa nội bộ.

## Kiểm thử

```powershell
mvn -f backend/pom.xml verify
./local.ps1 test
python -B backend/scripts/recovery_smoke.py --env .env.seven
docker compose --env-file .env.seven --profile tests run --rm --no-deps test-runner
```

Hai bài Python chỉ dành cho local demo. Chúng tạo tài khoản, sách và đơn kiểm thử, giữ lịch sử trong database. Bài recovery tạm dừng Inventory rồi mở lại trong finally để kiểm tra journal tiếp tục hủy và hoàn kho đúng một lần. Cần Python 3 nếu chạy các bài tích hợp này.

Bài seven_smoke kiểm tra 7 health endpoint, 56 operation OpenAPI, tranh mua cuốn cuối, chống đặt lặp, hoàn tác khi sai tổng tiền hoặc hết lượt mã, đánh giá sau khi nhận sách, phân quyền và khóa tài khoản. Các unit test cũ gắn trực tiếp vào database Commerce chung được thay bằng kiểm thử ranh giới HTTP và workflow phù hợp cấu trúc mới.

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

### Catalog và Cart — Sách, danh mục và yêu thích

| API | Quyền | Chức năng và dữ liệu chính |
|---|---|---|
| `GET /health` | Công khai | Kiểm tra Gateway tới Catalog. Trả `{"status":"ok"}` |
| `GET /categories` | Công khai | Liệt kê danh mục công khai |
| `GET /collections` | Công khai | Liệt kê bộ sưu tập sách |
| `GET /collections/{id}/books` | Công khai | Lấy sách theo bộ sưu tập, có phân trang |
| `GET /books` | Công khai | Tìm, lọc và phân trang sách theo `q`, `categoryId`, `minPrice`, `maxPrice`, `inStock`, `sort`, `page`, `size` |
| `GET /books/{id}` | Công khai | Xem chi tiết sách |
| `GET /favorites` | Đăng nhập | Liệt kê sách yêu thích, có phân trang |
| `GET /favorites/{bookId}` | Đăng nhập | Kiểm tra đã yêu thích một cuốn sách chưa |
| `POST /favorites/{bookId}` | Đăng nhập | Thêm sách yêu thích |
| `DELETE /favorites/{bookId}` | Đăng nhập | Bỏ sách yêu thích |

### Cart, Order và Review — Giỏ, đơn COD và đánh giá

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

### Catalog, Order, Inventory và Promotion — Quản trị cửa hàng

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
