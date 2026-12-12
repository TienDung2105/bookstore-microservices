package com.bookstore.api.feature.order;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.domain.entity.BookEntity;
import com.bookstore.api.domain.entity.CartItemEntity;
import com.bookstore.api.domain.entity.OrderEntity;
import com.bookstore.api.domain.entity.OrderItemEntity;
import com.bookstore.api.domain.entity.PromotionEntity;
import com.bookstore.api.common.InternalDtos.Account;
import com.bookstore.api.feature.order.OrderDtos.CheckoutRequest;
import com.bookstore.api.feature.order.OrderDtos.LineItem;
import com.bookstore.api.feature.order.OrderDtos.OrderDetail;
import com.bookstore.api.feature.order.OrderDtos.OrderPreview;
import com.bookstore.api.feature.order.OrderDtos.OrderSummary;
import com.bookstore.api.feature.order.OrderDtos.PromotionResult;
import com.bookstore.api.repository.CartItemRepository;
import com.bookstore.api.repository.PromotionRepository;
import com.bookstore.api.internal.IdentityClient;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC06 Đặt hàng (COD) và UC07 Theo dõi/hủy đơn hàng của khách. */
@Service
public class OrderService {

    public static final String PENDING = "PENDING";
    public static final String CANCELLED = "CANCELLED";

    private final CustomerOrderRepository orders;
    private final CartItemRepository cartItems;
    private final OrderBookRepository books;
    private final PromotionRepository promotions;
    private final IdentityClient identity;
    private final Clock clock;

    public OrderService(CustomerOrderRepository orders, CartItemRepository cartItems, OrderBookRepository books,
                        PromotionRepository promotions, IdentityClient identity, Clock clock) {
        this.orders = orders;
        this.cartItems = cartItems;
        this.books = books;
        this.promotions = promotions;
        this.identity = identity;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public OrderPreview preview(Long userId, String promotionCode) {
        List<CartItemEntity> cart = cartItems.findByUserIdOrderById(userId);
        Map<Long, BookEntity> byId = books.findByIdIn(cart.stream().map(CartItemEntity::getBookId).toList())
                .stream().collect(Collectors.toMap(BookEntity::getId, Function.identity()));
        List<String> problems = new ArrayList<>();
        List<LineItem> lines = buildLines(cart, byId, problems);
        BigDecimal subtotal = sum(lines);
        PromotionResult promotion = null;
        BigDecimal discount = BigDecimal.ZERO;
        String code = normalize(promotionCode);
        if (code != null) {
            Optional<PromotionEntity> found = promotions.findByCodeIgnoreCase(code);
            if (found.isEmpty()) {
                promotion = new PromotionResult(code, null, false, "Mã khuyến mãi không tồn tại");
            } else {
                PromotionEntity p = found.get();
                String reason = OrderPricing.rejectReason(p, subtotal, clock.instant());
                if (reason == null) {
                    discount = OrderPricing.discount(p, subtotal);
                }
                promotion = new PromotionResult(p.getCode(), p.getName(), reason == null, reason == null ? "Đã áp dụng mã" : reason);
            }
        }
        BigDecimal shipping = OrderPricing.shippingFee(subtotal);
        Account user = identity.account(userId).orElseThrow(() -> ApiException.unauthorized("Tài khoản không tồn tại"));
        String address = user.address();
        if (address == null || address.isBlank()) {
            address = orders.findFirstByUserIdOrderByCreatedAtDesc(userId).map(OrderEntity::getShippingAddress).orElse("");
        }
        if (cart.isEmpty()) {
            problems.add("Giỏ hàng đang trống");
        }
        return new OrderPreview(lines, subtotal, discount, shipping, subtotal.subtract(discount).add(shipping), promotion,
                user.fullName(), user.phone() == null ? "" : user.phone(), address, problems);
    }

    @Transactional
    public OrderDetail checkout(Long userId, CheckoutRequest request) {
        List<CartItemEntity> cart = cartItems.findLockedByUserId(userId);
        if (cart.isEmpty()) {
            throw ApiException.badRequest("Giỏ hàng đang trống");
        }
        Map<Long, BookEntity> byId = books.lockByIds(cart.stream().map(CartItemEntity::getBookId).toList())
                .stream().collect(Collectors.toMap(BookEntity::getId, Function.identity()));
        List<String> problems = new ArrayList<>();
        List<LineItem> lines = buildLines(cart, byId, problems);
        if (!problems.isEmpty()) {
            throw ApiException.conflict(String.join("; ", problems));
        }
        BigDecimal subtotal = sum(lines);
        BigDecimal discount = BigDecimal.ZERO;
        String code = normalize(request.promotionCode());
        PromotionEntity promotion = null;
        if (code != null) {
            promotion = promotions.findByCodeForUpdate(code).orElseThrow(() -> ApiException.badRequest("Mã khuyến mãi không tồn tại"));
            String reason = OrderPricing.rejectReason(promotion, subtotal, clock.instant());
            if (reason != null) {
                throw ApiException.badRequest(reason);
            }
            discount = OrderPricing.discount(promotion, subtotal);
        }
        BigDecimal shipping = OrderPricing.shippingFee(subtotal);

        BigDecimal total = subtotal.subtract(discount).add(shipping);
        if (request.expectedTotal() != null && total.compareTo(request.expectedTotal()) != 0) {
            throw ApiException.conflict("Tổng tiền đã thay đổi. Vui lòng xem lại đơn trước khi xác nhận");
        }

        OrderEntity order = new OrderEntity();
        order.setUserId(userId);
        order.setStatus(PENDING);
        order.setRecipientName(request.recipientName().trim());
        order.setRecipientPhone(request.recipientPhone().trim());
        order.setShippingAddress(request.shippingAddress().trim());
        order.setNote(request.note() == null ? "" : request.note().trim());
        order.setPaymentMethod("COD");
        order.setPromotionCode(promotion == null ? null : promotion.getCode());
        order.setSubtotal(subtotal);
        order.setDiscount(discount);
        order.setShippingFee(shipping);
        order.setTotal(total);
        Instant now = clock.instant();
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        for (LineItem line : lines) {
            BookEntity book = byId.get(line.bookId());
            book.setStock(book.getStock() - line.quantity());
            OrderItemEntity item = new OrderItemEntity();
            item.setBookId(book.getId());
            item.setBookTitle(book.getTitle());
            item.setIsbn(book.getIsbn());
            item.setImageUrl(book.getImageUrl() == null ? "" : book.getImageUrl());
            item.setUnitPrice(line.unitPrice());
            item.setQuantity(line.quantity());
            item.setLineTotal(line.lineTotal());
            order.addItem(item);
        }
        books.saveAll(byId.values());
        if (promotion != null) {
            promotion.setUsedCount(promotion.getUsedCount() + 1);
            promotions.save(promotion);
        }
        OrderEntity saved = orders.save(order);
        cartItems.deleteAll(cart);
        return toDetail(saved);
    }

    @Transactional(readOnly = true)
    public long countForCustomer(Long userId) {
        return orders.countByUserId(userId);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummary> list(Long userId, String status, int page, int size) {
        String filter = status == null || status.isBlank() ? null : status.trim().toUpperCase();
        var result = orders.findMine(userId, filter, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return PageResponse.of(result, OrderService::toSummary);
    }

    @Transactional(readOnly = true)
    public OrderDetail get(Long userId, Long orderId) {
        return toDetail(orders.findByIdAndUserId(orderId, userId).orElseThrow(() -> ApiException.notFound("Đơn hàng không tồn tại")));
    }

    /** Khách chỉ hủy được đơn đang chờ xác nhận; hoàn lại tồn kho và lượt dùng mã. */
    @Transactional
    public OrderDetail cancel(Long userId, Long orderId, String reason) {
        OrderEntity order = orders.lockMine(orderId, userId).orElseThrow(() -> ApiException.notFound("Đơn hàng không tồn tại"));
        if (!PENDING.equals(order.getStatus())) {
            throw ApiException.conflict("Chỉ hủy được đơn hàng đang chờ xác nhận");
        }
        List<Long> ids = order.getItems().stream().map(OrderItemEntity::getBookId).filter(java.util.Objects::nonNull).toList();
        Map<Long, BookEntity> byId = books.lockByIds(ids).stream().collect(Collectors.toMap(BookEntity::getId, Function.identity()));
        for (OrderItemEntity item : order.getItems()) {
            BookEntity book = item.getBookId() == null ? null : byId.get(item.getBookId());
            if (book != null) {
                book.setStock(book.getStock() + item.getQuantity());
            }
        }
        books.saveAll(byId.values());
        if (order.getPromotionCode() != null) {
            promotions.findByCodeForUpdate(order.getPromotionCode()).ifPresent(p -> {
                p.setUsedCount(Math.max(0, p.getUsedCount() - 1));
                promotions.save(p);
            });
        }
        order.setStatus(CANCELLED);
        order.setCancelReason(reason == null || reason.isBlank() ? "Khách hàng hủy đơn" : reason.trim());
        return toDetail(orders.save(order));
    }

    private static List<LineItem> buildLines(List<CartItemEntity> cart, Map<Long, BookEntity> byId, List<String> problems) {
        List<LineItem> lines = new ArrayList<>();
        for (CartItemEntity entry : cart) {
            BookEntity book = byId.get(entry.getBookId());
            if (book == null || !"ACTIVE".equals(book.getStatus())) {
                problems.add((book == null ? "Một cuốn sách" : "\"" + book.getTitle() + "\"") + " đã ngừng kinh doanh");
                continue;
            }
            if (book.getStock() < entry.getQuantity()) {
                problems.add("\"" + book.getTitle() + "\" chỉ còn " + book.getStock() + " cuốn");
                continue;
            }
            lines.add(new LineItem(book.getId(), book.getTitle(), book.getIsbn(), book.getImageUrl(), book.getPrice(),
                    entry.getQuantity(), book.getPrice().multiply(BigDecimal.valueOf(entry.getQuantity()))));
        }
        return lines;
    }

    private static BigDecimal sum(List<LineItem> lines) {
        return lines.stream().map(LineItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String normalize(String code) {
        return code == null || code.isBlank() ? null : code.trim().toUpperCase();
    }

    static OrderSummary toSummary(OrderEntity o) {
        List<OrderItemEntity> items = o.getItems();
        OrderItemEntity first = items.isEmpty() ? null : items.get(0);
        int count = items.stream().mapToInt(OrderItemEntity::getQuantity).sum();
        return new OrderSummary(o.getId(), OrderPricing.code(o.getId()), o.getStatus(), count,
                first == null ? "" : first.getBookTitle(), first == null ? "" : first.getImageUrl(), o.getTotal(), o.getCreatedAt());
    }

    static OrderDetail toDetail(OrderEntity o) {
        List<LineItem> items = o.getItems().stream()
                .map(i -> new LineItem(i.getBookId(), i.getBookTitle(), i.getIsbn(), i.getImageUrl(), i.getUnitPrice(),
                        i.getQuantity(), i.getLineTotal()))
                .toList();
        return new OrderDetail(o.getId(), OrderPricing.code(o.getId()), o.getStatus(), o.getRecipientName(),
                o.getRecipientPhone(), o.getShippingAddress(), o.getNote(), o.getPaymentMethod(), o.getPromotionCode(),
                o.getSubtotal(), o.getDiscount(), o.getShippingFee(), o.getTotal(), o.getCancelReason(),
                PENDING.equals(o.getStatus()), items, o.getCreatedAt(), o.getUpdatedAt());
    }
}
