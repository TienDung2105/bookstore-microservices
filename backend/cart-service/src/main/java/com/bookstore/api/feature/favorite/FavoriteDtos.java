package com.bookstore.api.feature.favorite;

import java.math.BigDecimal;

public final class FavoriteDtos {

  private FavoriteDtos() {}

  /** Sách yêu thích; available = false khi sách đã ngừng bán (vẫn giữ trong danh sách). */
  public record FavoriteBook(
      Long id,
      String title,
      String author,
      String imageUrl,
      BigDecimal price,
      BigDecimal listPrice,
      int stock,
      String status,
      boolean available) {}

  public record FavoriteStatus(Long bookId, boolean favorite, long total) {}
}
