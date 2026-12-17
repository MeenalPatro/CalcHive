package com.equalora.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class ToolActivity extends AppCompatActivity {
    private int navy, purple, muted, surface;
    private final List<EditText> inputs=new ArrayList<>();private final List<TextView> fieldLabels=new ArrayList<>();private final List<LinearLayout> fieldRows=new ArrayList<>(); private Spinner from,to,baseFrom,matrixMode,modeSelector,durationUnit;private String calculationMode=""; private TextView result,resultHeading,resultDetails; private String id; private String lastResult,lastShareText;
    private String angleMode="DEG";
    private double memoryValue;
    private boolean memoryHasValue;
    private double currentExpressionValue;
    private boolean currentExpressionValueValid=true;
    private final List<Button> angleButtons=new ArrayList<>();
    private EditText calorieAgeInput,calorieWeightInput,calorieHeightInput,calorieDurationInput;
    private Spinner calorieSexSelector,calorieActivitySelector,calorieExerciseSelector,calorieGoalSelector;
    private TextView calorieAgeLabel,calorieWeightLabel,calorieHeightLabel,calorieDurationLabel,calorieSexLabel,calorieActivityLabel,calorieExerciseLabel,calorieGoalLabel;
    private LinearLayout calorieResults;
    private ScrollView contentScroll;
    private View resultContainer;
    private AddedToolScreens addedScreen;
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        ThemeController.apply(this);
        id=getIntent().getStringExtra("tool_id");
        if(id==null)id="simple";
        if(!ToolCatalog.isAvailable(id)){
            android.widget.Toast.makeText(this,"This tool is no longer available. Saved history is still available.",android.widget.Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if(id.equals("shared_expenses")){
            Intent intent=new Intent(this,SharedExpensesActivity.class);
            if(getIntent().getExtras()!=null)intent.putExtras(getIntent().getExtras());
            startActivity(intent);
            finish();
            return;
        }
        if(id.equals("world_clock")){
            startActivity(new Intent(this,WorldClockActivity.class));
            finish();
            overridePendingTransition(0,0);
            return;
        }
        CalculatorEngine.setDecimalPlaces(LocalStore.decimals(this));
        navy=getResources().getColor(R.color.textDark);
        muted=getResources().getColor(R.color.textLight);
        purple=toolAccent();
        surface=getResources().getColor(R.color.cardSurface);
        build();
        if(b!=null&&id.equals(b.getString("saved_tool_id"))) restoreTransientState(b);
        else restoreHistoryIfPresent();
    }

    @Override protected void onSaveInstanceState(Bundle out){
        out.putString("saved_tool_id",id);
        ArrayList<String> inputValues=new ArrayList<>();
        ArrayList<Integer> inputSelections=new ArrayList<>();
        ArrayList<EditText> editTexts=new ArrayList<>();
        collectEditTexts(findViewById(android.R.id.content),editTexts);
        for(EditText input:editTexts){
            inputValues.add(input.getText().toString());
            inputSelections.add(input.getSelectionStart());
        }
        out.putStringArrayList("saved_input_values",inputValues);
        out.putIntegerArrayList("saved_input_selections",inputSelections);
        ArrayList<Integer> spinnerValues=new ArrayList<>();
        ArrayList<Spinner> spinners=new ArrayList<>();
        collectSpinners(findViewById(android.R.id.content),spinners);
        for(Spinner spinner:spinners)spinnerValues.add(spinner.getSelectedItemPosition());
        out.putIntegerArrayList("saved_spinner_values",spinnerValues);
        ArrayList<Integer> radioValues=new ArrayList<>();
        ArrayList<RadioGroup> radioGroups=new ArrayList<>();
        collectRadioGroups(findViewById(android.R.id.content),radioGroups);
        for(RadioGroup group:radioGroups){
            int checked=group.getCheckedRadioButtonId();
            radioValues.add(checked==View.NO_ID?-1:group.indexOfChild(group.findViewById(checked)));
        }
        out.putIntegerArrayList("saved_radio_values",radioValues);
        ArrayList<Boolean> checkValues=new ArrayList<>();
        ArrayList<CheckBox> checks=new ArrayList<>();
        collectCheckBoxes(findViewById(android.R.id.content),checks);
        for(CheckBox check:checks)checkValues.add(check.isChecked());
        out.putSerializable("saved_check_values",checkValues);
        out.putString("saved_angle_mode",angleMode);
        out.putDouble("saved_memory_value",memoryValue);
        out.putBoolean("saved_memory_has_value",memoryHasValue);
        if(contentScroll!=null)out.putInt("saved_scroll_y",contentScroll.getScrollY());
        super.onSaveInstanceState(out);
    }

    private void restoreTransientState(Bundle state){
        angleMode=state.getString("saved_angle_mode","DEG");
        memoryValue=state.getDouble("saved_memory_value",0);
        memoryHasValue=state.getBoolean("saved_memory_has_value",false);
        ArrayList<EditText> editTexts=new ArrayList<>();
        collectEditTexts(findViewById(android.R.id.content),editTexts);
        ArrayList<String> inputValues=state.getStringArrayList("saved_input_values");
        ArrayList<Integer> inputSelections=state.getIntegerArrayList("saved_input_selections");
        if(inputValues!=null){
            int count=Math.min(editTexts.size(),inputValues.size());
            for(int i=0;i<count;i++){
                EditText input=editTexts.get(i);
                input.setText(inputValues.get(i));
                if(inputSelections!=null&&i<inputSelections.size()&&input.getText().length()>0){
                    int selection=Math.max(0,Math.min(inputSelections.get(i),input.getText().length()));
                    input.setSelection(selection);
                }
            }
        }
        restoreSpinnerSelections(state);
        restoreRadioSelections(state);
        restoreCheckSelections(state);
        updateAngleButtons();
        if(contentScroll!=null)contentScroll.post(()->contentScroll.scrollTo(0,state.getInt("saved_scroll_y",0)));
    }

    private void restoreSpinnerSelections(Bundle state){
        ArrayList<Spinner> spinners=new ArrayList<>();
        collectSpinners(findViewById(android.R.id.content),spinners);
        ArrayList<Integer> values=state.getIntegerArrayList("saved_spinner_values");
        if(values==null)return;
        for(int i=0;i<Math.min(spinners.size(),values.size());i++){
            Spinner spinner=spinners.get(i);
            if(spinner.getCount()>0)spinner.setSelection(Math.max(0,Math.min(values.get(i),spinner.getCount()-1)));
        }
    }

    private void restoreRadioSelections(Bundle state){
        ArrayList<RadioGroup> groups=new ArrayList<>();
        collectRadioGroups(findViewById(android.R.id.content),groups);
        ArrayList<Integer> values=state.getIntegerArrayList("saved_radio_values");
        if(values==null)return;
        for(int i=0;i<Math.min(groups.size(),values.size());i++){
            RadioGroup group=groups.get(i);
            int position=values.get(i);
            if(position>=0&&position<group.getChildCount())group.check(group.getChildAt(position).getId());
            else group.clearCheck();
        }
    }

    @SuppressWarnings("unchecked")
    private void restoreCheckSelections(Bundle state){
        ArrayList<CheckBox> checks=new ArrayList<>();
        collectCheckBoxes(findViewById(android.R.id.content),checks);
        ArrayList<Boolean> values=(ArrayList<Boolean>)state.getSerializable("saved_check_values");
        if(values==null)return;
        for(int i=0;i<Math.min(checks.size(),values.size());i++)checks.get(i).setChecked(values.get(i));
    }

    private void collectEditTexts(View view,List<EditText> output){
        if(view instanceof EditText){output.add((EditText)view);return;}
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++)collectEditTexts(((ViewGroup)view).getChildAt(i),output);
    }

    private void collectSpinners(View view,List<Spinner> output){
        if(view instanceof Spinner){output.add((Spinner)view);return;}
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++)collectSpinners(((ViewGroup)view).getChildAt(i),output);
    }

    private void collectRadioGroups(View view,List<RadioGroup> output){
        if(view instanceof RadioGroup){output.add((RadioGroup)view);return;}
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++)collectRadioGroups(((ViewGroup)view).getChildAt(i),output);
    }

    private void collectCheckBoxes(View view,List<CheckBox> output){
        if(view instanceof CheckBox){output.add((CheckBox)view);return;}
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++)collectCheckBoxes(((ViewGroup)view).getChildAt(i),output);
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);String newId=intent.getStringExtra("tool_id");if(newId!=null&&!newId.equals(id)){id=newId;navy=getResources().getColor(R.color.textDark);muted=getResources().getColor(R.color.textLight);purple=toolAccent();surface=getResources().getColor(R.color.cardSurface);inputs.clear();fieldLabels.clear();fieldRows.clear();build();}restoreHistoryIfPresent();}

    /** Shared, reference-inspired native layout used by every catalogue tool. */
    private void build(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(getResources().getColor(R.color.bgMain));
        root.addView(buildToolbar(),new LinearLayout.LayoutParams(-1,-2));
        ScrollView scroll=new ScrollView(this);contentScroll=scroll;scroll.setFillViewport(isExpressionTool());scroll.setClipToPadding(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout body=new LinearLayout(this){
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                if("scientific".equals(id)){
                    int mode = View.MeasureSpec.getMode(heightMeasureSpec);
                    int size = View.MeasureSpec.getSize(heightMeasureSpec);
                    if(mode == View.MeasureSpec.UNSPECIFIED && contentScroll != null){
                        int scrollHeight = contentScroll.getHeight();
                        int available = scrollHeight > 0 
                            ? (scrollHeight - contentScroll.getPaddingTop() - contentScroll.getPaddingBottom()) 
                            : size;
                        if(available >= dp(360)){
                            super.onMeasure(widthMeasureSpec, View.MeasureSpec.makeMeasureSpec(available, View.MeasureSpec.EXACTLY));
                            return;
                        }
                    }
                }
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            }
        };
        body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(16),dp(isExpressionTool()?2:8),dp(16),dp(isExpressionTool()?6:24));scroll.addView(body);
        if(id.equals("calorie_burn_gain"))buildCalorieBurnGainTool(body);else if(AddedToolScreens.handles(id))addedScreen=AddedToolScreens.build(this,id,body);else if(isExpressionTool())buildExpressionTool(body);else buildFormTool(body);
        if(!isExpressionTool())android.view.LayoutInflater.from(this).inflate(R.layout.view_bottom_navigation,root,true);
        setContentView(root);WindowLayout.apply(this);if(!isExpressionTool())BottomNav.bind(this,"Tools");
    }

    private LinearLayout buildToolbar(){
        return CalcHiveDesignSystem.toolHeader(this,id);
    }

    private void buildExpressionTool(LinearLayout body){
        boolean isSimple=id.equals("simple");
        EditText expression=createInput(CalculatorEngine.fields(id)[0],0);
        expression.setInputType(InputType.TYPE_NULL);
        expression.setSingleLine(false);
        expression.setHorizontallyScrolling(false);
        expression.setMinLines(1);
        expression.setMaxLines(Integer.MAX_VALUE);
        expression.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);
        expression.setVerticalScrollBarEnabled(true);
        expression.setScrollbarFadingEnabled(true);
        expression.setTextSize(18);
        expression.setGravity(Gravity.END|Gravity.TOP);
        expression.setPadding(0,dp(4),0,dp(2));
        expression.setHint("Enter an expression");
        expression.setBackgroundColor(Color.TRANSPARENT);
        expression.setContentDescription("Calculation expression");
        inputs.add(expression);LinearLayout expressionDisplay=makeExpressionDisplay(expression);resultContainer=expressionDisplay;
        if(id.equals("simple"))body.addView(expressionDisplay,wrapTop(0));else body.addView(expressionDisplay);
        expression.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){expression.setError(null);expression.post(()->{int cursor=expression.getSelectionStart();if(cursor>=0)expression.bringPointIntoView(cursor);});preview();}public void afterTextChanged(android.text.Editable e){}});

        if(id.equals("scientific")){
            angleButtons.clear();
            addFunctionRow(body,new String[]{"sin","cos","tan","log","ln"});
            addFunctionRow(body,new String[]{"√","x²","x³","xʸ","10ˣ"});
            addFunctionRow(body,new String[]{"asin","acos","atan","1/x","abs"});
            addFunctionRow(body,new String[]{"(",")","π","e","!"});
            addFunctionRow(body,new String[]{"DEG","RAD","GRAD","%","±"});
            addKeyRow(body,new String[]{"7","8","9","÷","×"},true,null);
            addKeyRow(body,new String[]{"4","5","6","−","+"},true,null);
            addKeyRow(body,new String[]{"1","2","3","C","⌫"},true,null);
            addKeyRow(body,new String[]{"0",".","="},true,null);
            updateAngleButtons();
        }else{
            View spacer=new View(this);body.addView(spacer,new LinearLayout.LayoutParams(-1,0,1f));
            addKeyRow(body,new String[]{"AC","⌫","%","÷"},false,null);
            addKeyRow(body,new String[]{"7","8","9","×"},false,null);
            addKeyRow(body,new String[]{"4","5","6","−"},false,null);
            addKeyRow(body,new String[]{"1","2","3","+"},false,null);
            addKeyRow(body,new String[]{"00","0",".","="},false,null);
        }
    }

    private LinearLayout makeExpressionDisplay(EditText expression){
        boolean isSci=id.equals("scientific");
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(12),dp(16),dp(8));
        CalcHiveDesignSystem.styleCard(this,box,20);
        LinearLayout modeRow=new LinearLayout(this);modeRow.setGravity(Gravity.CENTER_VERTICAL);box.addView(modeRow,new LinearLayout.LayoutParams(-1,dp(26)));
        TextView mode=text(isSci?"Scientific":"Standard",11,true,getResources().getColor(R.color.colorAccent));mode.setGravity(Gravity.CENTER);mode.setPadding(dp(10),dp(3),dp(10),dp(3));mode.setBackground(shape(getResources().getColor(R.color.bgBlueLight),getResources().getColor(R.color.outlineSoft),12));modeRow.addView(mode,new LinearLayout.LayoutParams(-2,dp(24)));
        View spacer=new View(this);modeRow.addView(spacer,new LinearLayout.LayoutParams(0,1,1));
        TextView history=text("◷  History",12,false,getResources().getColor(R.color.colorAccent));history.setGravity(Gravity.CENTER);history.setPadding(dp(8),dp(3),dp(8),dp(3));history.setBackground(shape(getResources().getColor(R.color.bgBlueLight),getResources().getColor(R.color.outlineSoft),12));history.setContentDescription("Open calculation history");modeRow.addView(history,new LinearLayout.LayoutParams(-2,dp(28)));CalcHiveDesignSystem.applyInteractionFeedback(this,history,history.getCurrentTextColor());history.setOnClickListener(v->openHistory());
        int expressionHeight=dp(isSci?42:64);
        expression.setTextColor(navy);expression.setHintTextColor(getResources().getColor(R.color.inputHint));expression.setMinHeight(expressionHeight);expression.setMaxHeight(expressionHeight);
        LinearLayout.LayoutParams inputParams=new LinearLayout.LayoutParams(-1,-2);inputParams.topMargin=dp(6);box.addView(expression,inputParams);
        if(!isSci){
            result=text("0",32,true,navy);result.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);result.setMaxLines(3);result.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);result.setContentDescription("Calculation result");result.setMinHeight(dp(40));box.addView(result);
        }else{
            result=text("0",24,true,navy);result.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);result.setMaxLines(3);result.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);result.setContentDescription("Calculation result");result.setMinHeight(dp(30));box.addView(result,wrapTop(4));
        }
        addResultActions(box);
        return box;
    }

    private void openHistory(){
        Intent intent=new Intent(this,MainActivity.class).putExtra("destination","History");
        startActivity(intent);
    }

    private void addMemoryRow(LinearLayout host,boolean scientific){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams rp=calculatorGridRowParams(scientific);if(!scientific){rp.height=dp(32);rp.topMargin=dp(6);}host.addView(row,rp);
        String[] labels={"MC","MR","M+","M−","MS"};String[] descriptions={"Memory clear","Memory recall","Memory add","Memory subtract","Memory store"};
        for(int i=0;i<labels.length;i++){
            final String operation=labels[i];Button button=bareButton(operation,getResources().getColor(R.color.calc_function_fg));button.setTextSize(11);button.setTypeface(Typeface.DEFAULT,Typeface.BOLD);button.setContentDescription(descriptions[i]);
            button.setBackground(shape(getResources().getColor(R.color.calc_function_bg),getResources().getColor(R.color.outlineSoft),12));
            CalcHiveDesignSystem.applyInteractionFeedback(this,button,button.getCurrentTextColor());
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-1,1);bp.setMargins(dp(3),0,dp(3),0);row.addView(button,bp);button.setOnClickListener(v->memoryAction(operation));
        }
    }

    private void addFunctionRow(LinearLayout host,String[] keys){addKeyRow(host,keys,true,null);}

    private void addScientificModeRow(LinearLayout host){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams rp=calculatorGridRowParams(true);host.addView(row,rp);
        for(String key:new String[]{"%","±","DEG","RAD","GRAD"}){
            Button button=keyButton(key,true);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-1,1);bp.setMargins(dp(2),0,dp(2),0);row.addView(button,bp);
            if(key.equals("DEG")||key.equals("RAD")||key.equals("GRAD")){angleButtons.add(button);button.setOnClickListener(v->setAngleMode(key));}
            else button.setOnClickListener(v->insertKey(key));
        }
        updateAngleButtons();
    }

    private void addKeyRow(LinearLayout host,String[] keys,boolean scientific,String wideKey){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams rp=calculatorGridRowParams(scientific);host.addView(row,rp);
        for(String key:keys){
            Button button=keyButton(key,scientific);
            int weight=1;
            if(scientific&&keys.length==3){
                if(key.equals("0")||key.equals("="))weight=2;
            }else if(wideKey!=null&&wideKey.equals(key)){
                weight=2;
            }
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-1,weight);
            bp.setMargins(dp(2),0,dp(2),0);
            row.addView(button,bp);
            if(key.equals("DEG")||key.equals("RAD")||key.equals("GRAD")){
                angleButtons.add(button);button.setOnClickListener(v->setAngleMode(key));
            }else if(key.equals("=")){
                button.setOnClickListener(v->calculate());
            }else{
                button.setOnClickListener(v->insertKey(key.equals("AC")?"C":key));
            }
        }
    }

    private void setAngleMode(String mode){angleMode=mode;updateAngleButtons();preview();}
    private void updateAngleButtons(){for(Button button:angleButtons){boolean selected=button.getText().toString().equals(angleMode);int foreground=selected?getResources().getColor(R.color.calc_operator_fg):getResources().getColor(R.color.calc_function_fg);button.setTextColor(foreground);button.setBackground(shape(selected?getResources().getColor(R.color.calc_operator_bg):getResources().getColor(R.color.calc_function_bg),selected?getResources().getColor(R.color.calc_operator_bg):getResources().getColor(R.color.outlineSoft),14));CalcHiveDesignSystem.applyInteractionFeedback(this,button,foreground);button.setContentDescription("Angle mode "+button.getText()+(selected?", selected":""));}}

    private void memoryAction(String operation){
        if(operation.equals("MC")){memoryValue=0;memoryHasValue=false;Toast.makeText(this,"Memory cleared",Toast.LENGTH_SHORT).show();return;}
        if(operation.equals("MR")){if(!memoryHasValue){Toast.makeText(this,"Memory is empty",Toast.LENGTH_SHORT).show();return;}insertTextAtCursor(decimalString(memoryValue));return;}
        if(!currentExpressionValueValid){Toast.makeText(this,"Enter a valid expression first",Toast.LENGTH_SHORT).show();return;}
        double current=currentExpressionValue;
        double updated;
        if(operation.equals("MS"))updated=current;
        else if(operation.equals("M+"))updated=(memoryHasValue?memoryValue:0)+current;
        else if(operation.equals("M−"))updated=(memoryHasValue?memoryValue:0)-current;
        else return;
        if(!Double.isFinite(updated)){Toast.makeText(this,"Memory result is outside the supported range.",Toast.LENGTH_SHORT).show();return;}
        memoryValue=updated;memoryHasValue=true;
        Toast.makeText(this,"Memory updated",Toast.LENGTH_SHORT).show();
    }

    private String decimalString(double value){return java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();}

    private void insertTextAtCursor(String text){
        EditText input=inputs.get(0);android.text.Editable editable=input.getText();
        int start=android.text.Selection.getSelectionStart(editable),end=android.text.Selection.getSelectionEnd(editable);
        if(start<0||end<0)start=end=input.length();
        if(start>end){int swap=start;start=end;end=swap;}
        editable.replace(start,end,text);input.setSelection(start+text.length());
    }

    private int calculatorRowHeight(boolean scientific){
        int heightDp=getResources().getConfiguration().screenHeightDp;
        float fontScale=getResources().getConfiguration().fontScale;
        if(scientific){
            int gap=calculatorRowGap(true);
            int availableKeypad=heightDp-334;
            int base=(availableKeypad-(9*gap))/9;
            if(base<28)base=28;
            else if(base>60)base=60;
            return Math.round(base*Math.max(1f,fontScale));
        }
        int base=heightDp<800?48:50;
        return Math.round(base*Math.max(1f,fontScale));
    }
    private int calculatorRowGap(boolean scientific){
        if(scientific){
            int heightDp=getResources().getConfiguration().screenHeightDp;
            if(heightDp<680)return 2;
            if(heightDp<800)return 3;
            if(heightDp<860)return 4;
            if(heightDp<920)return 5;
            return 6;
        }
        return 4;
    }
    private LinearLayout.LayoutParams calculatorGridRowParams(boolean scientific){
        LinearLayout.LayoutParams params=wrapTop(calculatorRowGap(scientific));
        if(isExpressionTool()){params.height=0;params.weight=1f;}
        else params.height=dp(calculatorRowHeight(scientific));
        return params;
    }

    private void buildFormTool(LinearLayout body){
        LinearLayout form=card();form.setPadding(dp(14),dp(13),dp(14),dp(14));body.addView(form);
        addSectionTitle(form,hasUnits()?"Conversion details":"Enter your values",toolAccent());
        String[] labels=CalculatorEngine.fields(id);
        for(int i=0;i<labels.length;i++){
            String caption=fieldCaption(labels[i]);String hint=inputHint(labels[i]);
            EditText input=createInput(labels[i],i);inputs.add(input);
            if(id.equals("matrix")){
                LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams rowParams=wrapTop(i==0?10:12);form.addView(row,rowParams);
                TextView icon=text("↔",18,true,toolAccent());icon.setGravity(Gravity.CENTER);icon.setBackground(shape(ToolCategoryTheme.iconSurface(this,ToolCatalog.find(id).category),getResources().getColor(R.color.outlineSoft),14));row.addView(icon,new LinearLayout.LayoutParams(dp(40),dp(42)));
                TextView fieldLabel=text(caption,14,true,navy);fieldLabel.setPadding(dp(10),0,0,0);fieldLabels.add(fieldLabel);row.addView(fieldLabel,new LinearLayout.LayoutParams(0,-2,1));
                input.setHint(hint);input.setGravity(Gravity.TOP|Gravity.START);input.setMinimumHeight(dp(82));LinearLayout.LayoutParams ep=wrapTop(5);form.addView(input,ep);
            }else{
                LinearLayout row=CalcHiveDesignSystem.toolInputRow(this,id,caption,hint,input);fieldRows.add(row);
                LinearLayout.LayoutParams rowParams=wrapTop(i==0?10:8);form.addView(row,rowParams);
                fieldLabels.add((TextView)CalcHiveDesignSystem.inputCopyBlock(row).getChildAt(0));
            }
            if(isDateField(i))attachDatePicker(input);
        }
        if(id.equals("number_base")){addLabeledSpinner(form,"Input number base",new String[]{"Binary · base 2","Octal · base 8","Decimal · base 10","Hexadecimal · base 16"},0);baseFrom=lastSpinner(form);}
        if(id.equals("matrix")){addLabeledSpinner(form,"Operation",new String[]{"Add matrices (+)","Subtract matrices (−)","Multiply matrices (×)","Determinant of A"},1);matrixMode=lastSpinner(form);}
        if(id.equals("emi")||id.equals("loan")){addLabeledSpinner(form,"Duration Unit",new String[]{"By Months","By Years"},1);durationUnit=lastSpinner(form);}
        String[] modes=operationModes();if(modes!=null){addLabeledSpinner(form,modeLabel(),modes,2);modeSelector=lastSpinner(form);calculationMode=operationValue(0);updateModeHints(0);modeSelector.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?>p){}public void onItemSelected(android.widget.AdapterView<?>p,android.view.View v,int position,long item){calculationMode=operationValue(position);updateModeHints(position);if(hasUnits())preview();}});}
        if(hasUnits())addUnitPicker(body);
        View note=informationCard();if(note!=null)body.addView(note,wrapTop(10));
        LinearLayout actions=new LinearLayout(this);actions.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams ap=wrapTop(12);body.addView(actions,ap);
        Button calculate=primaryButton(hasUnits()?"Convert  →":"Calculate  →");actions.addView(calculate,new LinearLayout.LayoutParams(-1,dp(54)));
        Button reset=secondaryButton("Reset");reset.setTextSize(13);reset.setMinHeight(dp(40));reset.setMinimumHeight(dp(40));LinearLayout.LayoutParams resetParams=new LinearLayout.LayoutParams(-2,dp(40));resetParams.gravity=Gravity.END;resetParams.topMargin=dp(4);actions.addView(reset,resetParams);reset.setOnClickListener(v->resetForm());calculate.setOnClickListener(v->calculate());
        LinearLayout output=makeResultCard();resultContainer=output;LinearLayout.LayoutParams op=wrapTop(12);body.addView(output,op);
        if(hasUnits())attachLiveConversion();
    }

    private void buildCalorieBurnGainTool(LinearLayout body){
        LinearLayout personal=calorieSection("Personal details");
        calorieAgeInput=addCalorieInput(personal,"Age (years)","For adults, 18–120 years",InputType.TYPE_CLASS_NUMBER);
        calorieSexSelector=addCalorieSpinner(personal,"Sex used for BMR equation",CalorieBurnGainCalculator.SEX_OPTIONS);
        calorieWeightInput=addCalorieInput(personal,"Current weight (kg)","Enter weight in kilograms",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        calorieHeightInput=addCalorieInput(personal,"Height (cm)","Enter height in centimetres",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        body.addView(personal,wrapTop(0));

        LinearLayout daily=calorieSection("Daily activity");
        calorieActivitySelector=addCalorieSpinner(daily,"Usual activity level",CalorieBurnGainCalculator.ACTIVITY_OPTIONS);
        body.addView(daily,wrapTop(10));

        LinearLayout exercise=calorieSection("Exercise details");
        calorieExerciseSelector=addCalorieSpinner(exercise,"Exercise or activity",CalorieBurnGainCalculator.EXERCISE_OPTIONS);
        calorieDurationInput=addCalorieInput(exercise,"Exercise duration (minutes)","Enter whole minutes",InputType.TYPE_CLASS_NUMBER);
        body.addView(exercise,wrapTop(10));

        LinearLayout goal=calorieSection("Your goal");
        calorieGoalSelector=addCalorieSpinner(goal,"Weight goal",CalorieBurnGainCalculator.GOAL_OPTIONS);
        body.addView(goal,wrapTop(10));

        LinearLayout actions=new LinearLayout(this);actions.setOrientation(LinearLayout.VERTICAL);actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsParams=wrapTop(12);body.addView(actions,actionsParams);
        Button reset=secondaryButton("Reset"),calculate=primaryButton("Calculate");
        reset.setContentDescription("Reset calorie calculator");calculate.setContentDescription("Calculate calorie estimates");
        actions.addView(calculate,new LinearLayout.LayoutParams(-1,dp(54)));reset.setTextSize(13);reset.setMinHeight(dp(40));reset.setMinimumHeight(dp(40));LinearLayout.LayoutParams resetParams=new LinearLayout.LayoutParams(-2,dp(40));resetParams.gravity=Gravity.END;resetParams.topMargin=dp(4);actions.addView(reset,resetParams);
        reset.setOnClickListener(v->resetCalorieCalculator());calculate.setOnClickListener(v->calculateCalories());

        calorieResults=new LinearLayout(this);resultContainer=calorieResults;calorieResults.setOrientation(LinearLayout.VERTICAL);
        body.addView(calorieResults,wrapTop(14));
        showCaloriePlaceholder();

        LinearLayout safety=card();safety.setPadding(dp(14),dp(13),dp(14),dp(13));
        safety.setBackground(shape(surface,getResources().getColor(R.color.outlineSoft),16));
        TextView safetyText=text("ⓘ  Results are estimates for general informational use and are not a medical diagnosis or personalised nutrition prescription. Individual needs vary. Consult a qualified healthcare professional or registered dietitian for personalised advice, especially if you are underweight or have a medical condition.",12,false,muted);
        safetyText.setLineSpacing(dp(2),1f);safety.addView(safetyText);body.addView(safety,wrapTop(12));
    }

    private LinearLayout calorieSection(String title){
        LinearLayout section=card();section.setPadding(dp(15),dp(14),dp(15),dp(15));
        addSectionTitle(section,title,toolAccent());return section;
    }

    private EditText addCalorieInput(LinearLayout parent,String caption,String hint,int inputType){
        EditText field=new EditText(this);field.setHint(hint);field.setSingleLine(true);
        field.setInputType(inputType);CalcHiveDesignSystem.styleInput(this,field,52);
        field.setContentDescription(caption);LinearLayout row=CalcHiveDesignSystem.toolInputRow(this,id,caption,hint,field);LinearLayout.LayoutParams rowParams=wrapTop(10);parent.addView(row,rowParams);TextView label=(TextView)CalcHiveDesignSystem.inputCopyBlock(row).getChildAt(0);
        if(caption.startsWith("Age")){calorieAgeLabel=label;return field;}
        if(caption.startsWith("Current weight")){calorieWeightLabel=label;return field;}
        if(caption.startsWith("Height")){calorieHeightLabel=label;return field;}
        calorieDurationLabel=label;return field;
    }

    private Spinner addCalorieSpinner(LinearLayout parent,String caption,List<String> choices){
        TextView label=text(caption,12,true,navy);Spinner selector=spinner(choices.toArray(new String[0]));selector.setContentDescription(caption);CalcHiveDesignSystem.styleSpinner(this,selector,50);
        boolean stacked=getResources().getConfiguration().screenWidthDp<360;
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(dp(72));
        TextView icon=text("▤",18,true,toolAccent());icon.setGravity(Gravity.CENTER);icon.setBackground(shape(ToolCategoryTheme.iconSurface(this,ToolCatalog.find(id).category),getResources().getColor(R.color.outlineSoft),15));
        LinearLayout copy=new LinearLayout(this);copy.setOrientation(LinearLayout.VERTICAL);copy.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);cp.leftMargin=dp(10);cp.rightMargin=dp(stacked?0:8);
        label.setTextSize(14);copy.addView(label);TextView hint=text("Choose an option",12,false,muted);LinearLayout.LayoutParams hp=wrapTop(3);copy.addView(hint,hp);
        if(stacked){
            row.setOrientation(LinearLayout.VERTICAL);row.setGravity(Gravity.START);row.setMinimumHeight(0);
            LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.addView(icon,new LinearLayout.LayoutParams(dp(44),dp(48)));header.addView(copy,cp);
            row.addView(header,new LinearLayout.LayoutParams(-1,-2));LinearLayout.LayoutParams selectorParams=new LinearLayout.LayoutParams(-1,-2);selectorParams.topMargin=dp(8);row.addView(selector,selectorParams);
        }else{
            row.addView(icon,new LinearLayout.LayoutParams(dp(44),dp(48)));row.addView(copy,cp);row.addView(selector,new LinearLayout.LayoutParams(0,-2,1.08f));
        }
        parent.addView(row,wrapTop(10));
        switch(caption){case "Sex used for BMR equation":calorieSexLabel=label;break;case "Usual activity level":calorieActivityLabel=label;break;case "Exercise or activity":calorieExerciseLabel=label;break;default:calorieGoalLabel=label;break;}
        return selector;
    }

    private void calculateCalories(){calculateCalories(true);}
    private void calculateCalories(boolean save){
        clearCalorieErrors();
        showCaloriePlaceholder();
        try{
            CalorieBurnGainCalculator.Result estimate=CalorieBurnGainCalculator.calculate(
                    calorieAgeInput.getText().toString(),selected(calorieSexSelector),
                    calorieWeightInput.getText().toString(),calorieHeightInput.getText().toString(),
                    selected(calorieActivitySelector),selected(calorieExerciseSelector),
                    calorieDurationInput.getText().toString(),selected(calorieGoalSelector));
            renderCalorieResults(estimate);
            String inputSummary="Age "+estimate.age+" · "+estimate.sex+" · "+formatCalories(parsePositive(calorieWeightInput))+" kg · "+formatCalories(parsePositive(calorieHeightInput))+" cm · "+estimate.activity+" · "+estimate.exercise+" "+estimate.durationMinutes+" min · "+estimate.goal;
            String resultSummary="BMR "+formatCalories(estimate.bmr)+" kcal/day · maintenance "+formatCalories(estimate.maintenanceCalories)+" kcal/day · target "+formatCalories(estimate.targetCalories)+" kcal/day · workout "+formatCalories(estimate.exerciseCalories)+" kcal";
            lastResult=resultSummary;lastShareText=ToolCatalog.find(id).name+"\n"+inputSummary+"\n"+resultSummary;
            if(save){
                JSONObject extra=new JSONObject();
                try{
                    extra.put("age",calorieAgeInput.getText().toString());
                    extra.put("sex",calorieSexSelector.getSelectedItemPosition());
                    extra.put("weight",calorieWeightInput.getText().toString());
                    extra.put("height",calorieHeightInput.getText().toString());
                    extra.put("activity",calorieActivitySelector.getSelectedItemPosition());
                    extra.put("exercise",calorieExerciseSelector.getSelectedItemPosition());
                    extra.put("duration",calorieDurationInput.getText().toString());
                    extra.put("goal",calorieGoalSelector.getSelectedItemPosition());
                }catch(JSONException ignored){}
                LocalStore.saveHistory(this,id,inputSummary,resultSummary,extra);
                scrollToResult(calorieResults);
                if(LocalStore.vibration(this))getWindow().getDecorView().performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
            }
        }catch(CalorieBurnGainCalculator.ValidationException ex){
            if(save)showCalorieError(ex);
        }
    }

    private double parsePositive(EditText input){return Double.parseDouble(input.getText().toString().trim());}

    private void renderCalorieResults(CalorieBurnGainCalculator.Result estimate){
        calorieResults.removeAllViews();calorieResults.setVisibility(View.VISIBLE);
        LinearLayout daily=card();daily.setPadding(dp(16),dp(15),dp(16),dp(14));
        TextView dailyTitle=text("Daily calorie estimates",16,true,toolAccent());daily.addView(dailyTitle);
        addCalorieResultRow(daily,"Estimated BMR",formatCalories(estimate.bmr)+" kcal/day");
        addCalorieResultRow(daily,"Estimated maintenance",formatCalories(estimate.maintenanceCalories)+" kcal/day");
        addCalorieResultRow(daily,"Selected goal",estimate.goal);
        addCalorieResultRow(daily,"Daily calorie surplus",estimate.dailySurplus==0?"None":"+"+formatCalories(estimate.dailySurplus)+" kcal/day");
        addCalorieResultRow(daily,"Estimated target",formatCalories(estimate.targetCalories)+" kcal/day");
        TextView dailyNote=text("BMR uses the Mifflin–St Jeor equation and the selected sex-specific constant. Maintenance is BMR × your usual activity multiplier. These are starting estimates; actual calorie needs vary.",13,false,muted);dailyNote.setLineSpacing(dp(2),1f);LinearLayout.LayoutParams dailyNoteParams=wrapTop(8);daily.addView(dailyNote,dailyNoteParams);
        if("Gain weight more quickly".equals(estimate.goal)){TextView caution=text("The 500 kcal/day surplus is only a starting estimate; faster gain is not suitable for everyone.",13,true,toolAccent());LinearLayout.LayoutParams cautionParams=wrapTop(7);daily.addView(caution,cautionParams);}
        calorieResults.addView(daily);

        LinearLayout workout=card();workout.setPadding(dp(16),dp(15),dp(16),dp(14));
        LinearLayout.LayoutParams workoutParams=wrapTop(10);calorieResults.addView(workout,workoutParams);
        TextView workoutTitle=text("Exercise session estimate",16,true,toolAccent());workout.addView(workoutTitle);
        addCalorieResultRow(workout,"Selected activity",estimate.exercise);
        addCalorieResultRow(workout,"Duration",estimate.durationMinutes+" minutes");
        addCalorieResultRow(workout,"Estimated calories burned",formatCalories(estimate.exerciseCalories)+" kcal");
        TextView workoutNote=text("MET-based estimate ("+formatCalories(estimate.met)+" MET). Actual energy use varies with pace, intensity, fitness level, and individual characteristics.",12,false,muted);workoutNote.setLineSpacing(dp(2),1f);LinearLayout.LayoutParams workoutNoteParams=wrapTop(8);workout.addView(workoutNote,workoutNoteParams);
        TextView separate=text("Workout calories are shown separately and are not added to your daily target, to avoid double-counting usual activity.",12,true,navy);separate.setLineSpacing(dp(2),1f);LinearLayout.LayoutParams separateParams=wrapTop(7);workout.addView(separate,separateParams);
    }

    private void addCalorieResultRow(LinearLayout parent,String caption,String value){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams rowParams=wrapTop(8);parent.addView(row,rowParams);
        TextView label=text(caption,13,false,muted);row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        TextView amount=text(value,15,true,navy);amount.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);amount.setMaxWidth(dp(205));row.addView(amount);
    }

    private void showCalorieError(CalorieBurnGainCalculator.ValidationException ex){
        TextView fieldLabel=null;EditText input=null;
        switch(ex.field){
            case AGE:fieldLabel=calorieAgeLabel;input=calorieAgeInput;break;
            case WEIGHT:fieldLabel=calorieWeightLabel;input=calorieWeightInput;break;
            case HEIGHT:fieldLabel=calorieHeightLabel;input=calorieHeightInput;break;
            case DURATION:fieldLabel=calorieDurationLabel;input=calorieDurationInput;break;
            case SEX:fieldLabel=calorieSexLabel;break;
            case ACTIVITY:fieldLabel=calorieActivityLabel;break;
            case EXERCISE:fieldLabel=calorieExerciseLabel;break;
            case GOAL:fieldLabel=calorieGoalLabel;break;
        }
        if(input!=null){input.setError(ex.getMessage());input.requestFocus();}else if(fieldLabel!=null){fieldLabel.setError(ex.getMessage());}
        Toast.makeText(this,ex.getMessage(),Toast.LENGTH_LONG).show();
    }

    private void clearCalorieErrors(){
        for(EditText input:new EditText[]{calorieAgeInput,calorieWeightInput,calorieHeightInput,calorieDurationInput})if(input!=null)input.setError(null);
        for(TextView label:new TextView[]{calorieAgeLabel,calorieWeightLabel,calorieHeightLabel,calorieDurationLabel,calorieSexLabel,calorieActivityLabel,calorieExerciseLabel,calorieGoalLabel})if(label!=null)label.setError(null);
    }

    private void resetCalorieCalculator(){
        for(EditText input:new EditText[]{calorieAgeInput,calorieWeightInput,calorieHeightInput,calorieDurationInput})if(input!=null)input.setText("");
        for(Spinner selector:new Spinner[]{calorieSexSelector,calorieActivitySelector,calorieExerciseSelector,calorieGoalSelector})if(selector!=null)selector.setSelection(0);
        clearCalorieErrors();if(calorieResults!=null)showCaloriePlaceholder();lastResult=null;lastShareText=null;
    }

    private void showCaloriePlaceholder(){
        if(calorieResults==null)return;
        calorieResults.removeAllViews();calorieResults.setVisibility(View.VISIBLE);
        LinearLayout placeholder=card();placeholder.setPadding(dp(16),dp(18),dp(16),dp(18));
        TextView title=text("Your calorie estimates",16,true,navy);title.setGravity(Gravity.CENTER);placeholder.addView(title);
        TextView message=text("Your daily calorie and exercise results will appear here after you calculate.",13,false,muted);message.setGravity(Gravity.CENTER);message.setLineSpacing(dp(2),1f);LinearLayout.LayoutParams messageParams=wrapTop(7);placeholder.addView(message,messageParams);
        calorieResults.addView(placeholder,new LinearLayout.LayoutParams(-1,-2));
    }

    private String selected(Spinner selector){Object value=selector.getSelectedItem();return value==null?null:value.toString();}
    private String formatCalories(double value){return java.text.NumberFormat.getIntegerInstance(java.util.Locale.getDefault()).format(Math.round(value));}

    private EditText createInput(String label,int index){
        EditText e=new EditText(this);e.setHint(inputHint(label));e.setSingleLine(!isMultilineTool());e.setSelectAllOnFocus(false);
        if(id.equals("simple")||id.equals("scientific")){e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);}
        else if(id.equals("number_base")||id.equals("sgpa")||id.equals("statistics")||id.equals("matrix")){e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|(isMultilineTool()?InputType.TYPE_TEXT_FLAG_MULTI_LINE:0));}
        else if(isDateField(index)){e.setInputType(InputType.TYPE_NULL);e.setFocusable(false);e.setClickable(true);}
        else e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
        e.setSingleLine(!isMultilineTool());
        CalcHiveDesignSystem.styleInput(this,e,54);
        if(id.equals("matrix")){e.setGravity(Gravity.CENTER);}
        return e;
    }

    private void addUnitPicker(LinearLayout body){
        LinearLayout units=card();units.setPadding(dp(14),dp(13),dp(14),dp(14));LinearLayout.LayoutParams up=wrapTop(10);body.addView(units,up);addSectionTitle(units,"Units",toolAccent());
        LinearLayout captions=new LinearLayout(this);LinearLayout.LayoutParams cap=wrapTop(8);units.addView(captions,cap);captions.addView(text("From",12,true,muted),new LinearLayout.LayoutParams(0,-2,1));captions.addView(text("To",12,true,muted),new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams rp=wrapTop(4);units.addView(row,rp);
        String[] names=CalculatorEngine.units(id);from=spinner(names);to=spinner(names);row.addView(from,new LinearLayout.LayoutParams(0,-2,1));TextView swap=text("⇄",19,true,getResources().getColor(R.color.colorAccent));swap.setGravity(Gravity.CENTER);swap.setBackground(shape(getResources().getColor(R.color.bgBlueLight),getResources().getColor(R.color.outlineSoft),14));LinearLayout.LayoutParams sw=new LinearLayout.LayoutParams(dp(42),dp(42));sw.setMargins(dp(6),0,dp(6),0);row.addView(swap,sw);row.addView(to,new LinearLayout.LayoutParams(0,-2,1));to.setSelection(names.length>1?1:0);swap.setContentDescription("Swap units");swap.setOnClickListener(v->{int selectedFrom=from.getSelectedItemPosition(),selectedTo=to.getSelectedItemPosition();from.setSelection(selectedTo);to.setSelection(selectedFrom);if(id.equals("currency")&&selectedFrom!=selectedTo)invertManualCurrencyRate();});
        CalcHiveDesignSystem.applyInteractionFeedback(this,swap,swap.getCurrentTextColor());
        from.setOnItemSelectedListener(unitSelectionListener());to.setOnItemSelectedListener(unitSelectionListener());
    }

    private android.widget.AdapterView.OnItemSelectedListener unitSelectionListener(){return new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?>p){}public void onItemSelected(android.widget.AdapterView<?>p,android.view.View v,int position,long item){preview();}};}

    private void invertManualCurrencyRate(){
        if(inputs.size()<2)return;
        EditText rateField=inputs.get(1);String entered=rateField.getText().toString().trim();
        if(entered.isEmpty())return;
        try{
            double rate=Double.parseDouble(entered);
            if(!Double.isFinite(rate)||rate<=0)return;
            double inverse=1.0/rate;
            if(!Double.isFinite(inverse)||inverse<=0){rateField.setText("");rateField.setError("Enter a rate that can be reversed.");return;}
            rateField.setText(decimalString(inverse));
        }catch(NumberFormatException ignored){/* Keep invalid text so the calculator can explain it. */}
    }

    private Button keyButton(String key,boolean scientific){
        boolean equals=key.equals("="),operator=key.matches("[÷×−+]");
        boolean clear=key.equals("C")||key.equals("AC"),function=scientific&&key.matches("sin|cos|tan|asin|acos|atan|log|ln|√|x²|x³|xʸ|10ˣ|1/x|abs|[()πe!]");
        boolean mode=key.equals("DEG")||key.equals("RAD")||key.equals("GRAD");
        boolean backspace=key.equals("⌫");
        int bg=operator?getResources().getColor(R.color.calc_operator_bg)
                :clear?getResources().getColor(R.color.calc_clear_bg)
                :backspace?(scientific?getResources().getColor(R.color.calc_clear_bg):getResources().getColor(R.color.calc_backspace_bg))
                :function||key.equals("%")||key.equals("±")?getResources().getColor(R.color.calc_function_bg)
                :getResources().getColor(R.color.cardSurface);
        int fg=operator?getResources().getColor(R.color.calc_operator_fg)
                :equals?getResources().getColor(R.color.calc_equals_fg)
                :clear?getResources().getColor(R.color.calc_clear_fg)
                :backspace?(scientific?getResources().getColor(R.color.calc_clear_fg):getResources().getColor(R.color.calc_backspace_fg))
                :function||key.equals("%")||key.equals("±")?getResources().getColor(R.color.calc_function_fg)
                :navy;
        Button button=bareButton(key,fg);
        button.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        int textSize;
        if(scientific){
            button.setPadding(dp(2),dp(1),dp(2),dp(1));
            if(operator||equals)textSize=21;
            else if(key.matches("[0-9.]"))textSize=20;
            else if(clear||backspace)textSize=17;
            else if(key.matches("[()πe!√]"))textSize=18;
            else if(mode||key.matches("asin|acos|atan|10ˣ|1/x|abs|GRAD"))textSize=14;
            else textSize=15;
        }else{
            textSize=clear?17:backspace?18:(operator||equals)?22:20;
        }
        button.setTextSize(textSize);
        int stroke=equals?getResources().getColor(R.color.calc_equals_end):operator?getResources().getColor(R.color.calc_operator_bg):getResources().getColor(R.color.outlineSoft);
        button.setBackground(equals?shape(getResources().getColor(R.color.calc_equals_end),stroke,14):shape(bg,stroke,14));
        CalcHiveDesignSystem.applyInteractionFeedback(this,button,fg);
        if(!scientific&&!operator&&!equals)button.setElevation(dp(1));
        button.setContentDescription(key.equals("⌫")?"Backspace":key.equals("±")?"Toggle sign":key.equals("=")?"Equals":key.equals("AC")?"Clear all":key);
        return button;
    }

    private void insertKey(String key){
        EditText input=inputs.get(0);String current=input.getText().toString();int cursor=Math.max(0,input.getSelectionStart());String insert=key;
        if(key.equals("=")){calculate();return;}
        if(key.equals("C")){input.setText("");return;}
        if(key.equals("⌫")){if(cursor>0)input.getText().delete(cursor-1,cursor);return;}
        if(key.equals("±")){
            if(current.trim().isEmpty())insert="-";
            else if(current.equals("-")){input.setText("");return;}
            else if(isNegatedParenthesized(current)){input.setText(current.substring(2,current.length()-1));input.setSelection(input.length());return;}
            else{input.setText("-("+current+")");input.setSelection(input.length());return;}
        }
        if(key.matches("sin|cos|tan|asin|acos|atan|log|ln|abs"))insert=key+"(";
        else if(key.equals("√"))insert="sqrt(";
        else if(key.equals("x²"))insert="^2";
        else if(key.equals("x³"))insert="^3";
        else if(key.equals("xʸ"))insert="^";
        else if(key.equals("10ˣ"))insert="10^";
        else if(key.equals("π"))insert="pi";
        else if(key.equals("1/x")){if(!current.trim().isEmpty()){input.setText("1/("+current+")");input.setSelection(input.length());}return;}
        input.getText().insert(Math.min(cursor,input.length()),insert);
    }

    private static boolean isNegatedParenthesized(String text){
        if(!text.startsWith("-(")||!text.endsWith(")"))return false;
        int depth=0;
        for(int i=1;i<text.length();i++){
            char c=text.charAt(i);
            if(c=='(')depth++;
            else if(c==')'){
                depth--;
                if(depth==0)return i==text.length()-1;
            }
        }
        return false;
    }

    private LinearLayout makeResultCard(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(15),dp(16),dp(10));CalcHiveDesignSystem.styleCard(this,box,18);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);box.addView(top);
        TextView badge=text("RESULT",11,true,getResources().getColor(R.color.colorAccent));badge.setPadding(dp(8),dp(3),dp(8),dp(3));badge.setBackground(shape(getResources().getColor(R.color.bgBlueLight),getResources().getColor(R.color.bgBlueLight),10));top.addView(badge);
        resultHeading=text("Your result will appear here",12,false,muted);resultHeading.setGravity(Gravity.END);top.addView(resultHeading,new LinearLayout.LayoutParams(0,-2,1));
        result=text("—",25,true,navy);result.setPadding(0,dp(10),0,dp(4));result.setMinHeight(dp(44));box.addView(result);
        resultDetails=text("",13,false,muted);resultDetails.setLineSpacing(dp(2),1f);resultDetails.setVisibility(android.view.View.GONE);box.addView(resultDetails);
        addResultActions(box);return box;
    }

    private void addResultActions(LinearLayout parent){
        int actionHeight=48;
        LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams ap=wrapTop(isExpressionTool()?0:4);ap.height=dp(actionHeight);parent.addView(actions,ap);
        Button copy=CalcHiveDesignSystem.actionButton(this,"Copy",CalcHiveDesignSystem.ButtonStyle.UTILITY),share=CalcHiveDesignSystem.actionButton(this,"Share",CalcHiveDesignSystem.ButtonStyle.UTILITY);copy.setTextSize(isExpressionTool()?12:14);share.setTextSize(isExpressionTool()?12:14);copy.setContentDescription("Copy result");share.setContentDescription("Share result");actions.addView(copy,new LinearLayout.LayoutParams(-2,dp(actionHeight)));LinearLayout.LayoutParams shareParams=new LinearLayout.LayoutParams(-2,dp(actionHeight));shareParams.leftMargin=dp(4);actions.addView(share,shareParams);
        copy.setOnClickListener(v->{if(lastResult==null){Toast.makeText(this,"Calculate a result first",Toast.LENGTH_SHORT).show();return;}((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("CalcHive result",lastResult));Toast.makeText(this,"Result copied",Toast.LENGTH_SHORT).show();});
        share.setOnClickListener(v->{if(lastShareText==null){Toast.makeText(this,"Calculate a result first",Toast.LENGTH_SHORT).show();return;}Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,lastShareText);startActivity(Intent.createChooser(i,"Share result"));});
    }

    private void addSectionTitle(LinearLayout parent,String label,int color){TextView title=text(label,15,true,navy);parent.addView(title);View rule=new View(this);rule.setBackgroundColor(color);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(30),dp(3));p.topMargin=dp(6);parent.addView(rule);}
    private View informationCard(){String note=null;if(id.equals("currency"))note="Manual exchange rate · Enter a rate you have verified. This tool does not use live rates.";else if(id.equals("land"))note="Reference · Bigha uses the West Bengal convention (about 1,338 m²); regional values vary.";else if(id.equals("bmi"))note="Health note · Adult BMI is a screening reference, not a diagnosis.";else if(id.equals("water"))note="Estimate only · Health conditions, climate, and activity can change fluid needs.";else if(id.equals("cgpa_percent")||id.equals("percent_cgpa")||id.equals("sgpa"))note="Academic note · Conversion rules vary by institution. Review your university's formula.";else if(id.equals("sip")||id.equals("loan")||id.equals("fd_rd"))note="Estimate only · Results depend on the assumptions entered and may differ from provider terms.";if(note==null)return null;LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(13),dp(11),dp(13),dp(11));CalcHiveDesignSystem.styleSurface(this,card,categorySurface(),getResources().getColor(R.color.outlineSoft),16);TextView message=text("ⓘ  "+note,12,false,navy);message.setLineSpacing(dp(2),1f);card.addView(message);return card;}

    private void addLabeledSpinner(LinearLayout parent,String caption,String[] values,int key){TextView label=text(caption,12,true,navy);LinearLayout.LayoutParams lp=wrapTop(10);parent.addView(label,lp);Spinner selector=spinner(values);LinearLayout.LayoutParams sp=wrapTop(5);sp.height=-2;parent.addView(selector,sp);if(key==0)selector.setSelection(2);}
    private Spinner lastSpinner(LinearLayout parent){return (Spinner)parent.getChildAt(parent.getChildCount()-1);}
    private String modeLabel(){if(id.equals("percentage"))return "Calculation";if(id.equals("bmi"))return "Height format";if(id.equals("gst"))return "Tax action";if(id.equals("fd_rd"))return "Deposit type";if(id.equals("days"))return "Date range";if(id.equals("formula"))return "Formula";return "Calculation mode";}
    private String inputHint(String label){if(id.equals("tip_split")&&label.startsWith("Tip (%)"))return "Optional · leave blank for 0%";if(id.equals("statistics"))return "Enter numbers (e.g. 10, 20, 30, 40)";if(label.startsWith("Expression"))return "Example: 12 × (4 + 2)";if(label.contains("optional"))return "Optional";if(label.startsWith("Matrix A"))return "Example: 1,2;3,4";if(label.startsWith("Matrix B"))return "Optional for determinant";if(label.startsWith("Numbers separated"))return "Example: 12, 15, 7, 9, 14";if(label.startsWith("Semester SGPAs"))return "Example: 8.2, 8.5, 7.9";if(label.startsWith("Semester credits"))return "Optional · e.g. 18, 20, 16";if(label.contains("yyyy-MM-dd"))return "Tap to choose a date";if(label.startsWith("Manual rate"))return "Enter exchange rate";if(label.startsWith("Ingredient density"))return "Optional · e.g. 1.0";if(label.startsWith("Maximum EMI share"))return "Default 40%";if(label.startsWith("Additional inches"))return "Optional";if(label.startsWith("Value 1"))return "Enter first value";if(label.startsWith("Value 2"))return "Enter second value";if(label.contains("(default 9.5)"))return "Default 9.5";return "Enter "+label.toLowerCase(java.util.Locale.getDefault());}
    private String fieldCaption(String label){int example=label.indexOf(" (example:");if(example>0)return label.substring(0,example);return label.replace(" (optional comma-separated list)"," (optional)").replace(" (optional)"," · optional");}
    private boolean isExpressionTool(){return id.equals("simple")||id.equals("scientific");}
    private boolean isMultilineTool(){return id.equals("statistics")||id.equals("matrix")||id.equals("sgpa")||id.equals("number_base");}
    private boolean isDateField(int index){return id.equals("age")||id.equals("days");}
    private void attachDatePicker(EditText e){e.setOnClickListener(v->{java.util.Calendar c=java.util.Calendar.getInstance();try{String[]parts=e.getText().toString().split("-");c.set(Integer.parseInt(parts[0]),Integer.parseInt(parts[1])-1,Integer.parseInt(parts[2]));}catch(Exception ignored){}android.app.DatePickerDialog picker=new android.app.DatePickerDialog(this,R.style.Theme_Equalora_DatePicker,(dialog,year,month,day)->e.setText(String.format(java.util.Locale.US,"%04d-%02d-%02d",year,month+1,day)),c.get(java.util.Calendar.YEAR),c.get(java.util.Calendar.MONTH),c.get(java.util.Calendar.DAY_OF_MONTH));if(id.equals("age"))picker.getDatePicker().setMaxDate(System.currentTimeMillis());ThemeController.showDatePicker(this,picker);});}

    private Button primaryButton(String label){return CalcHiveDesignSystem.actionButton(this,label,CalcHiveDesignSystem.ButtonStyle.PRIMARY);}
    private Button secondaryButton(String label){return CalcHiveDesignSystem.actionButton(this,label,CalcHiveDesignSystem.ButtonStyle.SECONDARY);}
    private Button bareButton(String label,int color){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(color);b.setTextSize(16);b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(false);b.setMinHeight(0);b.setMinimumHeight(0);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(12),dp(3),dp(12),dp(3));b.setBackgroundTintList(null);b.setBackgroundColor(Color.TRANSPARENT);b.setStateListAnimator(null);b.setElevation(0);return b;}
    private GradientDrawable gradient(int start,int end,int stroke,int radius){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{start,end});d.setCornerRadius(dp(radius));d.setStroke(dp(1),stroke);return d;}
    private int toolAccent(){return isExpressionTool()?getResources().getColor(R.color.colorPrimary):ToolCategoryTheme.accent(this,ToolCatalog.find(id).category);}
    private int categorySurface(){return ToolCategoryTheme.surface(this,ToolCatalog.find(id).category);}

    private void calculate(){if(performCalculation(false,true))scrollToResult(resultContainer);}
    private void preview(){if(result==null)return;performCalculation(true,false);}
    private boolean performCalculation(boolean quiet,boolean save){
        try{
            String[] values=new String[inputs.size()];boolean any=false;for(int i=0;i<inputs.size();i++){values[i]=inputs.get(i).getText().toString();if(!values[i].trim().isEmpty())any=true;}
            if(!any){if(quiet){clearResult();return false;}throw new IllegalArgumentException(id.equals("matrix")?"Enter Matrix A values. Separate columns with commas or spaces and rows with semicolons.":id.equals("statistics")?"Enter at least one valid number, separated by commas or spaces.":"Enter the required values first.");}
            CalculatorEngine.setDecimalPlaces(LocalStore.decimals(this));
            if(!quiet&&LocalStore.vibration(this))getWindow().getDecorView().performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
            int base=baseFrom==null?10:new int[]{2,8,10,16}[baseFrom.getSelectedItemPosition()];
            if(matrixMode!=null){String[] ops={"+","−","×","det"};values=new String[]{values[0],values.length>1?values[1]:"",ops[matrixMode.getSelectedItemPosition()]};}
            else if(modeSelector!=null){values=java.util.Arrays.copyOf(values,values.length+1);values[values.length-1]=calculationMode;}
            if(durationUnit!=null){values=java.util.Arrays.copyOf(values,values.length+1);values[values.length-1]=durationUnit.getSelectedItemPosition()==1?"years":"months";}
            double exactExpressionValue=0;
            if(isExpressionTool())exactExpressionValue=CalculatorEngine.evaluateExpression(values[0],id.equals("scientific"),angleMode);
            CalculatorEngine.Result computed=CalculatorEngine.calculate(id,values,base,10,from==null?0:from.getSelectedItemPosition(),to==null?0:to.getSelectedItemPosition(),angleMode);
            renderResult(computed);
            if(isExpressionTool()){currentExpressionValue=exactExpressionValue;currentExpressionValueValid=true;}
            lastResult=computed.value;StringBuilder expression=new StringBuilder();for(String value:values)if(value!=null&&!value.isEmpty()&&!value.equals(calculationMode)) {if(expression.length()>0)expression.append(" · ");expression.append(value);}lastShareText=ToolCatalog.find(id).name+"\n"+expression+"\n"+computed.summary+"\n"+computed.value;
            if(save){
                JSONObject extra=new JSONObject();
                try{
                    if(isExpressionTool()){
                        extra.put("expression",values[0]);
                        if("scientific".equals(id))extra.put("angle_mode",angleMode);
                    }else{
                        JSONArray inputsArr=new JSONArray();
                        for(EditText in:inputs)inputsArr.put(in.getText().toString());
                        extra.put("inputs",inputsArr);
                        if(from!=null)extra.put("from_unit",from.getSelectedItemPosition());
                        if(to!=null)extra.put("to_unit",to.getSelectedItemPosition());
                        if(baseFrom!=null)extra.put("base_from",baseFrom.getSelectedItemPosition());
                        if(matrixMode!=null)extra.put("matrix_mode",matrixMode.getSelectedItemPosition());
                        if(durationUnit!=null)extra.put("duration_unit",durationUnit.getSelectedItemPosition());
                        if(modeSelector!=null)extra.put("mode_position",modeSelector.getSelectedItemPosition());
                    }
                }catch(JSONException ignored){}
                LocalStore.saveHistory(this,id,expression.toString(),computed.value,extra);
            }
            if(save&&isExpressionTool()){
                EditText expressionInput=inputs.get(0);
                String reusableValue=java.math.BigDecimal.valueOf(exactExpressionValue)
                        .round(new java.math.MathContext(15,java.math.RoundingMode.HALF_UP))
                        .stripTrailingZeros().toPlainString();
                expressionInput.setText(reusableValue);
                expressionInput.setSelection(expressionInput.length());
            }
            return true;
        }catch(Exception ex){
            if(isExpressionTool())currentExpressionValueValid=false;
            lastResult=null;lastShareText=null;String message=ex.getMessage()==null?"Please check the values and try again.":ex.getMessage();
            if(isExpressionTool()){
                result.setText("—");
                if(!quiet){inputs.get(0).setError(message);Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
            }else if(quiet){result.setText("—");if(resultHeading!=null)resultHeading.setText("Enter valid values to preview");if(resultDetails!=null){resultDetails.setText("");resultDetails.setVisibility(android.view.View.GONE);}}
            else{result.setText(id.equals("matrix")?"Invalid matrix":"Check your values and try again.");if(resultHeading!=null)resultHeading.setText(id.equals("matrix")?"Please correct the matrix values":"Please review the inputs");if(resultDetails!=null){resultDetails.setText(message);resultDetails.setVisibility(android.view.View.VISIBLE);}Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
            return false;
        }
    }

    void scrollToResult(View target){
        WindowLayout.scrollToResult(contentScroll,target);
    }

    private void renderResult(CalculatorEngine.Result computed){
        if(isExpressionTool()){
            result.setText(computed.value);result.setTextSize(computed.value.length()>14?22:26);result.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);return;
        }
        resultHeading.setText(computed.summary);String[] lines=computed.value.split("\\n");result.setText(lines.length==0?computed.value:lines[0]);result.setTextSize(lines.length>0&&lines[0].length()>30?20:28);StringBuilder details=new StringBuilder();for(int i=1;i<lines.length;i++){if(details.length()>0)details.append('\n');details.append(lines[i]);}resultDetails.setText(details.toString());resultDetails.setVisibility(details.length()==0?android.view.View.GONE:android.view.View.VISIBLE);
    }

    private void clearResult(){if(result!=null)result.setText(isExpressionTool()?"0":"—");if(resultHeading!=null)resultHeading.setText("Your result will appear here");if(resultDetails!=null){resultDetails.setText("");resultDetails.setVisibility(android.view.View.GONE);}lastResult=null;lastShareText=null;if(isExpressionTool()){currentExpressionValue=0;currentExpressionValueValid=true;}}

    private void resetForm(){for(EditText e:inputs)e.setText("");if(from!=null)from.setSelection(0);if(to!=null)to.setSelection(to.getCount()>1?1:0);if(baseFrom!=null)baseFrom.setSelection(2);if(matrixMode!=null)matrixMode.setSelection(0);if(modeSelector!=null)modeSelector.setSelection(0);if(durationUnit!=null)durationUnit.setSelection(0);clearResult();}

    private void attachLiveConversion(){for(int i=0;i<inputs.size();i++){EditText input=inputs.get(i);input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){preview();}public void afterTextChanged(android.text.Editable e){}});}}

    private String[] operationModes(){switch(id){case "bmi":return new String[]{"Height in centimeters","Height in feet + inches"};case "percentage":return new String[]{"Calculate X% of Y","Find what % X is of Y","Increase Y by X%","Decrease Y by X%"};case "gst":return new String[]{"Add GST","Remove GST from total"};case "discount":return new String[]{"Discount by percent","Discount by amount"};case "fd_rd":return new String[]{"Fixed Deposit","Recurring Deposit"};case "formula":return new String[]{"Rectangle area","Triangle area","Hypotenuse","Speed","Density"};case "days":return new String[]{"Exclude end date","Include both dates"};default:return null;}}
    private void updateModeHints(int p){if(id.equals("bmi")&&inputs.size()>=3){setField(1,p==0?"Height (cm)":"Height (feet)",p==0?"Enter height in cm":"Enter height in feet");setField(2,p==0?"Additional inches · optional":"Additional inches","Optional");}else if(id.equals("percentage")&&inputs.size()>=2){String first=p==0?"Percentage":p==1?"Part":"Percentage change";String second=p==0?"Number":p==1?"Whole / base":"Original value";setField(0,first,"Enter "+first.toLowerCase(java.util.Locale.getDefault()));setField(1,second,"Enter "+second.toLowerCase(java.util.Locale.getDefault()));}else if(id.equals("gst")&&inputs.size()>=2){setField(0,p==0?"Amount before GST":"GST-inclusive total",p==0?"Enter amount before GST":"Enter total with GST");setField(1,"GST rate (%)","Enter GST rate");}else if(id.equals("discount")&&inputs.size()>=2){setField(0,"Original price","Enter original price");setField(1,p==0?"Discount (%)":"Discount amount",p==0?"Enter discount %":"Enter discount amount");}else if(id.equals("fd_rd")&&!inputs.isEmpty()){setField(0,p==0?"Deposit principal":"Monthly deposit",p==0?"Enter deposit amount":"Enter monthly deposit");}}
    private void setField(int index,String label,String hint){if(index<fieldLabels.size())fieldLabels.get(index).setText(label);if(index<inputs.size())inputs.get(index).setHint(hint);if(index<fieldRows.size()){LinearLayout row=fieldRows.get(index);LinearLayout copy=CalcHiveDesignSystem.inputCopyBlock(row);if(copy.getChildCount()>1)((TextView)copy.getChildAt(1)).setText(hint);}}
    private String operationValue(int p){switch(id){case "bmi":return p==0?"cm":"ft";case "percentage":return new String[]{"of","as","increase","decrease"}[p];case "gst":return p==0?"add":"remove";case "discount":return p==0?"percent":"amount";case "fd_rd":return p==0?"fd":"rd";case "formula":return new String[]{"Rectangle area","Triangle area","Hypotenuse","Speed","Density"}[p];case "days":return p==0?"exclusive":"inclusive";default:return "";}}
    private boolean hasUnits(){return id.matches("length|weight|temperature|speed|fuel|currency|cooking|area|volume|prefix|energy|land|gold|time|storage");}
    private Spinner spinner(String[] a){
        Spinner s=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,a){
            @Override public View getView(int position,View convertView,android.view.ViewGroup parent){
                View v=super.getView(position,convertView,parent);
                if(v instanceof TextView){
                    TextView display=(TextView)v;display.setTextColor(getResources().getColor(R.color.textDark));
                    display.setTextSize(15);display.setSingleLine(false);display.setMaxLines(3);display.setEllipsize(null);
                    display.setGravity(Gravity.CENTER_VERTICAL);
                }
                return v;
            }
            @Override public View getDropDownView(int position,View convertView,android.view.ViewGroup parent){
                View v=super.getDropDownView(position,convertView,parent);
                if(v instanceof TextView){
                    TextView display=(TextView)v;display.setTextColor(getResources().getColor(R.color.textDark));
                    display.setBackgroundColor(getResources().getColor(R.color.cardSurface));
                    display.setSingleLine(false);display.setMaxLines(4);display.setEllipsize(null);
                }
                return v;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(adapter);
        CalcHiveDesignSystem.styleSpinner(this,s,50);
        return s;
    }
    private LinearLayout card(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);CalcHiveDesignSystem.styleCard(this,l,18);return l;}
    private Button button(String s,boolean primary){return CalcHiveDesignSystem.actionButton(this,s,primary?CalcHiveDesignSystem.ButtonStyle.PRIMARY:CalcHiveDesignSystem.ButtonStyle.SECONDARY);}
    private TextView text(String s,int size,boolean bold,int color){return CalcHiveDesignSystem.text(this,s,size,bold,color);}
    private LinearLayout.LayoutParams wrapTop(int marginDp){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,LinearLayout.LayoutParams.WRAP_CONTENT);p.topMargin=dp(marginDp);return p;}
    private GradientDrawable shape(int color,int stroke,int radius){return CalcHiveDesignSystem.shape(this,color,stroke,radius);}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private int sp(int dimension){return Math.round(getResources().getDimension(dimension)/getResources().getDisplayMetrics().scaledDensity);}

    public JSONObject getHistoryRecord(){
        String recordStr=getIntent().getStringExtra("history_record");
        if(recordStr!=null&&!recordStr.isEmpty()){
            try{return new JSONObject(recordStr);}catch(JSONException ignored){}
        }
        String entryId=getIntent().getStringExtra("history_entry_id");
        if(entryId!=null&&!entryId.isEmpty()){
            return LocalStore.getHistoryEntry(this,entryId);
        }
        return null;
    }

    private void restoreHistoryIfPresent(){
        JSONObject record=getHistoryRecord();
        if(record==null)return;
        try{
            if(id.equals("calorie_burn_gain")){
                restoreCalorieHistory(record);
            }else if(isExpressionTool()){
                restoreExpressionHistory(record);
            }else if(AddedToolScreens.handles(id)){
                if(addedScreen!=null)addedScreen.restoreHistory(record);
            }else{
                restoreFormHistory(record);
            }
        }catch(Exception ignored){}
    }

    private void restoreExpressionHistory(JSONObject record){
        JSONObject extra=record.optJSONObject("extra");
        String expr=null;
        if(extra!=null&&extra.has("expression")){
            expr=extra.optString("expression");
            if("scientific".equals(id)&&extra.has("angle_mode")){
                setAngleMode(extra.optString("angle_mode"));
            }
        }else{
            expr=record.optString("input");
        }
        if(expr!=null&&!expr.isEmpty()&&!inputs.isEmpty()){
            EditText exprField=inputs.get(0);
            exprField.setText(expr);
            exprField.setSelection(exprField.getText().length());
            exprField.post(()->{exprField.setSelection(exprField.getText().length());exprField.invalidate();});
        }
    }

    private void restoreCalorieHistory(JSONObject record){
        JSONObject extra=record.optJSONObject("extra");
        if(extra!=null){
            if(extra.has("age")&&calorieAgeInput!=null)calorieAgeInput.setText(extra.optString("age"));
            if(extra.has("sex")&&calorieSexSelector!=null)calorieSexSelector.setSelection(extra.optInt("sex",0));
            if(extra.has("weight")&&calorieWeightInput!=null)calorieWeightInput.setText(extra.optString("weight"));
            if(extra.has("height")&&calorieHeightInput!=null)calorieHeightInput.setText(extra.optString("height"));
            if(extra.has("activity")&&calorieActivitySelector!=null)calorieActivitySelector.setSelection(extra.optInt("activity",0));
            if(extra.has("exercise")&&calorieExerciseSelector!=null)calorieExerciseSelector.setSelection(extra.optInt("exercise",0));
            if(extra.has("duration")&&calorieDurationInput!=null)calorieDurationInput.setText(extra.optString("duration"));
            if(extra.has("goal")&&calorieGoalSelector!=null)calorieGoalSelector.setSelection(extra.optInt("goal",0));
        }else{
            restoreLegacyCalorieHistory(record);
        }
        calculateCalories(false);
    }

    private void restoreLegacyCalorieHistory(JSONObject record){
        try{
            String input=record.optString("input","");
            String[] parts=input.split(" · ");
            if(parts.length>=1&&parts[0].startsWith("Age ")&&calorieAgeInput!=null){
                calorieAgeInput.setText(parts[0].substring(4).trim());
            }
            if(parts.length>=2&&calorieSexSelector!=null){
                for(int i=0;i<CalorieBurnGainCalculator.SEX_OPTIONS.size();i++){
                    if(CalorieBurnGainCalculator.SEX_OPTIONS.get(i).equalsIgnoreCase(parts[1].trim())){
                        calorieSexSelector.setSelection(i);break;
                    }
                }
            }
            if(parts.length>=3&&calorieWeightInput!=null){
                calorieWeightInput.setText(parts[2].replace(" kg","").trim());
            }
            if(parts.length>=4&&calorieHeightInput!=null){
                calorieHeightInput.setText(parts[3].replace(" cm","").trim());
            }
            if(parts.length>=5&&calorieActivitySelector!=null){
                for(int i=0;i<CalorieBurnGainCalculator.ACTIVITY_OPTIONS.size();i++){
                    if(CalorieBurnGainCalculator.ACTIVITY_OPTIONS.get(i).equalsIgnoreCase(parts[4].trim())){
                        calorieActivitySelector.setSelection(i);break;
                    }
                }
            }
            if(parts.length>=6){
                String p5=parts[5].trim();
                int minIdx=p5.lastIndexOf(" min");
                if(minIdx>0&&calorieDurationInput!=null){
                    int lastSpace=p5.lastIndexOf(' ',minIdx-1);
                    if(lastSpace>=0){
                        calorieDurationInput.setText(p5.substring(lastSpace+1,minIdx).trim());
                        String exName=p5.substring(0,lastSpace).trim();
                        if(calorieExerciseSelector!=null){
                            for(int i=0;i<CalorieBurnGainCalculator.EXERCISE_OPTIONS.size();i++){
                                if(CalorieBurnGainCalculator.EXERCISE_OPTIONS.get(i).startsWith(exName)){
                                    calorieExerciseSelector.setSelection(i);break;
                                }
                            }
                        }
                    }
                }
            }
            if(parts.length>=7&&calorieGoalSelector!=null){
                for(int i=0;i<CalorieBurnGainCalculator.GOAL_OPTIONS.size();i++){
                    if(CalorieBurnGainCalculator.GOAL_OPTIONS.get(i).equalsIgnoreCase(parts[6].trim())){
                        calorieGoalSelector.setSelection(i);break;
                    }
                }
            }
        }catch(Exception ignored){}
    }

    private void restoreFormHistory(JSONObject record){
        JSONObject extra=record.optJSONObject("extra");
        if(extra!=null){
            if(extra.has("mode_position")&&modeSelector!=null){
                int p=extra.optInt("mode_position",0);
                if(p>=0&&p<modeSelector.getCount()){
                    modeSelector.setSelection(p);
                    calculationMode=operationValue(p);
                    updateModeHints(p);
                }
            }
            if(extra.has("from_unit")&&from!=null){
                int p=extra.optInt("from_unit",0);
                if(p>=0&&p<from.getCount())from.setSelection(p);
            }
            if(extra.has("to_unit")&&to!=null){
                int p=extra.optInt("to_unit",0);
                if(p>=0&&p<to.getCount())to.setSelection(p);
            }
            if(extra.has("base_from")&&baseFrom!=null){
                int p=extra.optInt("base_from",0);
                if(p>=0&&p<baseFrom.getCount())baseFrom.setSelection(p);
            }
            if(extra.has("matrix_mode")&&matrixMode!=null){
                int p=extra.optInt("matrix_mode",0);
                if(p>=0&&p<matrixMode.getCount())matrixMode.setSelection(p);
            }
            if(extra.has("duration_unit")&&durationUnit!=null){
                int p=extra.optInt("duration_unit",0);
                if(p>=0&&p<durationUnit.getCount())durationUnit.setSelection(p);
            }
            JSONArray inputsArr=extra.optJSONArray("inputs");
            if(inputsArr!=null){
                for(int i=0;i<inputsArr.length()&&i<inputs.size();i++){
                    inputs.get(i).setText(inputsArr.optString(i,""));
                }
            }
        }else{
            restoreLegacyFormInputs(record);
        }
        preview();
    }

    private void restoreLegacyFormInputs(JSONObject record){
        try{
            String inputStr=record.optString("input","");
            if(inputStr.isEmpty())return;
            String[] parts=inputStr.split(" · ");
            List<String> values=new ArrayList<>();
            for(String p:parts)values.add(p.trim());

            if((id.equals("emi")||id.equals("loan"))&&!values.isEmpty()){
                String last=values.get(values.size()-1);
                if("years".equalsIgnoreCase(last)||"months".equalsIgnoreCase(last)){
                    if(durationUnit!=null)durationUnit.setSelection("years".equalsIgnoreCase(last)?1:0);
                    values.remove(values.size()-1);
                }
            }

            if(hasUnits()){
                String resultStr=record.optString("result","");
                String[] unitNames=CalculatorEngine.units(id);
                if(to!=null&&unitNames!=null){
                    for(int i=0;i<unitNames.length;i++){
                        if(resultStr.contains(unitNames[i])){
                            to.setSelection(i);
                            break;
                        }
                    }
                }
                if(from!=null&&unitNames!=null&&resultStr.contains("(from ")){
                    for(int i=0;i<unitNames.length;i++){
                        if(resultStr.contains("(from "+unitNames[i])){
                            from.setSelection(i);
                            break;
                        }
                    }
                }
            }

            if(id.equals("bmi")&&modeSelector!=null){
                if(values.size()>=3){
                    modeSelector.setSelection(1);
                    calculationMode=operationValue(1);
                    updateModeHints(1);
                }else{
                    modeSelector.setSelection(0);
                    calculationMode=operationValue(0);
                    updateModeHints(0);
                }
            }

            if(id.equals("days")&&modeSelector!=null){
                String resultStr=record.optString("result","");
                if(resultStr.contains("(inclusive)")){
                    modeSelector.setSelection(1);
                    calculationMode=operationValue(1);
                    updateModeHints(1);
                }else{
                    modeSelector.setSelection(0);
                    calculationMode=operationValue(0);
                    updateModeHints(0);
                }
            }

            if(id.equals("gst")&&modeSelector!=null){
                String resultStr=record.optString("result","");
                if(resultStr.contains("GST included")){
                    modeSelector.setSelection(1);
                    calculationMode=operationValue(1);
                    updateModeHints(1);
                }else{
                    modeSelector.setSelection(0);
                    calculationMode=operationValue(0);
                    updateModeHints(0);
                }
            }

            if(id.equals("fd_rd")&&modeSelector!=null){
                String resultStr=record.optString("result","");
                if(resultStr.contains("Recurring")){
                    modeSelector.setSelection(1);
                    calculationMode=operationValue(1);
                    updateModeHints(1);
                }else{
                    modeSelector.setSelection(0);
                    calculationMode=operationValue(0);
                    updateModeHints(0);
                }
            }

            if(id.equals("percentage")&&modeSelector!=null){
                String resultStr=record.optString("result","");
                String summaryStr=record.optString("name","");
                if(resultStr.contains(" is ")&&resultStr.contains("% of")){
                    modeSelector.setSelection(1);
                    calculationMode=operationValue(1);
                    updateModeHints(1);
                }else if(resultStr.contains("Increased")||summaryStr.contains("Increased")){
                    modeSelector.setSelection(2);
                    calculationMode=operationValue(2);
                    updateModeHints(2);
                }else if(resultStr.contains("Decreased")||summaryStr.contains("Decreased")){
                    modeSelector.setSelection(3);
                    calculationMode=operationValue(3);
                    updateModeHints(3);
                }else{
                    modeSelector.setSelection(0);
                    calculationMode=operationValue(0);
                    updateModeHints(0);
                }
            }

            if(id.equals("formula")&&modeSelector!=null){
                String resultStr=record.optString("result","");
                String[] formulaModes={"Rectangle area","Triangle area","Hypotenuse","Speed","Density"};
                for(int i=0;i<formulaModes.length;i++){
                    if(resultStr.contains(formulaModes[i])){
                        modeSelector.setSelection(i);
                        calculationMode=operationValue(i);
                        updateModeHints(i);
                        break;
                    }
                }
            }

            if(id.equals("matrix")&&matrixMode!=null&&!values.isEmpty()){
                String last=values.get(values.size()-1);
                int m=-1;
                if(last.equals("+"))m=0;
                else if(last.equals("−")||last.equals("-"))m=1;
                else if(last.equals("×")||last.equals("*"))m=2;
                else if(last.equals("det"))m=3;
                if(m>=0){
                    matrixMode.setSelection(m);
                    values.remove(values.size()-1);
                }
            }

            for(int i=0;i<values.size()&&i<inputs.size();i++){
                inputs.get(i).setText(values.get(i));
            }
        }catch(Exception ignored){}
    }
}
