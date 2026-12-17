package com.equalora.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ViewFlipper;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.google.android.material.button.MaterialButton;

public class OnboardingActivity extends AppCompatActivity {
    private ViewFlipper flipper;
    private MaterialButton next, getStarted;
    private View standardFooter, finalFooter;
    private View[] dots, finalDots;
    private float downX, downY;

    @Override protected void onCreate(Bundle savedInstanceState) {
        ThemeController.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);
        WindowLayout.apply(this);
        flipper = findViewById(R.id.onboard_flipper);
        android.widget.TextView brandName = findViewById(R.id.onboard_brand_name);
        if (brandName != null) {
            String name = getString(R.string.app_name);
            android.text.SpannableString brand = new android.text.SpannableString(name);
            int split = name.indexOf("Hive");
            if (split >= 0) {
                brand.setSpan(new android.text.style.ForegroundColorSpan(getResources().getColor(R.color.accentPeach)), split, name.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            brandName.setText(brand);
        }
        flipper.setInAnimation(this, android.R.anim.fade_in);
        flipper.setOutAnimation(this, android.R.anim.fade_out);
        next = findViewById(R.id.onboard_next);
        getStarted = findViewById(R.id.onboard_get_started);
        standardFooter = findViewById(R.id.onboard_standard_footer);
        finalFooter = findViewById(R.id.onboard_final_footer);
        dots = new View[]{findViewById(R.id.dot_0), findViewById(R.id.dot_1), findViewById(R.id.dot_2)};
        finalDots = new View[]{findViewById(R.id.final_dot_0), findViewById(R.id.final_dot_1), findViewById(R.id.final_dot_2)};
        findViewById(R.id.onboard_skip).setOnClickListener(v -> complete());
        next.setOnClickListener(v -> {
            int page = flipper.getDisplayedChild();
            if (page < 2) showPage(page + 1);
        });
        getStarted.setOnClickListener(v -> complete());
        for (int i = 0; i < dots.length; i++) {
            final int page = i;
            dots[i].setOnClickListener(v -> showPage(page));
            finalDots[i].setOnClickListener(v -> showPage(page));
        }
        flipper.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downX = event.getX(); downY = event.getY(); return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float dx = event.getX() - downX, dy = event.getY() - downY;
                if (Math.abs(dx) > dp(54) && Math.abs(dx) > Math.abs(dy) * 1.2f) {
                    int page = flipper.getDisplayedChild();
                    showPage(Math.max(0, Math.min(2, page + (dx < 0 ? 1 : -1))));
                }
                return true;
            }
            return event.getAction() == MotionEvent.ACTION_MOVE;
        });
        getOnBackPressedDispatcher().addCallback(this,new OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){goBack();}
        });
        refresh();
    }

    private void goBack(){
        if(flipper!=null&&flipper.getDisplayedChild()>0)showPage(flipper.getDisplayedChild()-1);
        else finish();
    }

    private void showPage(int page) {
        if (page < 0 || page > 2 || flipper == null) return;
        flipper.setDisplayedChild(page);
        refresh();
    }

    private void refresh() {
        int page = flipper.getDisplayedChild();
        boolean isFinal = page == 2;
        standardFooter.setVisibility(isFinal ? View.GONE : View.VISIBLE);
        finalFooter.setVisibility(isFinal ? View.VISIBLE : View.GONE);
        next.setBackgroundTintList(null);
        next.setBackgroundResource(R.drawable.bg_onboarding_action_inset);
        next.setText(R.string.next_arrow);
        getStarted.setBackgroundTintList(null);
        getStarted.setBackgroundResource(R.drawable.bg_onboarding_started);
        for (int i = 0; i < dots.length; i++) {
            boolean on = i == page;
            styleDot(dots[i], on, i + 1);
            styleDot(finalDots[i], on, i + 1);
        }
    }

    private void styleDot(View dot, boolean active, int page) {
        dot.setBackgroundResource(active ? R.drawable.bg_dot_active : R.drawable.bg_dot);
        android.view.ViewGroup.LayoutParams params = dot.getLayoutParams();
        params.width = dp(active ? 18 : 9);
        params.height = dp(active ? 9 : 9);
        dot.setLayoutParams(params);
        dot.setContentDescription("Page " + page + (active ? ", current page" : ", go to page"));
    }

    private void complete() {
        LocalStore.setOnboardingDone(this, true);
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
