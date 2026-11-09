package com.bookstore.api.feature.useradmin;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public final class AdminUserDtos {

    private AdminUserDtos() { }

    public record UserSummary(Long id, String email, String fullName, String phone, String role, boolean active, Instant createdAt) { }

    public record UserDetail(Long id, String email, String fullName, String phone, String role, boolean active,
                             Instant createdAt, Instant updatedAt, long orderCount) { }

    public record UpdateStatusRequest(@NotNull(message = "Thiếu trạng thái") Boolean active) { }
}
