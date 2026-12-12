package com.bookstore.api.feature.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.ReviewEntity;
import com.bookstore.api.feature.review.ReviewDtos.ReviewRequest;
import com.bookstore.api.repository.OrderItemRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReviewServiceTest {

    @Mock ReviewQueryRepository reviews;
    @Mock OrderItemRepository orderItems;
    @Mock com.bookstore.api.internal.IdentityClient identity;
    @Mock java.time.Clock clock;
    @InjectMocks ReviewService service;

    @BeforeEach
    void setUp() {
        when(reviews.book(1L)).thenReturn(List.<Object[]>of(new Object[]{"Nhà giả kim", "ACTIVE"}));
        when(reviews.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void mustHaveCompletedPurchase() {
        when(orderItems.wasBoughtInStatus(1L, 7L, "COMPLETED")).thenReturn(false);
        assertThatThrownBy(() -> service.submit(7L, new ReviewRequest(1L, 5, "Hay"))).isInstanceOf(ApiException.class);
        assertThat(service.eligibility(7L, 1L).eligible()).isFalse();
    }

    @Test
    void secondSubmitUpdatesExistingReview() {
        when(orderItems.wasBoughtInStatus(1L, 7L, "COMPLETED")).thenReturn(true);
        ReviewEntity existing = new ReviewEntity();
        existing.setId(3L);
        existing.setUserId(7L);
        existing.setBookId(1L);
        existing.setRating(3);
        when(reviews.findByUserIdAndBookId(7L, 1L)).thenReturn(Optional.of(existing));
        var item = service.submit(7L, new ReviewRequest(1L, 5, "  Đọc lại vẫn hay  "));
        assertThat(item.id()).isEqualTo(3L);
        assertThat(item.rating()).isEqualTo(5);
        assertThat(item.content()).isEqualTo("Đọc lại vẫn hay");
        assertThat(item.mine()).isTrue();
    }

    @Test
    void hiddenReviewCannotBeEdited() {
        when(orderItems.wasBoughtInStatus(1L, 7L, "COMPLETED")).thenReturn(true);
        ReviewEntity hidden = new ReviewEntity();
        hidden.setActive(false);
        when(reviews.findByUserIdAndBookId(7L, 1L)).thenReturn(Optional.of(hidden));
        assertThatThrownBy(() -> service.submit(7L, new ReviewRequest(1L, 4, ""))).hasMessageContaining("ẩn");
    }

    @Test
    void summaryBuildsDistributionFromFiveStars() {
        when(reviews.distribution(1L)).thenReturn(List.<Object[]>of(new Object[]{5, 3L}, new Object[]{4, 1L}, new Object[]{1, 1L}));
        var summary = service.summary(1L);
        assertThat(summary.count()).isEqualTo(5);
        assertThat(summary.average()).isEqualTo(4.0);
        assertThat(summary.distribution()).containsExactly(3L, 1L, 0L, 0L, 1L);
    }

    @Test
    void displayNameMasksOtherReviewers() {
        assertThat(ReviewService.displayName("Trần Khánh Huyền")).isEqualTo("Trần K. H.");
        assertThat(ReviewService.displayName(" ")).isEqualTo("Khách hàng");
    }
}
