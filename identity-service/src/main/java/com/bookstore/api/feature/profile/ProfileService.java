package com.bookstore.api.feature.profile;

import com.bookstore.api.common.ApiException;
import com.bookstore.api.domain.entity.UserEntity;
import com.bookstore.api.feature.profile.ProfileDtos.ChangePasswordRequest;
import com.bookstore.api.feature.profile.ProfileDtos.ProfileResponse;
import com.bookstore.api.feature.profile.ProfileDtos.UpdateProfileRequest;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC10 Sửa thông tin cá nhân. Không cho sửa vai trò/trạng thái qua chức năng này. */
@Service
public class ProfileService {

    private final ProfileUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(ProfileUserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(Long userId) {
        return toResponse(load(userId));
    }

    @Transactional
    public ProfileResponse update(Long userId, UpdateProfileRequest request) {
        UserEntity user = load(userId);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String phone = request.phone() == null || request.phone().isBlank() ? null : request.phone().trim();
        if (users.emailUsedByOther(email, userId)) {
            throw ApiException.conflict("Email đã được tài khoản khác sử dụng");
        }
        if (phone != null && users.phoneUsedByOther(phone, userId)) {
            throw ApiException.conflict("Số điện thoại đã được tài khoản khác sử dụng");
        }
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(phone);
        if (request.address() != null) {
            user.setAddress(request.address().trim());
        }
        return toResponse(users.save(user));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        UserEntity user = load(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("Mật khẩu hiện tại không đúng");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw ApiException.badRequest("Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        users.save(user);
    }

    private UserEntity load(Long userId) {
        return users.findById(userId).filter(UserEntity::isActive)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy tài khoản"));
    }

    private static ProfileResponse toResponse(UserEntity u) {
        return new ProfileResponse(u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getRole(), u.getCreatedAt(), u.getAddress());
    }
}
