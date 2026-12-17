package com.equalora.app;

import android.content.Context;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class HistoryItemDeleteInstrumentedTest {
    private Context context;

    @Before public void clearBeforeTest() {
        context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        LocalStore.clearHistory(context);
    }

    @After public void clearAfterTest() { LocalStore.clearHistory(context); }

    @Test public void deleteButtonIsCompactAndRetainsAnExpandedTouchTarget() {
        LocalStore.saveHistory(context,"simple","8 × 7","56");
        String entryId=LocalStore.history(context,"","All").get(0).optString("entry_id");
        Intent intent=new Intent(context,MainActivity.class).putExtra("destination","History");
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(intent)) {
            waitForCard(scenario,entryId);
            scenario.onActivity(activity->{
                View card=findTaggedView(activity.findViewById(android.R.id.content),entryId);
                assertNotNull(card);
                View delete=findDescription(card,"Delete Simple Calculator history item");
                assertNotNull(delete);
                int expectedSize=Math.round(32*activity.getResources().getDisplayMetrics().density);
                assertEquals("delete button width is reduced",expectedSize,delete.getWidth());
                assertEquals("delete button height is reduced",expectedSize,delete.getHeight());
                assertTrue("delete icon remains visible",delete instanceof android.widget.ImageView
                        && ((android.widget.ImageView)delete).getDrawable()!=null);
                assertTrue("delete button remains clickable",delete.isClickable());
                assertNotNull("expanded touch target stays attached to the history card",card.getTouchDelegate());
            });
        }
    }

    @Test public void cancelDismissAndDeleteASelectedDuplicateWithoutChangingOtherItems() {
        LocalStore.saveHistory(context,"simple","8 × 7","56");
        LocalStore.saveHistory(context,"simple","8 × 7","56");
        LocalStore.saveHistory(context,"simple","8 × 7","56");
        List<JSONObject> before=LocalStore.history(context,"","All");
        String selectedId=before.get(1).optString("entry_id");
        String retainedIdA=before.get(0).optString("entry_id");
        String retainedIdB=before.get(2).optString("entry_id");

        Intent intent=new Intent(context,MainActivity.class).putExtra("destination","History");
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(intent)) {
            waitForCard(scenario,selectedId);
            clickDeleteFor(scenario,selectedId);
            onView(withText("Cancel")).inRoot(isDialog()).perform(click());
            assertEquals(3,LocalStore.history(context,"","All").size());

            clickDeleteFor(scenario,selectedId);
            onView(withText("Delete")).inRoot(isDialog()).perform(click());
            List<JSONObject> after=LocalStore.history(context,"","All");
            assertEquals(2,after.size());
            assertFalse(containsEntry(after,selectedId));
            assertTrue(containsEntry(after,retainedIdA));
            assertTrue(containsEntry(after,retainedIdB));
            scenario.onActivity(activity->{
                assertNull(findTaggedView(activity.findViewById(android.R.id.content),selectedId));
                assertNotNull(findTaggedView(activity.findViewById(android.R.id.content),retainedIdA));
            });
        }

        try(ActivityScenario<MainActivity> reopened=ActivityScenario.launch(intent)) {
            waitForCard(reopened,retainedIdA);
            reopened.onActivity(activity->{
                View root=activity.findViewById(android.R.id.content);
                assertNull("deleted record stays deleted after reopening History",findTaggedView(root,selectedId));
                assertNotNull(findTaggedView(root,retainedIdA));
                assertNotNull(findTaggedView(root,retainedIdB));
            });
            assertEquals(2,LocalStore.history(context,"","All").size());
        }
    }

    @Test public void dismissingTheConfirmationLeavesHistoryUnchanged() {
        LocalStore.saveHistory(context,"simple","9 × 6","54");
        String onlyId=LocalStore.history(context,"","All").get(0).optString("entry_id");
        Intent intent=new Intent(context,MainActivity.class).putExtra("destination","History");
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(intent)) {
            waitForCard(scenario,onlyId);
            clickDeleteFor(scenario,onlyId);
            Espresso.pressBack();
            assertEquals(1,LocalStore.history(context,"","All").size());
            scenario.onActivity(activity->assertNotNull(
                    findTaggedView(activity.findViewById(android.R.id.content),onlyId)));
        }
    }

    @Test public void deletingTheFinalItemShowsTheEmptyHistoryState() {
        LocalStore.saveHistory(context,"simple","3 + 4","7");
        String onlyId=LocalStore.history(context,"","All").get(0).optString("entry_id");
        Intent intent=new Intent(context,MainActivity.class).putExtra("destination","History");
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(intent)) {
            waitForCard(scenario,onlyId);
            clickDeleteFor(scenario,onlyId);
            onView(withText("Delete")).inRoot(isDialog()).perform(click());
            scenario.onActivity(activity->{
                TextView empty=findTextContaining(activity.findViewById(android.R.id.content),"No calculations yet");
                assertNotNull("empty history state appears immediately",empty);
                assertTrue(findTaggedView(activity.findViewById(android.R.id.content),onlyId)==null);
            });
            assertTrue(LocalStore.history(context,"","All").isEmpty());
        }
    }

    @Test public void historyCopyShareAndClearAllActionsRemainAvailable() {
        LocalStore.saveHistory(context,"simple","8 × 7","56");
        String entryId=LocalStore.history(context,"","All").get(0).optString("entry_id");
        Intent intent=new Intent(context,MainActivity.class).putExtra("destination","History");
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(intent)) {
            waitForCard(scenario,entryId);
            scenario.onActivity(activity->{
                View card=findTaggedView(activity.findViewById(android.R.id.content),entryId);
                assertNotNull(card);
                TextView copy=findTextContaining(card,"Copy");
                TextView share=findTextContaining(card,"Share");
                assertNotNull("history Copy stays visible",copy);
                assertNotNull("history Share stays visible",share);
                assertTrue(copy.isClickable());assertTrue(share.isClickable());
                copy.performClick();
                ClipboardManager clipboard=(ClipboardManager)activity.getSystemService(Context.CLIPBOARD_SERVICE);
                assertNotNull(clipboard.getPrimaryClip());
                assertEquals("56",clipboard.getPrimaryClip().getItemAt(0).coerceToText(activity).toString());
            });
            onView(withText("Clear All")).perform(click());
            onView(withText("Clear")).inRoot(isDialog()).perform(click());
            assertTrue(LocalStore.history(context,"","All").isEmpty());
        }
    }

    private static void clickDeleteFor(ActivityScenario<MainActivity> scenario,String entryId) {
        final int[] deleteId={View.NO_ID};
        scenario.onActivity(activity->{
            View card=findTaggedView(activity.findViewById(android.R.id.content),entryId);
            assertNotNull("history card has its stable entry id",card);
            View delete=findDescription(card,"Delete Simple Calculator history item");
            assertNotNull(delete);
            delete.requestRectangleOnScreen(new Rect(0,0,delete.getWidth(),delete.getHeight()),true);
            deleteId[0]=delete.getId();
        });
        onView(withId(deleteId[0])).perform(click());
    }

    private static void waitForCard(ActivityScenario<MainActivity> scenario,String entryId) {
        for(int attempt=0;attempt<100;attempt++) {
            final boolean[] found={false};
            scenario.onActivity(activity->found[0]=findTaggedView(activity.findViewById(android.R.id.content),entryId)!=null);
            if(found[0])return;
            android.os.SystemClock.sleep(50);
        }
        throw new AssertionError("History item was not rendered: "+entryId);
    }

    private static boolean containsEntry(List<JSONObject> entries,String id) {
        for(JSONObject entry:entries)if(id.equals(entry.optString("entry_id")))return true;
        return false;
    }

    private static View findTaggedView(View view,String tag) {
        if(tag.equals(view.getTag()))return view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View found=findTaggedView(group.getChildAt(i),tag);if(found!=null)return found;}}
        return null;
    }

    private static View findDescription(View view,String description) {
        if(description.contentEquals(view.getContentDescription()==null?"":view.getContentDescription()))return view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View found=findDescription(group.getChildAt(i),description);if(found!=null)return found;}}
        return null;
    }

    private static TextView findTextContaining(View view,String value) {
        if(view instanceof TextView&&((TextView)view).getText().toString().contains(value))return(TextView)view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){TextView found=findTextContaining(group.getChildAt(i),value);if(found!=null)return found;}}
        return null;
    }
}
