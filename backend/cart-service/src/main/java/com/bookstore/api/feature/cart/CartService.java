package com.bookstore.api.feature.cart;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.common.BookSnapshot;
import com.bookstore.api.domain.entity.CartItemEntity;
import com.bookstore.api.feature.cart.CartDtos.CartItem;
import com.bookstore.api.feature.cart.CartDtos.CartResponse;
import com.bookstore.api.repository.CartItemRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC04 Thêm sách vào giỏ, UC05 Quản lý giỏ hàng. */
@Service
public class CartService {

  @org.springframework.beans.factory.annotation.Autowired private CartCheckoutService checkout;
  private final CartItemRepository cartItems;
  private final CartBookRepository books;

  public CartService(CartItemRepository cartItems, CartBookRepository books) {
    this.cartItems = cartItems;
    this.books = books;
  }

  @Transactional(readOnly = true)
  public CartResponse get(Long userId) {
    List<CartItemEntity> entries = cartItems.findByUserIdOrderById(userId);
    Map<Long, BookSnapshot> byId =
        books.findByIdIn(entries.stream().map(CartItemEntity::getBookId).toList()).stream()
            .collect(Collectors.toMap(BookSnapshot::getId, Function.identity()));
    List<CartItem> items = new ArrayList<>();
    BigDecimal subtotal = BigDecimal.ZERO;
    int totalQuantity = 0;
    boolean hasUnavailable = false;
    for (CartItemEntity entry : entries) {
      BookSnapshot book = byId.get(entry.getBookId());
      if (book == null) {
        continue;
      }
      CartItem item = toItem(book, entry.getQuantity());
      items.add(item);
      if (item.available()) {
        subtotal = subtotal.add(item.lineTotal());
        totalQuantity += item.quantity();
      } else {
        hasUnavailable = true;
      }
    }
    return new CartResponse(items, totalQuantity, subtotal, hasUnavailable);
  }

  @Transactional
  public CartResponse add(Long userId, Long bookId, Integer quantity) {
    checkout.editable(userId);
    int amount = quantity == null ? 1 : quantity;
    BookSnapshot book = sellableBook(bookId);
    CartItemEntity entry =
        cartItems
            .findByUserIdAndBookIdForUpdate(userId, bookId)
            .orElseGet(
                () -> {
                  CartItemEntity e = new CartItemEntity();
                  e.setUserId(userId);
                  e.setBookId(bookId);
                  return e;
                });
    int next = entry.getQuantity() + amount;
    checkQuantity(book, next);
    entry.setQuantity(next);
    cartItems.save(entry);
    return get(userId);
  }

  @Transactional
  public CartResponse update(Long userId, Long bookId, int quantity) {
    checkout.editable(userId);
    CartItemEntity entry =
        cartItems
            .findByUserIdAndBookIdForUpdate(userId, bookId)
            .orElseThrow(() -> ApiException.notFound("Sách không có trong giỏ hàng"));
    checkQuantity(sellableBook(bookId), quantity);
    entry.setQuantity(quantity);
    cartItems.save(entry);
    return get(userId);
  }

  @Transactional
  public CartResponse remove(Long userId, Long bookId) {
    checkout.editable(userId);
    cartItems.findByUserIdAndBookId(userId, bookId).ifPresent(cartItems::delete);
    return get(userId);
  }

  private BookSnapshot sellableBook(Long bookId) {
    BookSnapshot book =
        books.findById(bookId).orElseThrow(() -> ApiException.notFound("Sách không tồn tại"));
    if (!"ACTIVE".equals(book.getStatus())) {
      throw ApiException.badRequest("Sách đã ngừng kinh doanh");
    }
    if (book.getStock() <= 0) {
      throw ApiException.badRequest("Sách tạm hết hàng");
    }
    return book;
  }

  private static void checkQuantity(BookSnapshot book, int quantity) {
    if (quantity > CartDtos.MAX_QUANTITY) {
      throw ApiException.badRequest(
          "Mỗi đầu sách tối đa " + CartDtos.MAX_QUANTITY + " cuốn trong giỏ");
    }
    if (quantity > book.getStock()) {
      throw ApiException.badRequest(
          "Chỉ còn " + book.getStock() + " cuốn \"" + book.getTitle() + "\" trong kho");
    }
  }

  static CartItem toItem(BookSnapshot book, int quantity) {
    String note = null;
    if (!"ACTIVE".equals(book.getStatus())) {
      note = "Sách đã ngừng kinh doanh";
    } else if (book.getStock() == 0) {
      note = "Sách tạm hết hàng";
    } else if (book.getStock() < quantity) {
      note = "Chỉ còn " + book.getStock() + " cuốn";
    }
    return new CartItem(
        book.getId(),
        book.getTitle(),
        book.getAuthor(),
        book.getImageUrl(),
        book.getPrice(),
        book.getListPrice(),
        book.getStock(),
        quantity,
        book.getPrice().multiply(BigDecimal.valueOf(quantity)),
        note == null,
        note);
  }
}
