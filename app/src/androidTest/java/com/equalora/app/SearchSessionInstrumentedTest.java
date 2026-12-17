package com.equalora.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.Set;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

@RunWith(AndroidJUnit4.class)
public class SearchSessionInstrumentedTest {
    @Test public void searchesWorkAndSurviveTabSwitchesButResetForANewActivity() {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences preferences=context.getSharedPreferences("equalora_local_v1",Context.MODE_PRIVATE);
        String themeBefore=LocalStore.theme(context);
        int historySizeBefore=LocalStore.history(context,"","All").size();
        Set<String> favouritesBefore=LocalStore.favourites(context);
        preferences.edit().putString("tools_query","stale BMI query").commit();

        try(ActivityScenario<MainActivity> session=ActivityScenario.launch(new Intent(context,MainActivity.class))){
            session.onActivity(activity->{
                assertFalse("legacy Tools search preference is removed",preferences.contains("tools_query"));
                EditText home=activity.findViewById(R.id.home_search);
                home.setText("BMI");
                View homeResults=activity.findViewById(R.id.home_search_results);
                assertEquals(View.VISIBLE,homeResults.getVisibility());
                assertNotNull(findText(homeResults,"BMI Calculator"));

                activity.findViewById(R.id.tab_tools).performClick();
                EditText tools=findEditTextByHint(activity.findViewById(android.R.id.content),"Search calculators and converters...");
                assertNotNull(tools);tools.setText("BMI");
                assertNotNull(findText(activity.findViewById(android.R.id.content),"BMI Calculator"));

                activity.findViewById(R.id.tab_history).performClick();
                EditText history=activity.findViewById(R.id.history_search);
                assertNotNull(history);history.setText("BMI");
                activity.findViewById(R.id.tab_favourites).performClick();
                EditText favourites=activity.findViewById(R.id.favorite_search);
                assertNotNull(favourites);favourites.setText("BMI");
                activity.findViewById(R.id.tab_settings).performClick();
                assertNotNull(findText(activity.findViewById(android.R.id.content),"Language"));
                assertNotNull(findText(activity.findViewById(android.R.id.content),"Decimal Places"));
                assertNull(findText(activity.findViewById(android.R.id.content),"All Categories"));

                activity.findViewById(R.id.tab_home).performClick();assertEquals("BMI",home.getText().toString());
                activity.findViewById(R.id.tab_tools).performClick();assertEquals("BMI",tools.getText().toString());
                activity.findViewById(R.id.tab_history).performClick();assertEquals("BMI",history.getText().toString());
                activity.findViewById(R.id.tab_favourites).performClick();assertEquals("BMI",favourites.getText().toString());
                activity.findViewById(R.id.tab_settings).performClick();
                assertNotNull(findText(activity.findViewById(android.R.id.content),"Language"));
            });
            session.recreate();
            session.onActivity(activity->{
                assertNotNull(findText(activity.findViewById(android.R.id.content),"Language"));
                activity.findViewById(R.id.tab_home).performClick();
                assertEquals("",((EditText)activity.findViewById(R.id.home_search)).getText().toString());
                assertEquals(View.GONE,activity.findViewById(R.id.home_search_results).getVisibility());
                activity.findViewById(R.id.tab_tools).performClick();
                assertEquals("",findEditTextByHint(activity.findViewById(android.R.id.content),"Search calculators and converters...").getText().toString());
                activity.findViewById(R.id.tab_history).performClick();
                assertEquals("",((EditText)activity.findViewById(R.id.history_search)).getText().toString());
                activity.findViewById(R.id.tab_favourites).performClick();
                assertEquals("",((EditText)activity.findViewById(R.id.favorite_search)).getText().toString());
                activity.findViewById(R.id.tab_settings).performClick();
                assertNotNull(findText(activity.findViewById(android.R.id.content),"Language"));
            });
        }

        try(ActivityScenario<MainActivity> fresh=ActivityScenario.launch(new Intent(context,MainActivity.class))){
            fresh.onActivity(activity->{
                assertEquals("",((EditText)activity.findViewById(R.id.home_search)).getText().toString());
                assertEquals(View.GONE,activity.findViewById(R.id.home_search_results).getVisibility());
                activity.findViewById(R.id.tab_tools).performClick();
                EditText tools=findEditTextByHint(activity.findViewById(android.R.id.content),"Search calculators and converters...");
                assertNotNull(tools);assertEquals("",tools.getText().toString());
                assertNotNull("Tools shows its normal unfiltered list",findText(activity.findViewById(android.R.id.content),"Simple Calculator"));
                activity.findViewById(R.id.tab_history).performClick();
                assertEquals("",((EditText)activity.findViewById(R.id.history_search)).getText().toString());
                activity.findViewById(R.id.tab_favourites).performClick();
                assertEquals("",((EditText)activity.findViewById(R.id.favorite_search)).getText().toString());
                activity.findViewById(R.id.tab_settings).performClick();
                assertNull("Settings no longer contains the category section",findText(activity.findViewById(android.R.id.content),"Health & Fitness"));
                assertNull(findEditTextByHint(activity.findViewById(android.R.id.content),"Search categories..."));
                assertNotNull("Settings still shows its existing options",findText(activity.findViewById(android.R.id.content),"Language"));
                assertEquals("theme preference remains intact",themeBefore,LocalStore.theme(activity));
                assertEquals("history remains intact",historySizeBefore,LocalStore.history(activity,"","All").size());
                assertEquals("favourites remain intact",favouritesBefore,LocalStore.favourites(activity));
            });
        }
    }

    private static EditText findEditTextByHint(View view,String hint){
        if(view instanceof EditText&&hint.contentEquals(((EditText)view).getHint()))return (EditText)view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){EditText found=findEditTextByHint(group.getChildAt(i),hint);if(found!=null)return found;}}
        return null;
    }

    private static TextView findText(View view,String text){
        if(view instanceof TextView&&text.contentEquals(((TextView)view).getText()))return (TextView)view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){TextView found=findText(group.getChildAt(i),text);if(found!=null)return found;}}
        return null;
    }
}
