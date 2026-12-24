package com.bookstore.api.feature.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.UserEntity;
import com.bookstore.api.feature.profile.ProfileDtos.ChangePasswordRequest;
import com.bookstore.api.feature.profile.ProfileDtos.UpdateProfileRequest;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock ProfileUserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private ProfileService service;
    private UserEntity user;

    @BeforeEach
    void setUp() {
        service = new ProfileService(users, encoder);
        user = new UserEntity();
        user.setId(3L);
        user.setEmail("ban@nhanam.vn");
        user.setFullName("ban");
        user.setRole("CUSTOMER");
        user.setActive(true);
        user.setPasswordHash(encoder.encode("sachhay2026"));
        when(users.findById(3L)).thenReturn(Optional.of(user));
    }

    @Test
    void updateKeepsRoleAndNormalizesEmail() {
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var result = service.update(3L, new UpdateProfileRequest(" Nguyễn Văn A ", "A@NhaNam.vn", "0912345678"));
        assertThat(result.fullName()).isEqualTo("Nguyễn Văn A");
        assertThat(result.email()).isEqualTo("a@nhanam.vn");
        assertThat(result.role()).isEqualTo("CUSTOMER");
    }

    @Test
    void updateRejectsPhoneOfAnotherAccount() {
        when(users.phoneUsedByOther("0912345678", 3L)).thenReturn(true);
        assertThatThrownBy(() -> service.update(3L, new UpdateProfileRequest("A", "ban@nhanam.vn", "0912345678")))
                .isInstanceOf(ApiException.class).hasMessageContaining("Số điện thoại");
        verify(users, never()).save(any());
    }

    @Test
    void changePasswordRequiresCurrentPassword() {
        assertThatThrownBy(() -> service.changePassword(3L, new ChangePasswordRequest("sai", "matkhaumoi1")))
                .isInstanceOf(ApiException.class).hasMessageContaining("hiện tại");
    }

    @Test
    void changePasswordStoresNewHash() {
        service.changePassword(3L, new ChangePasswordRequest("sachhay2026", "matkhaumoi1"));
        assertThat(encoder.matches("matkhaumoi1", user.getPasswordHash())).isTrue();
    }
}
