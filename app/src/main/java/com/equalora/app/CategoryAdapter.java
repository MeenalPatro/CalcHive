package com.equalora.app;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {
    public interface Listener { void onClick(String category); }

    private final List<CategoryModel> categories;
    private final Context context;
    private final Listener listener;

    public CategoryAdapter(Context context, List<CategoryModel> categories) { this(context, categories, null); }

    public CategoryAdapter(Context context, List<CategoryModel> categories, Listener listener) {
        this.context = context;
        this.categories = categories;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int p) {
        CategoryModel c = categories.get(p);
        int screenWidth = context.getResources().getConfiguration().screenWidthDp;
        boolean compact = screenWidth < 440;
        boolean narrow = screenWidth < 340;
        int padding = dp(compact ? 10 : 12);
        int iconSize = dp(compact ? 36 : 40);
        int titleSize = screenWidth < 360 ? 12 : 13;
        h.card.setPadding(padding, padding, padding, padding);
        h.card.setOrientation(narrow ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        h.card.setGravity(narrow ? android.view.Gravity.CENTER_HORIZONTAL : android.view.Gravity.CENTER_VERTICAL);
        h.card.setMinimumHeight(dp(narrow ? 96 : 68));
        ViewGroup.LayoutParams iconParams = h.bgIconLayout.getLayoutParams();
        iconParams.width = iconParams.height = iconSize;
        h.bgIconLayout.setLayoutParams(iconParams);
        LinearLayout.LayoutParams wordsParams = (LinearLayout.LayoutParams) h.words.getLayoutParams();
        wordsParams.width = narrow ? ViewGroup.LayoutParams.MATCH_PARENT : 0;
        wordsParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        wordsParams.weight = narrow ? 0 : 1;
        wordsParams.leftMargin = dp(narrow ? 0 : 9);
        wordsParams.topMargin = dp(narrow ? 6 : 0);
        h.words.setLayoutParams(wordsParams);
        h.words.setGravity(narrow ? android.view.Gravity.CENTER : android.view.Gravity.CENTER_VERTICAL);
        h.arrow.setVisibility(narrow ? View.GONE : View.VISIBLE);
        h.tvTitle.setText(displayTitle(c.title));
        h.tvTitle.setTextSize(titleSize);
        h.tvTitle.setMaxLines(2);
        h.tvTitle.setGravity(narrow ? android.view.Gravity.CENTER : android.view.Gravity.START);
        h.tvSubtitle.setTextSize(11);
        h.tvSubtitle.setText(c.subtitle);
        h.tvSubtitle.setTextColor(ToolCategoryTheme.accent(context, c.title));
        h.ivIcon.setImageResource(c.iconRes);
        h.ivIcon.setColorFilter(ToolCategoryTheme.accent(context, c.title));
        h.bgIconLayout.setBackgroundTintList(ContextCompat.getColorStateList(context, ToolCategoryTheme.iconSurfaceRes(c.title)));
        h.itemView.setBackgroundResource(R.drawable.bg_rounded_card);
        h.itemView.setBackgroundTintList(ContextCompat.getColorStateList(context, c.bgColorRes));
        h.itemView.setElevation(dp(1));
        h.itemView.setOnClickListener(v -> { if (listener != null) listener.onClick(c.title); });
    }

    private int dp(int value) { return Math.round(value * context.getResources().getDisplayMetrics().density); }

    private String displayTitle(String category) {
        if (category.equals("Education & Mathematics")) return "Education &\nMathematics";
        if (category.equals("Unit & Everyday Converters")) return "Unit & Everyday\nConverters";
        if (category.equals("Utilities & Technology")) return "Utilities &\nTechnology";
        return category;
    }

    @Override
    public int getItemCount() { return categories.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvTitle, tvSubtitle;
        LinearLayout bgIconLayout, card, words;
        View arrow;

        ViewHolder(@NonNull View v) {
            super(v);
            card = (LinearLayout) v;
            ivIcon = v.findViewById(R.id.ivIcon);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvSubtitle = v.findViewById(R.id.tvSubtitle);
            bgIconLayout = v.findViewById(R.id.bgIconLayout);
            words = (LinearLayout) tvTitle.getParent();
            arrow = v.findViewById(R.id.category_arrow);
        }
    }
}
