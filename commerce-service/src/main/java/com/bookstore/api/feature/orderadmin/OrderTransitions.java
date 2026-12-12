package com.bookstore.api.feature.orderadmin;

import java.util.List;
import java.util.Map;

/** Luồng trạng thái đơn hàng: PENDING → CONFIRMED → SHIPPING → COMPLETED; hủy được trước khi giao. */
final class OrderTransitions {

    static final String PENDING = "PENDING";
    static final String CONFIRMED = "CONFIRMED";
    static final String SHIPPING = "SHIPPING";
    static final String COMPLETED = "COMPLETED";
    static final String CANCELLED = "CANCELLED";
    static final List<String> ALL = List.of(PENDING, CONFIRMED, SHIPPING, COMPLETED, CANCELLED);

    private static final Map<String, List<String>> NEXT = Map.of(
            PENDING, List.of(CONFIRMED, CANCELLED),
            CONFIRMED, List.of(SHIPPING, CANCELLED),
            SHIPPING, List.of(COMPLETED),
            COMPLETED, List.of(),
            CANCELLED, List.of());

    private OrderTransitions() { }

    static List<String> next(String status) {
        return NEXT.getOrDefault(status, List.of());
    }

    static boolean allowed(String from, String to) {
        return next(from).contains(to);
    }
}
