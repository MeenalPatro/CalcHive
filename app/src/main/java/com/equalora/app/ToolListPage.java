package com.equalora.app;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.TextViewCompat;
import java.util.List;

/** Shared All Tools/category list UI used by the main tab and secondary category routes. */
final class ToolListPage extends LinearLayout {
    private final AppCompatActivity activity;
    private final String category;
    private final boolean mainToolsTab;
    private LinearLayout list;
    private LinearLayout sortRow;
    private EditText searchInput;
    private ScrollView listScroll;
    private Spinner sortSelector;
    private String query;
    private boolean sortDescending;
    private boolean directoryMode;
    private boolean resettingSearch;
    private TextView directoryToggle;
    private View sticker;
    private final int navy, muted, blueAccent, outline, cardBg;

    ToolListPage(AppCompatActivity activity, String category, String initialQuery, boolean mainToolsTab) {
        super(activity);
        this.activity = activity;
        this.category = category == null ? "" : category;
        this.mainToolsTab = mainToolsTab;
        this.query = initialQuery == null ? "" : initialQuery;
        this.sortDescending = mainToolsTab && LocalStore.toolsSortDescending(activity);
        this.directoryMode = mainToolsTab;
        navy = getResources().getColor(R.color.textDark);
        muted = getResources().getColor(R.color.textLight);
        blueAccent = getResources().getColor(R.color.colorAccent);
        outline = getResources().getColor(R.color.outlineSoft);
        cardBg = getResources().getColor(R.color.cardSurface);
        build();
    }

    private void build() {
        setOrientation(VERTICAL);
        setBackgroundColor(getResources().getColor(R.color.bgMain));

        View brandHeader = LayoutInflater.from(activity).inflate(R.layout.header_equalora, this, false);
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(-1, -2);
        brandParams.setMargins(dp(16), dp(10), dp(16), 0);
        addView(brandHeader, brandParams);
        styleCompactHeader(brandHeader);

        if (mainToolsTab) {
            addToolsSummary();
        } else {
            LinearLayout header = new LinearLayout(activity);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.setPadding(dp(16), dp(10), dp(16), dp(6));

            TextView back = label("←", 18, true, navy);
            back.setGravity(Gravity.CENTER);
            back.setBackground(shape(cardBg, outline, 19));
            back.setElevation(dp(1));
            back.setContentDescription("Back");
            header.addView(back, new LinearLayout.LayoutParams(dp(38), dp(38)));
            back.setOnClickListener(v -> {
                activity.finish();
                activity.overridePendingTransition(0, 0);
            });

            ImageView icon = new ImageView(activity);
            if (!category.isEmpty()) {
                icon.setImageResource(ToolIcons.drawable("", category));
                icon.setColorFilter(ToolIcons.tint(activity, category));
                icon.setPadding(dp(9), dp(9), dp(9), dp(9));
                icon.setBackground(shape(ToolCategoryTheme.iconSurface(activity, category), outline, 12));
            } else {
                icon.setImageResource(R.drawable.ic_calchive_logo);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            }
            icon.setContentDescription(category.isEmpty() ? activity.getString(R.string.app_name) : category);
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(38), dp(38));
            iconParams.setMargins(dp(10), 0, 0, 0);
            header.addView(icon, iconParams);

            LinearLayout titleBlock = new LinearLayout(activity);
            titleBlock.setOrientation(VERTICAL);
            titleBlock.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, -2, 1);
            titleParams.setMargins(dp(10), 0, dp(8), 0);
            header.addView(titleBlock, titleParams);

            String headingText = category.isEmpty() ? "All Tools" : category;
            TextView title = label(headingText, 17, true, navy);
            title.setMaxLines(2);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(title, 13, 17, 1, TypedValue.COMPLEX_UNIT_SP);
            titleBlock.addView(title);

            if (!category.isEmpty()) {
                TextView subtitle = label(ToolCatalog.category(category).size() + " tools · CalcHive", 11, false, muted);
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
                sp.topMargin = dp(1);
                titleBlock.addView(subtitle, sp);
            }

            addView(header);
        }

        EditText search = new EditText(activity);
        searchInput = search;
        search.setSingleLine(true);
        search.setSaveEnabled(false);
        search.setTextColor(navy);
        search.setHintTextColor(getResources().getColor(R.color.inputHint));
        search.setTextSize(14);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setHint("Search calculators and converters...");
        search.setText(query);
        search.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_search, 0, 0, 0);
        search.setCompoundDrawablePadding(dp(10));
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setPadding(dp(16), dp(10), dp(16), dp(10));
        search.setIncludeFontPadding(true);
        search.setBackground(shape(getResources().getColor(R.color.searchSurface), outline, 26));
        search.setElevation(dp(1));
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
        search.setMinHeight(dp(48));
        search.setMinimumHeight(dp(48));
        ep.setMargins(dp(16), dp(mainToolsTab ? 10 : 6), dp(16), dp(4));
        addView(search, ep);

        if (mainToolsTab) addSortPicker();

        ScrollView sc = new ScrollView(activity);
        listScroll = sc;
        sc.setFillViewport(true);
        sc.setScrollBarStyle(SCROLLBARS_INSIDE_OVERLAY);
        addView(sc, new LinearLayout.LayoutParams(-1, 0, 1));
        list = new LinearLayout(activity);
        list.setOrientation(VERTICAL);
        list.setPadding(dp(16), dp(4), dp(16), dp(14));
        sc.addView(list);

        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString();
                if (!resettingSearch) fill(query);
            }
            public void afterTextChanged(Editable e) {}
        });
        search.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH) {
                InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
                search.clearFocus();
                return true;
            }
            return false;
        });
        if (directoryToggle != null) {
            directoryToggle.setOnClickListener(v -> {
                directoryMode = !directoryMode;
                directoryToggle.setText(directoryMode ? "Directory" : "Categories");
                fill(query);
            });
        }
        fill(query);
    }

    private void styleCompactHeader(View header) {
        TextView brandName = header.findViewById(R.id.home_brand_name);
        if (brandName != null) {
            String name = activity.getString(R.string.app_name);
            SpannableString brand = new SpannableString(name);
            int split = name.indexOf("Hive");
            if (split >= 0) {
                brand.setSpan(new ForegroundColorSpan(getResources().getColor(R.color.accentPeach)), split, name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            brandName.setText(brand);
            brandName.setContentDescription(name);
        }
        ThemeController.bindToggle(activity, header.findViewById(R.id.header_theme_pill), header.findViewById(R.id.header_theme));
    }

    private void addToolsSummary() {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(10), dp(16), dp(2));
        LinearLayout words = new LinearLayout(activity);
        words.setOrientation(VERTICAL);
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        words.addView(label("All Tools", 22, true, navy));

        directoryToggle = label("Directory", 12, true, blueAccent);
        directoryToggle.setGravity(Gravity.CENTER);
        directoryToggle.setPadding(dp(14), dp(6), dp(14), dp(6));
        directoryToggle.setBackground(shape(getResources().getColor(R.color.bgBlueLight), getResources().getColor(R.color.bgBlueLight), 16));
        directoryToggle.setContentDescription("Open tool directory");
        row.addView(directoryToggle, new LinearLayout.LayoutParams(-2, dp(32)));
        addView(row);
    }

    private void addSortPicker() {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        sortRow = row;
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
        row.setMinimumHeight(dp(38));
        rowParams.setMargins(dp(16), dp(4), dp(16), 0);
        addView(row, rowParams);
        row.setVisibility(View.GONE);
        TextView caption = label("Sort By", 13, true, navy);
        row.addView(caption, new LinearLayout.LayoutParams(0, -2, 1));
        Spinner selector = new Spinner(activity);
        sortSelector = selector;
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(activity, android.R.layout.simple_spinner_item, new String[]{"A–Z", "Z–A"}) {
            @Override
            public View getView(int position, View convertView, android.view.ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                if (v instanceof TextView) {
                    ((TextView) v).setTextColor(navy);
                    ((TextView) v).setTextSize(13);
                }
                return v;
            }

            @Override
            public View getDropDownView(int position, View convertView, android.view.ViewGroup parent) {
                View v = super.getDropDownView(position, convertView, parent);
                if (v instanceof TextView) {
                    ((TextView) v).setTextColor(navy);
                    ((TextView) v).setBackgroundColor(cardBg);
                }
                return v;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        selector.setAdapter(adapter);
        selector.setSelection(sortDescending ? 1 : 0);
        selector.setBackground(shape(cardBg, outline, 16));
        selector.setMinimumHeight(dp(38));
        selector.setPadding(dp(10), dp(2), dp(10), dp(2));
        selector.setContentDescription("Sort tools A to Z or Z to A");
        row.addView(selector, new LinearLayout.LayoutParams(dp(108), dp(38)));
        selector.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long itemId) {
                boolean descending = position == 1;
                if (sortDescending == descending) return;
                sortDescending = descending;
                LocalStore.toolsSortDescending(activity, descending);
                if (list != null) fill(query);
            }
        });
    }

    private void fill(String rawQuery) {
        list.removeAllViews();
        String q = rawQuery == null ? "" : rawQuery.trim();
        if (mainToolsTab && category.isEmpty() && directoryMode && q.isEmpty()) {
            if (sortRow != null) sortRow.setVisibility(View.GONE);
            addCategoryHeading("Categories", "", blueAccent);
            for (String name : ToolCatalog.categories()) addCategoryCard(name);
            return;
        }
        if (sortRow != null) sortRow.setVisibility(View.VISIBLE);
        if (!category.isEmpty() && q.isEmpty()) {
            addCategoryHeading("Calculators & Tools", "", ToolCategoryTheme.accent(activity, category));
        }
        List<ToolCatalog.Tool> tools = category.isEmpty() ? ToolCatalog.all(sortDescending) : ToolCatalog.category(category);
        int shown = 0;
        String lastCategory = null;
        for (ToolCatalog.Tool tool : tools) {
            if (!q.isEmpty()) {
                boolean matches = category.isEmpty() ? ToolCatalog.matches(tool, q) : ToolCatalog.matchesCategoryTool(tool, q);
                if (!matches) continue;
            }
            if (category.isEmpty() && !tool.category.equals(lastCategory)) {
                lastCategory = tool.category;
                addCategoryHeading(lastCategory, "", ToolCategoryTheme.accent(activity, lastCategory));
            }
            addToolRow(tool);
            shown++;
        }
        if (shown == 0) {
            TextView message = label(q.isEmpty() ? "No tools are available in this category." : "No tools match “" + q + "”.", 14, false, muted);
            message.setGravity(Gravity.CENTER);
            message.setPadding(dp(18), dp(30), dp(18), dp(30));
            list.addView(message, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    String query() { return query; }
    View sticker() { return sticker; }

    int listScrollY() { return listScroll == null ? 0 : listScroll.getScrollY(); }

    boolean isDirectoryMode() { return directoryMode; }

    /** Restores transient list state after the activity is recreated for a theme change. */
    void restoreState(String savedQuery, boolean savedDirectoryMode, int savedScrollY) {
        query = savedQuery == null ? "" : savedQuery;
        if (mainToolsTab) directoryMode = savedDirectoryMode;
        if (directoryToggle != null) directoryToggle.setText(directoryMode ? "Directory" : "Categories");
        if (searchInput != null && !query.contentEquals(searchInput.getText())) {
            resettingSearch = true;
            try {
                searchInput.setText(query);
            } finally {
                resettingSearch = false;
            }
        }
        fill(query);
        if (listScroll != null) listScroll.post(() -> listScroll.scrollTo(0, Math.max(0, savedScrollY)));
    }

    private void addCategoryHeading(String titleText, String rightHint, int accentColor) {
        LinearLayout heading = new LinearLayout(activity);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        View bar = new View(activity);
        bar.setBackground(shape(accentColor, accentColor, 4));
        heading.addView(bar, new LinearLayout.LayoutParams(dp(4), dp(16)));
        TextView title = label(titleText, 15, true, navy);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(title, 13, 15, 1, TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, -2, 1);
        titleParams.leftMargin = dp(8);
        heading.addView(title, titleParams);
        if (!rightHint.isEmpty()) {
            heading.addView(label(rightHint, 12, false, accentColor));
        }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(8), 0, dp(4));
        list.addView(heading, p);
    }

    private void addCategoryCard(String name) {
        List<ToolCatalog.Tool> tools = ToolCatalog.category(name);
        LinearLayout card = new LinearLayout(activity);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setBackground(shape(cardBg, outline, 16));
        card.setElevation(dp(1));
        card.setMinimumHeight(dp(64));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.setMargins(0, dp(4), 0, dp(4));
        list.addView(card, cp);

        ImageView icon = new ImageView(activity);
        icon.setImageResource(ToolIcons.drawable("", name));
        icon.setColorFilter(ToolIcons.tint(activity, name));
        icon.setPadding(dp(10), dp(10), dp(10), dp(10));
        icon.setBackground(shape(ToolCategoryTheme.iconSurface(activity, name), outline, 12));
        card.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout words = new LinearLayout(activity);
        words.setOrientation(VERTICAL);
        words.setPadding(dp(12), 0, dp(6), 0);
        card.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        TextView title = label(name, 14, true, navy);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(title, 12, 14, 1, TypedValue.COMPLEX_UNIT_SP);
        words.addView(title);

        TextView description = label(categorySummary(name), 11, false, muted);
        description.setMaxLines(1);
        description.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams dpParams = new LinearLayout.LayoutParams(-1, -2);
        dpParams.topMargin = dp(2);
        words.addView(description, dpParams);

        TextView count = label(String.valueOf(tools.size()), 12, true, muted);
        count.setGravity(Gravity.CENTER);
        count.setPadding(dp(4), 0, dp(4), 0);
        card.addView(count, new LinearLayout.LayoutParams(-2, dp(24)));

        TextView arrow = label("›", 19, false, muted);
        arrow.setGravity(Gravity.CENTER);
        card.addView(arrow, new LinearLayout.LayoutParams(dp(16), dp(28)));

        card.setContentDescription(name + ", " + tools.size() + " tools, open");
        card.setOnClickListener(v -> {
            if (mainToolsTab) activity.startActivity(new Intent(activity, ToolListActivity.class).putExtra("category", name));
            else activity.finish();
        });
    }

    private String categorySummary(String name) {
        switch (name) {
            case "Basic & Scientific": return "Simple, Scientific, Percentage, Fraction";
            case "Education & Mathematics": return "GPA, Algebra, Geometry, Statistics";
            case "Health & Fitness": return "BMI, BMR, Calories, Body Fat";
            case "Finance & Money": return "Loan EMI, Compound Interest, Tax, Tip";
            case "Unit & Everyday Converters": return "Length, Weight, Temp, Speed, Volume";
            case "Date & Time": return "Age, Date Difference, World Clock";
            case "Utilities & Technology": return "Base Converter, Data Size, Ohm’s Law";
            default: return "Bill Split, Group Trip Settlement";
        }
    }

    private void addToolRow(ToolCatalog.Tool tool) {
        LinearLayout card = new LinearLayout(activity);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setBackground(shape(cardBg, outline, 16));
        card.setElevation(dp(1));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = dp(7);
        list.addView(card, cp);
        card.setMinimumHeight(dp(64));

        ImageView icon = new ImageView(activity);
        icon.setImageResource(ToolIcons.drawable(tool.id, tool.category));
        icon.setImageTintList(android.content.res.ColorStateList.valueOf(ToolCategoryTheme.accent(activity, tool.category)));
        icon.setPadding(dp(10), dp(10), dp(10), dp(10));
        icon.setBackground(shape(ToolCategoryTheme.iconSurface(activity, tool.category), outline, 12));
        card.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout words = new LinearLayout(activity);
        words.setOrientation(VERTICAL);
        words.setPadding(dp(12), 0, dp(6), 0);
        card.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        TextView toolTitle = label(tool.name, 14, true, navy);
        toolTitle.setMaxLines(2);
        toolTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(toolTitle, 12, 14, 1, TypedValue.COMPLEX_UNIT_SP);
        words.addView(toolTitle);

        TextView subtitle = label(tool.category, 11, false, muted);
        subtitle.setMaxLines(1);
        subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams subP = new LinearLayout.LayoutParams(-1, -2);
        subP.topMargin = dp(2);
        words.addView(subtitle, subP);

        card.addView(label("›", 20, false, muted));
        card.setContentDescription(tool.name + ", " + tool.category + ", open");
        card.setOnClickListener(v -> open(tool.id));
    }

    private void open(String id) {
        activity.startActivity(new Intent(activity, id.equals("shared_expenses") ? SharedExpensesActivity.class : ToolActivity.class).putExtra("tool_id", id));
        activity.overridePendingTransition(0, 0);
    }

    private TextView label(String text, int size, boolean bold, int color) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density + .5f); }
}
