package com.bookstore.api.feature.profile;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.feature.profile.ProfileDtos.ChangePasswordRequest;
import com.bookstore.api.feature.profile.ProfileDtos.ProfileResponse;
import com.bookstore.api.feature.profile.ProfileDtos.UpdateProfileRequest;
import com.bookstore.api.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ApiResponse<ProfileResponse> me(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(profileService.get(user.id()));
    }

    @PutMapping
    public ApiResponse<ProfileResponse> update(@AuthenticationPrincipal CurrentUser user,
                                               @Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok("Cập nhật thành công", profileService.update(user.id(), request));
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@AuthenticationPrincipal CurrentUser user,
                                            @Valid @RequestBody ChangePasswordRequest request) {
        profileService.changePassword(user.id(), request);
        return ApiResponse.message("Đổi mật khẩu thành công");
    }
}
