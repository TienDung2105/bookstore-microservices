package com.bookstore.api.feature.useradmin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.UserEntity;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock AdminUserRepository users;
    @Mock com.bookstore.api.internal.CommerceClient commerce;
    @InjectMocks AdminUserService service;

    private UserEntity user(long id, boolean active) {
        UserEntity u = new UserEntity();
        u.setId(id);
        u.setEmail("u" + id + "@nhanam.vn");
        u.setFullName("User " + id);
        u.setRole("CUSTOMER");
        u.setActive(active);
        return u;
    }

    @Test
    void adminCannotLockOwnAccount() {
        assertThatThrownBy(() -> service.updateStatus(1L, 1L, false)).isInstanceOf(ApiException.class);
    }

    @Test
    void lockCustomer() {
        UserEntity u = user(5L, true);
        when(users.findById(5L)).thenReturn(Optional.of(u));
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
        assertThat(service.updateStatus(1L, 5L, false).active()).isFalse();
    }

    @Test
    void searchNormalizesFilters() {
        when(users.search(eq("an"), eq("CUSTOMER"), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(user(2L, true))));
        var page = service.search("  an ", "customer", null, 0, 500);
        assertThat(page.content()).hasSize(1);
        verify(users).search(eq("an"), eq("CUSTOMER"), isNull(), any(Pageable.class));
    }

    @Test
    void detailIncludesOrderCount() {
        when(users.findById(2L)).thenReturn(Optional.of(user(2L, true)));
        when(commerce.orderCount(2L)).thenReturn(4L);
        assertThat(service.get(2L).orderCount()).isEqualTo(4L);
    }
}
