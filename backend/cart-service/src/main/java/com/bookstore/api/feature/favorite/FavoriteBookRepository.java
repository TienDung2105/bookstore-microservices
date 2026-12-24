package com.bookstore.api.feature.favorite;

import com.bookstore.api.common.*;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class FavoriteBookRepository {
  private final BookClient books;

  public FavoriteBookRepository(BookClient books) {
    this.books = books;
  }

  public List<BookSnapshot> findByIdIn(Collection<Long> ids) {
    return books.batch(ids);
  }

  public Optional<BookSnapshot> findById(Long id) {
    return books.one(id);
  }
}
