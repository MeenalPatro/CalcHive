package com.equalora.app;

import java.util.Locale;

/** Strict, case-insensitive substring matching shared by the app's search sources. */
final class SearchMatcher {
    private SearchMatcher() {}

    static String normalize(String query) {
        return query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    }

    static boolean contains(String query, String... fields) {
        String needle = normalize(query);
        if (needle.isEmpty()) return false;
        if (fields == null) return false;
        for (String field : fields) {
            if (field != null && field.toLowerCase(Locale.ROOT).contains(needle)) return true;
        }
        return false;
    }
}
