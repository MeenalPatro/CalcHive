package com.equalora.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Map;

import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class ThemeDataPreservationInstrumentedTest {
    @Test public void switchingThemesAndRecreatingTheMainActivityPreservesStoredData() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences preferences = context.getSharedPreferences("equalora_local_v1", Context.MODE_PRIVATE);
        Map<String, ?> savedValues = preferences.getAll();
        String previousTheme = LocalStore.theme(context);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(
                new Intent(context, MainActivity.class))) {
            for (String theme : new String[]{"Dark", "Light", "Dark"}) {
                scenario.onActivity(activity -> {
                    LocalStore.theme(activity, theme);
                    ThemeController.apply(activity);
                });
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                scenario.recreate();
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                for (Map.Entry<String, ?> entry : savedValues.entrySet()) {
                    if (!"theme".equals(entry.getKey())) {
                        assertEquals("theme change preserves " + entry.getKey(), entry.getValue(),
                                preferences.getAll().get(entry.getKey()));
                    }
                }
            }
        } finally {
            LocalStore.theme(context, previousTheme);
            AppCompatDelegate.setDefaultNightMode("Dark".equals(previousTheme)
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : "Auto".equals(previousTheme) ? AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    : AppCompatDelegate.MODE_NIGHT_NO);
        }
    }
}
