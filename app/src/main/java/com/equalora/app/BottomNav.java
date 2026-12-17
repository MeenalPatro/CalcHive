package com.equalora.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

final class BottomNav {
    private BottomNav() {}

    static void bind(AppCompatActivity activity, String current) {
        int[] tabs = {R.id.tab_home, R.id.tab_tools, R.id.tab_history, R.id.tab_favourites, R.id.tab_settings};
        int[] icons = {R.id.tab_home_icon, R.id.tab_tools_icon, R.id.tab_history_icon, R.id.tab_favourites_icon, R.id.tab_settings_icon};
        int[] labels = {R.id.tab_home_label, R.id.tab_tools_label, R.id.tab_history_label, R.id.tab_favourites_label, R.id.tab_settings_label};
        int[] indicators = {R.id.tab_home_indicator, R.id.tab_tools_indicator, R.id.tab_history_indicator, R.id.tab_favourites_indicator, R.id.tab_settings_indicator};
        String[] dest = {"Home", "Tools", "History", "Favourites", "Settings"};
        int selectedLabelColor = activity.getResources().getColor(R.color.textDark);
        int muted = activity.getResources().getColor(R.color.textLight);
        int selectedIconColor = activity.getResources().getColor(R.color.primary_button_text);
        for (int i = 0; i < tabs.length; i++) {
            View tab = activity.findViewById(tabs[i]);
            if (tab == null) continue;
            boolean on = dest[i].equalsIgnoreCase(current);
            ImageView icon = activity.findViewById(icons[i]);
            TextView label = activity.findViewById(labels[i]);
            View indicator = activity.findViewById(indicators[i]);
            if (indicator != null) {
                indicator.setBackgroundResource(R.drawable.bg_nav_indicator);
                indicator.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
            }
            if (icon != null) {
                icon.setBackgroundResource(on ? R.drawable.bg_nav_selected : 0);
                icon.setColorFilter(on ? selectedIconColor : muted);
                int pad = dp(activity, on ? 7 : 6);
                icon.setPadding(pad, pad, pad, pad);
            }
            if (label != null) {
                label.setTextColor(on ? selectedLabelColor : muted);
                label.setTypeface(Typeface.DEFAULT, on ? Typeface.BOLD : Typeface.NORMAL);
                label.setIncludeFontPadding(false);
            }
            final String destination = dest[i];
            tab.setOnClickListener(v -> {
                if (activity instanceof MainActivity) {
                    ((MainActivity) activity).showTab(destination);
                    return;
                }
                Intent intent = new Intent(activity, MainActivity.class);
                intent.putExtra("destination", destination);
                activity.startActivity(intent);
                activity.overridePendingTransition(0, 0);
            });
        }
    }

    private static int dp(Activity a, int v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }
}
