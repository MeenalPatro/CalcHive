package com.equalora.app;

import android.content.Context;

/** Shared vector icon mapping for tool and category cards. */
final class ToolIcons {
    private ToolIcons() {}

    static int drawable(String id, String category) {
        if ("world_clock".equals(id)) return R.drawable.ic_world_clock;
        if ("scientific".equals(id)) return R.drawable.ic_science;
        if ("statistics".equals(id)) return R.drawable.ic_science;
        if ("shared_expenses".equals(id) || contains(category, "Shared")) return R.drawable.ic_people;
        if ("bmi".equals(id) || "water".equals(id) || contains(category, "Health")) return R.drawable.ic_health;
        if (contains(category, "Finance")) return R.drawable.ic_wallet;
        if (contains(category, "Converter")) return R.drawable.ic_convert;
        if (contains(category, "Date")) return R.drawable.ic_calendar;
        if (contains(category, "Utilities")) return R.drawable.ic_bolt;
        if (contains(category, "Education")) return R.drawable.ic_school;
        return R.drawable.ic_calculator;
    }

    static int tint(Context context, String category) {
        return ToolCategoryTheme.accent(context, category);
    }

    private static boolean contains(String value, String part) {
        return value != null && value.contains(part);
    }
}
