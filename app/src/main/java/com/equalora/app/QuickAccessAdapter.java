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

public class QuickAccessAdapter extends RecyclerView.Adapter<QuickAccessAdapter.ViewHolder> {
    public interface Listener { void onClick(int position); }

    private final List<ToolModel> tools;
    private final Context context;
    private final Listener listener;

    public QuickAccessAdapter(Context c, List<ToolModel> t) { this(c, t, null); }

    public QuickAccessAdapter(Context c, List<ToolModel> t, Listener l) {
        context = c;
        tools = t;
        listener = l;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_quick_access, parent, false);
        int screenWidth = context.getResources().getConfiguration().screenWidthDp;
        if (screenWidth >= 340) {
            float density = context.getResources().getDisplayMetrics().density;
            int horizontalPadding = Math.round(32 * density);
            int gaps = Math.round(16 * density);
            int avail = context.getResources().getDisplayMetrics().widthPixels - horizontalPadding - gaps;
            int cardWidth = Math.max(Math.round(98 * density), Math.min(Math.round(140 * density), avail / 3));
            ViewGroup.LayoutParams lp = view.getLayoutParams();
            if (lp != null) {
                lp.width = cardWidth;
                view.setLayoutParams(lp);
            }
        }
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        ToolModel t = tools.get(position);
        h.tvName.setText(t.name);
        h.ivIcon.setImageResource(t.iconRes);
        int iconSurfaceRes = ToolCategoryTheme.iconSurfaceRes(t.category);
        h.ivIcon.setImageTintList(ContextCompat.getColorStateList(context, ToolCategoryTheme.accentRes(t.category)));
        h.bgIconLayout.setBackgroundResource(R.drawable.bg_rounded_card);
        h.bgIconLayout.setBackgroundTintList(ContextCompat.getColorStateList(context, iconSurfaceRes));
        h.itemView.setBackgroundTintList(null);
        h.itemView.setElevation(context.getResources().getDisplayMetrics().density * 1.5f);
        h.itemView.setOnClickListener(v -> { if (listener != null) listener.onClick(position); });
    }

    @Override
    public int getItemCount() { return tools.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvName;
        LinearLayout bgIconLayout;

        ViewHolder(@NonNull View v) {
            super(v);
            ivIcon = v.findViewById(R.id.ivIcon);
            tvName = v.findViewById(R.id.tvName);
            bgIconLayout = v.findViewById(R.id.bgIconLayout);
        }
    }
}
