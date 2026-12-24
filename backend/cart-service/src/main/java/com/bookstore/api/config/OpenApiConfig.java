package com.bookstore.api.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.*;
import io.swagger.v3.oas.models.servers.Server;
import java.util.*;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.*;

@Configuration
public class OpenApiConfig {
  @Bean
  OpenAPI publicApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("API Nhà sách")
                .version("v1")
                .description(
                    "Phân trang bắt đầu từ 0. Phản hồi nghiệp vụ có success, message và data. Dùng"
                        + " token từ POST /api/v1/auth/login để gọi API cần đăng nhập."))
        .servers(List.of(new Server().url("/")))
        .components(
            new Components()
                .addSecuritySchemes(
                    "bearerAuth",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
  }

  @Bean
  OpenApiCustomizer vietnameseDocs() {
    return api ->
        api.getPaths()
            .forEach(
                (path, item) ->
                    item.readOperationsMap()
                        .forEach(
                            (method, op) -> {
                              String group = path.contains("/admin/") ? "Quản trị" : "Cửa hàng";
                              String resource =
                                  path.contains("/auth/")
                                      ? "Xác thực"
                                      : path.contains("/me")
                                          ? "Hồ sơ"
                                          : path.contains("/users")
                                              ? "Tài khoản"
                                              : path.contains("/inventory")
                                                  ? "Tồn kho"
                                                  : path.contains("/statistics")
                                                      ? "Thống kê"
                                                      : path.contains("/promotions")
                                                          ? "Khuyến mãi"
                                                          : path.contains("/reviews")
                                                              ? "Đánh giá"
                                                              : path.contains("/favorites")
                                                                  ? "Yêu thích"
                                                                  : path.contains("/cart")
                                                                      ? "Giỏ hàng"
                                                                      : path.contains("/orders")
                                                                          ? "Đơn hàng"
                                                                          : path.contains(
                                                                                  "/categories")
                                                                              ? "Danh mục"
                                                                              : path.contains(
                                                                                      "/collections")
                                                                                  ? "Bộ sưu tập"
                                                                                  : "Sách";
                              String verb =
                                  switch (method) {
                                    case GET -> "Tra cứu";
                                    case POST -> "Tạo mới";
                                    case PUT -> "Cập nhật";
                                    case PATCH -> "Điều chỉnh";
                                    case DELETE -> "Xóa hoặc ngừng sử dụng";
                                    default -> "Thực hiện";
                                  };
                              var special =
                                  Map.ofEntries(
                                      Map.entry("/auth/register", "Đăng ký khách hàng"),
                                      Map.entry(
                                          "/auth/login", "Đăng nhập bằng email hoặc điện thoại"),
                                      Map.entry(
                                          "/auth/refresh",
                                          "Xoay vòng access token và refresh token"),
                                      Map.entry("/auth/logout", "Đăng xuất và thu hồi phiên"),
                                      Map.entry(
                                          "/auth/forgot-password", "Yêu cầu mã OTP qua email"),
                                      Map.entry(
                                          "/auth/reset-password", "Đặt lại mật khẩu bằng OTP"),
                                      Map.entry(
                                          "/orders/preview",
                                          "Xem trước tổng tiền và phí giao hàng"),
                                      Map.entry(
                                          "/reviews/eligibility",
                                          "Kiểm tra quyền đánh giá sách đã nhận"));
                              String summary =
                                  special.entrySet().stream()
                                      .filter(e -> path.endsWith(e.getKey()))
                                      .map(Map.Entry::getValue)
                                      .findFirst()
                                      .orElse(verb + " " + resource.toLowerCase(Locale.ROOT));
                              if (path.endsWith("/cancel")) summary = "Hủy đơn đang chờ xác nhận";
                              if (path.equals("/api/v1/orders")
                                  && method == PathItem.HttpMethod.POST)
                                summary = "Đặt đơn COD từ giỏ hàng";
                              if (path.equals("/api/v1/reviews")
                                  && method == PathItem.HttpMethod.POST)
                                summary = "Gửi hoặc cập nhật đánh giá sách đã nhận";
                              op.setSummary(summary);
                              op.setTags(List.of(group + " · " + resource));
                              op.setOperationId(
                                  method.name().toLowerCase(Locale.ROOT)
                                      + path.replaceAll("[^a-zA-Z0-9]", "_"));
                              boolean open =
                                  path.startsWith("/api/v1/auth/")
                                      || path.equals("/api/v1/health")
                                      || (method == PathItem.HttpMethod.GET
                                          && (path.startsWith("/api/v1/books")
                                              || path.equals("/api/v1/categories")
                                              || path.startsWith("/api/v1/collections")));
                              op.setSecurity(
                                  open
                                      ? List.of()
                                      : List.of(new SecurityRequirement().addList("bearerAuth")));
                              String description =
                                  open
                                      ? "API công khai."
                                      : path.contains("/admin/")
                                          ? "Yêu cầu đăng nhập với quyền ADMIN."
                                          : "Yêu cầu đăng nhập.";
                              if (path.contains("/orders") && method == PathItem.HttpMethod.POST)
                                description +=
                                    " Xem trước đơn trước khi đặt. Gửi expectedTotal bằng tổng vừa"
                                        + " xác nhận. HTTP 409 khi giá hoặc tồn kho thay đổi.";
                              if (path.contains("/forgot-password"))
                                description +=
                                    " Render Free chặn SMTP thông dụng. Email cần cấu hình dịch vụ"
                                        + " gửi phù hợp.";
                              if (path.contains("/refresh"))
                                description += " Lưu lại cả hai token mới. Token cũ bị thu hồi.";
                              op.setDescription(
                                  description
                                      + " Tham số và cấu trúc JSON bên dưới được sinh từ DTO và"
                                      + " Bean Validation của service.");
                              if (op.getParameters() != null)
                                op.getParameters()
                                    .removeIf(p -> "Authorization".equalsIgnoreCase(p.getName()));
                            }));
  }
}
