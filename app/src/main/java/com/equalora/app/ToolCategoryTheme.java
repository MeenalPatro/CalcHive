package com.equalora.app;

import android.content.Context;
import androidx.core.content.ContextCompat;

/** Shared category palette used by tool cards, category cards, and tool screens. */
final class ToolCategoryTheme {
    private ToolCategoryTheme() {}

    static int surfaceRes(String category) {
        switch (category == null ? "" : category) {
            case "Basic & Scientific": return R.color.tool_basic_surface;
            case "Education & Mathematics": return R.color.tool_education_surface;
            case "Health & Fitness": return R.color.tool_health_surface;
            case "Finance & Money": return R.color.tool_finance_surface;
            case "Unit & Everyday Converters": return R.color.tool_units_surface;
            case "Date & Time": return R.color.tool_date_surface;
            case "Utilities & Technology": return R.color.tool_utilities_surface;
            case "Shared Expenses": return R.color.tool_shared_surface;
            default: return R.color.cardSurface;
        }
    }

    static int iconSurfaceRes(String category) {
        switch (category == null ? "" : category) {
            case "Basic & Scientific": return R.color.tool_basic_icon_surface;
            case "Education & Mathematics": return R.color.tool_education_icon_surface;
            case "Health & Fitness": return R.color.tool_health_icon_surface;
            case "Finance & Money": return R.color.tool_finance_icon_surface;
            case "Unit & Everyday Converters": return R.color.tool_units_icon_surface;
            case "Date & Time": return R.color.tool_date_icon_surface;
            case "Utilities & Technology": return R.color.tool_utilities_icon_surface;
            case "Shared Expenses": return R.color.tool_shared_icon_surface;
            default: return R.color.iconSurface;
        }
    }

    static int accentRes(String category) {
        switch (category == null ? "" : category) {
            case "Basic & Scientific": return R.color.tool_basic_accent;
            case "Education & Mathematics": return R.color.tool_education_accent;
            case "Health & Fitness": return R.color.tool_health_accent;
            case "Finance & Money": return R.color.tool_finance_accent;
            case "Unit & Everyday Converters": return R.color.tool_units_accent;
            case "Date & Time": return R.color.tool_date_accent;
            case "Utilities & Technology": return R.color.tool_utilities_accent;
            case "Shared Expenses": return R.color.tool_shared_accent;
            default: return R.color.accentPurple;
        }
    }

    static int surface(Context context, String category) {
        return ContextCompat.getColor(context, surfaceRes(category));
    }

    static int iconSurface(Context context, String category) {
        return ContextCompat.getColor(context, iconSurfaceRes(category));
    }

    static int accent(Context context, String category) {
        return ContextCompat.getColor(context, accentRes(category));
    }
}
