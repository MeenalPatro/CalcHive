package com.equalora.app;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Calendar;
import java.util.Locale;

/** Simple date-entry, prediction, and calendar screen for the cycle predictor. */
final class MenstrualCycleScreen {
    private static final String[] WEEKDAYS = {"S", "M", "T", "W", "T", "F", "S"};

    private final ToolActivity activity;
    private final LinearLayout body;
    private final int navy, muted, periodMaroon, nextPeriodRed, fertilePink, ovulationPurple, outline, surface;
    private final int calendarWeekendText, calendarTodayOutline;
    private Calendar displayedMonth;
    private EditText periodStartInput, periodEndInput, cycleLengthInput;
    private TextView errorText, nextPeriodValue, ovulationValue, fertileValue, monthTitle;
    private LinearLayout predictionCard;
    private GridLayout calendarGrid;
    private String periodStart, periodEnd;
    private MenstrualCycleData.Predictions predictions;

    private MenstrualCycleScreen(ToolActivity activity, LinearLayout body) {
        this.activity = activity;
        this.body = body;
        navy = activity.getResources().getColor(R.color.textDark);
        muted = activity.getResources().getColor(R.color.textLight);
        periodMaroon = activity.getResources().getColor(R.color.calendarPeriod);
        nextPeriodRed = activity.getResources().getColor(R.color.calendarPredictedPeriod);
        fertilePink = activity.getResources().getColor(R.color.calendarFertile);
        ovulationPurple = activity.getResources().getColor(R.color.calendarOvulation);
        outline = activity.getResources().getColor(R.color.outlineSoft);
        surface = activity.getResources().getColor(R.color.cardSurface);
        calendarWeekendText = activity.getResources().getColor(R.color.calendarWeekendText);
        calendarTodayOutline = activity.getResources().getColor(R.color.calendarTodayOutline);
        displayedMonth = Calendar.getInstance();
        displayedMonth.set(Calendar.DAY_OF_MONTH, 1);
    }

    static MenstrualCycleScreen build(ToolActivity activity, LinearLayout body) {
        MenstrualCycleScreen screen = new MenstrualCycleScreen(activity, body);
        screen.build();
        return screen;
    }

    private void build() {
        TextView note = text("Cycle dates, ovulation, and fertile days are estimates and can vary. This calendar is for informational use.",
                12, false, navy);
        note.setPadding(dp(14), dp(12), dp(14), dp(12));
        note.setBackground(rounded(activity.getResources().getColor(R.color.bgPinkLight), outline, 16));
        body.addView(note, top(0));

        buildInputCard();
        buildPredictionCard();
        buildCalendarCard();
        updatePredictions();
    }

    private void buildInputCard() {
        LinearLayout card = card();
        body.addView(card, top(12));
        addSectionTitle(card, "Most recent period");
        periodStartInput = addDateField(card, "Period start date", "First day of your most recent period");
        periodEndInput = addDateField(card, "Period end date", "Last day of your most recent period");

        cycleLengthInput = new EditText(activity);
        cycleLengthInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        cycleLengthInput.setSingleLine(true);
        cycleLengthInput.setTextColor(navy);
        cycleLengthInput.setHintTextColor(muted);
        cycleLengthInput.setHint("Enter cycle length in days (15–60)");
        cycleLengthInput.setContentDescription("Menstrual cycle length in days");
        cycleLengthInput.setTextSize(14);
        CalcHiveDesignSystem.styleInput(activity, cycleLengthInput, 52);
        card.addView(CalcHiveDesignSystem.toolInputRow(activity,"menstrual_cycle","Menstrual cycle length","Enter cycle length in days (15–60)",cycleLengthInput),top(10));

        Button calculate = button("Calculate  →", true);
        LinearLayout.LayoutParams calculateParams = top(12);
        calculateParams.height = dp(54);
        calculateParams.leftMargin = -dp(2);
        calculateParams.rightMargin = -dp(2);
        card.addView(calculate, calculateParams);
        calculate.setOnClickListener(v -> calculate());

        errorText = text("", 12, false, activity.getResources().getColor(R.color.accentRose));
        errorText.setVisibility(View.GONE);
        errorText.setContentDescription("Cycle predictor validation message");
        card.addView(errorText, top(7));

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable editable) { onInputChanged(); }
        };
        periodStartInput.addTextChangedListener(watcher);
        periodEndInput.addTextChangedListener(watcher);
        cycleLengthInput.addTextChangedListener(watcher);
    }

    private EditText addDateField(LinearLayout card, String label, String description) {
        EditText field = new EditText(activity);
        field.setInputType(InputType.TYPE_NULL);
        field.setSingleLine(true);
        field.setTextColor(navy);
        field.setHintTextColor(muted);
        field.setHint("Tap to choose a date");
        field.setContentDescription(label);
        field.setTextSize(14);
        field.setFocusable(false);
        field.setClickable(true);
        CalcHiveDesignSystem.styleInput(activity, field, 52);
        card.addView(CalcHiveDesignSystem.toolInputRow(activity,"menstrual_cycle",label,description,field),top(10));
        field.setOnClickListener(v -> showDatePicker(field));
        return field;
    }

    private void addFieldLabel(LinearLayout card, String label) {
        TextView title = text(label, 12, true, navy);
        card.addView(title, top(10));
    }

    private void showDatePicker(EditText field) {
        Calendar initial = Calendar.getInstance();
        String existing = field == periodStartInput ? periodStart : periodEnd;
        if (MenstrualCycleData.isValid(existing)) initial = MenstrualCycleData.parseDate(existing);
        DatePickerDialog picker = new DatePickerDialog(activity, R.style.Theme_Equalora_DatePicker, (view, year, month, day) -> {
            field.setText(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day));
        }, initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), initial.get(Calendar.DAY_OF_MONTH));
        ThemeController.showDatePicker(activity, picker);
    }

    private void buildPredictionCard() {
        predictionCard = card();
        body.addView(predictionCard, top(12));
        addSectionTitle(predictionCard, "Predicted dates");
        nextPeriodValue = addPredictionRow(predictionCard, "Next period date", "Next period prediction");
        ovulationValue = addPredictionRow(predictionCard, "Estimated ovulation date", "Estimated ovulation date");
        fertileValue = addPredictionRow(predictionCard, "Estimated fertile period", "Estimated fertile period");
        TextView estimate = text("Ovulation is estimated as 14 days before the predicted next period. The fertile window is 5 days before through 1 day after that estimate.",
                11, false, muted);
        estimate.setLineSpacing(dp(2), 1f);
        predictionCard.addView(estimate, top(8));
    }

    private TextView addPredictionRow(LinearLayout card, String label, String description) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = top(8);
        card.addView(row, rowParams);
        TextView name = text(label, 12, false, muted);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        TextView value = text("—", 16, true, navy);
        value.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        value.setContentDescription(description);
        row.addView(value, new LinearLayout.LayoutParams(0, -2, 1));
        return value;
    }

    private void buildCalendarCard() {
        LinearLayout card = card();
        body.addView(card, top(12));
        addSectionTitle(card, "Period calendar");
        LinearLayout monthBar = new LinearLayout(activity);
        monthBar.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(monthBar, top(8));
        Button previous = button("‹", false);
        previous.setContentDescription("Previous month");
        monthBar.addView(previous, new LinearLayout.LayoutParams(dp(48), dp(48)));
        monthTitle = text("", 15, true, navy);
        monthTitle.setGravity(Gravity.CENTER);
        monthBar.addView(monthTitle, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button next = button("›", false);
        next.setContentDescription("Next month");
        monthBar.addView(next, new LinearLayout.LayoutParams(dp(48), dp(48)));
        previous.setOnClickListener(v -> { displayedMonth.add(Calendar.MONTH, -1); refreshCalendar(); });
        next.setOnClickListener(v -> { displayedMonth.add(Calendar.MONTH, 1); refreshCalendar(); });

        calendarGrid = new GridLayout(activity);
        calendarGrid.setColumnCount(7);
        calendarGrid.setRowCount(7);
        card.addView(calendarGrid, top(3));

        LinearLayout legend = new LinearLayout(activity);
        legend.setOrientation(LinearLayout.VERTICAL);
        LinearLayout firstLegendRow = new LinearLayout(activity);
        LinearLayout secondLegendRow = new LinearLayout(activity);
        firstLegendRow.addView(legendItem("Period dates", periodMaroon), legendParams());
        firstLegendRow.addView(legendItem("Next period", nextPeriodRed), legendParams());
        secondLegendRow.addView(legendItem("Fertile window", fertilePink), legendParams());
        secondLegendRow.addView(legendItem("Ovulation", ovulationPurple), legendParams());
        legend.addView(firstLegendRow);
        legend.addView(secondLegendRow);
        card.addView(legend, top(8));
        refreshCalendar();
    }

    private void onInputChanged() {
        String start = periodStartInput.getText().toString().trim();
        String end = periodEndInput.getText().toString().trim();
        periodStart = MenstrualCycleData.isValid(start) ? start : null;
        periodEnd = MenstrualCycleData.isValid(end) ? end : null;
        periodStartInput.setError(null);
        periodEndInput.setError(null);
        cycleLengthInput.setError(null);
        if (periodStart != null) {
            Calendar month = MenstrualCycleData.parseDate(periodStart);
            displayedMonth.set(month.get(Calendar.YEAR), month.get(Calendar.MONTH), 1);
        }
        if (errorText != null) errorText.setVisibility(View.GONE);
        recalculateIfComplete();
    }

    private void recalculateIfComplete() {
        if (periodStart == null || periodEnd == null || cycleLengthInput.getText().length() == 0) {
            predictions = null;
            updatePredictions();
            return;
        }
        try {
            int cycleLength = Integer.parseInt(cycleLengthInput.getText().toString().trim());
            predictions = MenstrualCycleData.calculate(periodStart, periodEnd, cycleLength);
            updatePredictions();
        } catch (IllegalArgumentException ex) {
            predictions = null;
            updatePredictions();
        }
    }

    private void calculate() {
        calculate(true);
    }

    private void calculate(boolean save) {
        String start = periodStartInput.getText().toString().trim();
        String end = periodEndInput.getText().toString().trim();
        String length = cycleLengthInput.getText().toString().trim();
        if (start.isEmpty()) { showError("Choose the first day of your most recent period."); return; }
        if (end.isEmpty()) { showError("Choose the last day of your most recent period."); return; }
        if (length.isEmpty()) { showError("Enter your menstrual cycle length in days."); return; }
        try {
            int days = Integer.parseInt(length);
            predictions = MenstrualCycleData.calculate(start, end, days);
            periodStart = start; periodEnd = end;
            errorText.setText(""); errorText.setVisibility(View.GONE);
            Calendar month = MenstrualCycleData.parseDate(start);
            displayedMonth.set(month.get(Calendar.YEAR), month.get(Calendar.MONTH), 1);
            updatePredictions();
            if (save) {
                String inputSummary = "Period start: " + MenstrualCycleData.displayDate(start)
                        + " · Period end: " + MenstrualCycleData.displayDate(end)
                        + " · Cycle length: " + days + " days";
                String resultSummary = "Next period: " + MenstrualCycleData.displayDate(predictions.nextPeriod)
                        + " · Ovulation: " + MenstrualCycleData.displayDate(predictions.ovulation)
                        + " · Fertile window: " + MenstrualCycleData.displayDate(predictions.fertileStart)
                        + " – " + MenstrualCycleData.displayDate(predictions.fertileEnd);
                org.json.JSONObject extra = new org.json.JSONObject();
                try {
                    extra.put("period_start", start);
                    extra.put("period_end", end);
                    extra.put("cycle_length", days);
                } catch (org.json.JSONException ignored) {}
                LocalStore.saveHistory(activity, "menstrual_cycle", inputSummary, resultSummary, extra);
                activity.scrollToResult(predictionCard);
            }
        } catch (NumberFormatException ex) {
            showError("Enter a whole number of cycle days.");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    void restoreHistory(org.json.JSONObject record) {
        if (record == null) return;
        try {
            org.json.JSONObject extra = record.optJSONObject("extra");
            if (extra != null) {
                String start = extra.optString("period_start", "");
                String end = extra.optString("period_end", "");
                int length = extra.optInt("cycle_length", 0);
                if (!start.isEmpty()) periodStartInput.setText(start);
                if (!end.isEmpty()) periodEndInput.setText(end);
                if (length > 0) cycleLengthInput.setText(String.valueOf(length));
                if (!start.isEmpty() && !end.isEmpty() && length > 0) {
                    calculate(false);
                }
            } else {
                restoreLegacyHistory(record);
            }
        } catch (Exception ignored) {}
    }

    private void restoreLegacyHistory(org.json.JSONObject record) {
        try {
            String inputSummary = record.optString("input", "");
            if (inputSummary.isEmpty()) return;
            String[] parts = inputSummary.split(" · ");
            String startIso = null, endIso = null;
            int days = 0;
            java.text.SimpleDateFormat displayFormat = new java.text.SimpleDateFormat("d MMM yyyy", Locale.getDefault());
            displayFormat.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            for (String part : parts) {
                part = part.trim();
                if (part.startsWith("Period start: ")) {
                    String ds = part.substring("Period start: ".length()).trim();
                    try {
                        java.util.Date d = displayFormat.parse(ds);
                        Calendar c = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"), Locale.US);
                        c.setTime(d);
                        startIso = MenstrualCycleData.formatDate(c);
                    } catch (Exception ignored) {}
                } else if (part.startsWith("Period end: ")) {
                    String ds = part.substring("Period end: ".length()).trim();
                    try {
                        java.util.Date d = displayFormat.parse(ds);
                        Calendar c = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"), Locale.US);
                        c.setTime(d);
                        endIso = MenstrualCycleData.formatDate(c);
                    } catch (Exception ignored) {}
                } else if (part.startsWith("Cycle length: ")) {
                    String ls = part.substring("Cycle length: ".length()).replace(" days", "").trim();
                    try {
                        days = Integer.parseInt(ls);
                    } catch (Exception ignored) {}
                }
            }
            if (startIso != null) periodStartInput.setText(startIso);
            if (endIso != null) periodEndInput.setText(endIso);
            if (days > 0) cycleLengthInput.setText(String.valueOf(days));
            if (startIso != null && endIso != null && days > 0) {
                calculate(false);
            }
        } catch (Exception ignored) {}
    }

    private void showError(String message) {
        predictions = null;
        errorText.setText(message);
        errorText.setVisibility(View.VISIBLE);
        updatePredictions();
        if (periodStartInput.getText().length() == 0) periodStartInput.setError("Required");
        else periodStartInput.setError(null);
        if (periodEndInput.getText().length() == 0) periodEndInput.setError("Required");
        else periodEndInput.setError(null);
        if (cycleLengthInput.getText().length() == 0) cycleLengthInput.setError("Required");
        else cycleLengthInput.setError(null);
    }

    private void updatePredictions() {
        if (nextPeriodValue == null) return;
        if (predictions == null) {
            nextPeriodValue.setText("—");
            ovulationValue.setText("—");
            fertileValue.setText("—");
        } else {
            nextPeriodValue.setText(MenstrualCycleData.displayDate(predictions.nextPeriod));
            ovulationValue.setText(MenstrualCycleData.displayDate(predictions.ovulation));
            fertileValue.setText(MenstrualCycleData.displayDate(predictions.fertileStart) + " – "
                    + MenstrualCycleData.displayDate(predictions.fertileEnd));
        }
        refreshCalendar();
    }

    private void refreshCalendar() {
        if (calendarGrid == null || monthTitle == null) return;
        calendarGrid.removeAllViews();
        monthTitle.setText(MenstrualCycleData.monthLabel(displayedMonth.get(Calendar.YEAR), displayedMonth.get(Calendar.MONTH)));
        for (String weekday : WEEKDAYS) {
            TextView header = text(weekday, 11, true, muted);
            header.setGravity(Gravity.CENTER);
            calendarGrid.addView(header, calendarCellParams(dp(24)));
        }

        Calendar first = (Calendar) displayedMonth.clone();
        first.set(Calendar.DAY_OF_MONTH, 1);
        int offset = first.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY;
        first.add(Calendar.DAY_OF_MONTH, -offset);
        String today = todayIso();
        for (int index = 0; index < 42; index++) {
            Calendar date = (Calendar) first.clone();
            date.add(Calendar.DAY_OF_MONTH, index);
            String iso = MenstrualCycleData.formatDate(date);
            addCalendarDay(iso, date.get(Calendar.MONTH) == displayedMonth.get(Calendar.MONTH), today);
        }
    }

    private void addCalendarDay(String date, boolean currentMonth, String today) {
        Calendar calendarDate = MenstrualCycleData.parseDate(date);
        int day = calendarDate.get(Calendar.DAY_OF_MONTH);
        boolean isWeekend = calendarDate.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY
                || calendarDate.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY;
        boolean isPeriod = periodStart != null && periodEnd != null
                && date.compareTo(periodStart) >= 0 && date.compareTo(periodEnd) <= 0;
        boolean isNextPeriod = predictions != null && date.equals(predictions.nextPeriod);
        boolean isOvulation = predictions != null && date.equals(predictions.ovulation);
        boolean isFertile = predictions != null && date.compareTo(predictions.fertileStart) >= 0
                && date.compareTo(predictions.fertileEnd) <= 0;

        // Actual period dates take visual priority. On overlaps, small colored markers keep
        // the other event types visible without replacing the primary calendar color.
        int primaryType = isPeriod ? 1 : isNextPeriod ? 2 : isOvulation ? 3 : isFertile ? 4 : 0;
        int fill = primaryType == 1 ? periodMaroon : primaryType == 2 ? nextPeriodRed
                : primaryType == 3 ? ovulationPurple : primaryType == 4 ? fertilePink : surface;
        int textColor = primaryType == 4
                ? activity.getResources().getColor(R.color.calendarFertileText)
                : primaryType != 0 ? activity.getResources().getColor(R.color.calendarEventText)
                : currentMonth && isWeekend ? calendarWeekendText
                : currentMonth ? navy : muted;

        int strokeColor = date.equals(today) ? calendarTodayOutline : isPeriod ? periodMaroon : outline;
        FrameLayout cell = new FrameLayout(activity);
        cell.setBackground(rounded(fill, strokeColor, 24));
        TextView dayLabel = text(String.valueOf(day), 12, primaryType != 0, textColor);
        dayLabel.setGravity(Gravity.CENTER);
        dayLabel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        boolean hasOverlap = Integer.bitCount((isPeriod ? 1 : 0) | (isNextPeriod ? 2 : 0)
                | (isOvulation ? 4 : 0) | (isFertile ? 8 : 0)) > 1;
        if (hasOverlap) dayLabel.setPadding(0, 0, 0, dp(5));
        cell.addView(dayLabel, new FrameLayout.LayoutParams(-1, -1));
        if (hasOverlap) addOverlapMarkers(cell, primaryType, isPeriod, isNextPeriod, isFertile, isOvulation);
        cell.setContentDescription((isPeriod ? "Period date, " : "")
                + (isNextPeriod ? "Next period, " : "")
                + (isFertile ? "Fertile window, " : "")
                + (isOvulation ? "Ovulation, " : "")
                + (date.equals(today) ? "Today, " : "") + MenstrualCycleData.displayDate(date));
        calendarGrid.addView(cell, calendarCellParams(dp(38)));
    }

    private void addOverlapMarkers(FrameLayout cell, int primaryType, boolean isPeriod,
                                   boolean isNextPeriod, boolean isFertile, boolean isOvulation) {
        LinearLayout markers = new LinearLayout(activity);
        markers.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-2, dp(4),
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        params.bottomMargin = dp(3);
        cell.addView(markers, params);
        if (isPeriod && primaryType != 1) addMarker(markers, periodMaroon);
        if (isNextPeriod && primaryType != 2) addMarker(markers, nextPeriodRed);
        if (isFertile && primaryType != 4) addMarker(markers, fertilePink);
        if (isOvulation && primaryType != 3) addMarker(markers, ovulationPurple);
    }

    private void addMarker(LinearLayout markers, int color) {
        View dot = new View(activity);
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(color);
        dot.setBackground(shape);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(4), dp(4));
        params.setMargins(dp(1), 0, dp(1), 0);
        markers.addView(dot, params);
    }

    private View legendItem(String label, int color) {
        LinearLayout item = new LinearLayout(activity);
        item.setGravity(Gravity.CENTER_VERTICAL);
        View swatch = new View(activity);
        swatch.setBackground(rounded(color, outline, 8));
        item.addView(swatch, new LinearLayout.LayoutParams(dp(11), dp(11)));
        TextView title = text(label, 10, false, muted);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-2, -2);
        titleParams.leftMargin = dp(3);
        item.addView(title, titleParams);
        return item;
    }

    private LinearLayout.LayoutParams legendParams() {
        return new LinearLayout.LayoutParams(0, dp(25), 1);
    }

    private GridLayout.LayoutParams calendarCellParams(int height) {
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.height = height;
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        params.setMargins(dp(1), dp(1), dp(1), dp(1));
        return params;
    }

    private String todayIso() {
        Calendar now = Calendar.getInstance();
        return String.format(Locale.US, "%04d-%02d-%02d", now.get(Calendar.YEAR),
                now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH));
    }

    private LinearLayout card() {
        LinearLayout value = new LinearLayout(activity);
        value.setOrientation(LinearLayout.VERTICAL);
        value.setPadding(dp(16), dp(16), dp(16), dp(16));
        CalcHiveDesignSystem.styleCard(activity, value, 18);
        return value;
    }

    private void addSectionTitle(LinearLayout parent, String label) {
        TextView title = text(label, 15, true, navy);
        parent.addView(title);
        View rule = new View(activity);
        rule.setBackgroundColor(periodMaroon);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(30), dp(3));
        params.topMargin = dp(6);
        parent.addView(rule, params);
    }

    private TextView text(String value, int size, boolean bold, int color) {
        return CalcHiveDesignSystem.text(activity, value, size, bold, color);
    }

    private Button button(String label, boolean primary) {
        return CalcHiveDesignSystem.actionButton(activity, label, primary
                ? CalcHiveDesignSystem.ButtonStyle.PRIMARY : CalcHiveDesignSystem.ButtonStyle.SECONDARY);
    }

    private GradientDrawable rounded(int color, int stroke, int radius) {
        return CalcHiveDesignSystem.shape(activity, color, stroke, radius);
    }

    private LinearLayout.LayoutParams top(int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        if (margin > 0) params.topMargin = dp(margin);
        return params;
    }

    private int dp(int value) { return Math.round(value * activity.getResources().getDisplayMetrics().density); }
}
