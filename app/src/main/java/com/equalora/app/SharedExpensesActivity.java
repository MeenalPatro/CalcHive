package com.equalora.app;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class SharedExpensesActivity extends AppCompatActivity {
    private int navy,purple,muted;private SharedPreferences prefs;private EditText group,people,amount,description;private Spinner payer;private LinearLayout expenses,settlement,settlementCard;private ScrollView contentScroll;private List<String>members=new ArrayList<>();
    @Override protected void onCreate(Bundle b){super.onCreate(b);ThemeController.apply(this);navy=getResources().getColor(R.color.textDark);purple=ToolCategoryTheme.accent(this,"Shared Expenses");muted=getResources().getColor(R.color.textLight);prefs=getSharedPreferences("equalora_expense_group",MODE_PRIVATE);render();if(b!=null)restoreDraft(b);else restoreHistoryIfPresent();}
    @Override protected void onNewIntent(android.content.Intent intent){super.onNewIntent(intent);setIntent(intent);restoreHistoryIfPresent();}
    @Override protected void onSaveInstanceState(Bundle out){
        if(group!=null)out.putString("draft_group",group.getText().toString());
        if(people!=null)out.putString("draft_people",people.getText().toString());
        if(description!=null)out.putString("draft_description",description.getText().toString());
        if(amount!=null)out.putString("draft_amount",amount.getText().toString());
        if(payer!=null)out.putInt("draft_payer",payer.getSelectedItemPosition());
        if(contentScroll!=null)out.putInt("draft_scroll_y",contentScroll.getScrollY());
        super.onSaveInstanceState(out);
    }
    private void restoreDraft(Bundle state){
        group.setText(state.getString("draft_group",group.getText().toString()));
        people.setText(state.getString("draft_people",people.getText().toString()));
        description.setText(state.getString("draft_description",""));
        amount.setText(state.getString("draft_amount",""));
        if(payer.getCount()>0)payer.setSelection(Math.max(0,Math.min(state.getInt("draft_payer",0),payer.getCount()-1)));
        contentScroll.post(()->contentScroll.scrollTo(0,state.getInt("draft_scroll_y",0)));
    }
    private void render(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(getResources().getColor(R.color.bgMain));
        root.addView(CalcHiveDesignSystem.toolHeader(this,"shared_expenses"));
        contentScroll=new ScrollView(this);root.addView(contentScroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout body=new LinearLayout(this);body.setPadding(dp(16),dp(8),dp(16),dp(24));body.setOrientation(1);contentScroll.addView(body);
        LinearLayout groupCard=card();body.addView(groupCard);addSectionTitle(groupCard,"Expense group");group=field("Group name",true);group.setText(prefs.getString("name",""));people=field("Members separated by commas",true);people.setText(prefs.getString("people",""));groupCard.addView(CalcHiveDesignSystem.toolInputRow(this,"shared_expenses","Group name","Enter a name for this group",group),top(10));groupCard.addView(CalcHiveDesignSystem.toolInputRow(this,"shared_expenses","Participants","Separate names with commas",people),top(8));Button save=btn("Save group",false);groupCard.addView(save,top(10));save.setOnClickListener(v->saveGroup());Button reset=btn("Reset",false);reset.setContentDescription("Reset split expenses");groupCard.addView(reset,top(8));reset.setOnClickListener(v->resetTool());
        LinearLayout add=card();LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.topMargin=dp(12);body.addView(add,ap);addSectionTitle(add,"Add an expense");description=field("Description",true);amount=field("Amount (₹)",false);amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);payer=new Spinner(this);CalcHiveDesignSystem.styleSpinner(this,payer,50);add.addView(CalcHiveDesignSystem.toolInputRow(this,"shared_expenses","Description","What was this expense for?",description),top(10));add.addView(CalcHiveDesignSystem.toolInputRow(this,"shared_expenses","Amount (₹)","Enter the amount paid",amount),top(8));add.addView(sharedSpinnerRow("Paid by",payer),top(8));Button addBtn=btn("Add expense  →",true);add.addView(addBtn,top(10));addBtn.setOnClickListener(v->addExpense());
        TextView eTitle=txt("Expenses",15,true,navy);eTitle.setPadding(0,dp(16),0,dp(4));body.addView(eTitle);expenses=new LinearLayout(this);expenses.setOrientation(1);body.addView(expenses);
        settlementCard=card();LinearLayout.LayoutParams scp=new LinearLayout.LayoutParams(-1,-2);scp.topMargin=dp(12);body.addView(settlementCard,scp);addSectionTitle(settlementCard,"Settlement");settlement=new LinearLayout(this);settlement.setOrientation(1);LinearLayout.LayoutParams settlementParams=new LinearLayout.LayoutParams(-1,LinearLayout.LayoutParams.WRAP_CONTENT);settlementParams.topMargin=dp(8);settlementCard.addView(settlement,settlementParams);Button clear=btn("Clear group expenses",false);CalcHiveDesignSystem.styleActionButton(this,clear,CalcHiveDesignSystem.ButtonStyle.DESTRUCTIVE);settlementCard.addView(clear,top(10));clear.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Remove all expenses from this group?").setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,w)->{prefs.edit().putString("expenses","[]").apply();refresh(false);}).show());
        setContentView(root);WindowLayout.apply(this);refresh(false);
    }
    private void addSectionTitle(LinearLayout parent,String label){parent.addView(txt(label,15,true,navy));android.view.View rule=new android.view.View(this);rule.setBackgroundColor(purple);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(dp(30),dp(3));rp.topMargin=dp(6);parent.addView(rule,rp);}
    private LinearLayout sharedSpinnerRow(String title,Spinner selector){
        boolean stacked=getResources().getConfiguration().screenWidthDp<360;
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(dp(72));
        TextView icon=txt("▤",18,true,purple);icon.setGravity(Gravity.CENTER);icon.setBackground(CalcHiveDesignSystem.shape(this,ToolCategoryTheme.iconSurface(this,"Shared Expenses"),getResources().getColor(R.color.outlineSoft),15));
        LinearLayout labels=new LinearLayout(this);labels.setOrientation(LinearLayout.VERTICAL);labels.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams labelParams=new LinearLayout.LayoutParams(0,-2,1);labelParams.leftMargin=dp(10);labelParams.rightMargin=dp(stacked?0:8);
        labels.addView(txt(title,14,true,navy));TextView hint=txt("Select a participant",12,false,muted);LinearLayout.LayoutParams hintParams=top(3);labels.addView(hint,hintParams);
        if(stacked){row.setOrientation(LinearLayout.VERTICAL);row.setGravity(Gravity.START);row.setMinimumHeight(0);LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.addView(icon,new LinearLayout.LayoutParams(dp(44),dp(48)));header.addView(labels,labelParams);row.addView(header,new LinearLayout.LayoutParams(-1,-2));LinearLayout.LayoutParams selectorParams=new LinearLayout.LayoutParams(-1,-2);selectorParams.topMargin=dp(8);row.addView(selector,selectorParams);}
        else{row.addView(icon,new LinearLayout.LayoutParams(dp(44),dp(48)));row.addView(labels,labelParams);row.addView(selector,new LinearLayout.LayoutParams(0,-2,1.08f));}
        return row;
    }
    private void saveGroup(){
        String name=group.getText().toString().trim();String raw=people.getText().toString();
        try{
            List<String>parsed=cleanPeople(raw);
            if(parsed.isEmpty())throw new IllegalArgumentException("Add at least one participant name.");
            JSONArray oldExpenses=read();
            for(int i=0;i<oldExpenses.length();i++){
                JSONObject expense=oldExpenses.optJSONObject(i);
                if(expense!=null&&!containsPerson(parsed,expense.optString("payer")))
                    throw new IllegalArgumentException("Keep each current expense payer in the group, or clear expenses before removing them.");
            }
            prefs.edit().putString("name",name.isEmpty()?"My group":name)
                    .putString("people",android.text.TextUtils.join(", ",parsed)).apply();
            members=parsed;updatePayer();refresh(false);Toast.makeText(this,"Group saved",Toast.LENGTH_SHORT).show();
        }catch(Exception e){toast(e.getMessage()==null?"Check the participant names.":e.getMessage());}
    }

    private void resetTool(){
        prefs.edit().remove("name").remove("people").remove("expenses").apply();
        getIntent().removeExtra("history_record");
        getIntent().removeExtra("history_entry_id");
        group.setText("");people.setText("");description.setText("");amount.setText("");members.clear();
        refresh(false);
        if(payer.getCount()>0)payer.setSelection(0);
        contentScroll.scrollTo(0,0);
    }

    private void addExpense(){
        try{
            if(members.isEmpty())members=cleanPeople(prefs.getString("people",""));
            if(members.isEmpty())throw new IllegalArgumentException("Save a group with at least one participant first.");
            long cents=ExpenseSettlement.parsePositiveCents(amount.getText().toString());
            Object selectedPayer=payer.getSelectedItem();
            if(selectedPayer==null)throw new IllegalArgumentException("Select who paid this expense.");
            String by=selectedPayer.toString();JSONArray a=read();JSONObject item=new JSONObject();
            item.put("amount",java.math.BigDecimal.valueOf(cents,2));item.put("amount_cents",cents);
            item.put("payer",by);item.put("description",description.getText().toString().trim());item.put("time",System.currentTimeMillis());
            a.put(item);prefs.edit().putString("expenses",a.toString()).apply();
            amount.setText("");description.setText("");refresh(true);
        }catch(Exception e){toast(e.getMessage()==null?"Check the amount and payer.":e.getMessage());}
    }

    private void refresh(boolean record){
        members=cleanPeople(prefs.getString("people",""));updatePayer();expenses.removeAllViews();
        JSONArray saved=read();long[]paidCents=new long[members.size()];boolean invalidExpense=false;
        for(int i=saved.length()-1;i>=0;i--){
            JSONObject item=saved.optJSONObject(i);if(item==null){invalidExpense=true;continue;}
            String who=item.optString("payer");long cents;int memberIndex=indexOf(who);
            try{
                cents=expenseCents(item);
                if(cents<=0||memberIndex<0)throw new IllegalArgumentException("Saved expense has an invalid amount or payer.");
                paidCents[memberIndex]=Math.addExact(paidCents[memberIndex],cents);
            }catch(Exception ex){invalidExpense=true;cents=0;}
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(10),dp(12),dp(10));row.setMinimumHeight(dp(48));CalcHiveDesignSystem.styleCard(this,row,14);
            String line=invalidExpense&&cents==0?item.optString("description","Expense")+" · needs review":item.optString("description","Expense")+" · "+who+" paid";
            TextView label=txt(line,13,false,navy);row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
            row.addView(txt(ExpenseSettlement.formatCents(cents),13,true,purple));
            LinearLayout.LayoutParams rowParams=new LinearLayout.LayoutParams(-1,-2);rowParams.topMargin=dp(7);expenses.addView(row,rowParams);
        }
        settlement.removeAllViews();
        if(members.isEmpty()){
            settlement.addView(txt("Save a group with at least one participant to calculate shares.",13,false,muted));return;
        }
        if(invalidExpense){
            settlement.addView(txt("A saved expense needs review. Check its amount and payer before calculating shares.",13,false,muted));return;
        }
        if(saved.length()==0){
            settlement.addView(txt("Add an expense to see each person's share and settlement.",13,false,muted));return;
        }
        try{
            String summary=ExpenseSettlement.summarizeCents(members,paidCents);
            for(String line:summary.split("\n")){
                boolean keyLine=line.startsWith("Participants")||line.startsWith("Total")||line.startsWith("Fair");
                TextView summaryLine=txt(line,keyLine?15:14,keyLine,navy);
                summaryLine.setLineSpacing(dp(2),1f);
                settlement.addView(summaryLine,new LinearLayout.LayoutParams(-1,-2));
            }
            if(record){
                JSONObject extra=new JSONObject();
                try{
                    extra.put("group_name",prefs.getString("name",""));
                    extra.put("people",prefs.getString("people",""));
                    extra.put("expenses",read());
                }catch(org.json.JSONException ignored){}
                LocalStore.saveHistory(this,"shared_expenses",saved.length()+" expenses · "+prefs.getString("name","Group"),summary,extra);
                WindowLayout.scrollToResult(contentScroll,settlementCard);
            }
        }catch(Exception e){settlement.addView(txt(e.getMessage()==null?"Unable to calculate this settlement.":e.getMessage(),13,false,muted));}
    }

    public JSONObject getHistoryRecord(){
        String recordStr=getIntent().getStringExtra("history_record");
        if(recordStr!=null&&!recordStr.isEmpty()){
            try{return new JSONObject(recordStr);}catch(org.json.JSONException ignored){}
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
            JSONObject extra=record.optJSONObject("extra");
            if(extra!=null){
                String groupName=extra.optString("group_name","");
                String groupPeople=extra.optString("people","");
                JSONArray savedExpenses=extra.optJSONArray("expenses");
                if(!groupName.isEmpty())group.setText(groupName);
                if(!groupPeople.isEmpty())people.setText(groupPeople);
                if(savedExpenses!=null){
                    prefs.edit()
                        .putString("name",groupName.isEmpty()?"My group":groupName)
                        .putString("people",groupPeople)
                        .putString("expenses",savedExpenses.toString())
                        .apply();
                }
            }else{
                String inputStr=record.optString("input","");
                if(!inputStr.isEmpty()&&inputStr.contains(" · ")){
                    String[] parts=inputStr.split(" · ");
                    if(parts.length>=2){
                        group.setText(parts[1].trim());
                    }
                }
            }
            refresh(false);
        }catch(Exception ignored){}
    }

    private long expenseCents(JSONObject item){
        if(item.has("amount_cents")){
            try{return Long.parseLong(item.optString("amount_cents"));}
            catch(NumberFormatException ex){throw new IllegalArgumentException("Saved expense amount is invalid.");}
        }
        return ExpenseSettlement.parseCents(item.optString("amount",""));
    }
    private int indexOf(String name){for(int i=0;i<members.size();i++)if(members.get(i).equalsIgnoreCase(name))return i;return -1;}
    private List<String>cleanPeople(String s){List<String>out=new ArrayList<>();if(s!=null)for(String x:s.split("[,\\r\\n]+")){String n=x.trim();if(!n.isEmpty()&&!containsPerson(out,n))out.add(n);}return out;}private boolean containsPerson(List<String>list,String name){for(String person:list)if(person.equalsIgnoreCase(name==null?"":name.trim()))return true;return false;}
    private JSONArray read(){try{return new JSONArray(prefs.getString("expenses","[]"));}catch(Exception e){return new JSONArray();}}
    private void updatePayer(){
        if(payer==null)return;
        ArrayAdapter<String> a=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,members){
            @Override public android.view.View getView(int position,android.view.View convertView,android.view.ViewGroup parent){
                android.view.View v=super.getView(position,convertView,parent);
                if(v instanceof TextView){
                    TextView display=(TextView)v;display.setTextColor(navy);display.setTextSize(15);
                    display.setSingleLine(false);display.setMaxLines(3);display.setEllipsize(null);
                    display.setGravity(Gravity.CENTER_VERTICAL);
                }
                return v;
            }
            @Override public android.view.View getDropDownView(int position,android.view.View convertView,android.view.ViewGroup parent){
                android.view.View v=super.getDropDownView(position,convertView,parent);
                if(v instanceof TextView){
                    TextView display=(TextView)v;display.setTextColor(navy);display.setBackgroundColor(getResources().getColor(R.color.cardSurface));
                    display.setSingleLine(false);display.setMaxLines(4);display.setEllipsize(null);
                }
                return v;
            }
        };
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        payer.setAdapter(a);
    }
    private EditText field(String hint,boolean multiline){EditText e=new EditText(this);e.setHint(hint);e.setInputType(multiline?android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE:android.text.InputType.TYPE_CLASS_TEXT);e.setSingleLine(!multiline);if(multiline){e.setMinLines(2);e.setMaxLines(4);}CalcHiveDesignSystem.styleInput(this,e,52);return e;}
    private Button btn(String s,boolean primary){return CalcHiveDesignSystem.actionButton(this,s,primary?CalcHiveDesignSystem.ButtonStyle.PRIMARY:CalcHiveDesignSystem.ButtonStyle.SECONDARY);}
    private LinearLayout card(){LinearLayout l=new LinearLayout(this);l.setPadding(dp(16),dp(16),dp(16),dp(16));l.setOrientation(1);CalcHiveDesignSystem.styleCard(this,l,18);return l;}
    private LinearLayout.LayoutParams top(int d){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(d);return p;}
    private TextView txt(String s,int z,boolean b,int c){return CalcHiveDesignSystem.text(this,s,z,b,c);}
    private GradientDrawable round(int c,int st,int r){return CalcHiveDesignSystem.shape(this,c,st,r);}
    private int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}private int sp(int dimension){return Math.round(getResources().getDimension(dimension)/getResources().getDisplayMetrics().scaledDensity);}private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
}
