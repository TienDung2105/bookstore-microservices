package com.bookstore.api.feature.favorite;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.common.PageResponse;
import com.bookstore.api.feature.favorite.FavoriteDtos.FavoriteBook;
import com.bookstore.api.feature.favorite.FavoriteDtos.FavoriteStatus;
import com.bookstore.api.security.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/favorites")
public class FavoriteController {

    private final FavoriteService service;

    public FavoriteController(FavoriteService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResponse<FavoriteBook>> list(@AuthenticationPrincipal CurrentUser user,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.list(user.id(), page, size));
    }

    @GetMapping("/{bookId}")
    public ApiResponse<FavoriteStatus> status(@AuthenticationPrincipal CurrentUser user, @PathVariable Long bookId) {
        return ApiResponse.ok(service.status(user.id(), bookId));
    }

    @PostMapping("/{bookId}")
    public ApiResponse<FavoriteStatus> add(@AuthenticationPrincipal CurrentUser user, @PathVariable Long bookId) {
        return ApiResponse.ok("Đã thêm vào danh sách yêu thích", service.add(user.id(), bookId));
    }

    @DeleteMapping("/{bookId}")
    public ApiResponse<FavoriteStatus> remove(@AuthenticationPrincipal CurrentUser user, @PathVariable Long bookId) {
        return ApiResponse.ok("Đã bỏ khỏi danh sách yêu thích", service.remove(user.id(), bookId));
    }
}
