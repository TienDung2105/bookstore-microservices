package com.bookstore.api.common;

import java.util.List;

public final class InternalDtos {
    private InternalDtos() { }

    public record Account(Long id, String email, String fullName, String phone, String address) { }
    public record AccountIds(List<Long> ids) { }
    public record Count(long count) { }
}
