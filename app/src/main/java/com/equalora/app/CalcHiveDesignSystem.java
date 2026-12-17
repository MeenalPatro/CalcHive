package com.equalora.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.TextViewCompat;

/** Shared CalcHive visual primitives for calculator and tool screens. */
final class CalcHiveDesignSystem {
    enum ButtonStyle { PRIMARY, SECONDARY, UTILITY, DESTRUCTIVE, GOLD }

    private CalcHiveDesignSystem() { }

    static LinearLayout toolHeader(AppCompatActivity activity, String toolId) {
        ToolCatalog.Tool tool = ToolCatalog.find(toolId);
        int navy = color(activity, R.color.textDark);
        int muted = color(activity, R.color.textLight);
        int outline = color(activity, R.color.outlineSoft);
        int surface = color(activity, R.color.cardSurface);
        int accent = ToolCategoryTheme.accent(activity, tool.category);

        LinearLayout header = new LinearLayout(activity);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(activity, 12), dp(activity, 4), dp(activity, 12), dp(activity, 4));
        header.setMinimumHeight(dp(activity, 62));

        TextView back = new TextView(activity);
        back.setText("←");
        back.setTextSize(18);
        back.setTextColor(navy);
        back.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        back.setGravity(Gravity.CENTER);
        back.setIncludeFontPadding(false);
        back.setContentDescription("Back");
        back.setFocusable(true);
        back.setClickable(true);
        back.setBackground(shape(activity, surface, outline, 18));
        back.setElevation(dp(activity, 1));
        back.setOnClickListener(v -> activity.finish());
        applyInteractionFeedback(activity, back, navy);
        header.addView(back, new LinearLayout.LayoutParams(dp(activity, 36), dp(activity, 36)));

        ImageView icon = new ImageView(activity);
        icon.setImageResource(ToolIcons.drawable(toolId, tool.category));
        icon.setColorFilter(accent);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setPadding(dp(activity, 9), dp(activity, 9), dp(activity, 9), dp(activity, 9));
        icon.setBackground(shape(activity, ToolCategoryTheme.iconSurface(activity, tool.category), outline, 12));
        icon.setContentDescription(tool.category + " icon");
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(activity, 40), dp(activity, 40));
        iconParams.leftMargin = dp(activity, 8);
        header.addView(icon, iconParams);

        LinearLayout titleBlock = new LinearLayout(activity);
        titleBlock.setOrientation(LinearLayout.VERTICAL);
        titleBlock.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams titleBlockParams = new LinearLayout.LayoutParams(0, -2, 1);
        titleBlockParams.leftMargin = dp(activity, 8);
        titleBlockParams.rightMargin = dp(activity, 6);
        header.addView(titleBlock, titleBlockParams);

        TextView title = text(activity, tool.name, 17, true, navy);
        title.setContentDescription(tool.name);
        title.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(title, 12, 17, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        titleBlock.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView category = text(activity, tool.category, 11, false, muted);
        LinearLayout.LayoutParams categoryParams = new LinearLayout.LayoutParams(-1, -2);
        categoryParams.topMargin = dp(activity, 2);
        titleBlock.addView(category, categoryParams);

        boolean saved = LocalStore.isFavourite(activity, toolId);
        TextView heart = text(activity, saved ? "♥" : "♡", 19, true,
                saved ? color(activity, R.color.accentHeart) : muted);
        heart.setGravity(Gravity.CENTER);
        heart.setBackground(shape(activity, surface, outline, 18));
        heart.setElevation(dp(activity, 1));
        heart.setContentDescription(saved ? "Remove from favourites" : "Add to favourites");
        heart.setFocusable(true);
        heart.setClickable(true);
        LinearLayout.LayoutParams heartParams = new LinearLayout.LayoutParams(dp(activity, 36), dp(activity, 36));
        heartParams.leftMargin = dp(activity, 2);
        header.addView(heart, heartParams);
        applyInteractionFeedback(activity, heart, heart.getCurrentTextColor());
        heart.setOnClickListener(v -> {
            LocalStore.toggleFavourite(activity, toolId);
            boolean favourite = LocalStore.isFavourite(activity, toolId);
            int heartColor = favourite ? color(activity, R.color.accentHeart) : muted;
            heart.setText(favourite ? "♥" : "♡");
            heart.setTextColor(heartColor);
            heart.setContentDescription(favourite ? "Remove from favourites" : "Add to favourites");
            applyInteractionFeedback(activity, heart, heartColor);
            heart.animate().cancel();
            heart.setScaleX(.92f);
            heart.setScaleY(.92f);
            heart.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
        });

        View themeToggle = LayoutInflater.from(activity).inflate(R.layout.view_theme_toggle, header, false);
        LinearLayout.LayoutParams toggleParams = (LinearLayout.LayoutParams) themeToggle.getLayoutParams();
        if (toggleParams == null) toggleParams = new LinearLayout.LayoutParams(-2, -2);
        toggleParams.leftMargin = dp(activity, 6);
        header.addView(themeToggle, toggleParams);
        ThemeController.bindToggle(activity, themeToggle.findViewById(R.id.header_theme_pill),
                themeToggle.findViewById(R.id.header_theme));
        return header;
    }

    static GradientDrawable shape(Context context, int fill, int stroke, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(context, radiusDp));
        drawable.setStroke(dp(context, 1), stroke);
        return drawable;
    }

    static void styleCard(Context context, View card, int radiusDp) {
        styleSurface(context, card, color(context, R.color.cardSurface),
                color(context, R.color.outlineSoft), radiusDp);
    }

    static void styleSurface(Context context, View view, int fill, int outline, int radiusDp) {
        view.setBackground(shape(context, fill, outline, radiusDp));
        view.setElevation(dp(context, 1));
    }

    /** Shared reference-style field row with a category-colored cue and compact editor. */
    static LinearLayout toolInputRow(AppCompatActivity activity, String toolId, String label,
                                     String hint, EditText field) {
        String categoryName = ToolCatalog.find(toolId).category;
        int accent = ToolCategoryTheme.accent(activity, categoryName);
        int outline = color(activity, R.color.outlineSoft);
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setGravity(Gravity.START);

        TextView icon = text(activity, fieldGlyph(label), 18, true, accent);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(shape(activity, ToolCategoryTheme.iconSurface(activity, categoryName), outline, 15));
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(activity, 44), dp(activity, 48));
        LinearLayout copy = new LinearLayout(activity);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(0, -2, 1);
        copyParams.leftMargin = dp(activity, 10);

        TextView title = text(activity, label, 14, true, color(activity, R.color.textDark));
        title.setSingleLine(false);
        copy.addView(title);
        TextView helper = text(activity, compactHint(hint), 12, false, color(activity, R.color.textLight));
        helper.setSingleLine(false);
        LinearLayout.LayoutParams helperParams = new LinearLayout.LayoutParams(-1, -2);
        helperParams.topMargin = dp(activity, 3);
        copy.addView(helper, helperParams);

        LinearLayout headerRow = new LinearLayout(activity);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        headerRow.addView(icon, iconParams);
        headerRow.addView(copy, copyParams);
        row.addView(headerRow, new LinearLayout.LayoutParams(-1, -2));

        field.setHint(compactHint(hint));
        field.setMinWidth(0);
        field.setMinimumWidth(0);
        if (usesLeftAlignedInputs(toolId)) alignCenterAlignedInputLeft(field);
        if (!field.isSingleLine()) {
            field.setMinLines(Math.max(2, field.getMinLines()));
            field.setMaxLines(Integer.MAX_VALUE);
            field.setMinimumHeight(dp(activity, 84));
        } else {
            field.setMinimumHeight(Math.max(field.getMinimumHeight(), dp(activity, 52)));
        }
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(-1, -2);
        inputParams.topMargin = dp(activity, 8);
        row.addView(field, inputParams);
        return row;
    }

    static LinearLayout inputCopyBlock(LinearLayout row) {
        if (row.getOrientation() == LinearLayout.VERTICAL) {
            return (LinearLayout) ((LinearLayout) row.getChildAt(0)).getChildAt(1);
        }
        return (LinearLayout) row.getChildAt(1);
    }

    private static String compactHint(String hint) {
        if (hint == null || hint.trim().isEmpty()) return "Enter value";
        String value = hint.trim();
        if (value.startsWith("Enter ")) value = value.substring(6);
        if (value.startsWith("Tap to choose")) return "Choose date";
        if (value.startsWith("Example:")) return "e.g. " + value.substring(8).trim();
        return value;
    }

    private static String fieldGlyph(String label) {
        String key = label == null ? "" : label.toLowerCase(java.util.Locale.ROOT);
        if (key.contains("height") || key.contains("length") || key.contains("distance")) return "↕";
        if (key.contains("weight") || key.contains("mass")) return "⚖";
        if (key.contains("date") || key.contains("day") || key.contains("age")) return "◷";
        if (key.contains("rate") || key.contains("percent") || key.contains("gst") || key.contains("discount")) return "%";
        if (key.contains("amount") || key.contains("price") || key.contains("principal") || key.contains("income") || key.contains("loan") || key.contains("cost")) return "₹";
        if (key.contains("time") || key.contains("duration") || key.contains("month") || key.contains("year")) return "◷";
        if (key.contains("unit") || key.contains("from") || key.contains("to")) return "↔";
        return "▤";
    }

    static void styleInput(Context context, TextView input, int minHeightDp) {
        input.setTextSize(15);
        input.setGravity(Gravity.CENTER);
        input.setTextColor(ColorStateList.valueOf(color(context, R.color.textDark)));
        input.setHintTextColor(ColorStateList.valueOf(color(context, R.color.inputHint)));
        input.setPadding(dp(context, 14), dp(context, 10), dp(context, 14), dp(context, 10));
        input.setIncludeFontPadding(true);
        input.setEllipsize(null);
        if (input instanceof EditText) {
            EditText edit = (EditText) input;
            if (!edit.isSingleLine()) {
                edit.setSingleLine(false);
                edit.setHorizontallyScrolling(false);
                edit.setGravity(Gravity.TOP | Gravity.START);
                edit.setMinLines(Math.max(2, edit.getMinLines()));
                edit.setMaxLines(Integer.MAX_VALUE);
                edit.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);
            }
            enableLongInputAccess(context, edit);
        }
        if (minHeightDp > 0) {
            input.setMinHeight(dp(context, minHeightDp));
            input.setMinimumHeight(dp(context, minHeightDp));
        }
        input.setBackground(shape(context, color(context, R.color.inputSurface),
                color(context, R.color.outlineSoft), 14));
    }

    static void alignCenterAlignedInputLeft(EditText input) {
        if (input == null) return;
        int gravity = input.getGravity();
        int horizontal = gravity & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK & Gravity.HORIZONTAL_GRAVITY_MASK;
        if (horizontal == Gravity.CENTER_HORIZONTAL) {
            input.setTag(R.id.left_aligned_input, Boolean.TRUE);
            input.setGravity((gravity & ~Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK) | Gravity.START);
        }
    }

    private static boolean usesLeftAlignedInputs(String toolId) {
        if (toolId == null) return false;
        switch (toolId) {
            case "percentage": case "cgpa_percent": case "formula": case "hcf_lcm":
            case "percent_cgpa": case "npr_ncr": case "prime": case "probability":
            case "bmi": case "body_fat": case "calorie_burn_gain": case "menstrual_cycle": case "water":
            case "compound_interest": case "discount": case "emi": case "fd_rd": case "gst":
            case "loan": case "profit_loss": case "salary": case "savings": case "simple_interest": case "sip":
            case "area": case "cooking": case "currency": case "energy": case "fuel": case "gold":
            case "land": case "large_number": case "length": case "prefix": case "speed": case "temperature":
            case "volume": case "weight": case "age": case "age_difference": case "days": case "time": case "working_days":
            case "ascii": case "base64": case "storage": case "electric_bill": case "electric_use": case "mileage":
            case "shared_expenses": case "tip_split":
                return true;
            default: return false;
        }
    }

    /** Preserves each field's alignment and reduces type size before long values can be clipped. */
    private static void enableLongInputAccess(Context context, EditText edit) {
        if (!edit.isSingleLine()) {
            edit.setHorizontallyScrolling(false);
            return;
        }

        final boolean[] scrollingEnabled = {false};
        final float[] preferredTextSizePx = {edit.getTextSize()};
        final float minimumTextSizePx = 10.5f * context.getResources().getDisplayMetrics().scaledDensity;
        edit.setHorizontallyScrolling(false);
        edit.setPadding(dp(context, 12), edit.getPaddingTop(), dp(context, 12), edit.getPaddingBottom());
        Runnable updateAlignment = () -> {
            if (!edit.isSingleLine()) {
                if (scrollingEnabled[0]) {
                    edit.setHorizontallyScrolling(false);
                    scrollingEnabled[0] = false;
                }
                return;
            }
            if (edit.getWidth() <= 0) return;
            float availableWidth = edit.getWidth() - edit.getCompoundPaddingLeft() - edit.getCompoundPaddingRight();
            if (edit.getTextSize() > preferredTextSizePx[0] + 0.5f) {
                preferredTextSizePx[0] = edit.getTextSize();
            }
            edit.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, preferredTextSizePx[0]);
            String textValue = edit.getText() == null ? "" : edit.getText().toString();
            String hintValue = edit.getHint() == null ? "" : edit.getHint().toString();
            String visibleValue = textValue.isEmpty() ? hintValue : textValue;
            float valueWidth = visibleValue.isEmpty() ? 0 : edit.getPaint().measureText(visibleValue);
            if (availableWidth > 0 && valueWidth > availableWidth) {
                float fittedTextSize = Math.max(minimumTextSizePx,
                        preferredTextSizePx[0] * availableWidth / valueWidth);
                edit.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, fittedTextSize);
                valueWidth = edit.getPaint().measureText(visibleValue);
            }
            boolean overflows = availableWidth > 0 && valueWidth > availableWidth;

            if (scrollingEnabled[0] != overflows) {
                edit.setHorizontallyScrolling(overflows);
                scrollingEnabled[0] = overflows;
            }
            int horizontalMask = Gravity.HORIZONTAL_GRAVITY_MASK | Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK;
            int currentHorizontal = edit.getGravity() & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK;
            boolean endAligned = currentHorizontal == Gravity.END;
            boolean forceLeftAlignment = Boolean.TRUE.equals(edit.getTag(R.id.left_aligned_input));
            int horizontal = endAligned ? Gravity.END
                    : forceLeftAlignment || overflows ? Gravity.START : Gravity.CENTER_HORIZONTAL;
            int gravity = (edit.getGravity() & ~horizontalMask) | horizontal;
            if (gravity != edit.getGravity()) edit.setGravity(gravity);
            if ((!overflows || !edit.isFocused()) && edit.getScrollX() != 0) {
                edit.scrollTo(0, edit.getScrollY());
            }
            edit.invalidate();
        };
        edit.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { updateAlignment.run(); }
            @Override public void afterTextChanged(android.text.Editable editable) {}
        });
        edit.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            view.post(updateAlignment);
        });
        edit.post(updateAlignment);
    }

    static void styleSpinner(Context context, View spinner, int minHeightDp) {
        spinner.setBackground(shape(context, color(context, R.color.inputSurface),
                color(context, R.color.outlineSoft), 14));
        if (minHeightDp > 0) spinner.setMinimumHeight(dp(context, minHeightDp));
        spinner.setPadding(dp(context, 8), dp(context, 6), dp(context, 8), dp(context, 6));
    }

    static Button actionButton(Context context, String label, ButtonStyle style) {
        Button button = new Button(context);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setIncludeFontPadding(false);
        button.setMinHeight(dp(context, 48));
        button.setMinimumHeight(dp(context, 48));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(context, 14), dp(context, 8), dp(context, 14), dp(context, 8));
        button.setStateListAnimator(null);
        button.setElevation(dp(context, 1));
        styleActionButton(context, button, style);
        return button;
    }

    static void styleActionButton(Context context, Button button, ButtonStyle style) {
        int fill;
        int text;
        int outline;
        switch (style) {
            case PRIMARY:
                fill = color(context, R.color.colorPrimary);
                text = color(context, R.color.primary_button_text);
                outline = fill;
                break;
            case UTILITY:
                fill = color(context, R.color.bgBlueLight);
                text = color(context, R.color.colorAccent);
                outline = color(context, R.color.outlineSoft);
                break;
            case DESTRUCTIVE:
                fill = color(context, R.color.calc_clear_bg);
                text = color(context, R.color.calc_clear_fg);
                outline = color(context, R.color.outlineSoft);
                break;
            case GOLD:
                fill = color(context, R.color.calc_equals_start);
                text = color(context, R.color.calc_equals_fg);
                outline = fill;
                break;
            case SECONDARY:
            default:
                fill = color(context, R.color.inputSurface);
                text = color(context, R.color.textDark);
                outline = color(context, R.color.outlineSoft);
                break;
        }
        button.setTextColor(text);
        button.setBackground(shape(context, fill, outline, 16));
        applyInteractionFeedback(context, button, text);
    }

    static void applyInteractionFeedback(Context context, View view, int normalTextColor) {
        Drawable background = view.getBackground();
        if (background != null && !(background instanceof RippleDrawable)) {
            Drawable content = background.getConstantState() == null
                    ? background.mutate()
                    : background.getConstantState().newDrawable(context.getResources()).mutate();
            int rippleColor = Color.argb(38, Color.red(normalTextColor),
                    Color.green(normalTextColor), Color.blue(normalTextColor));
            GradientDrawable mask = new GradientDrawable();
            mask.setColor(Color.WHITE);
            mask.setCornerRadius(dp(context, 16));
            view.setBackground(new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask));
        }
        // Clear AppCompat/Material widget tints so they cannot recolor the supplied shape.
        view.setBackgroundTintList(null);
        int[][] states = new int[][] {
                new int[] {android.R.attr.state_enabled},
                new int[] {-android.R.attr.state_enabled},
                new int[] {}
        };
        if (view instanceof TextView) {
            int disabledText = color(context, R.color.textLight);
            ((TextView) view).setTextColor(new ColorStateList(states,
                    new int[] {normalTextColor, disabledText, normalTextColor}));
        }
    }

    static TextView text(Context context, String value, int sizeSp, boolean bold, int color) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    static int color(Context context, int resource) {
        return context.getResources().getColor(resource);
    }

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

}
