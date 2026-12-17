package com.equalora.app;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

/** Shared preference-backed theme selection and pill toggle binding for every app screen. */
final class ThemeController {
    private static final String[] LABELS = {"Light", "Dark", "System default"};
    private static final String[] VALUES = {"Light", "Dark", "Auto"};

    private ThemeController() {}

    static void apply(AppCompatActivity activity) {
        String theme = LocalStore.theme(activity);
        int mode = "Dark".equals(theme) ? AppCompatDelegate.MODE_NIGHT_YES
                : "Auto".equals(theme) ? AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                : AppCompatDelegate.MODE_NIGHT_NO;
        if (AppCompatDelegate.getDefaultNightMode() != mode) {
            AppCompatDelegate.setDefaultNightMode(mode);
        }
    }

    static boolean isDark(Context context) {
        String theme = LocalStore.theme(context);
        return "Dark".equals(theme)
                || ("Auto".equals(theme)
                && (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES);
    }

    static int toggleIcon(Context context) {
        return isDark(context) ? R.drawable.ic_sun : R.drawable.ic_moon;
    }

    static void toggleLightDark(AppCompatActivity activity) {
        LocalStore.theme(activity, isDark(activity) ? "Light" : "Dark");
        apply(activity);
    }

    /** Show native date pickers with plain action text that follows the active theme. */
    static void showDatePicker(AppCompatActivity activity, DatePickerDialog dialog) {
        dialog.show();
        styleDatePickerButton(activity, dialog.getButton(DatePickerDialog.BUTTON_POSITIVE));
        styleDatePickerButton(activity, dialog.getButton(DatePickerDialog.BUTTON_NEGATIVE));
    }

    private static void styleDatePickerButton(AppCompatActivity activity, Button button) {
        if (button == null) return;
        button.setBackground(null);
        button.setBackgroundTintList(null);
        button.setStateListAnimator(null);
        button.setElevation(0f);
        button.setTextColor(isDark(activity) ? Color.WHITE : Color.BLACK);
        button.setMinHeight(Math.round(activity.getResources().getDisplayMetrics().density * 40f));
        button.setPadding(Math.round(activity.getResources().getDisplayMetrics().density * 12f), 0,
                Math.round(activity.getResources().getDisplayMetrics().density * 12f), 0);
    }

    static void bindToggle(AppCompatActivity activity, View container, ImageView thumb) {
        if (thumb == null) return;
        boolean dark = isDark(activity);
        thumb.setImageResource(dark ? R.drawable.ic_sun : R.drawable.ic_moon);
        thumb.setColorFilter(activity.getResources().getColor(R.color.primary_button_text));
        thumb.setBackgroundResource(R.drawable.bg_toggle_thumb);
        thumb.setContentDescription(dark ? "Switch to light mode" : "Switch to dark mode");
        if (thumb.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) thumb.getLayoutParams();
            lp.gravity = (dark ? Gravity.END : Gravity.START) | Gravity.CENTER_VERTICAL;
            thumb.setLayoutParams(lp);
        }
        View clickable = container != null ? container : thumb;
        clickable.setContentDescription(dark ? "Switch to light mode" : "Switch to dark mode");
        clickable.setOnClickListener(v -> toggleLightDark(activity));
        if (container != null && container != thumb) {
            thumb.setOnClickListener(v -> toggleLightDark(activity));
        }
    }

    static void showPicker(AppCompatActivity activity) {
        int selected = 0;
        String stored = LocalStore.theme(activity);
        for (int i = 0; i < VALUES.length; i++) {
            if (VALUES[i].equals(stored)) selected = i;
        }
        new AlertDialog.Builder(activity)
                .setTitle("Choose theme")
                .setSingleChoiceItems(LABELS, selected, (dialog, choice) -> {
                    LocalStore.theme(activity, VALUES[choice]);
                    dialog.dismiss();
                    apply(activity);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
