package com.equalora.app;

import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Native screen builders for added catalogue tools. */
final class AddedToolScreens {
    private static final String[] BASE_LABELS = {"Binary · base 2", "Octal · base 8", "Decimal · base 10", "Hexadecimal · base 16"};
    private static final int[] BASE_VALUES = {2, 8, 10, 16};
    private final ToolActivity activity;
    private final String id;
    private final LinearLayout body;
    private final int navy, muted, accent, outline, surface;
    private ResultBox resultBox;
    private EditText ageDiffFirst, ageDiffSecond;
    private EditText workingDaysStart, workingDaysEnd;
    private RadioGroup workingDaysWeekends;
    private Set<String> workingDaysHolidays;
    private LinearLayout workingDaysHolidayList;
    private LinearLayout gradeRowsHost;
    private List<GradeRow> gradeRows;
    private EditText[] gradeBoundaries;
    private EditText radixValue;
    private Spinner radixSource, radixDestination;
    private Spinner asciiMode;
    private EditText asciiValue;
    private Spinner base64Mode;
    private EditText base64Value;
    private Spinner bodyFatSex, bodyFatHeightUnits, bodyFatWeightUnits, bodyFatCircumferenceUnits;
    private EditText bodyFatAge, bodyFatHeight, bodyFatWeight, bodyFatWaist, bodyFatNeck, bodyFatHip;
    private LinearLayout bodyFatHipField;
    private MenstrualCycleScreen menstrualCycleScreen;

    private AddedToolScreens(ToolActivity activity, String id, LinearLayout body) {
        this.activity = activity;
        this.id = id;
        this.body = body;
        navy = activity.getResources().getColor(R.color.textDark);
        muted = activity.getResources().getColor(R.color.textLight);
        accent = ToolCategoryTheme.accent(activity, ToolCatalog.find(id).category);
        outline = activity.getResources().getColor(R.color.outlineSoft);
        surface = activity.getResources().getColor(R.color.cardSurface);
    }

    static boolean handles(String id) {
        return "age_difference".equals(id) || "working_days".equals(id) || "grade".equals(id)
                || "radix_converter".equals(id) || "ascii".equals(id) || "base64".equals(id)
                || "body_fat".equals(id) || "menstrual_cycle".equals(id);
    }

    static AddedToolScreens build(ToolActivity activity, String id, LinearLayout body) {
        AddedToolScreens screen = new AddedToolScreens(activity, id, body);
        switch (id) {
            case "age_difference": screen.buildAgeDifference(); break;
            case "working_days": screen.buildWorkingDays(); break;
            case "grade": screen.buildGrade(); break;
            case "radix_converter": screen.buildRadixConverter(); break;
            case "ascii": screen.buildAscii(); break;
            case "base64": screen.buildBase64(); break;
            case "body_fat": screen.buildBodyFat(); break;
            case "menstrual_cycle": screen.menstrualCycleScreen = MenstrualCycleScreen.build(activity, body); break;
            default: throw new IllegalArgumentException("Unknown added tool: " + id);
        }
        return screen;
    }

    private void buildAgeDifference() {
        LinearLayout dates = card(); dates.setPadding(dp(16), dp(15), dp(16), dp(16)); body.addView(dates);
        addSectionTitle(dates, "Dates of birth");
        EditText first = dateField("Person 1 date of birth", true);
        EditText second = dateField("Person 2 date of birth", true);
        ageDiffFirst = first; ageDiffSecond = second;
        addField(dates, "Person 1", "Tap to choose a date", first, 10);
        addField(dates, "Person 2", "Tap to choose a date", second, 12);
        Button swap = button("⇄  Swap dates", false); swap.setContentDescription("Swap the two dates of birth");
        LinearLayout.LayoutParams swapParams = wrapTop(12); dates.addView(swap, swapParams);
        swap.setOnClickListener(v -> {
            String value = first.getText().toString(); first.setText(second.getText()); second.setText(value);
            if (!first.getText().toString().isEmpty() && !second.getText().toString().isEmpty()) calculateAge(first, second);
        });
        addActionButtons(body, "Clear", "Calculate difference", () -> { first.setText(""); second.setText(""); resultBox.clear(); }, () -> calculateAge(first, second));
        resultBox = new ResultBox(body);
    }

    private void calculateAge(EditText first, EditText second) {
        calculateAge(first, second, true);
    }

    private void calculateAge(EditText first, EditText second, boolean save) {
        String date1 = first.getText().toString().trim(), date2 = second.getText().toString().trim();
        if (date1.isEmpty()) { first.setError("Choose Person 1's date of birth."); resultBox.error("Both dates of birth are required."); return; }
        if (date2.isEmpty()) { second.setError("Choose Person 2's date of birth."); resultBox.error("Both dates of birth are required."); return; }
        String today = todayIso();
        if (date1.compareTo(today) > 0) { first.setError("Date of birth cannot be in the future."); resultBox.error("Choose a date of birth on or before today."); return; }
        if (date2.compareTo(today) > 0) { second.setError("Date of birth cannot be in the future."); resultBox.error("Choose a date of birth on or before today."); return; }
        try {
            AddedToolCalculations.DateDifference d = AddedToolCalculations.ageDifference(date1, date2);
            String span = d.years + " years, " + d.months + " months, " + d.days + " days";
            String summary = d.olderPerson == 0 ? "Both people have the same date of birth."
                    : "Person " + d.olderPerson + " is older by " + span + ".";
            String details = "Calendar difference: " + span + ".";
            resultBox.show("Age difference", summary, details, summary + "\n" + details);
            if (save) {
                org.json.JSONObject extra = new org.json.JSONObject();
                try {
                    extra.put("first_date", date1);
                    extra.put("second_date", date2);
                } catch (org.json.JSONException ignored) {}
                LocalStore.saveHistory(activity, id, date1 + " · " + date2, summary, extra);
            }
        } catch (IllegalArgumentException ex) { resultBox.error(ex.getMessage()); }
    }

    private void buildWorkingDays() {
        LinearLayout dates = card(); dates.setPadding(dp(16), dp(15), dp(16), dp(16)); body.addView(dates);
        addSectionTitle(dates, "Date range");
        EditText start = dateField("Start date", false), end = dateField("End date", false);
        workingDaysStart = start; workingDaysEnd = end;
        addField(dates, "Start date", "Tap to choose a date", start, 10);
        addField(dates, "End date", "Tap to choose a date", end, 12);
        addSectionTitle(dates, "Weekend options");
        RadioGroup weekendOptions = new RadioGroup(activity); weekendOptions.setOrientation(RadioGroup.VERTICAL);
        workingDaysWeekends = weekendOptions;
        weekendOptions.setContentDescription("Weekend exclusion options");
        LinearLayout.LayoutParams weekendParams = wrapTop(4); dates.addView(weekendOptions, weekendParams);
        String[] weekendLabels = {"Count all days", "Exclude Saturdays", "Exclude Sundays", "Exclude Both Saturdays and Sundays"};
        int[] weekendModes = {AddedToolCalculations.WEEKENDS_NONE, AddedToolCalculations.WEEKENDS_SATURDAY,
                AddedToolCalculations.WEEKENDS_SUNDAY, AddedToolCalculations.WEEKENDS_BOTH};
        for (int i = 0; i < weekendLabels.length; i++) {
            RadioButton option = new RadioButton(activity); option.setText(weekendLabels[i]);
            option.setTextColor(navy); option.setTextSize(14); option.setId(View.generateViewId());
            option.setButtonTintList(androidx.core.content.ContextCompat.getColorStateList(activity, R.color.colorPrimary));
            option.setTag(weekendModes[i]);
            weekendOptions.addView(option, new RadioGroup.LayoutParams(-1, dp(44)));
            if (i == 3) weekendOptions.check(option.getId());
        }

        LinearLayout holidayCard = card(); holidayCard.setPadding(dp(16), dp(15), dp(16), dp(16));
        LinearLayout.LayoutParams holidayCardParams = wrapTop(12); body.addView(holidayCard, holidayCardParams);
        addSectionTitle(holidayCard, "Additional holidays");
        TextView holidayHelp = text("Selected holidays are excluded once, even when they fall on a weekend.", 12, false, muted);
        LinearLayout.LayoutParams helpParams = wrapTop(7); holidayCard.addView(holidayHelp, helpParams);
        LinearLayout holidayList = new LinearLayout(activity); holidayList.setOrientation(LinearLayout.VERTICAL);
        workingDaysHolidayList = holidayList;
        holidayCard.addView(holidayList, wrapTop(4));
        Set<String> holidays = new LinkedHashSet<>();
        workingDaysHolidays = holidays;
        Button addHoliday = button("＋  Add a holiday", false); LinearLayout.LayoutParams addHolidayParams = wrapTop(9); holidayCard.addView(addHoliday, addHolidayParams);
        addHoliday.setOnClickListener(v -> chooseDate(null, false, date -> {
            holidays.add(date); refreshHolidayList(holidayList, holidays);
        }));
        refreshHolidayList(holidayList, holidays);
        addActionButtons(body, "Clear", "Count days", () -> {
            start.setText(""); end.setText(""); weekendOptions.check(weekendOptions.getChildAt(3).getId()); holidays.clear();
            refreshHolidayList(holidayList, holidays); resultBox.clear();
        }, () -> calculateWorkingDays(start, end, weekendOptions, holidays));
        resultBox = new ResultBox(body);
    }

    private void refreshHolidayList(LinearLayout host, Set<String> holidays) {
        host.removeAllViews();
        if (holidays.isEmpty()) {
            TextView empty = text("No additional holidays selected.", 12, false, muted);
            host.addView(empty, wrapTop(5)); return;
        }
        for (String date : new ArrayList<>(holidays)) {
            LinearLayout row = new LinearLayout(activity); row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rowParams = wrapTop(5); host.addView(row, rowParams);
            TextView value = text(date, 13, false, navy); row.addView(value, new LinearLayout.LayoutParams(0, dp(48), 1));
            Button remove = button("Remove", false); remove.setTextSize(12); remove.setContentDescription("Remove holiday " + date);
            CalcHiveDesignSystem.styleActionButton(activity, remove, CalcHiveDesignSystem.ButtonStyle.DESTRUCTIVE);
            row.addView(remove, new LinearLayout.LayoutParams(-2, dp(48)));
            remove.setOnClickListener(v -> { holidays.remove(date); refreshHolidayList(host, holidays); });
        }
    }

    private void calculateWorkingDays(EditText start, EditText end, RadioGroup weekendOptions, Set<String> holidays) {
        calculateWorkingDays(start, end, weekendOptions, holidays, true);
    }

    private void calculateWorkingDays(EditText start, EditText end, RadioGroup weekendOptions, Set<String> holidays, boolean save) {
        String from = start.getText().toString().trim(), to = end.getText().toString().trim();
        if (from.isEmpty()) { start.setError("Choose a start date."); resultBox.error("Choose both dates in the range."); return; }
        if (to.isEmpty()) { end.setError("Choose an end date."); resultBox.error("Choose both dates in the range."); return; }
        try {
            View selectedOption = weekendOptions.findViewById(weekendOptions.getCheckedRadioButtonId());
            if (selectedOption == null) throw new IllegalArgumentException("Choose a weekend exclusion option.");
            int weekendMode = (Integer) selectedOption.getTag();
            AddedToolCalculations.WorkingDayResult result = AddedToolCalculations.workingDays(from, to, weekendMode, holidays);
            String summary = result.workingDays + " working days";
            String details = result.nonWorkingDays + " non-working days out of " + result.totalDays
                    + " total. Inclusive range: start and end dates are counted."
                    + (weekendMode == AddedToolCalculations.WEEKENDS_BOTH ? " Saturdays, Sundays, and selected holidays are excluded."
                    : weekendMode == AddedToolCalculations.WEEKENDS_SATURDAY ? " Saturdays and selected holidays are excluded."
                    : weekendMode == AddedToolCalculations.WEEKENDS_SUNDAY ? " Sundays and selected holidays are excluded."
                    : " Selected holidays are excluded; weekends are included.");
            resultBox.show("Working day count", summary, details, summary + "\n" + details);
            if (save) {
                org.json.JSONObject extra = new org.json.JSONObject();
                try {
                    extra.put("start_date", from);
                    extra.put("end_date", to);
                    extra.put("weekend_mode", weekendMode);
                    org.json.JSONArray holArr = new org.json.JSONArray();
                    for (String h : holidays) holArr.put(h);
                    extra.put("holidays", holArr);
                } catch (org.json.JSONException ignored) {}
                LocalStore.saveHistory(activity, id, from + " through " + to, summary + " · " + result.nonWorkingDays + " non-working days", extra);
            }
        } catch (IllegalArgumentException ex) { resultBox.error(ex.getMessage()); }
    }

    private static final class GradeRow {
        final LinearLayout card;
        final EditText subject, obtained, maximum;
        GradeRow(LinearLayout card, EditText subject, EditText obtained, EditText maximum) {
            this.card = card; this.subject = subject; this.obtained = obtained; this.maximum = maximum;
        }
    }

    private void buildGrade() {
        LinearLayout subjects = card(); subjects.setPadding(dp(15), dp(14), dp(15), dp(15)); body.addView(subjects);
        addSectionTitle(subjects, "Subjects and assessments");
        LinearLayout rowsHost = new LinearLayout(activity); rowsHost.setOrientation(LinearLayout.VERTICAL);
        gradeRowsHost = rowsHost;
        subjects.addView(rowsHost, wrapTop(8));
        List<GradeRow> rows = new ArrayList<>();
        gradeRows = rows;
        addGradeRow(rowsHost, rows);
        Button add = button("＋  Add subject", false); subjects.addView(add, wrapTop(10));
        add.setOnClickListener(v -> addGradeRow(rowsHost, rows));

        LinearLayout scale = card(); scale.setPadding(dp(15), dp(14), dp(15), dp(15));
        LinearLayout.LayoutParams scaleParams = wrapTop(12); body.addView(scale, scaleParams);
        addSectionTitle(scale, "Editable grading scale");
        TextView scaleNote = text("Default: A ≥ 90%, B ≥ 80%, C ≥ 70%, D ≥ 60%, F < 60%. Enter descending minimum percentages below.", 12, false, muted);
        LinearLayout.LayoutParams scaleNoteParams = wrapTop(7); scale.addView(scaleNote, scaleNoteParams);
        EditText[] boundaries = new EditText[4];
        gradeBoundaries = boundaries;
        String[] labels = {"A minimum (%)", "B minimum (%)", "C minimum (%)", "D minimum (%)"};
        String[] defaults = {"90", "80", "70", "60"};
        for (int row = 0; row < 2; row++) {
            LinearLayout line = new LinearLayout(activity); LinearLayout.LayoutParams lineParams = wrapTop(8); scale.addView(line, lineParams);
            for (int col = 0; col < 2; col++) {
                int index = row * 2 + col; EditText field = input("Enter cutoff", numberType()); field.setText(defaults[index]); boundaries[index] = field;
                LinearLayout column = new LinearLayout(activity); column.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams columnParams = new LinearLayout.LayoutParams(0, -2, 1); if (col > 0) columnParams.leftMargin = dp(8); line.addView(column, columnParams);
                column.addView(text(labels[index], 11, true, muted)); column.addView(field, wrapTop(4));
            }
        }
        addActionButtons(body, "Clear", "Calculate grade", () -> {
            rowsHost.removeAllViews(); rows.clear(); addGradeRow(rowsHost, rows);
            for (int i = 0; i < boundaries.length; i++) boundaries[i].setText(defaults[i]);
            resultBox.clear();
        }, () -> calculateGrade(rows, boundaries));
        resultBox = new ResultBox(body);
    }

    private void addGradeRow(LinearLayout host, List<GradeRow> rows) {
        int number = rows.size() + 1;
        LinearLayout rowCard = card(); rowCard.setPadding(dp(12), dp(11), dp(12), dp(12));
        LinearLayout.LayoutParams cardParams = wrapTop(8); host.addView(rowCard, cardParams);
        LinearLayout heading = new LinearLayout(activity); heading.setGravity(Gravity.CENTER_VERTICAL);
        rowCard.addView(heading);
        EditText subject = input("Subject or assessment name", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        subject.setMinLines(2); subject.setMaxLines(Integer.MAX_VALUE); subject.setGravity(Gravity.CENTER);
        subject.setHint("Subject " + number); subject.setContentDescription("Subject " + number);
        subject.setMinimumHeight(dp(52)); heading.addView(subject, new LinearLayout.LayoutParams(0, -2, 1));
        Button remove = button("×", false); remove.setTextSize(21); remove.setContentDescription("Remove subject " + number);
        CalcHiveDesignSystem.styleActionButton(activity, remove, CalcHiveDesignSystem.ButtonStyle.DESTRUCTIVE);
        LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(dp(48), dp(48)); removeParams.leftMargin = dp(6); heading.addView(remove, removeParams);
        EditText obtained = input("Obtained marks", numberType()); obtained.setHint("Obtained marks"); obtained.setContentDescription("Obtained marks");
        EditText maximum = input("Maximum marks", numberType()); maximum.setHint("Maximum marks"); maximum.setContentDescription("Maximum marks");
        LinearLayout marks = new LinearLayout(activity); LinearLayout.LayoutParams marksParams = wrapTop(7); rowCard.addView(marks, marksParams);
        marks.addView(obtained, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams maximumParams = new LinearLayout.LayoutParams(0, -2, 1); maximumParams.leftMargin = dp(8); marks.addView(maximum, maximumParams);
        GradeRow row = new GradeRow(rowCard, subject, obtained, maximum); rows.add(row);
        remove.setOnClickListener(v -> { rows.remove(row); host.removeView(rowCard); });
    }

    private void calculateGrade(List<GradeRow> rows, EditText[] boundaries) {
        calculateGrade(rows, boundaries, true);
    }

    private void calculateGrade(List<GradeRow> rows, EditText[] boundaries, boolean save) {
        try {
            List<AddedToolCalculations.GradeEntry> entries = new ArrayList<>();
            for (GradeRow row : rows) {
                String name = row.subject.getText().toString().trim();
                if (name.isEmpty()) { row.subject.setError("Enter a subject name."); throw new IllegalArgumentException("Complete every subject name and both marks fields."); }
                double obtained = requiredNumber(row.obtained, "Enter obtained marks.", 0);
                double maximum = requiredNumber(row.maximum, "Enter maximum marks greater than zero.", 0.000000001);
                entries.add(new AddedToolCalculations.GradeEntry(name, obtained, maximum));
            }
            double[] cutoff = new double[4];
            for (int i = 0; i < boundaries.length; i++) cutoff[i] = requiredNumber(boundaries[i], "Enter a grade cutoff from 0 to 100.", 0);
            AddedToolCalculations.GradeResult grade = AddedToolCalculations.grade(entries, cutoff[0], cutoff[1], cutoff[2], cutoff[3]);
            String percentage = format(grade.percentage) + "%";
            String summary = grade.grade + " grade · " + percentage;
            String details = "Total obtained: " + format(grade.obtained) + " / " + format(grade.maximum)
                    + " marks. Percentage = total obtained ÷ total maximum × 100.";
            resultBox.show("Overall grade", summary, details, summary + "\n" + details);
            if (save) {
                org.json.JSONObject extra = new org.json.JSONObject();
                try {
                    org.json.JSONArray rowsArr = new org.json.JSONArray();
                    for (GradeRow r : rows) {
                        org.json.JSONObject rObj = new org.json.JSONObject();
                        rObj.put("subject", r.subject.getText().toString());
                        rObj.put("obtained", r.obtained.getText().toString());
                        rObj.put("maximum", r.maximum.getText().toString());
                        rowsArr.put(rObj);
                    }
                    extra.put("rows", rowsArr);
                    org.json.JSONArray boundsArr = new org.json.JSONArray();
                    for (EditText b : boundaries) boundsArr.put(b.getText().toString());
                    extra.put("boundaries", boundsArr);
                } catch (org.json.JSONException ignored) {}
                LocalStore.saveHistory(activity, id, entries.size() + " subjects · " + format(grade.obtained) + "/" + format(grade.maximum), summary, extra);
            }
        } catch (IllegalArgumentException ex) { resultBox.error(ex.getMessage()); }
    }

    private void buildRadixConverter() {
        LinearLayout form = card(); form.setPadding(dp(16), dp(15), dp(16), dp(16)); body.addView(form);
        addSectionTitle(form, "Conversion");
        EditText value = input("Enter an integer", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        radixValue = value;
        addField(form, "Value", "Example: FF, 1010, or 42", value, 10);
        Spinner source = spinner(BASE_LABELS), destination = spinner(BASE_LABELS); destination.setSelection(2);
        radixSource = source; radixDestination = destination;
        addSpinnerField(form, "Source base", source, 12);
        Button swap = button("⇄  Swap bases", false); form.addView(swap, wrapTop(10));
        addSpinnerField(form, "Destination base", destination, 10);
        swap.setOnClickListener(v -> { int oldSource = source.getSelectedItemPosition(); source.setSelection(destination.getSelectedItemPosition()); destination.setSelection(oldSource); });
        addActionButtons(body, "Clear", "Convert", () -> { value.setText(""); resultBox.clear(); }, () -> calculateRadix(value, source, destination));
        resultBox = new ResultBox(body);
    }

    private void calculateRadix(EditText value, Spinner source, Spinner destination) {
        calculateRadix(value, source, destination, true);
    }

    private void calculateRadix(EditText value, Spinner source, Spinner destination, boolean save) {
        try {
            String converted = AddedToolCalculations.convertBase(value.getText().toString(), BASE_VALUES[source.getSelectedItemPosition()], BASE_VALUES[destination.getSelectedItemPosition()]);
            String summary = BASE_LABELS[destination.getSelectedItemPosition()].split(" ·")[0] + ": " + converted;
            resultBox.show("Converted value", converted, BASE_LABELS[source.getSelectedItemPosition()] + " → " + BASE_LABELS[destination.getSelectedItemPosition()], converted);
            if (save) {
                org.json.JSONObject extra = new org.json.JSONObject();
                try {
                    extra.put("value", value.getText().toString());
                    extra.put("source", source.getSelectedItemPosition());
                    extra.put("destination", destination.getSelectedItemPosition());
                } catch (org.json.JSONException ignored) {}
                LocalStore.saveHistory(activity, id, value.getText() + " · " + BASE_LABELS[source.getSelectedItemPosition()], summary, extra);
            }
        } catch (IllegalArgumentException ex) { value.setError(ex.getMessage()); resultBox.error(ex.getMessage()); }
    }

    private void buildAscii() {
        LinearLayout form = card(); form.setPadding(dp(16), dp(15), dp(16), dp(16)); body.addView(form);
        addSectionTitle(form, "Conversion");
        Spinner mode = spinner(new String[]{"Text to ASCII", "ASCII to Text"});
        asciiMode = mode;
        addSpinnerField(form, "Mode", mode, 10);
        EditText value = input("Enter text", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        asciiValue = value;
        value.setSingleLine(false); value.setMinLines(3); value.setMaxLines(Integer.MAX_VALUE); value.setGravity(Gravity.CENTER);
        addField(form, "Input", "Enter ordinary ASCII text", value, 12);
        LinearLayout.LayoutParams asciiInputParams = (LinearLayout.LayoutParams) value.getLayoutParams(); asciiInputParams.height = -2; value.setLayoutParams(asciiInputParams); value.setMinHeight(dp(96));
        TextView note = text("ASCII values range from 0 to 127. Non-printing characters are shown as escapes such as \\0, \\t, and \\n; Copy keeps the actual characters.", 12, false, muted);
        note.setLineSpacing(dp(2), 1f); form.addView(note, wrapTop(10));
        mode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long itemId) {
                value.setHint(position == 0 ? "Enter ordinary ASCII text" : "Example: 72, 105");
                resultBox.clear();
            }
        });
        addActionButtons(body, "Clear", "Convert", () -> { value.setText(""); resultBox.clear(); }, () -> calculateAscii(mode, value));
        addUtilityAction(body, "Swap mode", () -> mode.setSelection(1 - mode.getSelectedItemPosition()));
        resultBox = new ResultBox(body);
    }

    private void calculateAscii(Spinner mode, EditText value) {
        calculateAscii(mode, value, true);
    }

    private void calculateAscii(Spinner mode, EditText value, boolean save) {
        try {
            String raw = value.getText().toString();
            if (raw.isEmpty()) throw new IllegalArgumentException(mode.getSelectedItemPosition() == 0 ? "Enter text to convert." : "Enter decimal ASCII values separated by spaces or commas.");
            if (mode.getSelectedItemPosition() == 0) {
                String codes = AddedToolCalculations.textToAscii(raw);
                resultBox.show("ASCII decimal values", codes, "Each number is the standard ASCII value of one character.", codes);
                if (save) {
                    org.json.JSONObject extra = new org.json.JSONObject();
                    try {
                        extra.put("mode", 0);
                        extra.put("value", raw);
                    } catch (org.json.JSONException ignored) {}
                    LocalStore.saveHistory(activity, id, raw, codes, extra);
                }
            } else {
                String decoded = AddedToolCalculations.asciiToText(raw);
                String display = AddedToolCalculations.asciiDisplay(decoded);
                resultBox.show("Decoded text", display, "Control characters are shown with escapes for readability.", decoded);
                if (save) {
                    org.json.JSONObject extra = new org.json.JSONObject();
                    try {
                        extra.put("mode", 1);
                        extra.put("value", raw);
                    } catch (org.json.JSONException ignored) {}
                    LocalStore.saveHistory(activity, id, raw, display, extra);
                }
            }
        } catch (IllegalArgumentException ex) { value.setError(ex.getMessage()); resultBox.error(ex.getMessage()); }
    }

    private void buildBase64() {
        LinearLayout form = card(); form.setPadding(dp(16), dp(15), dp(16), dp(16)); body.addView(form);
        addSectionTitle(form, "Conversion");
        Spinner mode = spinner(new String[]{"Encode", "Decode"});
        base64Mode = mode;
        addSpinnerField(form, "Mode", mode, 10);
        EditText value = input("Enter text to encode", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        base64Value = value;
        value.setSingleLine(false); value.setMinLines(3); value.setMaxLines(Integer.MAX_VALUE); value.setGravity(Gravity.CENTER);
        addField(form, "Input", "Text is encoded as UTF-8", value, 12);
        TextView securityNote = text("Base64 is an encoding format, not encryption or a security mechanism.", 12, false, muted);
        securityNote.setLineSpacing(dp(2), 1f); form.addView(securityNote, wrapTop(8));
        LinearLayout.LayoutParams base64InputParams = (LinearLayout.LayoutParams) value.getLayoutParams(); base64InputParams.height = -2; value.setLayoutParams(base64InputParams); value.setMinHeight(dp(96));
        mode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long itemId) {
                value.setHint(position == 0 ? "Enter text to encode" : "Enter standard Base64 text");
                resultBox.clear();
            }
        });
        addActionButtons(body, "Clear", "Convert", () -> { value.setText(""); resultBox.clear(); }, () -> calculateBase64(mode, value));
        addUtilityAction(body, "Swap mode", () -> mode.setSelection(1 - mode.getSelectedItemPosition()));
        resultBox = new ResultBox(body);
    }

    private void calculateBase64(Spinner mode, EditText value) {
        calculateBase64(mode, value, true);
    }

    private void calculateBase64(Spinner mode, EditText value, boolean save) {
        try {
            String raw = value.getText().toString();
            if (raw.isEmpty()) throw new IllegalArgumentException(mode.getSelectedItemPosition() == 0 ? "Enter text to encode." : "Enter Base64 text to decode.");
            String output = mode.getSelectedItemPosition() == 0 ? AddedToolCalculations.base64Encode(raw) : AddedToolCalculations.base64Decode(raw);
            String summary = mode.getSelectedItemPosition() == 0 ? "Encoded Base64 text" : "Decoded UTF-8 text";
            resultBox.show(summary, output, "Standard Base64 · UTF-8", output);
            if (save) {
                org.json.JSONObject extra = new org.json.JSONObject();
                try {
                    extra.put("mode", mode.getSelectedItemPosition());
                    extra.put("value", raw);
                } catch (org.json.JSONException ignored) {}
                LocalStore.saveHistory(activity, id, raw, output, extra);
            }
        } catch (IllegalArgumentException ex) { value.setError(ex.getMessage()); resultBox.error(ex.getMessage()); }
    }

    private void buildBodyFat() {
        LinearLayout form = card(); form.setPadding(dp(16), dp(15), dp(16), dp(16)); body.addView(form);
        addSectionTitle(form, "Measurements");
        Spinner sex = spinner(new String[]{"Male", "Female"}); addSpinnerField(form, "Sex used by the formula", sex, 10);
        bodyFatSex = sex;
        EditText age = input("Age in years", numberType()); addField(form, "Age", "Adults 18 to 120 years", age, 12);
        bodyFatAge = age;
        Spinner heightUnits = spinner(new String[]{"cm", "in"});
        bodyFatHeightUnits = heightUnits;
        EditText height = measurementField(form, "Height", heightUnits, "Enter height", 12);
        bodyFatHeight = height;
        Spinner weightUnits = spinner(new String[]{"kg", "lb"});
        bodyFatWeightUnits = weightUnits;
        EditText weight = measurementField(form, "Weight", weightUnits, "Enter weight", 12);
        bodyFatWeight = weight;
        Spinner circumferenceUnits = spinner(new String[]{"cm", "in"});
        bodyFatCircumferenceUnits = circumferenceUnits;
        addSpinnerField(form, "Circumference units", circumferenceUnits, 12);
        EditText waist = simpleMeasurementField(form, "Waist / abdomen circumference", "Enter waist measurement", 12);
        bodyFatWaist = waist;
        EditText neck = simpleMeasurementField(form, "Neck circumference", "Enter neck measurement", 12);
        bodyFatNeck = neck;
        LinearLayout hipField = new LinearLayout(activity); hipField.setOrientation(LinearLayout.VERTICAL); form.addView(hipField, wrapTop(12));
        bodyFatHipField = hipField;
        hipField.addView(text("Hip circumference (required for female formula)", 12, true, muted));
        LinearLayout hipRow = new LinearLayout(activity); LinearLayout.LayoutParams hipRowParams = wrapTop(5); hipField.addView(hipRow, hipRowParams);
        EditText hip = input("Enter hip measurement", numberType()); hip.setContentDescription("Hip circumference"); hipRow.addView(hip, new LinearLayout.LayoutParams(0, -2, 1));
        bodyFatHip = hip;
        TextView hipUnit = text("Uses circumference unit above", 11, false, muted); hipUnit.setGravity(Gravity.CENTER); hipUnit.setMinHeight(dp(52));
        LinearLayout.LayoutParams hipUnitParams = new LinearLayout.LayoutParams(dp(98), -2); hipUnitParams.leftMargin = dp(6); hipRow.addView(hipUnit, hipUnitParams);
        sex.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long itemId) {
                hipField.setVisibility(position == 1 ? View.VISIBLE : View.GONE);
            }
        });
        hipField.setVisibility(sex.getSelectedItemPosition() == 1 ? View.VISIBLE : View.GONE);
        LinearLayout formula = card(); formula.setPadding(dp(14), dp(12), dp(14), dp(13));
        LinearLayout.LayoutParams formulaParams = wrapTop(12); body.addView(formula, formulaParams);
        addSectionTitle(formula, "Formula and limits");
        TextView formulaText = text("Men: 86.010 × log10(abdomen − neck) − 70.041 × log10(height) + 36.76.\nWomen: 163.205 × log10(waist + hip − neck) − 97.684 × log10(height) − 78.387.\nAll circumferences and height are converted to inches before calculation. Age is used to limit the estimate to adults; it is not part of the equation.", 12, false, muted);
        formulaText.setLineSpacing(dp(3), 1f); formula.addView(formulaText, wrapTop(7));
        addActionButtons(body, "Clear", "Estimate body fat", () -> {
            age.setText(""); height.setText(""); weight.setText(""); waist.setText(""); neck.setText(""); hip.setText("");
            sex.setSelection(0); heightUnits.setSelection(0); weightUnits.setSelection(0); circumferenceUnits.setSelection(0); resultBox.clear();
        }, () -> calculateBodyFat(sex, age, height, heightUnits, weight, weightUnits, waist, neck, hip, circumferenceUnits));
        resultBox = new ResultBox(body);
    }

    private void calculateBodyFat(Spinner sex, EditText age, EditText height, Spinner heightUnits,
                                  EditText weight, Spinner weightUnits, EditText waist, EditText neck,
                                  EditText hip, Spinner circumferenceUnits) {
        calculateBodyFat(sex, age, height, heightUnits, weight, weightUnits, waist, neck, hip, circumferenceUnits, true);
    }

    private void calculateBodyFat(Spinner sex, EditText age, EditText height, Spinner heightUnits,
                                  EditText weight, Spinner weightUnits, EditText waist, EditText neck,
                                  EditText hip, Spinner circumferenceUnits, boolean save) {
        try {
            double ageValue = requiredNumber(age, "Enter age from 18 to 120.", 18);
            if (ageValue > 120 || ageValue != Math.rint(ageValue)) { age.setError("Enter a whole age from 18 to 120."); throw new IllegalArgumentException("Age must be a whole number from 18 to 120."); }
            double heightValue = requiredNumber(height, "Enter height greater than zero.", 0.000000001);
            double weightValue = requiredNumber(weight, "Enter weight greater than zero.", 0.000000001);
            double waistValue = requiredNumber(waist, "Enter a waist measurement greater than zero.", 0.000000001);
            double neckValue = requiredNumber(neck, "Enter a neck measurement greater than zero.", 0.000000001);
            double hipValue = sex.getSelectedItemPosition() == 1 ? requiredNumber(hip, "Enter a hip measurement greater than zero.", 0.000000001) : 0;
            String weightUnit = weightUnits.getSelectedItem().toString();
            AddedToolCalculations.BodyFatResult estimate = AddedToolCalculations.bodyFat(sex.getSelectedItem().toString(), ageValue,
                    heightValue, heightUnits.getSelectedItemPosition() == 1, weightValue, weightUnit,
                    waistValue, neckValue, hipValue, circumferenceUnits.getSelectedItemPosition() == 1);
            String summary = format(estimate.percentage) + "% estimated body fat";
            String details = "Estimated fat mass: " + format(estimate.fatMass) + " " + estimate.weightUnit
                    + ". Estimated lean body mass: " + format(estimate.leanMass) + " " + estimate.weightUnit
                    + ". About " + format(estimate.percentage) + "% of the entered weight is estimated as fat mass. This is an estimate, not a medical diagnosis.";
            resultBox.show("Body-fat estimate", summary, details, summary + "\n" + details);
            if (save) {
                org.json.JSONObject extra = new org.json.JSONObject();
                try {
                    extra.put("sex", sex.getSelectedItemPosition());
                    extra.put("age", age.getText().toString());
                    extra.put("height", height.getText().toString());
                    extra.put("height_units", heightUnits.getSelectedItemPosition());
                    extra.put("weight", weight.getText().toString());
                    extra.put("weight_units", weightUnits.getSelectedItemPosition());
                    extra.put("waist", waist.getText().toString());
                    extra.put("neck", neck.getText().toString());
                    extra.put("hip", hip.getText().toString());
                    extra.put("circumference_units", circumferenceUnits.getSelectedItemPosition());
                } catch (org.json.JSONException ignored) {}
                LocalStore.saveHistory(activity, id, sex.getSelectedItem() + " · age " + format(ageValue), summary, extra);
            }
        } catch (IllegalArgumentException ex) { resultBox.error(ex.getMessage()); }
    }

    private EditText simpleMeasurementField(LinearLayout parent, String label, String hint, int margin) {
        EditText value = input(hint, numberType()); addField(parent, label, hint, value, margin); return value;
    }

    private EditText measurementField(LinearLayout parent, String label, Spinner units, String hint, int margin) {
        EditText value = input(hint, numberType()); value.setContentDescription(label);
        LinearLayout shared = CalcHiveDesignSystem.toolInputRow(activity, id, label, hint, value);
        LinearLayout sourceHeader = shared.getOrientation() == LinearLayout.VERTICAL
                ? (LinearLayout) shared.getChildAt(0) : shared;
        View icon = sourceHeader.getChildAt(0);
        View copy = sourceHeader.getChildAt(1);
        shared.removeAllViews();
        if (sourceHeader != shared) sourceHeader.removeAllViews();
        shared.setOrientation(LinearLayout.VERTICAL);
        shared.setGravity(Gravity.START);
        shared.setMinimumHeight(0);
        LinearLayout headerRow = new LinearLayout(activity);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        ((LinearLayout.LayoutParams) copy.getLayoutParams()).rightMargin = 0;
        headerRow.addView(icon);
        headerRow.addView(copy);
        shared.addView(headerRow, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout values = new LinearLayout(activity); values.setGravity(Gravity.CENTER_VERTICAL);
        values.addView(value, new LinearLayout.LayoutParams(0, -2, 1));
        Spinner unit = units; unit.setContentDescription(label + " unit"); CalcHiveDesignSystem.styleSpinner(activity, unit, 52);
        LinearLayout.LayoutParams unitParams = new LinearLayout.LayoutParams(dp(86), -2); unitParams.leftMargin = dp(6); values.addView(unit, unitParams);
        shared.addView(values, wrapTop(8));
        LinearLayout.LayoutParams fieldParams = wrapTop(margin); parent.addView(shared, fieldParams);
        return value;
    }

    private void addSectionTitle(LinearLayout parent, String title) {
        TextView heading = text(title, 15, true, navy); parent.addView(heading);
        View line = new View(activity); line.setBackgroundColor(accent);
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(dp(30), dp(3)); lineParams.topMargin = dp(6); parent.addView(line, lineParams);
    }

    private void addField(LinearLayout parent, String title, String hint, EditText field, int margin) {
        if (field.getContentDescription() == null) field.setContentDescription(title);
        LinearLayout row = CalcHiveDesignSystem.toolInputRow(activity,id,title,hint,field);
        LinearLayout.LayoutParams rowParams = wrapTop(margin); parent.addView(row,rowParams);
    }

    private void addSpinnerField(LinearLayout parent, String title, Spinner selector, int margin) {
        selector.setContentDescription(title);
        boolean stacked = activity.getResources().getConfiguration().screenWidthDp < 360;
        LinearLayout row = new LinearLayout(activity); row.setGravity(Gravity.CENTER_VERTICAL); row.setMinimumHeight(dp(72));
        TextView icon = text(fieldGlyph(title),18,true,accent); icon.setGravity(Gravity.CENTER);
        icon.setBackground(CalcHiveDesignSystem.shape(activity,ToolCategoryTheme.iconSurface(activity,ToolCatalog.find(id).category),outline,15));
        LinearLayout copy = new LinearLayout(activity); copy.setOrientation(LinearLayout.VERTICAL); copy.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(0,-2,1); copyParams.leftMargin=dp(10);copyParams.rightMargin=dp(stacked?0:8);
        TextView label=text(title,14,true,navy);copy.addView(label);
        TextView helper=text("Choose an option",12,false,muted);LinearLayout.LayoutParams helperParams=wrapTop(3);copy.addView(helper,helperParams);
        CalcHiveDesignSystem.styleSpinner(activity,selector,50);
        if(stacked){
            row.setOrientation(LinearLayout.VERTICAL);row.setGravity(Gravity.START);row.setMinimumHeight(0);
            LinearLayout header=new LinearLayout(activity);header.setGravity(Gravity.CENTER_VERTICAL);header.addView(icon,new LinearLayout.LayoutParams(dp(44),dp(48)));header.addView(copy,copyParams);
            row.addView(header,new LinearLayout.LayoutParams(-1,-2));LinearLayout.LayoutParams selectorParams=new LinearLayout.LayoutParams(-1,-2);selectorParams.topMargin=dp(8);row.addView(selector,selectorParams);
        }else{
            row.addView(icon,new LinearLayout.LayoutParams(dp(44),dp(48)));row.addView(copy,copyParams);row.addView(selector,new LinearLayout.LayoutParams(0,-2,1.08f));
        }
        LinearLayout.LayoutParams rowParams=wrapTop(margin);parent.addView(row,rowParams);
    }

    private String fieldGlyph(String title){String key=title.toLowerCase(Locale.ROOT);if(key.contains("date")||key.contains("age"))return "◷";if(key.contains("base")||key.contains("mode"))return "↔";if(key.contains("height"))return "↕";if(key.contains("weight"))return "⚖";return "▤";}

    private EditText dateField(String description, boolean noFuture) {
        EditText field = input("Tap to choose a date", InputType.TYPE_NULL);
        field.setFocusable(false); field.setClickable(true); field.setContentDescription(description + ", tap to select");
        field.setOnClickListener(v -> chooseDate(field, noFuture, date -> { field.setError(null); field.setText(date); }));
        return field;
    }

    private interface DateSelected { void onDate(String iso); }

    private void chooseDate(EditText target, boolean noFuture, DateSelected listener) {
        Calendar initial = Calendar.getInstance();
        if (target != null && !target.getText().toString().isEmpty()) {
            try { Calendar chosen = AddedToolCalculations.parseDate(target.getText().toString()); initial.setTimeInMillis(chosen.getTimeInMillis()); }
            catch (IllegalArgumentException ignored) { }
        }
        DatePickerDialog picker = new DatePickerDialog(activity, R.style.Theme_Equalora_DatePicker, (view, year, month, day) ->
                listener.onDate(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)),
                initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), initial.get(Calendar.DAY_OF_MONTH));
        if (noFuture) picker.getDatePicker().setMaxDate(System.currentTimeMillis());
        ThemeController.showDatePicker(activity, picker);
    }

    private String todayIso() {
        Calendar today = Calendar.getInstance();
        return String.format(Locale.US, "%04d-%02d-%02d", today.get(Calendar.YEAR), today.get(Calendar.MONTH) + 1, today.get(Calendar.DAY_OF_MONTH));
    }

    private void addActionButtons(LinearLayout parent, String secondaryLabel, String primaryLabel,
                                  Runnable secondary, Runnable primary) {
        LinearLayout actions = new LinearLayout(activity); actions.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams params = wrapTop(12); parent.addView(actions, params);
        Button reset = button(secondaryLabel, false), go = button(primaryLabel, true);
        actions.addView(go, new LinearLayout.LayoutParams(-1, dp(54)));
        reset.setTextSize(13); reset.setMinHeight(dp(40)); reset.setMinimumHeight(dp(40));
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(-2, dp(40)); resetParams.gravity = Gravity.END; resetParams.topMargin = dp(4); actions.addView(reset, resetParams);
        reset.setOnClickListener(v -> secondary.run()); go.setOnClickListener(v -> primary.run());
    }

    private void addUtilityAction(LinearLayout parent, String label, Runnable action) {
        Button button = button(label, false); LinearLayout.LayoutParams params = wrapTop(8); params.height = dp(48); parent.addView(button, params);
        button.setOnClickListener(v -> action.run());
    }

    private final class ResultBox {
        final LinearLayout card;
        final TextView heading, value, details;
        String copyValue;

        ResultBox(LinearLayout parent) {
            card = AddedToolScreens.this.card(); card.setPadding(dp(16), dp(15), dp(16), dp(12));
            LinearLayout.LayoutParams params = wrapTop(12); parent.addView(card, params);
            LinearLayout top = new LinearLayout(activity); top.setGravity(Gravity.CENTER_VERTICAL); card.addView(top);
            TextView kicker = text("RESULT", 11, true, activity.getResources().getColor(R.color.colorAccent));
            kicker.setPadding(dp(8), dp(3), dp(8), dp(3));
            kicker.setBackground(shape(activity.getResources().getColor(R.color.bgBlueLight), activity.getResources().getColor(R.color.bgBlueLight), 10));
            top.addView(kicker);
            heading = text("Your result will appear here", 12, false, muted); heading.setGravity(Gravity.END);
            top.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
            value = text("—", 25, true, navy); value.setGravity(Gravity.START); value.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);
            card.addView(value, wrapTop(10));
            details = text("", 12, false, muted); details.setLineSpacing(dp(2), 1f); card.addView(details, wrapTop(5));
            Button copy = button("Copy result", false); copy.setContentDescription("Copy result to clipboard");
            LinearLayout.LayoutParams copyParams = wrapTop(8); copyParams.gravity = Gravity.END; card.addView(copy, copyParams);
            copy.setOnClickListener(v -> {
                if (copyValue == null) { Toast.makeText(activity, "Calculate a result first", Toast.LENGTH_SHORT).show(); return; }
                ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(ToolActivity.CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("CalcHive result", copyValue));
                Toast.makeText(activity, "Result copied", Toast.LENGTH_SHORT).show();
            });
        }

        void show(String title, String main, String note, String clipboard) {
            heading.setText(title); value.setText(main); details.setText(note == null ? "" : note); copyValue = clipboard;
            activity.scrollToResult(card);
        }

        void error(String message) {
            heading.setText("Incomplete or invalid input"); value.setText("Check your entries"); details.setText(message == null ? "Please review the values and try again." : message); copyValue = null;
            Toast.makeText(activity, details.getText(), Toast.LENGTH_LONG).show();
        }

        void clear() { heading.setText("Your result will appear here"); value.setText("—"); details.setText(""); copyValue = null; }
    }

    private double requiredNumber(EditText field, String message, double minimum) {
        String value = field.getText().toString().trim();
        if (value.isEmpty()) { field.setError(message); throw new IllegalArgumentException(message); }
        try {
            double parsed = Double.parseDouble(value);
            if (!Double.isFinite(parsed) || parsed < minimum) { field.setError(message); throw new IllegalArgumentException(message); }
            return parsed;
        } catch (NumberFormatException ex) { field.setError("Enter a valid number."); throw new IllegalArgumentException("Enter valid numeric values in every required field."); }
    }

    private String format(double value) { return new DecimalFormat("0.##").format(value); }

    private EditText input(String hint, int inputType) {
        EditText field = new EditText(activity); field.setHint(hint);
        boolean multiline = (inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
        field.setSingleLine(!multiline); field.setInputType(inputType);
        CalcHiveDesignSystem.styleInput(activity, field, 52);
        return field;
    }

    private Spinner spinner(String[] values) {
        Spinner selector = new Spinner(activity);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(activity, android.R.layout.simple_spinner_item, values) {
            @Override public View getView(int position, View convertView, android.view.ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                if (v instanceof TextView) {
                    TextView display=(TextView)v;display.setTextColor(navy);display.setTextSize(14);
                    display.setSingleLine(false);display.setMaxLines(3);display.setEllipsize(null);
                    display.setGravity(Gravity.CENTER_VERTICAL);
                }
                return v;
            }
            @Override public View getDropDownView(int position, View convertView, android.view.ViewGroup parent) {
                View v = super.getDropDownView(position, convertView, parent);
                if (v instanceof TextView) {
                    TextView display=(TextView)v;display.setTextColor(navy);display.setBackgroundColor(surface);
                    display.setSingleLine(false);display.setMaxLines(4);display.setEllipsize(null);
                }
                return v;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        selector.setAdapter(adapter);
        CalcHiveDesignSystem.styleSpinner(activity, selector, 50);
        return selector;
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(activity); card.setOrientation(LinearLayout.VERTICAL);
        CalcHiveDesignSystem.styleCard(activity, card, 18); return card;
    }

    private Button button(String title, boolean primary) {
        return CalcHiveDesignSystem.actionButton(activity, title, primary
                ? CalcHiveDesignSystem.ButtonStyle.PRIMARY : CalcHiveDesignSystem.ButtonStyle.SECONDARY);
    }

    private TextView text(String value, int size, boolean bold, int color) {
        return CalcHiveDesignSystem.text(activity, value, size, bold, color);
    }

    private LinearLayout.LayoutParams wrapTop(int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2); params.topMargin = dp(margin); return params;
    }

    private GradientDrawable shape(int color, int stroke, int radius) {
        return CalcHiveDesignSystem.shape(activity, color, stroke, radius);
    }

    private int numberType() { return InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED; }
    private int dp(int value) { return (int) (value * activity.getResources().getDisplayMetrics().density + .5f); }

    void restoreHistory(org.json.JSONObject record) {
        if (record == null) return;
        try {
            switch (id) {
                case "age_difference": restoreAgeDifference(record); break;
                case "working_days": restoreWorkingDays(record); break;
                case "grade": restoreGrade(record); break;
                case "radix_converter": restoreRadixConverter(record); break;
                case "ascii": restoreAscii(record); break;
                case "base64": restoreBase64(record); break;
                case "body_fat": restoreBodyFat(record); break;
                case "menstrual_cycle":
                    if (menstrualCycleScreen != null) menstrualCycleScreen.restoreHistory(record);
                    break;
            }
        } catch (Exception ignored) {}
    }

    private void restoreAgeDifference(org.json.JSONObject record) {
        org.json.JSONObject extra = record.optJSONObject("extra");
        String date1 = null, date2 = null;
        if (extra != null) {
            date1 = extra.optString("first_date", null);
            date2 = extra.optString("second_date", null);
        }
        if (date1 == null || date2 == null) {
            String input = record.optString("input", "");
            if (input.contains(" · ")) {
                String[] parts = input.split(" · ");
                if (parts.length >= 2) {
                    date1 = parts[0].trim();
                    date2 = parts[1].trim();
                }
            }
        }
        if (date1 != null && date2 != null && ageDiffFirst != null && ageDiffSecond != null) {
            ageDiffFirst.setText(date1);
            ageDiffSecond.setText(date2);
            calculateAge(ageDiffFirst, ageDiffSecond, false);
        }
    }

    private void restoreWorkingDays(org.json.JSONObject record) {
        org.json.JSONObject extra = record.optJSONObject("extra");
        String from = null, to = null;
        int weekendMode = AddedToolCalculations.WEEKENDS_BOTH;
        List<String> restoredHolidays = new ArrayList<>();
        if (extra != null) {
            from = extra.optString("start_date", null);
            to = extra.optString("end_date", null);
            weekendMode = extra.optInt("weekend_mode", AddedToolCalculations.WEEKENDS_BOTH);
            org.json.JSONArray holArr = extra.optJSONArray("holidays");
            if (holArr != null) {
                for (int i = 0; i < holArr.length(); i++) {
                    restoredHolidays.add(holArr.optString(i));
                }
            }
        }
        if (from == null || to == null) {
            String input = record.optString("input", "");
            if (input.contains(" through ")) {
                String[] parts = input.split(" through ");
                if (parts.length >= 2) {
                    from = parts[0].trim();
                    to = parts[1].trim();
                }
            }
        }
        if (from != null && to != null && workingDaysStart != null && workingDaysEnd != null) {
            workingDaysStart.setText(from);
            workingDaysEnd.setText(to);
            if (workingDaysWeekends != null) {
                for (int i = 0; i < workingDaysWeekends.getChildCount(); i++) {
                    View child = workingDaysWeekends.getChildAt(i);
                    if (child instanceof RadioButton && child.getTag() != null && ((Integer) child.getTag()) == weekendMode) {
                        workingDaysWeekends.check(child.getId());
                        break;
                    }
                }
            }
            if (workingDaysHolidays != null && workingDaysHolidayList != null) {
                workingDaysHolidays.clear();
                workingDaysHolidays.addAll(restoredHolidays);
                refreshHolidayList(workingDaysHolidayList, workingDaysHolidays);
            }
            calculateWorkingDays(workingDaysStart, workingDaysEnd, workingDaysWeekends, workingDaysHolidays, false);
        }
    }

    private void restoreGrade(org.json.JSONObject record) {
        org.json.JSONObject extra = record.optJSONObject("extra");
        if (extra == null) return;
        org.json.JSONArray rowsArr = extra.optJSONArray("rows");
        if (rowsArr != null && rowsArr.length() > 0 && gradeRowsHost != null && gradeRows != null) {
            gradeRowsHost.removeAllViews();
            gradeRows.clear();
            for (int i = 0; i < rowsArr.length(); i++) {
                org.json.JSONObject rowObj = rowsArr.optJSONObject(i);
                if (rowObj == null) continue;
                addGradeRow(gradeRowsHost, gradeRows);
                GradeRow row = gradeRows.get(gradeRows.size() - 1);
                row.subject.setText(rowObj.optString("subject", ""));
                row.obtained.setText(rowObj.optString("obtained", ""));
                row.maximum.setText(rowObj.optString("maximum", ""));
            }
        }
        org.json.JSONArray boundsArr = extra.optJSONArray("boundaries");
        if (boundsArr != null && gradeBoundaries != null) {
            for (int i = 0; i < boundsArr.length() && i < gradeBoundaries.length; i++) {
                gradeBoundaries[i].setText(boundsArr.optString(i, ""));
            }
        }
        if (gradeRows != null && !gradeRows.isEmpty() && gradeBoundaries != null) {
            calculateGrade(gradeRows, gradeBoundaries, false);
        }
    }

    private void restoreRadixConverter(org.json.JSONObject record) {
        org.json.JSONObject extra = record.optJSONObject("extra");
        String val = null;
        int srcIdx = -1, dstIdx = -1;
        if (extra != null) {
            val = extra.optString("value", null);
            srcIdx = extra.optInt("source", -1);
            dstIdx = extra.optInt("destination", -1);
        }
        if (val == null || srcIdx < 0 || dstIdx < 0) {
            String input = record.optString("input", "");
            if (input.contains(" · ")) {
                int firstDot = input.indexOf(" · ");
                val = input.substring(0, firstDot).trim();
                String srcLabel = input.substring(firstDot + 3).trim();
                for (int i = 0; i < BASE_LABELS.length; i++) {
                    if (BASE_LABELS[i].startsWith(srcLabel) || srcLabel.startsWith(BASE_LABELS[i])) {
                        srcIdx = i; break;
                    }
                }
            }
            String res = record.optString("result", "");
            for (int i = 0; i < BASE_LABELS.length; i++) {
                String basePrefix = BASE_LABELS[i].split(" ·")[0];
                if (res.startsWith(basePrefix)) {
                    dstIdx = i; break;
                }
            }
        }
        if (val != null && radixValue != null) radixValue.setText(val);
        if (srcIdx >= 0 && srcIdx < BASE_LABELS.length && radixSource != null) radixSource.setSelection(srcIdx);
        if (dstIdx >= 0 && dstIdx < BASE_LABELS.length && radixDestination != null) radixDestination.setSelection(dstIdx);
        if (radixValue != null && radixSource != null && radixDestination != null && !radixValue.getText().toString().isEmpty()) {
            calculateRadix(radixValue, radixSource, radixDestination, false);
        }
    }

    private void restoreAscii(org.json.JSONObject record) {
        org.json.JSONObject extra = record.optJSONObject("extra");
        int modeIdx = 0;
        String val = null;
        if (extra != null) {
            modeIdx = extra.optInt("mode", 0);
            val = extra.optString("value", null);
        }
        if (val == null) {
            val = record.optString("input", "");
            if (val.matches("^[0-9,\\s]+$")) {
                modeIdx = 1;
            } else {
                modeIdx = 0;
            }
        }
        if (asciiMode != null) asciiMode.setSelection(modeIdx);
        if (asciiValue != null && val != null) {
            asciiValue.setText(val);
            calculateAscii(asciiMode, asciiValue, false);
        }
    }

    private void restoreBase64(org.json.JSONObject record) {
        org.json.JSONObject extra = record.optJSONObject("extra");
        int modeIdx = 0;
        String val = null;
        if (extra != null) {
            modeIdx = extra.optInt("mode", 0);
            val = extra.optString("value", null);
        }
        if (val == null) {
            val = record.optString("input", "");
        }
        if (base64Mode != null) base64Mode.setSelection(modeIdx);
        if (base64Value != null && val != null) {
            base64Value.setText(val);
            calculateBase64(base64Mode, base64Value, false);
        }
    }

    private void restoreBodyFat(org.json.JSONObject record) {
        org.json.JSONObject extra = record.optJSONObject("extra");
        if (extra != null) {
            int sexIdx = extra.optInt("sex", 0);
            if (bodyFatSex != null) bodyFatSex.setSelection(sexIdx);
            if (bodyFatHipField != null) bodyFatHipField.setVisibility(sexIdx == 1 ? View.VISIBLE : View.GONE);
            if (bodyFatAge != null) bodyFatAge.setText(extra.optString("age", ""));
            if (bodyFatHeight != null) bodyFatHeight.setText(extra.optString("height", ""));
            if (bodyFatHeightUnits != null) bodyFatHeightUnits.setSelection(extra.optInt("height_units", 0));
            if (bodyFatWeight != null) bodyFatWeight.setText(extra.optString("weight", ""));
            if (bodyFatWeightUnits != null) bodyFatWeightUnits.setSelection(extra.optInt("weight_units", 0));
            if (bodyFatWaist != null) bodyFatWaist.setText(extra.optString("waist", ""));
            if (bodyFatNeck != null) bodyFatNeck.setText(extra.optString("neck", ""));
            if (bodyFatHip != null) bodyFatHip.setText(extra.optString("hip", ""));
            if (bodyFatCircumferenceUnits != null) bodyFatCircumferenceUnits.setSelection(extra.optInt("circumference_units", 0));
            calculateBodyFat(bodyFatSex, bodyFatAge, bodyFatHeight, bodyFatHeightUnits,
                    bodyFatWeight, bodyFatWeightUnits, bodyFatWaist, bodyFatNeck, bodyFatHip,
                    bodyFatCircumferenceUnits, false);
        } else {
            String input = record.optString("input", "");
            if (input.contains(" · ")) {
                String[] parts = input.split(" · ");
                if (bodyFatSex != null) {
                    bodyFatSex.setSelection("Female".equalsIgnoreCase(parts[0].trim()) ? 1 : 0);
                    if (bodyFatHipField != null) bodyFatHipField.setVisibility("Female".equalsIgnoreCase(parts[0].trim()) ? View.VISIBLE : View.GONE);
                }
                if (parts.length >= 2 && parts[1].startsWith("age ") && bodyFatAge != null) {
                    bodyFatAge.setText(parts[1].substring(4).trim());
                }
            }
        }
    }
}
