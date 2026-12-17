package com.equalora.app;

import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.TextViewCompat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Live, locally calculated world clocks with a persisted ordered city list. */
public final class WorldClockActivity extends AppCompatActivity {
    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final List<WorldClockCity> cities = new ArrayList<>();
    private final List<ClockRow> clockRows = new ArrayList<>();
    private ScrollView contentScroll;
    private LinearLayout cityList;
    private TextView emptyMessage;
    private boolean clockRunning;

    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            if (!clockRunning) return;
            updateClockRows(System.currentTimeMillis());
            long now = System.currentTimeMillis();
            clockHandler.postDelayed(this, Math.max(40, 1000 - now % 1000));
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ThemeController.apply(this);
        cities.clear();
        cities.addAll(WorldClockStore.load(this));
        setContentView(buildScreen());
        WindowLayout.apply(this);
        BottomNav.bind(this, "Tools");
        if (state != null && contentScroll != null) {
            int scrollY = state.getInt("world_clock_scroll_y", 0);
            contentScroll.post(() -> contentScroll.scrollTo(0, scrollY));
        }
    }

    @Override protected void onResume() {
        super.onResume();
        clockRunning = true;
        clockHandler.removeCallbacks(clockTick);
        clockHandler.post(clockTick);
    }

    @Override protected void onPause() {
        clockRunning = false;
        clockHandler.removeCallbacks(clockTick);
        super.onPause();
    }

    @Override protected void onDestroy() {
        clockRunning = false;
        clockHandler.removeCallbacks(clockTick);
        super.onDestroy();
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        if (contentScroll != null) outState.putInt("world_clock_scroll_y", contentScroll.getScrollY());
        super.onSaveInstanceState(outState);
    }

    private View buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(color(R.color.bgMain));
        root.addView(CalcHiveDesignSystem.toolHeader(this, "world_clock"),
                new LinearLayout.LayoutParams(-1, -2));

        contentScroll = new ScrollView(this);
        contentScroll.setFillViewport(false);
        contentScroll.setClipToPadding(false);
        root.addView(contentScroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(10), dp(16), dp(22));
        contentScroll.addView(content, new ScrollView.LayoutParams(-1, -2));

        LinearLayout intro = new LinearLayout(this);
        intro.setGravity(Gravity.CENTER_VERTICAL);
        intro.setPadding(dp(14), dp(13), dp(14), dp(13));
        intro.setBackground(CalcHiveDesignSystem.shape(this, ToolCategoryTheme.surface(this, "Date & Time"),
                color(R.color.outlineSoft), 16));
        ImageView globeClock = new ImageView(this);
        globeClock.setImageResource(R.drawable.ic_world_clock);
        globeClock.setColorFilter(ToolCategoryTheme.accent(this, "Date & Time"));
        globeClock.setContentDescription("World clock");
        intro.addView(globeClock, new LinearLayout.LayoutParams(dp(27), dp(27)));
        TextView introText = text("Live times around the world", 14, true, color(R.color.textDark));
        LinearLayout.LayoutParams introTextParams = new LinearLayout.LayoutParams(0, -2, 1);
        introTextParams.leftMargin = dp(10);
        intro.addView(introText, introTextParams);
        content.addView(intro, wrapTop(0));

        Button addCity = CalcHiveDesignSystem.actionButton(this, "+  Add City",
                CalcHiveDesignSystem.ButtonStyle.SECONDARY);
        int accent = ToolCategoryTheme.accent(this, "Date & Time");
        addCity.setTextColor(accent);
        addCity.setBackground(CalcHiveDesignSystem.shape(this,
                ToolCategoryTheme.iconSurface(this, "Date & Time"), color(R.color.outlineSoft), 16));
        CalcHiveDesignSystem.applyInteractionFeedback(this, addCity, accent);
        addCity.setContentDescription("Add a city to World Clock");
        addCity.setOnClickListener(v -> showAddCityDialog());
        content.addView(addCity, wrapTop(12));

        cityList = new LinearLayout(this);
        cityList.setOrientation(LinearLayout.VERTICAL);
        content.addView(cityList, wrapTop(4));
        emptyMessage = text("No cities yet. Add a city to see its local time.", 14, false,
                color(R.color.textLight));
        emptyMessage.setGravity(Gravity.CENTER);
        emptyMessage.setPadding(dp(20), dp(28), dp(20), dp(28));
        emptyMessage.setVisibility(View.GONE);
        content.addView(emptyMessage, wrapTop(8));

        root.addView(getLayoutInflater().inflate(R.layout.view_bottom_navigation, root, false));
        renderCityRows(0);
        return root;
    }

    private void renderCityRows(int restoreScrollY) {
        if (cityList == null) return;
        cityList.removeAllViews();
        clockRows.clear();
        boolean hasCities = !cities.isEmpty();
        emptyMessage.setVisibility(hasCities ? View.GONE : View.VISIBLE);
        for (WorldClockCity city : cities) {
            ClockRow row = buildCityCard(city);
            clockRows.add(row);
            LinearLayout.LayoutParams cardParams = wrapTop(9);
            cityList.addView(row.card, cardParams);
        }
        updateClockRows(System.currentTimeMillis());
        if (restoreScrollY > 0) contentScroll.post(() -> contentScroll.scrollTo(0, restoreScrollY));
    }

    private ClockRow buildCityCard(WorldClockCity city) {
        int accent = ToolCategoryTheme.accent(this, "Date & Time");
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(13), dp(13), dp(13));
        card.setBackground(CalcHiveDesignSystem.shape(this, color(R.color.cardSurface),
                color(R.color.outlineSoft), 16));
        card.setElevation(dp(1));

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(heading, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout cityLabels = new LinearLayout(this);
        cityLabels.setOrientation(LinearLayout.VERTICAL);
        heading.addView(cityLabels, new LinearLayout.LayoutParams(0, -2, 1));
        TextView cityName = text(city.name, 16, true, color(R.color.textDark));
        cityLabels.addView(cityName);
        TextView country = text(city.country, 12, false, color(R.color.textLight));
        LinearLayout.LayoutParams countryParams = wrapTop(3);
        cityLabels.addView(country, countryParams);

        TextView remove = text("×", 24, false, color(R.color.textLight));
        remove.setGravity(Gravity.CENTER);
        remove.setContentDescription("Remove " + city.name);
        remove.setFocusable(true);
        remove.setClickable(true);
        remove.setBackground(CalcHiveDesignSystem.shape(this, color(R.color.cardSurface),
                color(R.color.outlineSoft), 14));
        CalcHiveDesignSystem.applyInteractionFeedback(this, remove, color(R.color.textLight));
        LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(dp(38), dp(38));
        removeParams.leftMargin = dp(8);
        heading.addView(remove, removeParams);
        remove.setOnClickListener(v -> removeCity(city));

        LinearLayout timeRow = new LinearLayout(this);
        timeRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams timeRowParams = wrapTop(12);
        card.addView(timeRow, timeRowParams);
        TextView time = text("--:--:--", 29, true, color(R.color.textDark));
        time.setSingleLine(true);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(time, 22, 29, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        timeRow.addView(time, new LinearLayout.LayoutParams(0, -2, 1));

        TextView zone = text("TZ", 12, true, accent);
        zone.setGravity(Gravity.CENTER);
        zone.setPadding(dp(8), dp(5), dp(8), dp(5));
        zone.setBackground(CalcHiveDesignSystem.shape(this,
                ToolCategoryTheme.iconSurface(this, "Date & Time"), color(R.color.outlineSoft), 10));
        timeRow.addView(zone, new LinearLayout.LayoutParams(-2, -2));

        TextView date = text("", 13, false, color(R.color.textLight));
        LinearLayout.LayoutParams dateParams = wrapTop(5);
        card.addView(date, dateParams);
        TextView difference = text("", 13, true, accent);
        LinearLayout.LayoutParams differenceParams = wrapTop(7);
        card.addView(difference, differenceParams);
        return new ClockRow(city, card, time, zone, date, difference);
    }

    private void updateClockRows(long instantMillis) {
        if (clockRows.isEmpty()) return;
        boolean useJavaTime = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O;
        String localZoneId = WorldClockTime.localZoneId(useJavaTime);
        boolean twentyFourHour = android.text.format.DateFormat.is24HourFormat(this);
        Locale locale = Locale.getDefault();
        for (ClockRow row : clockRows) {
            WorldClockTime.Display display = WorldClockTime.format(row.city.zoneId, localZoneId,
                    instantMillis, twentyFourHour, locale, useJavaTime);
            row.time.setText(display.time);
            row.time.setContentDescription(row.city.name + " local time " + display.time);
            row.zone.setText(display.abbreviation);
            row.zone.setContentDescription("Time zone abbreviation " + display.abbreviation);
            row.date.setText(display.date);
            row.difference.setText(display.difference);
        }
    }

    private void showAddCityDialog() {
        LinearLayout dialogContent = new LinearLayout(this);
        dialogContent.setOrientation(LinearLayout.VERTICAL);
        dialogContent.setPadding(dp(20), dp(4), dp(20), dp(8));

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Search by city or country");
        CalcHiveDesignSystem.styleInput(this, search, 50);
        search.setContentDescription("Search cities by city or country");
        dialogContent.addView(search, new LinearLayout.LayoutParams(-1, -2));

        ScrollView matchesScroll = new ScrollView(this);
        LinearLayout.LayoutParams matchScrollParams = wrapTop(10);
        matchScrollParams.height = dp(300);
        dialogContent.addView(matchesScroll, matchScrollParams);
        LinearLayout matches = new LinearLayout(this);
        matches.setOrientation(LinearLayout.VERTICAL);
        matchesScroll.addView(matches, new ScrollView.LayoutParams(-1, -2));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Add a city")
                .setView(dialogContent)
                .setNegativeButton("Cancel", (ignored, which) -> { })
                .create();

        Runnable refreshMatches = () -> populateMatches(matches, search.getText().toString(), dialog);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshMatches.run();
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        refreshMatches.run();
        dialog.show();
    }

    private void populateMatches(LinearLayout matches, String query, AlertDialog dialog) {
        matches.removeAllViews();
        List<WorldClockCity> results = WorldClockCityCatalog.search(query, cities);
        if (results.isEmpty()) {
            TextView empty = text("No matching cities available.", 13, false, color(R.color.textLight));
            empty.setPadding(dp(10), dp(15), dp(10), dp(15));
            matches.addView(empty, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        for (WorldClockCity city : results) {
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(12), dp(10), dp(12), dp(10));
            item.setBackground(CalcHiveDesignSystem.shape(this, color(R.color.cardSurface),
                    color(R.color.outlineSoft), 12));
            CalcHiveDesignSystem.applyInteractionFeedback(this, item,
                    ToolCategoryTheme.accent(this, "Date & Time"));
            TextView name = text(city.name, 14, true, color(R.color.textDark));
            item.addView(name, new LinearLayout.LayoutParams(-1, -2));
            TextView country = text(city.country, 12, false, color(R.color.textLight));
            LinearLayout.LayoutParams countryParams = wrapTop(3);
            item.addView(country, countryParams);
            item.setContentDescription("Add " + city.name + ", " + city.country);
            item.setFocusable(true);
            item.setClickable(true);
            item.setOnClickListener(v -> {
                addCity(city);
                dialog.dismiss();
            });
            LinearLayout.LayoutParams itemParams = wrapTop(6);
            matches.addView(item, itemParams);
        }
    }

    private void addCity(WorldClockCity city) {
        if (!WorldClockCitySelection.add(cities, city)) return;
        saveCities();
        renderCityRows(contentScroll == null ? 0 : contentScroll.getScrollY());
    }

    private void removeCity(WorldClockCity city) {
        if (!WorldClockCitySelection.remove(cities, city.id)) return;
        saveCities();
        renderCityRows(contentScroll == null ? 0 : contentScroll.getScrollY());
    }

    private void saveCities() { WorldClockStore.save(this, cities); }

    private TextView text(String value, int size, boolean bold, int textColor) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(textColor);
        view.setIncludeFontPadding(false);
        if (bold) view.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        return view;
    }

    private LinearLayout.LayoutParams wrapTop(int topMarginDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(topMarginDp);
        return params;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int color(int resource) { return getResources().getColor(resource); }

    private static final class ClockRow {
        final WorldClockCity city;
        final View card;
        final TextView time;
        final TextView zone;
        final TextView date;
        final TextView difference;

        ClockRow(WorldClockCity city, View card, TextView time, TextView zone, TextView date,
                 TextView difference) {
            this.city = city;
            this.card = card;
            this.time = time;
            this.zone = zone;
            this.date = date;
            this.difference = difference;
        }
    }
}
