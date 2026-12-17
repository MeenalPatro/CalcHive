package com.equalora.app;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.ScrollView;
import android.widget.TextView;
import android.view.inputmethod.InputMethodManager;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.Arrays;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class CalculatorScreensInstrumentedTest {
    @Test public void simpleCalculatorRemovesMemoryControlsAndKeepsBalancedKeypad() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, "simple"))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                assertToolHeading(context,root,"Simple Calculator");
                assertNull("tool header must not show the Equalora app logo/name", findText(root, "Equalora"));
                ScrollView calculatorScroll=findScrollView(root);
                assertNotNull("simple calculator has a scroll viewport",calculatorScroll);
                assertTrue("simple calculator fills the available viewport",calculatorScroll.isFillViewport());
                ViewGroup calculatorBody=(ViewGroup)calculatorScroll.getChildAt(0);
                assertEquals("calculator content fills the scroll viewport",
                        calculatorScroll.getHeight()-calculatorScroll.getPaddingTop()-calculatorScroll.getPaddingBottom(),
                        calculatorBody.getHeight());
                assertNotNull(findDescription(root, "Back"));
                assertNotNull(findDescription(root, "Add to favourites"));
                View equalsKey=findDescription(root,"Equals");
                assertNotNull(equalsKey);
                View finalKeyRow=(View)equalsKey.getParent();
                float density=context.getResources().getDisplayMetrics().density;
                for(int i=1;i<calculatorBody.getChildCount();i++){
                    View child=calculatorBody.getChildAt(i);
                    if(!(child instanceof ViewGroup))continue;
                    ViewGroup row=(ViewGroup)child;
                    for(int j=0;j<row.getChildCount();j++){
                        View key=row.getChildAt(j);
                        if(key instanceof android.widget.Button)
                            assertTrue("simple calculator keys retain a practical size",key.getHeight()<160*density);
                    }
                }
                assertFullyVisible(equalsKey);
                EditText expression = (EditText)findDescription(root, "Calculation expression");
                assertNotNull(expression);
                assertEquals(Math.round(64*density),expression.getMinimumHeight());
                View expressionBox = (View)expression.getParent();
                assertTrue("expression input box is taller than its former 54dp row", expressionBox.getHeight() >= 72 * context.getResources().getDisplayMetrics().density);
                expression.setText("125 × 8 + 45");
                TextView result = (TextView)findDescription(root, "Calculation result");
                assertTrue(result.getText().toString().replace(",", "").startsWith("1045"));
                findDescription(root, "Equals").performClick();
                int bottomGap=calculatorBody.getHeight()-calculatorBody.getPaddingBottom()-finalKeyRow.getBottom();
                assertTrue("last keypad row rests just above the content inset",bottomGap>=0
                        &&bottomGap<=Math.round(3*context.getResources().getDisplayMetrics().density));
                assertNull("calculator display no longer includes the previous-calculation row", findDescription(root, "Previous calculation"));
                boolean savedInSeparateHistory = false;
                for (org.json.JSONObject entry : LocalStore.history(activity, "", "All")) {
                    if ("simple".equals(entry.optString("id")) && "125 × 8 + 45".equals(entry.optString("input"))) savedInSeparateHistory = true;
                }
                assertTrue("calculation remains recorded for the separate History page", savedInSeparateHistory);
                assertEquals("the result is transferred into the expression input", "1045", expression.getText().toString());
                for(String memoryDescription:new String[]{"Memory clear","Memory recall","Memory add","Memory subtract","Memory store"})
                    assertNull("simple calculator omits "+memoryDescription,findDescription(root,memoryDescription));
            });
        }
    }

    @Test public void bottomNavigationReusesPagesAndClearsHomeSearchOnReopen() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(new Intent(
                InstrumentationRegistry.getInstrumentation().getTargetContext(), MainActivity.class))) {
            scenario.onActivity(activity -> {
                EditText homeSearch = activity.findViewById(R.id.home_search);
                homeSearch.setText("BMI");
                int[] tabs = {R.id.tab_history, R.id.tab_tools, R.id.tab_favourites, R.id.tab_settings, R.id.tab_home};
                for (int pass = 0; pass < 3; pass++) for (int tab : tabs) activity.findViewById(tab).performClick();
                ViewGroup pages = activity.findViewById(R.id.main_page_container);
                assertEquals("one cached page per destination", 5, pages.getChildCount());
                assertEquals("temporary Home search clears when the page is reopened", "", homeSearch.getText().toString());
                activity.showTab("Settings");
                View credit = activity.findViewById(R.id.more_developer_credit_container);
                View mentorSection = credit == null ? null : credit.findViewById(R.id.settings_mentor_section);
                View panels = activity.findViewById(R.id.more_panels);
                assertNotNull(credit);assertNotNull(mentorSection);assertNotNull(panels);
                assertEquals("developer credit follows Settings options",1,
                        ((ViewGroup)panels.getParent()).indexOfChild(credit)-((ViewGroup)panels.getParent()).indexOfChild(panels));
                assertEquals("mentor section shares the developer card surface", credit.findViewById(R.id.settings_credits_surface),
                        mentorSection.getParent());
                assertEquals("Developed By",
                        ((TextView)credit.findViewById(R.id.settings_developer_heading)).getText().toString());
                assertEquals("Mentor By",
                        ((TextView)mentorSection.findViewById(R.id.settings_mentor_heading)).getText().toString());
                assertNotNull(credit.findViewById(R.id.settings_developer_meenal_photo));
                assertNotNull(credit.findViewById(R.id.settings_developer_ashish_photo));
                assertEquals("Prof. Tejas Chauhan", findText(mentorSection, "Prof. Tejas Chauhan").getText().toString());
                assertEquals(9, ((ViewGroup)activity.findViewById(R.id.more_settings_actions)).getChildCount());
            });
        }
    }

    @Test public void settingsCreditsShareOneThemedCardAndCircularPortraitsFillInBothModes() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String previousTheme = LocalStore.theme(context);
        try {
            for (String mode : new String[]{"Light", "Dark"}) {
                LocalStore.theme(context, mode);
                try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(new Intent(context, MainActivity.class))) {
                    scenario.onActivity(activity -> activity.showTab("Settings"));
                    SystemClock.sleep(200);
                    InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                    scenario.onActivity(activity -> {
                        View options = activity.findViewById(R.id.more_settings_actions);
                        assertNotNull(options);
                        assertEquals(activity.getResources().getColor(R.color.cardSurface),
                                ((GradientDrawable) options.getBackground()).getColor().getDefaultColor());
                        assertEquals(9, ((ViewGroup) options).getChildCount());
                        String[] optionTitles = {"Language", "Decimal Places", "Themes", "About Us", "Replay welcome"};
                        for (int i = 0; i < optionTitles.length; i++) {
                            View row = ((ViewGroup) options).getChildAt(i * 2);
                            assertTrue("option row is clickable: " + optionTitles[i], row.isClickable());
                            assertNotNull("option is present: " + optionTitles[i], findText(row, optionTitles[i]));
                        }
                        assertNull(findText(options, "Haptic Feedback"));
                        assertNull(findText(options, "Share CalcHive"));
                        assertNull(findText(activity.findViewById(android.R.id.content), "App Settings"));

                        View credit = activity.findViewById(R.id.more_developer_credit_container);
                        ImageView meenal = credit.findViewById(R.id.settings_developer_meenal_photo);
                        ImageView ashish = credit.findViewById(R.id.settings_developer_ashish_photo);
                        View mentorSection = credit.findViewById(R.id.settings_mentor_section);
                        ImageView mentor = mentorSection.findViewById(R.id.settings_mentor_photo);
                        View surface = credit.findViewById(R.id.settings_credits_surface);
                        assertNotNull(surface);
                        assertEquals(activity.getResources().getColor(R.color.developer_credit_bg),
                                ((GradientDrawable) surface.getBackground()).getColor().getDefaultColor());
                        assertEquals(activity.getResources().getColor(R.color.developer_credit_text),
                                ((TextView) credit.findViewById(R.id.settings_developer_heading)).getCurrentTextColor());
                        assertEquals(activity.getResources().getColor(R.color.developer_credit_text),
                                ((TextView) mentorSection.findViewById(R.id.settings_mentor_heading)).getCurrentTextColor());
                        assertEquals(surface, mentorSection.getParent());
                        assertNull("mentor section has no separate card background", mentorSection.getBackground());
                        assertNotNull(meenal.getDrawable());
                        assertNotNull(ashish.getDrawable());
                        assertNotNull(mentor.getDrawable());
                        assertEquals(1086, meenal.getDrawable().getIntrinsicWidth());
                        assertEquals(1448, meenal.getDrawable().getIntrinsicHeight());
                        assertEquals(1276, ashish.getDrawable().getIntrinsicWidth());
                        assertEquals(1233, ashish.getDrawable().getIntrinsicHeight());
                        assertEquals(512, mentor.getDrawable().getIntrinsicWidth());
                        assertEquals(512, mentor.getDrawable().getIntrinsicHeight());
                        assertEquals(ImageView.ScaleType.MATRIX, meenal.getScaleType());
                        assertEquals(ImageView.ScaleType.MATRIX, ashish.getScaleType());
                        assertEquals(ImageView.ScaleType.MATRIX, mentor.getScaleType());
                        assertEquals(meenal.getLayoutParams().width, meenal.getLayoutParams().height);
                        assertEquals(ashish.getLayoutParams().width, ashish.getLayoutParams().height);
                        assertEquals(meenal.getLayoutParams().width, mentor.getLayoutParams().width);
                        assertEquals(meenal.getLayoutParams().height, mentor.getLayoutParams().height);
                        assertTrue("developer portraits are larger than their former 112dp size",
                                meenal.getLayoutParams().width > Math.round(112 * activity.getResources().getDisplayMetrics().density));
                        assertEquals(GradientDrawable.OVAL, ((GradientDrawable) meenal.getBackground()).getShape());
                        assertEquals(GradientDrawable.OVAL, ((GradientDrawable) ashish.getBackground()).getShape());
                        assertEquals(GradientDrawable.OVAL, ((GradientDrawable) mentor.getBackground()).getShape());
                        int expectedCircleBg = activity.getResources().getColor(R.color.developer_credit_bg);
                        assertEquals(expectedCircleBg, ((GradientDrawable) meenal.getBackground()).getColor().getDefaultColor());
                        assertEquals(expectedCircleBg, ((GradientDrawable) ashish.getBackground()).getColor().getDefaultColor());
                        assertEquals(expectedCircleBg, ((GradientDrawable) mentor.getBackground()).getColor().getDefaultColor());
                        android.graphics.Bitmap meenalBitmap = ((android.graphics.drawable.BitmapDrawable) meenal.getDrawable()).getBitmap();
                        android.graphics.Bitmap ashishBitmap = ((android.graphics.drawable.BitmapDrawable) ashish.getDrawable()).getBitmap();
                        assertEquals("developer portrait is opaque at corners",
                                255, Color.alpha(meenalBitmap.getPixel(0, 0)));
                        assertEquals("developer portrait is opaque at corners",
                                255, Color.alpha(ashishBitmap.getPixel(0, 0)));
                        org.junit.Assert.assertNotEquals("developer portrait has no black strip at bottom",
                                Color.rgb(15, 15, 15), meenalBitmap.getPixel(meenalBitmap.getWidth() / 2, meenalBitmap.getHeight() - 1));
                        org.junit.Assert.assertNotEquals("developer portrait has no black strip at bottom",
                                Color.rgb(15, 15, 15), ashishBitmap.getPixel(ashishBitmap.getWidth() / 2, ashishBitmap.getHeight() - 1));
                        assertEquals("Meenal Patro", findText(credit, "Meenal Patro").getText().toString());
                        assertEquals("Ashish Raunak", findText(credit, "Ashish Raunak").getText().toString());
                        assertEquals("Mentor By", findText(mentorSection, "Mentor By").getText().toString());
                        assertEquals("Prof. Tejas Chauhan", findText(mentorSection, "Prof. Tejas Chauhan").getText().toString());
                        assertTrue(meenal.getClipToOutline());
                        assertTrue(ashish.getClipToOutline());
                        assertTrue(mentor.getClipToOutline());
                        assertEquals(0, meenal.getPaddingLeft());
                        assertEquals(0, ashish.getPaddingLeft());
                        assertEquals(0, mentor.getPaddingLeft());
                        ViewGroup meenalFrame = credit.findViewById(R.id.settings_developer_meenal_frame);
                        ViewGroup ashishFrame = credit.findViewById(R.id.settings_developer_ashish_frame);
                        ViewGroup mentorFrame = mentorSection.findViewById(R.id.settings_mentor_frame);
                        assertNotNull(meenalFrame);
                        assertNotNull(ashishFrame);
                        assertNotNull(mentorFrame);
                        assertEquals(expectedCircleBg,
                                ((GradientDrawable) meenalFrame.getBackground()).getColor().getDefaultColor());
                        assertEquals(expectedCircleBg,
                                ((GradientDrawable) ashishFrame.getBackground()).getColor().getDefaultColor());
                        assertEquals("no overlay view covers the bottom of developer portraits", 2, meenalFrame.getChildCount());
                        assertEquals("no overlay view covers the bottom of developer portraits", 2, ashishFrame.getChildCount());
                        assertTrue(meenalFrame.getClipToOutline());
                        assertTrue(ashishFrame.getClipToOutline());
                        assertTrue(mentorFrame.getClipToOutline());
                        assertEquals(meenal.getScaleX(), ashish.getScaleX(), 0.001f);
                        assertEquals(meenal.getScaleX(), mentor.getScaleX(), 0.001f);
                        assertEquals(meenal.getScaleY(), mentor.getScaleY(), 0.001f);
                        assertPortraitZoom(meenal, 1.00f);
                        assertPortraitZoom(ashish, 1.03f);
                        assertPortraitZoom(mentor, 1.00f);
                        assertPortraitCoverage(meenal);
                        assertPortraitCoverage(ashish);
                        assertPortraitCoverage(mentor);
                    });
                }
            }
        } finally {
            LocalStore.theme(context, previousTheme);
            int restoreMode = "Dark".equals(previousTheme) ? AppCompatDelegate.MODE_NIGHT_YES
                    : "Auto".equals(previousTheme) ? AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    : AppCompatDelegate.MODE_NIGHT_NO;
            AppCompatDelegate.setDefaultNightMode(restoreMode);
        }
    }

    private static void assertPortraitZoom(ImageView portrait, float expectedZoom) {
        float[] matrixValues = new float[9];
        portrait.getImageMatrix().getValues(matrixValues);
        float visibleWidth = portrait.getDrawable().getIntrinsicWidth() * matrixValues[android.graphics.Matrix.MSCALE_X]
                / portrait.getWidth();
        assertEquals("portrait content uses the expected fit inside the circular frame", expectedZoom,
                visibleWidth, 0.01f);
    }

    private static void assertPortraitCoverage(ImageView portrait) {
        float[] matrixValues = new float[9];
        portrait.getImageMatrix().getValues(matrixValues);
        float visibleWidth = portrait.getDrawable().getIntrinsicWidth() * matrixValues[android.graphics.Matrix.MSCALE_X]
                / portrait.getWidth();
        float visibleHeight = portrait.getDrawable().getIntrinsicHeight() * matrixValues[android.graphics.Matrix.MSCALE_Y]
                / portrait.getHeight();
        assertTrue("photo covers the full circular frame width", visibleWidth >= 0.99f);
        assertTrue("photo covers the full circular frame height", visibleHeight >= 0.99f);
    }

    @Test public void quickAccessIconsUseTheirToolCategoryAccent() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(new Intent(context, MainActivity.class))) {
            scenario.onActivity(activity -> {
                java.util.List<ToolModel> tools = Arrays.asList(
                        new ToolModel("Simple", R.drawable.ic_calculator, "Basic & Scientific"),
                        new ToolModel("Scientific", R.drawable.ic_science, "Basic & Scientific"),
                        new ToolModel("Percentage", R.drawable.ic_discount, "Basic & Scientific"),
                        new ToolModel("BMI", R.drawable.ic_health, "Health & Fitness"),
                        new ToolModel("Age", R.drawable.ic_calendar, "Date & Time"),
                        new ToolModel("GST", R.drawable.ic_wallet, "Finance & Money"));
                QuickAccessAdapter adapter = new QuickAccessAdapter(activity, tools);
                RecyclerView parent = new RecyclerView(activity);
                parent.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(activity));
                for (int i = 0; i < tools.size(); i++) {
                    QuickAccessAdapter.ViewHolder holder = adapter.onCreateViewHolder(parent, 0);
                    adapter.onBindViewHolder(holder, i);
                    assertNotNull(holder.ivIcon.getImageTintList());
                    assertEquals("Quick Access icon uses the tool category accent: " + tools.get(i).name,
                            ToolCategoryTheme.accent(activity, tools.get(i).category),
                            holder.ivIcon.getImageTintList().getDefaultColor());
                    assertEquals("Quick Access icon tile uses the same category surface: " + tools.get(i).name,
                            ToolCategoryTheme.iconSurface(activity, tools.get(i).category),
                            holder.bgIconLayout.getBackgroundTintList().getDefaultColor());
                }
            });
        }
    }

    @Test public void keyboardCoversNavigationAndFocusedMeasurementCanScrollAboveIt() {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        final int[] navigationTop={0};
        try(ActivityScenario<ToolActivity> scenario=ActivityScenario.launch(toolIntent(context,"body_fat"))) {
            scenario.onActivity(activity->{
                View root=activity.findViewById(android.R.id.content);
                View navigation=activity.findViewById(R.id.bottom_navigation);
                int[] location=new int[2];navigation.getLocationOnScreen(location);navigationTop[0]=location[1];
                ((Spinner)findDescription(root,"Sex used by the formula")).setSelection(1);
                EditText hip=(EditText)findDescription(root,"Hip circumference");
                activity.getWindow().getDecorView().postDelayed(()->{
                    hip.requestFocus();
                    InputMethodManager manager=(InputMethodManager)activity.getSystemService(Context.INPUT_METHOD_SERVICE);
                    manager.showSoftInput(hip,InputMethodManager.SHOW_IMPLICIT);
                },250);
            });
            SystemClock.sleep(1200);
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity->{
                View decor=activity.getWindow().getDecorView();
                WindowInsetsCompat insets=ViewCompat.getRootWindowInsets(decor);
                assertNotNull(insets);
                assertTrue("IME is shown",insets.isVisible(WindowInsetsCompat.Type.ime()));
                Insets ime=insets.getInsets(WindowInsetsCompat.Type.ime());
                View content=activity.findViewById(android.R.id.content);
                View appRoot=((ViewGroup)content).getChildAt(0);
                int[] rootLocation=new int[2],hipLocation=new int[2],navigationLocation=new int[2];
                appRoot.getLocationOnScreen(rootLocation);
                ((EditText)findDescription(content,"Hip circumference")).getLocationOnScreen(hipLocation);
                activity.findViewById(R.id.bottom_navigation).getLocationOnScreen(navigationLocation);
                int keyboardTop=rootLocation[1]+appRoot.getHeight()-ime.bottom;
                int hipBottom=hipLocation[1]+((EditText)findDescription(content,"Hip circumference")).getHeight();
                assertEquals("bottom navigation stays at its normal position",navigationTop[0],navigationLocation[1]);
                assertTrue("keyboard covers the bottom navigation region",navigationLocation[1]>=keyboardTop);
                assertTrue("focused measurement scrolls above the keyboard",hipBottom<=keyboardTop);
            });
        }
    }

    @Test public void copyAndShareActionsAreTransparentOnCalculatorAndFormTools() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        for (String id : new String[]{"simple", "percentage"}) {
            try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, id))) {
                scenario.onActivity(activity -> {
                    View copy = findDescription(activity.findViewById(android.R.id.content), "Copy result");
                    View share = findDescription(activity.findViewById(android.R.id.content), "Share result");
                    assertNotNull(copy);assertNotNull(share);
                assertToolHeading(context,activity.findViewById(android.R.id.content),ToolCatalog.find(id).name);
                    assertTrue(copy.getBackground() instanceof ColorDrawable);
                    assertTrue(share.getBackground() instanceof ColorDrawable);
                    assertEquals(Color.TRANSPARENT, ((ColorDrawable)copy.getBackground()).getColor());
                    assertEquals(Color.TRANSPARENT, ((ColorDrawable)share.getBackground()).getColor());
                    float minimumTouchSize = 48 * context.getResources().getDisplayMetrics().density;
                    assertTrue(copy.getHeight() >= minimumTouchSize);
                    assertTrue(share.getHeight() >= minimumTouchSize);
                });
            }
        }
    }

    @Test public void scientificCalculatorSupportsGradModeFunctionsAndFriendlyErrors() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, "scientific"))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                assertToolHeading(context,root,"Scientific Calculator");
                assertNotNull(findText(root, "Basic & Scientific"));
                assertNull(findText(root, "Advanced calculations made easy!"));
                EditText expression = (EditText)findDescription(root, "Calculation expression");
                TextView result = (TextView)findDescription(root, "Calculation result");
                assertNotNull(expression);assertNotNull(result);
                assertNull("scientific calculator also omits the previous-calculation row", findDescription(root, "Previous calculation"));
                expression.setText("sin(100)");
                findText(root, "GRAD").performClick();
                assertTrue("100 grads is a right angle", result.getText().toString().startsWith("1"));
                expression.setText("2^3");findDescription(root, "Equals").performClick();
                assertEquals("8", result.getText().toString());
                expression.setText("sqrt(-1)");findDescription(root, "Equals").performClick();
                assertTrue("invalid function gives an inline friendly error", expression.getError().toString().contains("Square root"));
                assertNotNull(findText(root, "DEG"));assertNotNull(findText(root, "RAD"));assertNotNull(findText(root, "GRAD"));
                ScrollView scroll=findScrollView(root);
                assertNotNull(scroll);
                assertTrue("scientific calculator fills the available viewport",scroll.isFillViewport());
                ViewGroup calculatorBody=(ViewGroup)scroll.getChildAt(0);
                assertEquals("scientific calculator content fills the scroll viewport without scrolling",
                        scroll.getHeight()-scroll.getPaddingTop()-scroll.getPaddingBottom(),
                        calculatorBody.getHeight());
                assertEquals("scientific expression field uses the shared simple-calculator height",
                        Math.round(42 * context.getResources().getDisplayMetrics().density), expression.getMinimumHeight());

                View clearKey=findText(root,"C");
                View backspaceKey=findDescription(root,"Backspace");
                View plusKey=findText(root,"+");
                assertNotNull(clearKey);assertNotNull(backspaceKey);assertNotNull(plusKey);
                assertTrue(clearKey instanceof android.widget.Button);
                assertTrue(backspaceKey instanceof android.widget.Button);
                assertTrue(plusKey instanceof android.widget.Button);
                assertEquals(((android.widget.Button)plusKey).getTextColors().getDefaultColor(),
                        ((android.widget.Button)clearKey).getTextColors().getDefaultColor());
                assertEquals(((android.widget.Button)plusKey).getTextColors().getDefaultColor(),
                        ((android.widget.Button)backspaceKey).getTextColors().getDefaultColor());
                if(clearKey.getBackground() instanceof GradientDrawable&&plusKey.getBackground() instanceof GradientDrawable){
                    GradientDrawable clearBg=(GradientDrawable)clearKey.getBackground();
                    GradientDrawable plusBg=(GradientDrawable)plusKey.getBackground();
                    if(clearBg.getColor()!=null&&plusBg.getColor()!=null){
                        assertEquals(plusBg.getColor().getDefaultColor(),clearBg.getColor().getDefaultColor());
                    }
                }
                if(backspaceKey.getBackground() instanceof GradientDrawable&&plusKey.getBackground() instanceof GradientDrawable){
                    GradientDrawable backspaceBg=(GradientDrawable)backspaceKey.getBackground();
                    GradientDrawable plusBg=(GradientDrawable)plusKey.getBackground();
                    if(backspaceBg.getColor()!=null&&plusBg.getColor()!=null){
                        assertEquals(plusBg.getColor().getDefaultColor(),backspaceBg.getColor().getDefaultColor());
                    }
                }

                scroll.scrollTo(0,scroll.getChildAt(0).getHeight());
                assertFullyVisible(findDescription(root,"Equals"));
            });
        }
    }

    @Test public void scientificExpressionFieldKeepsSharedStyleWhileSimpleFieldIsTaller() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        int[][] simpleStyle = new int[1][];
        int[][] scientificStyle = new int[1][];
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, "simple"))) {
            scenario.onActivity(activity -> simpleStyle[0] = expressionFieldStyle(
                    (EditText) findDescription(activity.findViewById(android.R.id.content), "Calculation expression")));
        }
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, "scientific"))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                scientificStyle[0] = expressionFieldStyle((EditText) findDescription(root, "Calculation expression"));
                assertNotNull(findText(root, "sin"));
                assertNotNull(findText(root, "GRAD"));
                assertNotNull(findDescription(root, "Equals"));
            });
        }
        assertTrue("simple expression field is taller than scientific",simpleStyle[0][4]>scientificStyle[0][4]);
        assertEquals(Math.round(64*context.getResources().getDisplayMetrics().density),simpleStyle[0][4]);
        assertEquals(Math.round(42*context.getResources().getDisplayMetrics().density),scientificStyle[0][4]);
        int[] simpleSharedStyle=simpleStyle[0].clone();
        simpleSharedStyle[4]=scientificStyle[0][4];
        assertArrayEquals("typography, spacing, and surfaces remain shared",simpleSharedStyle,scientificStyle[0]);
    }

    @Test public void longExpressionsScrollInsideFixedFieldsInBothThemesAndCalculators() {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String previousTheme=LocalStore.theme(context);
        try{
            for(String mode:new String[]{"Light","Dark"}){
                LocalStore.theme(context,mode);
                AppCompatDelegate.setDefaultNightMode("Dark".equals(mode)?AppCompatDelegate.MODE_NIGHT_YES:AppCompatDelegate.MODE_NIGHT_NO);
                for(String id:new String[]{"simple","scientific"}){
                    int[] fieldHeight={0},equalsHeight={0};
                    try(ActivityScenario<ToolActivity> scenario=ActivityScenario.launch(toolIntent(context,id))){
                        scenario.onActivity(activity->{
                            View root=activity.findViewById(android.R.id.content);
                            EditText expression=(EditText)findDescription(root,"Calculation expression");
                            fieldHeight[0]=expression.getHeight();
                            equalsHeight[0]=findDescription(root,"Equals").getHeight();
                            StringBuilder longExpression=new StringBuilder("1");
                            for(int i=0;i<100;i++)longExpression.append("+1");
                            expression.requestFocus();
                            expression.setText(longExpression.toString());
                            expression.setSelection(expression.length());
                        });
                        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                        scenario.onActivity(activity->{
                            View root=activity.findViewById(android.R.id.content);
                            EditText expression=(EditText)findDescription(root,"Calculation expression");
                            assertEquals(fieldHeight[0],expression.getHeight());
                            assertTrue("long expression scrolls inside its fixed field",expression.getScrollY()>0);
                            assertEquals(expression.length(),expression.getSelectionStart());
                            View equals=findDescription(root,"Equals");
                            for(int i=0;i<3;i++){
                                equals.performClick();
                                assertEquals(fieldHeight[0],expression.getHeight());
                                assertEquals(equalsHeight[0],equals.getHeight());
                            }
                        });
                    }
                }
            }
        }finally{
            LocalStore.theme(context,previousTheme);
            int restoreMode="Dark".equals(previousTheme)?AppCompatDelegate.MODE_NIGHT_YES
                    :"Auto".equals(previousTheme)?AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    :AppCompatDelegate.MODE_NIGHT_NO;
            AppCompatDelegate.setDefaultNightMode(restoreMode);
        }
    }

    @Test public void bothCalculatorsTransferResultsBackIntoExpressionForReuse() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        for (String id : new String[]{"simple","scientific"}) {
            try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, id))) {
                scenario.onActivity(activity -> {
                    View root = activity.findViewById(android.R.id.content);
                    EditText expression = (EditText) findDescription(root, "Calculation expression");
                    TextView result = (TextView) findDescription(root, "Calculation result");
                    assertNotNull(expression);assertNotNull(result);
                    expression.setText("25 + 25");
                    findDescription(root,"Equals").performClick();
                    assertEquals("50",expression.getText().toString());
                    findText(root,"×").performClick();
                    findText(root,"2").performClick();
                    assertEquals("100",result.getText().toString());
                    findDescription(root,"Equals").performClick();
                    assertEquals("100",expression.getText().toString());
                });
            }
        }
    }

    @Test public void sharedExpensesToolHasTheSamePersistentHeartHeader() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        boolean savedBefore = LocalStore.isFavourite(context, "shared_expenses");
        try {
            try (ActivityScenario<SharedExpensesActivity> scenario = ActivityScenario.launch(new Intent(context, SharedExpensesActivity.class))) {
                scenario.onActivity(activity -> {
                    View root = activity.findViewById(android.R.id.content);
                    TextView heading=findText(root,"Split Expenses");
                    assertNotNull(heading);
                    assertTrue("shared expense heading stays within the responsive type scale",
                            heading.getTextSize()>=12*context.getResources().getDisplayMetrics().scaledDensity-0.5f
                                    &&heading.getTextSize()<=context.getResources().getDimension(R.dimen.tool_heading)+0.5f);
                    View heart = findDescription(root, savedBefore ? "Remove from favourites" : "Add to favourites");
                    assertNotNull(heart);
                    heart.performClick();
                    assertEquals(!savedBefore, LocalStore.isFavourite(activity, "shared_expenses"));
                    assertNotNull(findDescription(root, savedBefore ? "Add to favourites" : "Remove from favourites"));
                });
            }
            try (ActivityScenario<SharedExpensesActivity> reopened = ActivityScenario.launch(new Intent(context, SharedExpensesActivity.class))) {
                reopened.onActivity(activity -> assertNotNull(findDescription(activity.findViewById(android.R.id.content),
                        savedBefore ? "Add to favourites" : "Remove from favourites")));
            }
        } finally {
            if (LocalStore.isFavourite(context, "shared_expenses") != savedBefore) LocalStore.toggleFavourite(context, "shared_expenses");
        }
    }

    private static Intent toolIntent(Context context,String id){return new Intent(context,ToolActivity.class).putExtra("tool_id",id);}
    private static void assertToolHeading(Context context,View root,String title){
        View heading=findDescription(root,title);
        assertNotNull("tool heading is visible: "+title,heading);
        assertTrue("tool heading is a TextView",heading instanceof TextView);
        float titleSize = ((TextView)heading).getTextSize();
        float minimumSize = 12 * context.getResources().getDisplayMetrics().scaledDensity;
        float maximumSize = context.getResources().getDimension(R.dimen.tool_heading);
        assertTrue("tool heading auto-sizes within the shared type scale: " + title,
                titleSize >= minimumSize - 0.5f && titleSize <= maximumSize + 0.5f);
        assertTrue("tool heading can wrap instead of being clipped: " + title, ((TextView)heading).getMaxLines() > 1);
    }

    private static int[] expressionFieldStyle(EditText expression) {
        assertNotNull(expression);
        View box = (View) expression.getParent();
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) expression.getLayoutParams();
        GradientDrawable card = (GradientDrawable) box.getBackground();
        ColorDrawable input = (ColorDrawable) expression.getBackground();
        return new int[]{expression.getMinLines(), expression.getMaxLines(), expression.getGravity(),
                Math.round(expression.getTextSize()), expression.getMinimumHeight(), expression.getPaddingLeft(),
                expression.getPaddingTop(), expression.getPaddingRight(), expression.getPaddingBottom(),
                params.width, params.height, params.topMargin, box.getPaddingLeft(), box.getPaddingTop(),
                box.getPaddingRight(), box.getPaddingBottom(), card.getColor().getDefaultColor(),
                Math.round(card.getCornerRadius()), input.getColor(), expression.getTextColors().getDefaultColor(),
                expression.getHintTextColors().getDefaultColor()};
    }
    private static View findDescription(View view,String description){
        if(description.contentEquals(view.getContentDescription()==null?"":view.getContentDescription()))return view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View found=findDescription(group.getChildAt(i),description);if(found!=null)return found;}}
        return null;
    }
    private static TextView findText(View view,String value){
        if(view instanceof TextView&&value.contentEquals(((TextView)view).getText()))return(TextView)view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){TextView found=findText(group.getChildAt(i),value);if(found!=null)return found;}}
        return null;
    }
    private static ScrollView findScrollView(View view){
        if(view instanceof ScrollView)return(ScrollView)view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){ScrollView found=findScrollView(group.getChildAt(i));if(found!=null)return found;}}
        return null;
    }
    private static void assertFullyVisible(View view){
        assertNotNull(view);Rect visible=new Rect();assertTrue("calculator key is on screen",view.getGlobalVisibleRect(visible));
        assertEquals("calculator key is not clipped",view.getHeight(),visible.height());
    }
}
