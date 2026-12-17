package com.equalora.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.TouchDelegate;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private static final String[] MAIN_TABS = {"Home", "Tools", "History", "Favourites", "Settings"};
    private int screen = R.layout.activity_main;
    private String historyFilter = "All", favoriteFilter = "All", historyQuery = "", favoriteQuery = "", homeQuery = "";
    private String toolsQuery = "";
    private String currentTab = "Home";
    private FrameLayout pageContainer;
    private final Map<String, View> pages = new HashMap<>();
    private final Map<String, Integer> restoredScrollY = new HashMap<>();
    private final ArrayList<String> tabBackStack = new ArrayList<>();
    private boolean routeHost, toolsDirectoryMode = true;
    private int favouritesRevisionRendered = -1;
    private int historyRevisionRendered = -1, historyFavouritesRevisionRendered = -1;
    private LinearLayout historyEntries;
    private volatile HistorySnapshot historySnapshot;
    private boolean historyLoading, historyRefreshPending;
    private int historyRequestGeneration, historyRenderGeneration;
    private String historyQueryRendered, historyFilterRendered;
    private final ExecutorService historyExecutor = Executors.newSingleThreadExecutor();
    private int navy, blueAccent, muted, surface;

    private static final class HistoryItem {
        final String id, name, category, input, expression, result, entryId, timeText, todayTimeText;
        final JSONObject rawJson;
        final long timestamp;

        HistoryItem(JSONObject json) {
            rawJson = json;
            id = json.optString("id");
            name = json.optString("name", json.optString("title"));
            category = json.optString("category");
            input = json.optString("input");
            expression = json.optString("expression");
            result = json.optString("result");
            entryId = json.optString("entry_id");
            timestamp = json.optLong("time");
            timeText = LocalStore.time(timestamp);
            todayTimeText = new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date(timestamp));
        }
    }

    private static final class HistorySnapshot {
        final List<HistoryItem> items;
        final Set<String> favourites;
        final int historyRevision, favouritesRevision;

        HistorySnapshot(List<HistoryItem> items, Set<String> favourites, int historyRevision, int favouritesRevision) {
            this.items = items;
            this.favourites = favourites;
            this.historyRevision = historyRevision;
            this.favouritesRevision = favouritesRevision;
        }
    }

    private static final class HomeEditOption {
        final String id;
        final LinearLayout row;
        final CheckBox selected;
        HomeEditOption(String id, LinearLayout row, CheckBox selected) {
            this.id = id;
            this.row = row;
            this.selected = selected;
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        applyTheme();
        if (b != null) {
            currentTab = b.getString("current_tab", "Home");
            historyFilter = b.getString("history_filter", "All");
            favoriteFilter = b.getString("favorite_filter", "All");
            historyQuery = b.getString("history_query", "");
            favoriteQuery = b.getString("favorite_query", "");
            homeQuery = b.getString("home_query", "");
            toolsQuery = b.getString("tools_query_state", "");
            toolsDirectoryMode = b.getBoolean("tools_directory_mode", true);
            routeHost = b.getBoolean("route_host", false);
            ArrayList<String> savedBackStack = b.getStringArrayList("tab_back_stack");
            if (savedBackStack != null) tabBackStack.addAll(savedBackStack);
            for (String tab : MAIN_TABS) restoredScrollY.put(tab, b.getInt("scroll_" + tab, 0));
        } else if (getIntent().hasExtra("destination")) {
            currentTab = normalizeTab(getIntent().getStringExtra("destination"));
            routeHost = true;
        }
        setContentView(R.layout.activity_main_shell);
        pageContainer = findViewById(R.id.main_page_container);
        WindowLayout.apply(this);
        historySnapshot = readHistorySnapshot();
        showTabInternal(currentTab, false);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBackNavigation();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshCurrentTabIfStale();
    }

    @Override
    protected void onDestroy() {
        historyRequestGeneration++;
        historyRenderGeneration++;
        historyExecutor.shutdownNow();
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        out.putString("current_tab", currentTab);
        out.putInt("screen", screen);
        out.putString("history_filter", historyFilter);
        out.putString("favorite_filter", favoriteFilter);
        out.putString("history_query", historyQuery);
        out.putString("favorite_query", favoriteQuery);
        out.putString("home_query", homeQuery);
        out.putBoolean("route_host", routeHost);
        out.putStringArrayList("tab_back_stack", new ArrayList<>(tabBackStack));
        View tools = pages.get("Tools");
        if (tools instanceof ToolListPage) {
            ToolListPage toolList = (ToolListPage) tools;
            toolsQuery = toolList.query();
            toolsDirectoryMode = toolList.isDirectoryMode();
        }
        out.putString("tools_query_state", toolsQuery);
        out.putBoolean("tools_directory_mode", toolsDirectoryMode);
        for (String tab : MAIN_TABS) {
            View page = pages.get(tab);
            int scrollY = restoredScrollY.getOrDefault(tab, 0);
            if (page instanceof ToolListPage) {
                scrollY = ((ToolListPage) page).listScrollY();
            } else if (page != null) {
                ScrollView scroll = findScrollView(page);
                if (scroll != null) scrollY = scroll.getScrollY();
            }
            out.putInt("scroll_" + tab, scrollY);
        }
        super.onSaveInstanceState(out);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (i.hasExtra("destination")) {
            String destination = normalizeTab(i.getStringExtra("destination"));
            showTab(destination);
            routeHost = true;
        }
    }

    private void applyTheme() { ThemeController.apply(this); }

    private String normalizeTab(String value) {
        if ("History".equalsIgnoreCase(value)) return "History";
        if ("Tools".equalsIgnoreCase(value)) return "Tools";
        if ("Favourites".equalsIgnoreCase(value)) return "Favourites";
        if ("Settings".equalsIgnoreCase(value) || "More".equalsIgnoreCase(value)) return "Settings";
        return "Home";
    }

    private int screenForTab(String tab) {
        if ("History".equals(tab)) return R.layout.screen_history;
        if ("Favourites".equals(tab)) return R.layout.screen_favourites;
        if ("Settings".equals(tab)) return R.layout.screen_more;
        if ("Tools".equals(tab)) return 0;
        return R.layout.activity_main;
    }

    private String tabForScreen(int layout) {
        if (layout == R.layout.screen_history) return "History";
        if (layout == R.layout.screen_favourites) return "Favourites";
        if (layout == R.layout.screen_more) return "Settings";
        return "Home";
    }

    private void showScreen(int layout) { showTab(tabForScreen(layout)); }

    void showTab(String destination) {
        showTabInternal(destination, true);
    }

    private void showTabInternal(String destination, boolean recordPrevious) {
        String next = normalizeTab(destination);
        if (next.equals(currentTab) && pages.containsKey(next)) {
            refreshCurrentTabIfStale();
            BottomNav.bind(this, currentTab);
            return;
        }
        View focused = getCurrentFocus();
        if (focused != null) hideKeyboard(focused);
        if (recordPrevious && !next.equals(currentTab)) tabBackStack.add(currentTab);
        currentTab = next;
        screen = screenForTab(currentTab);
        navy = getResources().getColor(R.color.textDark);
        muted = getResources().getColor(R.color.textLight);
        blueAccent = getResources().getColor(R.color.colorAccent);
        surface = getResources().getColor(R.color.cardSurface);
        View page = pages.get(currentTab);
        if (page == null) {
            if ("Tools".equals(currentTab)) {
                ToolListPage toolPage = new ToolListPage(this, "", toolsQuery, true);
                toolPage.restoreState(toolsQuery, toolsDirectoryMode, restoredScrollY.getOrDefault("Tools", 0));
                page = toolPage;
            }
            else page = getLayoutInflater().inflate(screen, pageContainer, false);
            pages.put(currentTab, page);
            pageContainer.addView(page, new FrameLayout.LayoutParams(-1, -1));
            setupHeader(page);
            if ("Home".equals(currentTab)) setupHome();
            else if ("History".equals(currentTab)) setupHistory();
            else if ("Favourites".equals(currentTab)) setupFavourites();
            else if ("Settings".equals(currentTab)) setupSettings();
            if (!(page instanceof ToolListPage)) restoreScrollPosition(currentTab, page);
        }
        for (int i = 0; i < pageContainer.getChildCount(); i++) {
            pageContainer.getChildAt(i).setVisibility(pageContainer.getChildAt(i) == page ? View.VISIBLE : View.GONE);
        }
        refreshCurrentTabIfStale();
        BottomNav.bind(this, currentTab);
    }

    private void restoreScrollPosition(String tab, View page) {
        int y = restoredScrollY.getOrDefault(tab, 0);
        if (y <= 0) return;
        page.post(() -> {
            ScrollView scroll = findScrollView(page);
            if (scroll != null) scroll.scrollTo(0, y);
        });
    }

    private ScrollView findScrollView(View view) {
        if (view instanceof ScrollView) return (ScrollView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                ScrollView found = findScrollView(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private void handleBackNavigation() {
        if (!tabBackStack.isEmpty()) {
            String previous = tabBackStack.remove(tabBackStack.size() - 1);
            showTabInternal(previous, false);
            return;
        }
        if (routeHost) {
            finish();
        } else if (!"Home".equals(currentTab)) {
            showTabInternal("Home", false);
        } else {
            finish();
        }
    }

    private void refreshCurrentTabIfStale() {
        if ("History".equals(currentTab)) {
            int curHistRev = LocalStore.historyRevision(this);
            int curFavRev = LocalStore.favouritesRevision(this);
            if (historySnapshot == null || historySnapshot.historyRevision != curHistRev || historySnapshot.favouritesRevision != curFavRev) {
                historySnapshot = readHistorySnapshot();
                renderHistoryFromSnapshot();
            } else if (historyRevisionRendered != curHistRev || historyFavouritesRevisionRendered != curFavRev
                    || !historyQuery.equals(historyQueryRendered) || !historyFilter.equals(historyFilterRendered)
                    || (historyEntries != null && historyEntries.getChildCount() == 0 && !historySnapshot.items.isEmpty())) {
                renderHistoryFromSnapshot();
            }
        } else if ("Favourites".equals(currentTab) && favouritesRevisionRendered != LocalStore.favouritesRevision(this)) {
            LinearLayout grid = findViewById(R.id.favorites_grid);
            if (grid != null) fillFavorites(grid);
        }
    }

    private void setupHeader(View page) {
        TextView brandName = page.findViewById(R.id.home_brand_name);
        if (brandName != null) {
            String name = getString(R.string.app_name);
            SpannableString brand = new SpannableString(name);
            int split = name.indexOf("Hive");
            if (split >= 0) {
                brand.setSpan(new ForegroundColorSpan(getResources().getColor(R.color.accentPeach)), split, name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            brandName.setText(brand);
            brandName.setContentDescription(name);
        }
        ThemeController.bindToggle(this, page.findViewById(R.id.header_theme_pill), page.findViewById(R.id.header_theme));
    }

    void navigateBackFromHeader() {
        handleBackNavigation();
    }

    private void hideKeyboard(View view) {
        if (view != null) {
            android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            view.clearFocus();
        }
    }

    private void setupHome() {
        RecyclerView quick = findViewById(R.id.rvQuickAccess), cats = findViewById(R.id.rvExploreCategories);
        TextView heroTitle = findViewById(R.id.home_hero_title);
        if (heroTitle != null) {
            String title = "Calculator Hub";
            SpannableString styled = new SpannableString(title);
            int hubIndex = title.indexOf("Hub");
            if (hubIndex >= 0) {
                styled.setSpan(new ForegroundColorSpan(getResources().getColor(R.color.colorAccent)), hubIndex, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            heroTitle.setText(styled);
        }
        refreshHomeSections();
        View hero = findViewById(R.id.home_explore_tools);
        if (hero != null) hero.setOnClickListener(v -> showTab("Tools"));
        View quickEdit = findViewById(R.id.home_quick_edit);
        if (quickEdit != null) quickEdit.setOnClickListener(v -> showHomeSectionEditor(true));
        View categoriesEdit = findViewById(R.id.home_categories_edit);
        if (categoriesEdit != null) categoriesEdit.setOnClickListener(v -> showHomeSectionEditor(false));
        View allTools = findViewById(R.id.home_quick_see_all);
        if (allTools != null) allTools.setOnClickListener(v -> showTab("Tools"));
        View allCategories = findViewById(R.id.home_categories_see_all);
        if (allCategories != null) allCategories.setOnClickListener(v -> showTab("Tools"));
        EditText search = findViewById(R.id.home_search);
        LinearLayout results = findViewById(R.id.home_search_results);
        if (search != null) {
            search.setSaveEnabled(false);
            search.setText(homeQuery);
            search.setOnEditorActionListener((v, a, e) -> {
                if (a == EditorInfo.IME_ACTION_SEARCH) {
                    hideKeyboard(search);
                    openSearch(search.getText().toString());
                    return true;
                }
                return false;
            });
            search.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
                public void onTextChanged(CharSequence s, int st, int before, int count) {
                    homeQuery = s.toString();
                    if (results != null) fillSearchResults(results, homeQuery);
                }
                public void afterTextChanged(Editable e) {}
            });
            if (results != null) fillSearchResults(results, homeQuery);
        }
    }

    private void refreshHomeSections() {
        RecyclerView quick = findViewById(R.id.rvQuickAccess), cats = findViewById(R.id.rvExploreCategories);
        if (quick != null) {
            List<String> ids = LocalStore.homeQuickAccess(this);
            List<ToolModel> tools = new ArrayList<>();
            for (String id : ids) {
                ToolCatalog.Tool tool = ToolCatalog.find(id);
                tools.add(new ToolModel(tool.name, ToolIcons.drawable(tool.id, tool.category), tool.category));
            }
            quick.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
            quick.setNestedScrollingEnabled(false);
            quick.setHasFixedSize(false);
            quick.setAdapter(new QuickAccessAdapter(this, tools, position -> {
                if (position >= 0 && position < ids.size()) openTool(ids.get(position));
            }));
        }
        if (cats != null) {
            List<CategoryModel> data = featuredCategoryModels();
            int categoryColumns = getResources().getConfiguration().screenWidthDp < 340
                    || getResources().getConfiguration().fontScale > 1.25f ? 1 : 2;
            cats.setLayoutManager(new GridLayoutManager(this, categoryColumns));
            cats.setNestedScrollingEnabled(false);
            cats.setHasFixedSize(false);
            cats.setItemViewCacheSize(data.size());
            CategoryAdapter adapter = new CategoryAdapter(this, data, this::openCategory);
            cats.setAdapter(adapter);
            cats.post(() -> setHomeCategoryContentHeight(cats, adapter, categoryColumns));
        }
    }

    private void setHomeCategoryContentHeight(RecyclerView categories, CategoryAdapter adapter, int columns) {
        if (categories.getAdapter() != adapter || categories.getWidth() <= 0 || columns <= 0) return;
        int contentWidth = categories.getWidth() - categories.getPaddingLeft() - categories.getPaddingRight();
        int cellWidth = Math.max(1, contentWidth / columns);
        int totalHeight = categories.getPaddingTop() + categories.getPaddingBottom();
        for (int first = 0; first < adapter.getItemCount(); first += columns) {
            int rowHeight = 0;
            int rowEnd = Math.min(first + columns, adapter.getItemCount());
            for (int position = first; position < rowEnd; position++) {
                CategoryAdapter.ViewHolder holder = adapter.onCreateViewHolder(categories, adapter.getItemViewType(position));
                adapter.onBindViewHolder(holder, position);
                View item = holder.itemView;
                ViewGroup.LayoutParams params = item.getLayoutParams();
                int left = 0, top = 0, right = 0, bottom = 0;
                if (params instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) params;
                    left = margins.leftMargin;
                    top = margins.topMargin;
                    right = margins.rightMargin;
                    bottom = margins.bottomMargin;
                }
                int itemWidth = Math.max(1, cellWidth - left - right);
                item.measure(View.MeasureSpec.makeMeasureSpec(itemWidth, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                rowHeight = Math.max(rowHeight, item.getMeasuredHeight() + top + bottom);
            }
            totalHeight += rowHeight;
        }
        ViewGroup.LayoutParams params = categories.getLayoutParams();
        if (params != null && params.height != totalHeight) {
            params.height = totalHeight;
            categories.setLayoutParams(params);
        }
    }

    private List<CategoryModel> featuredCategoryModels() {
        List<CategoryModel> out = new ArrayList<>();
        for (String category : LocalStore.homeCategories(this)) {
            out.add(new CategoryModel(category, ToolCatalog.category(category).size() + " tools", ToolIcons.drawable("", category), ToolCategoryTheme.surfaceRes(category)));
        }
        return out;
    }

    private void showHomeSectionEditor(boolean toolsSection) {
        List<String> all = new ArrayList<>();
        List<String> selected = toolsSection ? LocalStore.homeQuickAccess(this) : LocalStore.homeCategories(this);
        if (toolsSection) {
            for (ToolCatalog.Tool tool : ToolCatalog.all()) all.add(tool.id);
        } else {
            all.addAll(ToolCatalog.categories());
        }
        List<HomeEditOption> options = new ArrayList<>();
        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        for (String id : all) {
            String label;
            String subtitle = "";
            if (toolsSection) {
                ToolCatalog.Tool tool = ToolCatalog.find(id);
                label = tool.name;
                subtitle = tool.category;
            } else {
                label = id;
            }
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(54));
            row.setPadding(dp(2), dp(3), dp(2), dp(3));

            CheckBox check = new CheckBox(this);
            check.setChecked(selected.contains(id));
            check.setContentDescription("Show " + label + " on Home");
            row.addView(check, new LinearLayout.LayoutParams(dp(42), dp(48)));

            LinearLayout labels = new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);
            labels.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams labelsParams = new LinearLayout.LayoutParams(0, -2, 1);
            labelsParams.leftMargin = dp(4);
            row.addView(labels, labelsParams);
            TextView title = label(label, 13, true, navy);
            title.setMaxLines(2);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            labels.addView(title);
            if (!subtitle.isEmpty()) {
                TextView detail = label(subtitle, 11, false, muted);
                detail.setMaxLines(1);
                detail.setEllipsize(android.text.TextUtils.TruncateAt.END);
                labels.addView(detail);
            }

            TextView up = label("↑", 17, true, blueAccent);
            up.setGravity(Gravity.CENTER);
            up.setContentDescription("Move " + label + " up");
            row.addView(up, new LinearLayout.LayoutParams(dp(38), dp(42)));
            TextView down = label("↓", 17, true, blueAccent);
            down.setGravity(Gravity.CENTER);
            down.setContentDescription("Move " + label + " down");
            row.addView(down, new LinearLayout.LayoutParams(dp(38), dp(42)));

            labels.setOnClickListener(v -> check.setChecked(!check.isChecked()));
            item.addView(row);
            View divider = new View(this);
            divider.setBackgroundColor(nightStroke());
            item.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
            rows.addView(item);
            HomeEditOption option = new HomeEditOption(id, item, check);
            options.add(option);
            up.setOnClickListener(v -> moveHomeOption(options, rows, option, -1));
            down.setOnClickListener(v -> moveHomeOption(options, rows, option, 1));
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(18), dp(4), dp(18), dp(4));
        scroll.addView(rows, new ScrollView.LayoutParams(-1, -2));
        int maxHeight = dp(Math.min(460, Math.max(280, getResources().getConfiguration().screenHeightDp * 55 / 100)));
        scroll.setLayoutParams(new ViewGroup.LayoutParams(-1, maxHeight));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(toolsSection ? "Edit Quick Access" : "Edit Explore Categories")
                .setView(scroll)
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Restore defaults", null)
                .setPositiveButton("Save", null)
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                List<String> ordered = new ArrayList<>();
                for (HomeEditOption option : options) if (option.selected.isChecked()) ordered.add(option.id);
                if (toolsSection) LocalStore.saveHomeQuickAccess(this, ordered);
                else LocalStore.saveHomeCategories(this, ordered);
                refreshHomeSections();
                dialog.dismiss();
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                if (toolsSection) LocalStore.restoreDefaultHomeQuickAccess(this);
                else LocalStore.restoreDefaultHomeCategories(this);
                refreshHomeSections();
                dialog.dismiss();
            });
        });
        dialog.show();
    }

    private void moveHomeOption(List<HomeEditOption> options, LinearLayout rows, HomeEditOption option, int direction) {
        int from = options.indexOf(option);
        int to = from + direction;
        if (from < 0 || to < 0 || to >= options.size()) return;
        options.remove(from);
        options.add(to, option);
        rows.removeView(option.row);
        rows.addView(option.row, to);
    }

    private void openCategory(String category) {
        Intent intent = new Intent(this, ToolListActivity.class).putExtra("category", category);
        startActivity(intent);
    }

    private void openSearch(String query) {
        Intent intent = new Intent(this, ToolListActivity.class).putExtra("query", query == null ? "" : query);
        startActivity(intent);
    }

    private void openTool(String id) {
        Class<?> target = id.equals("shared_expenses") ? SharedExpensesActivity.class : ToolActivity.class;
        startActivity(new Intent(this, target).putExtra("tool_id", id));
    }

    private void fillSearchResults(LinearLayout host, String q) {
        host.removeAllViews();
        if (q.trim().isEmpty()) {
            host.setVisibility(View.GONE);
            return;
        }
        host.setVisibility(View.VISIBLE);
        List<ToolCatalog.Tool> matches = ToolCatalog.search(q);
        if (matches.isEmpty()) {
            TextView no = label("No tools match “" + q.trim() + "”.", 13, false, muted);
            no.setGravity(Gravity.CENTER);
            no.setPadding(dp(12), dp(18), dp(12), dp(18));
            host.addView(no, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        for (ToolCatalog.Tool t : matches) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            row.setBackground(round(surface, nightStroke(), 14));
            row.setElevation(dp(1));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.topMargin = dp(6);
            host.addView(row, p);
            ImageView icon = new ImageView(this);
            icon.setImageResource(ToolIcons.drawable(t.id, t.category));
            icon.setColorFilter(ToolIcons.tint(this, t.category));
            icon.setPadding(dp(8), dp(8), dp(8), dp(8));
            icon.setBackground(round(ToolCategoryTheme.iconSurface(this, t.category), nightStroke(), 11));
            row.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));
            LinearLayout names = new LinearLayout(this);
            names.setOrientation(LinearLayout.VERTICAL);
            names.setPadding(dp(10), 0, dp(6), 0);
            row.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
            names.addView(label(t.name, 14, true, navy));
            TextView cat = label(t.category, 11, false, ToolCategoryTheme.accent(this, t.category));
            LinearLayout.LayoutParams catParams = new LinearLayout.LayoutParams(-1, -2);
            catParams.topMargin = dp(2);
            names.addView(cat, catParams);
            row.addView(label("›", 20, false, muted));
            row.setOnClickListener(v -> {
                hideKeyboard(findViewById(R.id.home_search));
                openTool(t.id);
            });
        }
    }

    private void setupHistory() {
        View page = pages.get("History");
        historyEntries = page == null ? null : page.findViewById(R.id.history_entries);
        EditText search = page == null ? null : page.findViewById(R.id.history_search);
        if (search != null) {
            search.setSaveEnabled(false);
            search.setText(historyQuery);
            search.addTextChangedListener(watcher(s -> {
                historyQuery = s;
                renderHistoryFromSnapshot();
            }));
            search.setOnEditorActionListener((v, a, e) -> {
                if (a == EditorInfo.IME_ACTION_SEARCH) {
                    hideKeyboard(search);
                    return true;
                }
                return false;
            });
        }
        int[] ids = {R.id.filter_all, R.id.filter_calculators, R.id.filter_converters, R.id.filter_finance, R.id.filter_health};
        String[] filters = {"All", "Calculators", "Converters", "Finance", "Health"};
        for (int i = 0; i < ids.length; i++) {
            final String f = filters[i];
            TextView chip = page == null ? null : page.findViewById(ids[i]);
            if (chip != null) {
                chip.setOnClickListener(v -> {
                    historyFilter = f;
                    renderHistoryFromSnapshot();
                    highlightFilter(ids, filters, f);
                });
            }
        }
        highlightFilter(ids, filters, historyFilter);
        View clear = page == null ? null : page.findViewById(R.id.clear_history);
        if (clear != null) {
            clear.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Clear history?")
                    .setMessage("This removes all saved calculation history.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Clear", (d, w) -> clearHistoryImmediately())
                    .show());
        }
        if (historySnapshot == null) historySnapshot = readHistorySnapshot();
        renderHistoryFromSnapshot();
    }

    private HistorySnapshot readHistorySnapshot() {
        int historyRevision = LocalStore.historyRevision(this);
        int favoritesRevision = LocalStore.favouritesRevision(this);
        List<JSONObject> raw = LocalStore.history(this, "", "All");
        List<HistoryItem> items = new ArrayList<>(raw.size());
        for (JSONObject item : raw) items.add(new HistoryItem(item));
        Set<String> favourites = LocalStore.favourites(this);
        return new HistorySnapshot(items, favourites, historyRevision, favoritesRevision);
    }

    private void clearHistoryImmediately() {
        invalidatePendingHistoryLoad();
        LocalStore.clearHistory(this);
        Set<String> favourites = historySnapshot == null ? new HashSet<>() : new HashSet<>(historySnapshot.favourites);
        int curHistRev = LocalStore.historyRevision(this), curFavRev = LocalStore.favouritesRevision(this);
        historySnapshot = new HistorySnapshot(new ArrayList<>(), favourites, curHistRev, curFavRev);
        historyQueryRendered = historyQuery;
        historyFilterRendered = historyFilter;
        historyRenderGeneration++;
        historyRevisionRendered = curHistRev;
        historyFavouritesRevisionRendered = curFavRev;
        if (historyEntries != null) {
            historyEntries.removeAllViews();
            empty(historyEntries, "No calculations yet", "Complete a calculation and it will appear here.");
        }
    }

    private void deleteHistoryImmediately(String entryId) {
        if (!LocalStore.removeHistory(this, entryId)) return;
        invalidatePendingHistoryLoad();
        HistorySnapshot old = historySnapshot;
        List<HistoryItem> remaining = new ArrayList<>();
        if (old != null) for (HistoryItem item : old.items) if (!entryId.equals(item.entryId)) remaining.add(item);
        Set<String> favourites = old == null ? new HashSet<>() : new HashSet<>(old.favourites);
        int curHistRev = LocalStore.historyRevision(this), curFavRev = LocalStore.favouritesRevision(this);
        historySnapshot = new HistorySnapshot(remaining, favourites, curHistRev, curFavRev);
        historyQueryRendered = historyQuery;
        historyFilterRendered = historyFilter;
        historyRevisionRendered = curHistRev;
        historyFavouritesRevisionRendered = curFavRev;
        if (historyEntries == null) return;
        for (int i = 0; i < historyEntries.getChildCount(); i++) {
            View child = historyEntries.getChildAt(i);
            if (entryId.equals(child.getTag())) {
                historyEntries.removeViewAt(i);
                break;
            }
        }
        boolean hasVisibleItems = false;
        for (HistoryItem item : remaining) {
            if (ToolCatalog.matchesFilter(item.id, item.category, historyFilter)
                    && LocalStore.matchesHistoryText(item.name, item.category, item.expression, item.input, item.result, historyQuery)) {
                hasVisibleItems = true;
                break;
            }
        }
        if (!hasVisibleItems) {
            historyRenderGeneration++;
            historyEntries.removeAllViews();
            empty(historyEntries, remaining.isEmpty() ? "No calculations yet" : "No matching calculations",
                    remaining.isEmpty() ? "Complete a calculation and it will appear here." : "Try another search or category filter.");
        } else if (historyEntries.getChildCount() == 0) {
            renderHistoryFromSnapshot();
        }
    }

    private void invalidatePendingHistoryLoad() {
        historyRequestGeneration++;
        historyLoading = false;
        historyRefreshPending = false;
    }

    private void renderHistoryFromSnapshot() {
        if (historyEntries == null) return;
        View historyPage = pages.get("History");
        ScrollView historyScroll = historyPage == null ? null : findScrollView(historyPage);
        int previousScrollY = historyScroll == null ? 0 : historyScroll.getScrollY();
        HistorySnapshot snapshot = historySnapshot;
        if (snapshot == null) {
            snapshot = readHistorySnapshot();
            historySnapshot = snapshot;
        }
        List<HistoryItem> items = new ArrayList<>();
        for (HistoryItem item : snapshot.items) {
            if (ToolCatalog.matchesFilter(item.id, item.category, historyFilter)
                    && LocalStore.matchesHistoryText(item.name, item.category, item.expression, item.input, item.result, historyQuery)) {
                items.add(item);
            }
        }
        historyEntries.removeAllViews();
        historyQueryRendered = historyQuery;
        historyFilterRendered = historyFilter;
        historyRevisionRendered = snapshot.historyRevision;
        historyFavouritesRevisionRendered = snapshot.favouritesRevision;
        if (items.isEmpty()) {
            empty(historyEntries, snapshot.items.isEmpty() ? "No calculations yet" : "No matching calculations",
                    snapshot.items.isEmpty() ? "Complete a calculation and it will appear here." : "Try another search or category filter.");
            historyRenderGeneration++;
            restoreScroll(historyScroll, previousScrollY);
            return;
        }
        final int generation = ++historyRenderGeneration;
        final int[] index = {0};
        final Set<String> favourites = new HashSet<>(snapshot.favourites);
        final String[] lastGroup = {null};
        int initialEnd = Math.min(20, items.size());
        while (index[0] < initialEnd) appendHistoryItem(items.get(index[0]++), favourites, lastGroup);
        if (index[0] < items.size()) {
            Runnable renderBatch = new Runnable() {
                @Override
                public void run() {
                    if (generation != historyRenderGeneration || historyEntries == null || isDestroyed()) return;
                    int end = Math.min(index[0] + 20, items.size());
                    while (index[0] < end) appendHistoryItem(items.get(index[0]++), favourites, lastGroup);
                    if (index[0] < items.size()) historyEntries.postOnAnimation(this);
                    else restoreScroll(historyScroll, previousScrollY);
                }
            };
            historyEntries.postOnAnimation(renderBatch);
        } else restoreScroll(historyScroll, previousScrollY);
    }

    private void restoreScroll(ScrollView scroll, int y) {
        if (scroll != null) scroll.post(() -> scroll.scrollTo(0, Math.max(0, y)));
    }

    private void appendHistoryItem(HistoryItem item, Set<String> favourites, String[] lastGroup) {
        String group = historyGroup(item.timestamp);
        if (!group.equals(lastGroup[0])) {
            LinearLayout heading = new LinearLayout(this);
            heading.setGravity(Gravity.CENTER_VERTICAL);
            View accentBar = new View(this);
            accentBar.setBackground(round(blueAccent, blueAccent, 3));
            heading.addView(accentBar, new LinearLayout.LayoutParams(dp(4), dp(16)));
            TextView title = label(group, 15, true, navy);
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
            titleParams.leftMargin = dp(8);
            heading.addView(title, titleParams);
            LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(-1, -2);
            headingParams.topMargin = dp(lastGroup[0] == null ? 6 : 14);
            headingParams.bottomMargin = dp(2);
            historyEntries.addView(heading, headingParams);
            lastGroup[0] = group;
        }
        historyEntries.addView(createHistoryCard(item, favourites, "Today".equals(group)));
    }

    private String historyGroup(long timestamp) {
        Calendar now = Calendar.getInstance();
        Calendar item = Calendar.getInstance();
        item.setTimeInMillis(timestamp);
        boolean sameDay = now.get(Calendar.ERA) == item.get(Calendar.ERA)
                && now.get(Calendar.YEAR) == item.get(Calendar.YEAR)
                && now.get(Calendar.DAY_OF_YEAR) == item.get(Calendar.DAY_OF_YEAR);
        return sameDay ? "Today" : "Previous Days";
    }

    private LinearLayout createHistoryCard(HistoryItem item, Set<String> favourites, boolean isToday) {
        String id = item.id, name = item.name, input = item.input, value = item.result, categoryName = item.category;
        LinearLayout card = card();
        card.setTag(item.entryId);
        card.setBackground(round(surface, nightStroke(), 16));
        card.setElevation(dp(1));
        card.setPadding(dp(13), dp(11), dp(13), dp(8));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = dp(8);
        card.setLayoutParams(cp);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(row);

        ImageView icon = new ImageView(this);
        icon.setImageResource(ToolIcons.drawable(id, categoryName));
        icon.setColorFilter(ToolIcons.tint(this, categoryName));
        icon.setPadding(dp(8), dp(8), dp(8), dp(8));
        icon.setBackground(round(ToolCategoryTheme.iconSurface(this, categoryName), nightStroke(), 10));
        row.addView(icon, new LinearLayout.LayoutParams(dp(34), dp(34)));

        LinearLayout words = new LinearLayout(this);
        words.setPadding(dp(9), 0, dp(4), 0);
        words.setOrientation(LinearLayout.VERTICAL);
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        TextView title = label(name, 14, true, navy);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(title, 12, 14, 1, TypedValue.COMPLEX_UNIT_SP);
        words.addView(title);

        TextView time = label(isToday ? item.todayTimeText : item.timeText, 11, false, muted);
        time.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        row.addView(time, new LinearLayout.LayoutParams(-2, dp(28)));

        ImageView delete = new ImageView(this);
        delete.setId(View.generateViewId());
        delete.setImageResource(R.drawable.ic_delete);
        delete.setColorFilter(getResources().getColor(R.color.accentRose));
        delete.setScaleType(ImageView.ScaleType.CENTER);
        delete.setPadding(dp(4), dp(4), dp(4), dp(4));
        delete.setBackground(round(surface, nightStroke(), 12));
        delete.setContentDescription("Delete " + name + " history item");
        delete.setFocusable(true);
        delete.setClickable(true);
        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(dp(32), dp(32));
        deleteParams.leftMargin = dp(6);
        row.addView(delete, deleteParams);
        delete.post(() -> {
            Rect hitBounds = new Rect(row.getLeft() + delete.getLeft(), row.getTop() + delete.getTop(),
                    row.getLeft() + delete.getRight(), row.getTop() + delete.getBottom());
            int extra = dp(8);
            hitBounds.inset(-extra, -extra);
            card.setTouchDelegate(new TouchDelegate(hitBounds, delete));
        });
        delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete History?")
                .setMessage("Are you sure you want to delete this history item?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> deleteHistoryImmediately(item.entryId))
                .show());

        TextView expression = label(input, 12, false, muted);
        expression.setTypeface(Typeface.MONOSPACE);
        expression.setMaxLines(2);
        expression.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams expressionParams = new LinearLayout.LayoutParams(-1, -2);
        expressionParams.topMargin = dp(8);
        card.addView(expression, expressionParams);

        LinearLayout resultRow = new LinearLayout(this);
        resultRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams resultRowParams = new LinearLayout.LayoutParams(-1, -2);
        resultRowParams.topMargin = dp(4);
        card.addView(resultRow, resultRowParams);
        resultRow.addView(label("=", 15, true, muted));
        TextView resultValue = label(value, 16, true, navy);
        LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(0, -2, 1);
        valueParams.leftMargin = dp(6);
        resultRow.addView(resultValue, valueParams);

        View divider = new View(this);
        divider.setBackgroundColor(nightStroke());
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(-1, dp(1));
        dividerParams.topMargin = dp(9);
        card.addView(divider, dividerParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(-1, dp(32));
        actionsParams.topMargin = dp(3);
        card.addView(actions, actionsParams);

        TextView copyButton = historyAction("Copy"), shareButton = historyAction("Share");
        actions.addView(copyButton);
        actions.addView(shareButton);
        boolean saved = favourites.contains(id);
        int heartColor = getResources().getColor(R.color.accentHeart);
        TextView heart = label(saved ? "♥" : "♡", 16, true, saved ? heartColor : muted);
        heart.setGravity(Gravity.CENTER);
        heart.setContentDescription(saved ? "Remove favourite" : "Add favourite");
        actions.addView(heart, new LinearLayout.LayoutParams(dp(30), dp(30)));

        View spacer = new View(this);
        actions.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        TextView restore = historyAction("↻ Restore");
        restore.setTextSize(12);
        restore.setTypeface(null, Typeface.BOLD);
        restore.setTextColor(blueAccent);
        restore.setContentDescription("Restore " + name + " calculation");
        actions.addView(restore);

        heart.setOnClickListener(v -> {
            LocalStore.toggleFavourite(this, id);
            boolean favourite = LocalStore.isFavourite(this, id);
            if (favourite) favourites.add(id);
            else favourites.remove(id);
            heart.setText(favourite ? "♥" : "♡");
            heart.setTextColor(favourite ? heartColor : muted);
            heart.setContentDescription(favourite ? "Remove favourite" : "Add favourite");
        });
        copyButton.setOnClickListener(v -> copy(value));
        shareButton.setOnClickListener(v -> share(name + "\n" + input + " = " + value));
        restore.setOnClickListener(v -> openToolFromHistory(item));
        card.setOnClickListener(v -> openToolFromHistory(item));
        return card;
    }

    private void openToolFromHistory(HistoryItem item) {
        if (item == null) return;
        Class<?> target = item.id.equals("shared_expenses") ? SharedExpensesActivity.class : ToolActivity.class;
        Intent intent = new Intent(this, target);
        intent.putExtra("tool_id", item.id);
        intent.putExtra("history_entry_id", item.entryId);
        intent.putExtra("history_input", item.input);
        intent.putExtra("history_result", item.result);
        if (item.rawJson != null) intent.putExtra("history_record", item.rawJson.toString());
        startActivity(intent);
    }

    private void setupFavourites() {
        LinearLayout grid = findViewById(R.id.favorites_grid);
        if (grid != null) fillFavorites(grid);
        EditText search = findViewById(R.id.favorite_search);
        if (search != null) {
            search.setSaveEnabled(false);
            search.setText(favoriteQuery);
            search.addTextChangedListener(watcher(s -> {
                favoriteQuery = s;
                LinearLayout x = findViewById(R.id.favorites_grid);
                if (x != null) fillFavorites(x);
            }));
            search.setOnEditorActionListener((v, a, e) -> {
                if (a == EditorInfo.IME_ACTION_SEARCH) {
                    hideKeyboard(search);
                    return true;
                }
                return false;
            });
        }
        int[] ids = {R.id.fav_all, R.id.fav_calculators, R.id.fav_converters, R.id.fav_finance, R.id.fav_health};
        String[] filters = {"All", "Calculators", "Converters", "Finance", "Health"};
        for (int i = 0; i < ids.length; i++) {
            final String f = filters[i];
            TextView chip = findViewById(ids[i]);
            if (chip != null) {
                chip.setOnClickListener(v -> {
                    favoriteFilter = f;
                    LinearLayout x = findViewById(R.id.favorites_grid);
                    if (x != null) fillFavorites(x);
                    highlightFilter(ids, filters, f);
                });
            }
        }
        highlightFilter(ids, filters, favoriteFilter);
    }

    private void fillFavorites(LinearLayout grid) {
        View favouritesPage = pages.get("Favourites");
        ScrollView favouritesScroll = favouritesPage == null ? null : findScrollView(favouritesPage);
        int previousScrollY = favouritesScroll == null ? 0 : favouritesScroll.getScrollY();
        favouritesRevisionRendered = LocalStore.favouritesRevision(this);
        grid.removeAllViews();
        Set<String> saved = LocalStore.favourites(this);
        List<ToolCatalog.Tool> selected = ToolCatalog.searchFavourites(saved, favoriteQuery, favoriteFilter);
        if (selected.isEmpty()) {
            empty(grid, saved.isEmpty() ? "No favourites saved" : "No matching favourites",
                    saved.isEmpty() ? "Tap the heart icon on any tool to save it here." : "Try another search or category filter.");
            restoreScroll(favouritesScroll, previousScrollY);
            return;
        }
        int columns = getResources().getConfiguration().screenWidthDp >= 600 ? 2 : 1;
        for (int i = 0; i < selected.size(); i += columns) {
            LinearLayout row = new LinearLayout(this);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
            rowParams.topMargin = dp(6);
            grid.addView(row, rowParams);
            for (int j = i; j < Math.min(i + columns, selected.size()); j++) {
                LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(columns == 1 ? -1 : 0, -2, columns == 1 ? 0 : 1);
                if (columns == 2) itemParams.setMargins(dp(4), 0, dp(4), 0);
                row.addView(favoriteCard(selected.get(j)), itemParams);
            }
            if (columns == 2 && row.getChildCount() == 1) row.addView(new View(this), new LinearLayout.LayoutParams(0, dp(66), 1));
        }
        restoreScroll(favouritesScroll, previousScrollY);
    }

    private View favoriteCard(ToolCatalog.Tool tool) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(round(surface, nightStroke(), 16));
        card.setElevation(dp(1));
        card.setMinimumHeight(dp(66));
        card.setPadding(dp(12), dp(10), dp(10), dp(10));

        ImageView icon = new ImageView(this);
        icon.setImageResource(ToolIcons.drawable(tool.id, tool.category));
        icon.setColorFilter(ToolIcons.tint(this, tool.category));
        icon.setPadding(dp(10), dp(10), dp(10), dp(10));
        icon.setBackground(round(ToolCategoryTheme.iconSurface(this, tool.category), nightStroke(), 12));
        card.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(dp(12), 0, dp(6), 0);
        card.addView(words, new LinearLayout.LayoutParams(0, -2, 1));

        TextView title = label(tool.name, 14, true, navy);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(title, 12, 14, 1, TypedValue.COMPLEX_UNIT_SP);
        words.addView(title);

        TextView category = label(tool.category, 11, false, ToolCategoryTheme.accent(this, tool.category));
        category.setMaxLines(1);
        category.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams catParams = new LinearLayout.LayoutParams(-1, -2);
        catParams.topMargin = dp(2);
        words.addView(category, catParams);

        TextView heart = label("♥", 20, true, getResources().getColor(R.color.accentHeart));
        heart.setGravity(Gravity.CENTER);
        heart.setContentDescription("Remove " + tool.name + " from favourites");
        heart.setPadding(dp(8), dp(6), dp(8), dp(6));
        card.addView(heart, new LinearLayout.LayoutParams(dp(40), dp(40)));
        heart.setOnClickListener(v -> {
            LocalStore.toggleFavourite(this, tool.id);
            LinearLayout current = findViewById(R.id.favorites_grid);
            if (current != null) fillFavorites(current);
        });

        card.setContentDescription(tool.name + ", " + tool.category + ", favourite");
        card.setOnClickListener(v -> openTool(tool.id));
        return card;
    }

    private void setupSettings() {
        fillMoreActions();
        applySettingsPortraits();
    }

    private void applySettingsPortraits() {
        ViewOutlineProvider circularOutline = new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                int size = Math.min(view.getWidth(), view.getHeight());
                int left = (view.getWidth() - size) / 2;
                int top = (view.getHeight() - size) / 2;
                outline.setOval(left, top, left + size, top + size);
            }
        };
        int[] frameIds = {
                R.id.settings_developer_meenal_frame,
                R.id.settings_developer_ashish_frame,
                R.id.settings_mentor_frame
        };
        for (int frameId : frameIds) {
            FrameLayout frame = findViewById(frameId);
            if (frame == null) continue;
            frame.setOutlineProvider(circularOutline);
            frame.setClipChildren(true);
            frame.setClipToPadding(true);
            frame.setClipToOutline(true);
        }
        int[] portraitIds = {
                R.id.settings_developer_meenal_photo,
                R.id.settings_developer_ashish_photo,
                R.id.settings_mentor_photo
        };
        for (int portraitId : portraitIds) {
            ImageView portrait = findViewById(portraitId);
            if (portrait == null) continue;
            portrait.setScaleType(ImageView.ScaleType.MATRIX);
            portrait.setOutlineProvider(circularOutline);
            portrait.setClipToOutline(true);
            Runnable applyFraming = () -> {
                int w = portrait.getWidth();
                int h = portrait.getHeight();
                Drawable image = portrait.getDrawable();
                if (w <= 0 || h <= 0 || image == null
                        || image.getIntrinsicWidth() <= 0 || image.getIntrinsicHeight() <= 0) return;
                float scale = Math.max(w / (float) image.getIntrinsicWidth(),
                        h / (float) image.getIntrinsicHeight());
                float left = (w - image.getIntrinsicWidth() * scale) / 2f;
                float top = (h - image.getIntrinsicHeight() * scale) / 2f;
                if (portraitId == R.id.settings_developer_meenal_photo) top += dp(8);
                if (portraitId == R.id.settings_mentor_photo) top -= dp(4);
                Matrix imageMatrix = new Matrix();
                imageMatrix.setScale(scale, scale);
                imageMatrix.postTranslate(left, top);
                portrait.setImageMatrix(imageMatrix);
            };
            portrait.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> applyFraming.run());
            portrait.post(applyFraming);
        }
    }

    private void fillMoreActions() {
        LinearLayout settings = findViewById(R.id.more_settings_actions);
        if (settings != null) {
            settings.removeAllViews();
            settings.setBackground(round(surface, nightStroke(), 16));
            settings.setElevation(dp(2));
            settings.setClipToOutline(true);
            settings.setPadding(dp(6), dp(4), dp(6), dp(4));
            addMoreAction(settings, R.drawable.ic_language, "Language", "English", true, 0);
            addMoreAction(settings, R.drawable.ic_calculator, "Decimal Places", LocalStore.decimals(this) + " places", true, 1);
            addMoreAction(settings, R.drawable.ic_moon, "Themes", LocalStore.theme(this), true, 2);
            addMoreAction(settings, R.drawable.ic_info, "About Us", "CalcHive · Version 1.0", true, 3);
            addMoreAction(settings, R.drawable.ic_calchive_logo, "Replay welcome", "Show the introduction again", true, 4);
        }
    }

    private void addMoreAction(LinearLayout host, int icon, String title, String subtitle, boolean setting, int action) {
        if (host.getChildCount() > 0) {
            View divider = new View(this);
            LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(-1, dp(1));
            dividerParams.leftMargin = dp(8);
            dividerParams.rightMargin = dp(8);
            host.addView(divider, dividerParams);
            divider.setBackgroundColor(nightStroke());
        }

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
        host.addView(row, rowParams);
        row.setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.more_action_height));

        ImageView image = new ImageView(this);
        image.setImageResource(icon);
        if (icon != R.drawable.ic_calchive_logo) {
            image.setColorFilter(blueAccent);
            image.setPadding(dp(9), dp(9), dp(9), dp(9));
            image.setBackground(round(getResources().getColor(R.color.bgBlueLight), nightStroke(), 12));
        } else {
            image.setPadding(dp(4), dp(4), dp(4), dp(4));
            image.setBackground(round(iconSurface(), nightStroke(), 12));
        }
        int actionIcon = getResources().getDimensionPixelSize(R.dimen.more_action_icon);
        row.addView(image, new LinearLayout.LayoutParams(actionIcon, actionIcon));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(11), 0, dp(4), 0);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        TextView heading = label(title, sp(R.dimen.more_action_title), true, navy);
        heading.setMaxLines(1);
        heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
        copy.addView(heading, new LinearLayout.LayoutParams(-1, -2));
        TextView detail = label(subtitle, sp(R.dimen.more_action_subtitle), false, muted);
        detail.setMaxLines(2);
        detail.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2);
        detailParams.topMargin = dp(2);
        copy.addView(detail, detailParams);

        ImageView arrow = new ImageView(this);
        arrow.setImageResource(R.drawable.ic_arrow_right);
        arrow.setColorFilter(muted);
        row.addView(arrow, new LinearLayout.LayoutParams(dp(18), dp(20)));
        row.setContentDescription(title + ", " + subtitle);
        row.setOnClickListener(v -> {
            if (setting) performSetting(action);
            else performExtra(action);
        });
    }

    private void performExtra(int action) {
        if (action == 0) showScreen(R.layout.screen_history);
        else if (action == 1) showScreen(R.layout.screen_favourites);
        else if (action == 2) ThemeController.showPicker(this);
        else if (action == 3) share("Try CalcHive, your smart calculator hub.");
    }

    private void performSetting(int action) {
        if (action == 0) {
            new AlertDialog.Builder(this).setTitle("Language").setMessage("English is currently the available language.").setPositiveButton("OK", null).show();
        } else if (action == 1) {
            new AlertDialog.Builder(this).setTitle("Decimal places")
                    .setSingleChoiceItems(new String[]{"0", "1", "2", "3", "4", "5", "6", "7", "8"}, LocalStore.decimals(this), (dialog, choice) -> {
                        LocalStore.decimals(this, choice);
                        dialog.dismiss();
                        fillMoreActions();
                    }).show();
        } else if (action == 2) {
            ThemeController.showPicker(this);
        } else if (action == 3) {
            new AlertDialog.Builder(this).setTitle("CalcHive").setMessage("CalcHive · Version 1.0\nCalculate · Analyze · Achieve").setPositiveButton("Close", null).show();
        } else if (action == 4) {
            LocalStore.setOnboardingDone(this, false);
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
        }
    }

    private void highlightFilter(int[] ids, String[] fs, String chosen) {
        int activeBg = getResources().getColor(R.color.colorPrimary);
        int activeFg = getResources().getColor(R.color.primary_button_text);
        int inactiveBg = getResources().getColor(R.color.filterSurface);
        for (int i = 0; i < ids.length; i++) {
            TextView v = findViewById(ids[i]);
            if (v != null) {
                boolean active = fs[i].equals(chosen);
                v.setTextSize(12);
                v.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
                v.setIncludeFontPadding(false);
                v.setGravity(Gravity.CENTER);
                v.setTextColor(active ? activeFg : muted);
                v.setBackground(active ? round(activeBg, activeBg, 18) : round(inactiveBg, nightStroke(), 18));
            }
        }
    }

    private TextView historyAction(String text) {
        TextView action = label(text, 12, false, muted);
        action.setGravity(Gravity.CENTER);
        action.setPadding(dp(6), 0, dp(6), 0);
        action.setMinWidth(dp(40));
        action.setMinHeight(dp(28));
        return action;
    }

    private TextWatcher watcher(java.util.function.Consumer<String> fn) {
        return new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            public void onTextChanged(CharSequence s, int st, int b, int c) { fn.accept(s.toString()); }
            public void afterTextChanged(Editable e) {}
        };
    }

    private void empty(LinearLayout host, String title, String msg) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(round(surface, nightStroke(), 18));
        box.setPadding(dp(24), dp(28), dp(24), dp(28));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = dp(16);
        host.addView(box, bp);

        TextView badge = label("♡", 24, true, blueAccent);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(round(getResources().getColor(R.color.bgBlueLight), nightStroke(), 24));
        box.addView(badge, new LinearLayout.LayoutParams(dp(48), dp(48)));

        TextView heading = label(title, 15, true, navy);
        heading.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(12);
        box.addView(heading, hp);

        TextView detail = label(msg, 13, false, muted);
        detail.setGravity(Gravity.CENTER);
        detail.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams dpParams = new LinearLayout.LayoutParams(-1, -2);
        dpParams.topMargin = dp(4);
        box.addView(detail, dpParams);
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(round(surface, nightStroke(), 16));
        return l;
    }

    private int nightStroke() { return getResources().getColor(R.color.outlineSoft); }
    private int iconSurface() { return getResources().getColor(R.color.iconSurface); }

    private TextView label(String s, int size, boolean bold, int color) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setIncludeFontPadding(false);
        if (bold) v.setTypeface(null, Typeface.BOLD);
        return v;
    }

    private int sp(int dimension) {
        return Math.round(getResources().getDimension(dimension) / getResources().getDisplayMetrics().scaledDensity);
    }

    private GradientDrawable round(int c, int stroke, int r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(c);
        d.setCornerRadius(dp(r));
        d.setStroke(dp(1), stroke);
        return d;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + .5f); }
    private void copy(String s) {
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("CalcHive", s));
        Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
    }
    private void share(String s) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, s);
        startActivity(Intent.createChooser(i, "Share"));
    }
}
