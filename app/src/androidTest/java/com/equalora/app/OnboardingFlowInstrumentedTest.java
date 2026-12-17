package com.equalora.app;

import android.content.Context;
import android.content.ContentValues;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNull;
import java.io.OutputStream;

@RunWith(AndroidJUnit4.class)
public class OnboardingFlowInstrumentedTest {
    @Test
    public void replayPageHasNoDeveloperSection() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        boolean previousState = LocalStore.onboardingDone(context);
        LocalStore.setOnboardingDone(context, false);
        try (ActivityScenario<OnboardingActivity> scenario = ActivityScenario.launch(OnboardingActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.onboard_next).performClick();
                activity.findViewById(R.id.onboard_next).performClick();
                View root = activity.findViewById(android.R.id.content);
                assertNull(findText(root, "Developed By — Meenal Patro and Ashish Raunak"));
                assertNull(findText(root, "Meenal Patro"));
                assertNull(findText(root, "Ashish Raunak"));
                assertTrue(activity.findViewById(R.id.onboard_get_started).getVisibility() == View.VISIBLE);
            });
        } finally {
            LocalStore.setOnboardingDone(context, previousState);
        }
    }

    @Test
    public void allOnboardingPagesLeadToHomeAndCompletionIsSaved() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        boolean previousState = LocalStore.onboardingDone(context);
        LocalStore.setOnboardingDone(context, false);
        try (ActivityScenario<OnboardingActivity> ignored = ActivityScenario.launch(OnboardingActivity.class)) {
            onView(withText(R.string.onboard_1_title)).check(matches(isDisplayed()));
            capture("onboarding-page1");
            onView(withId(R.id.onboard_next)).check(matches(isDisplayed())).perform(click());
            onView(withText(R.string.onboard_2_title)).check(matches(isDisplayed()));
            capture("onboarding-page2");
            onView(withId(R.id.onboard_next)).perform(click());
            onView(withText(R.string.onboard_3_title)).check(matches(isDisplayed()));
            onView(withText("Developed By — Meenal Patro and Ashish Raunak")).check(doesNotExist());
            onView(withText("Meenal Patro")).check(doesNotExist());
            onView(withText("Ashish Raunak")).check(doesNotExist());
            capture("onboarding-page3");
            onView(withId(R.id.onboard_get_started)).check(matches(isDisplayed())).perform(click());
            onView(withId(R.id.home_search)).check(matches(isDisplayed()));
            assertTrue(LocalStore.onboardingDone(context));
        } finally {
            LocalStore.setOnboardingDone(context, previousState);
        }
    }

    @Test
    public void skipOpensMainAppAndSavesCompletion() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        boolean previousState = LocalStore.onboardingDone(context);
        LocalStore.setOnboardingDone(context, false);
        try (ActivityScenario<OnboardingActivity> ignored = ActivityScenario.launch(OnboardingActivity.class)) {
            onView(withId(R.id.onboard_skip)).perform(click());
            onView(withId(R.id.home_search)).check(matches(isDisplayed()));
            assertTrue(LocalStore.onboardingDone(context));
        } finally {
            LocalStore.setOnboardingDone(context, previousState);
        }
    }

    private void capture(String name) {
        Bitmap image = InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        if (image == null) throw new AssertionError("Unable to capture onboarding screen");
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name + ".png");
        values.put(MediaStore.MediaColumns.MIME_TYPE, "image/png");
        if (Build.VERSION.SDK_INT >= 29) {
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Equalora-Onboarding");
        }
        Uri saved = context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (saved == null) throw new AssertionError("Unable to create screenshot in emulator Downloads");
        try (OutputStream output = context.getContentResolver().openOutputStream(saved, "w")) {
            if (output == null) throw new AssertionError("Unable to open screenshot output");
            if (!image.compress(Bitmap.CompressFormat.PNG, 100, output)) throw new AssertionError("Unable to write screenshot");
        } catch (Exception error) {
            throw new AssertionError("Unable to save screenshot " + name, error);
        } finally {
            image.recycle();
        }
    }

    private static TextView findText(View view, String text) {
        if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = findText(group.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
