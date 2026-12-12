package com.bookstore.api.feature.catalogadmin;

import java.text.Normalizer;
import java.util.Locale;

/** Tạo slug không dấu từ tên tiếng Việt: "Văn học Việt Nam" → "van-hoc-viet-nam". */
final class Slugs {

    private Slugs() { }

    static String of(String name) {
        String s = name.trim().replace('đ', 'd').replace('Đ', 'D');
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        s = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return s.isEmpty() ? "danh-muc" : s;
    }
}
