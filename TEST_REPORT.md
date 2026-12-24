# Kết quả kiểm thử bản 7 service local

Kiểm thử từ bản 9709308, cùng các thay đổi sửa lỗi được lưu trong commit đi kèm báo cáo này. Các bài tạo dữ liệu và ngắt service chạy trên project Docker riêng bookstore-qa, dùng cổng API 18180 và web 13100. Database local thường dùng và dữ liệu trên Render không được dùng để chạy các bài ghi dữ liệu này.

| Phần kiểm tra | Kết quả |
|---|---|
| Maven verify toàn bộ backend | 43 test qua, không có lỗi hoặc test bị bỏ qua |
| 7 service và Swagger | Cả 7 sẵn sàng, 56 operation công khai, có Authorize JWT |
| Tài khoản | Đăng ký, dữ liệu sai, trùng email, sai mật khẩu, sửa hồ sơ, đổi mật khẩu |
| Phiên đăng nhập | Refresh xoay vòng, từ chối token refresh cũ, logout, chặn tài khoản bị khóa |
| Quên mật khẩu | Nhận email ở SMTP giả lập, từ chối OTP sai, đổi mật khẩu, từ chối dùng lại OTP |
| Sách và danh mục | Tạo, sửa, ngừng bán sách, ISBN trùng, tạo/sửa/xóa danh mục, chặn xóa danh mục còn sách |
| Tìm kiếm | Tìm tên, khoảng giá, còn hàng, sắp xếp, sách theo bộ sưu tập |
| Giỏ hàng và yêu thích | Thêm, đọc, đổi số lượng, xóa, từ chối vượt tồn, thêm/bỏ yêu thích |
| Đặt hàng | Hai khách tranh cuốn cuối, chỉ một khách mua được, retry cùng key không tạo đơn mới |
| Hoàn tác | Sai tổng tiền hoặc mã hết lượt không làm mất kho, lượt mã hoặc giỏ |
| Hủy đơn | Hủy lặp không hoàn kho hai lần, tạm ngắt Inventory rồi phục hồi hủy đơn |
| Khuyến mãi | Tạo/sửa/xóa, trạng thái UPCOMING/EXPIRED/DISABLED, lọc đủ cả 5 trạng thái |
| Tồn kho và giá | Điều chỉnh, tra ISBN, bộ lọc tồn, từ chối số âm, chống tràn số |
| Đánh giá | Chặn người chưa nhận sách, cho đánh giá sau COMPLETED, Catalog cập nhật điểm qua Review |
| Quản trị và thống kê | Chặn khách vào API admin, xem tài khoản/đơn, thống kê loại sách ngừng bán đúng |
| API nội bộ | Chặn thiếu khóa, reserve/release lặp, yêu cầu giữ hàng đến sau hủy bị từ chối, khóa phiên giỏ |
| Chrome khách hàng | Đăng ký, đăng nhập, yêu thích, giỏ, đặt COD, hủy, kiểm tra quyền và 2 kích thước màn hình |
| Chrome quản trị | CRUD danh mục, tạo/sửa sách, sửa kho, tạo/xóa mã, bộ lọc, mở đơn/tài khoản/thống kê |

Hai lỗi đã tái hiện và sửa

1. Chọn trạng thái EXHAUSTED trên màn hình khuyến mãi trả HTTP 400. Backend nay chấp nhận bộ lọc này và tách đúng mã hết lượt khỏi RUNNING.
2. Cập nhật giá kèm điều chỉnh kho không hợp lệ làm giá bị đổi dù API báo lỗi. Nay kiểm tra số lượng trước khi gửi đổi giá sang Catalog, kiểm tra lại khi khóa dòng kho và chặn tràn số nguyên. Sách ngừng bán cũng bị từ chối cập nhật kho.

Các trường hợp trên đã có kiểm thử hồi quy. Việc sửa giá và tồn kho trên hai service vẫn không phải giao dịch nguyên tử chung khi gặp lỗi mạng hoặc commit DB. Đây là giới hạn đã nêu trong README.

Không thực hiện kiểm thử tải lớn, SMTP của nhà cung cấp email thật hoặc triển khai production. Kết quả phù hợp để xác nhận các chức năng đã liệt kê trên môi trường local, không có nghĩa ứng dụng không còn bất kỳ lỗi nào.

Có thể chạy lại bằng Docker Desktop và Python 3, từ gốc repo sau khi tạo .env.seven. Các lệnh sau dành cho PowerShell, dùng project và cổng QA riêng. Đợi /ready trả status ok trước khi chạy bài thử.

```powershell
$env:COMPOSE_PROJECT_NAME="bookstore-qa"
$env:COMPOSE_FILE="compose.yaml;tests/compose.qa.yaml"
docker compose --env-file .env.seven --profile web up -d --build
python -B backend/scripts/seven_smoke.py --env .env.seven --base-url http://127.0.0.1:18180
python -B backend/scripts/functional_smoke.py --env .env.seven --base-url http://127.0.0.1:18180 --smtp-inbox http://127.0.0.1:18125
docker compose --env-file .env.seven --profile tests run --rm --no-deps test-runner
python -B backend/scripts/recovery_smoke.py --env .env.seven --base-url http://127.0.0.1:18180
```

Bài Chrome cần Node 24, Google Chrome và thư viện frontend đã cài bằng npm ci.

```powershell
$env:WEB_URL="http://127.0.0.1:13100"
$env:QA_ENV_FILE=".env.seven"
node frontend/tests/admin-smoke.mjs
node frontend/tests/swagger.mjs
$env:TEST_DEMO="1"
node frontend/tests/smoke.mjs
```

Sau khi thử, có thể dùng docker compose --env-file .env.seven --profile web down để dừng QA. Bỏ hai biến COMPOSE_PROJECT_NAME và COMPOSE_FILE khỏi phiên PowerShell trước khi chạy bản local thường dùng. Cấu hình QA có SMTP giả lập và hộp thư chỉ dành cho kiểm thử, không dùng để gửi email thật.
