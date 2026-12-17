package com.equalora.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeController.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        WindowLayout.apply(this);
        TextView title = findViewById(R.id.splash_title);
        if (title != null) {
            String name = getString(R.string.app_name);
            SpannableString brand = new SpannableString(name);
            int split = name.indexOf("Hive");
            if (split >= 0) {
                brand.setSpan(new ForegroundColorSpan(getResources().getColor(R.color.accentPeach)), split, name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            title.setText(brand);
        }
        android.view.View logo = findViewById(R.id.splash_logo);
        logo.setAlpha(0f);
        logo.setScaleX(.94f);
        logo.setScaleY(.94f);
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(360)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (isFinishing()) return;
            Class<?> next = LocalStore.onboardingDone(this) ? MainActivity.class : OnboardingActivity.class;
            startActivity(new Intent(this, next));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }, 420);
    }
}
