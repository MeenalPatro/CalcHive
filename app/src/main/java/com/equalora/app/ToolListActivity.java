package com.equalora.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

/** Secondary host for category/search routes; the main Tools tab uses the same ToolListPage in MainActivity. */
public class ToolListActivity extends AppCompatActivity {
    private String category="", initialQuery="";
    private boolean toolsTabScreen;
    private ToolListPage page;
    private boolean initialDirectoryMode;
    private int initialScrollY;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        ThemeController.apply(this);
        if(state!=null){
            category=state.getString("category","");
            initialQuery=state.getString("query","");
            toolsTabScreen=state.getBoolean("tools_tab",false);
            initialDirectoryMode=state.getBoolean("directory_mode",toolsTabScreen);
            initialScrollY=state.getInt("scroll_y",0);
        }else {
            readRoute(getIntent());
            initialDirectoryMode=toolsTabScreen;
        }
        render();
        getOnBackPressedDispatcher().addCallback(this,new OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){closeWithoutTransition();}
        });
    }

    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        setIntent(intent);
        readRoute(intent);
        initialDirectoryMode=toolsTabScreen;
        initialScrollY=0;
        render();
    }

    private void readRoute(Intent intent){
        toolsTabScreen=intent.getBooleanExtra("tools_tab",false);
        if(toolsTabScreen){category="";initialQuery="";}
        else{
            category=valueOrEmpty(intent.getStringExtra("category"));
            initialQuery=valueOrEmpty(intent.getStringExtra("query"));
        }
    }

    private String valueOrEmpty(String value){return value==null?"":value;}

    @Override protected void onSaveInstanceState(Bundle out){
        out.putString("category",category);
        out.putBoolean("tools_tab",toolsTabScreen);
        out.putString("query",page==null?initialQuery:page.query());
        out.putBoolean("directory_mode",page==null?initialDirectoryMode:page.isDirectoryMode());
        out.putInt("scroll_y",page==null?initialScrollY:page.listScrollY());
        super.onSaveInstanceState(out);
    }

    private void render(){
        page=new ToolListPage(this,category,initialQuery,toolsTabScreen);
        if(toolsTabScreen){
            LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(getResources().getColor(R.color.bgMain));
            root.addView(page,new LinearLayout.LayoutParams(-1,0,1));
            root.addView(getLayoutInflater().inflate(R.layout.view_bottom_navigation,root,false));
            setContentView(root);WindowLayout.apply(this);BottomNav.bind(this,"Tools");
        }else{
            setContentView(page);WindowLayout.apply(this);
        }
        page.restoreState(initialQuery,initialDirectoryMode,initialScrollY);
    }

    private void closeWithoutTransition(){
        finish();overridePendingTransition(0,0);
    }
}
