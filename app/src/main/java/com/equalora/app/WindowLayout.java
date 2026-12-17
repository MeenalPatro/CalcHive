package com.equalora.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import androidx.core.graphics.Insets;
import androidx.core.view.WindowInsetsCompat.Type;
import androidx.core.widget.NestedScrollView;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import java.util.Map;
import java.util.WeakHashMap;

final class WindowLayout {
    private static final Map<View, Padding> SCROLL_PADDING = new WeakHashMap<>();

    private static final class Padding {
        final int left, top, right, bottom;
        Padding(View view) {
            left = view.getPaddingLeft();
            top = view.getPaddingTop();
            right = view.getPaddingRight();
            bottom = view.getPaddingBottom();
        }
    }

    private WindowLayout() {}

    static void scrollToResult(ScrollView scroll, View target) {
        if (scroll == null || target == null) return;
        scroll.post(() -> {
            if (!target.isShown() || scroll.getHeight() == 0 || scroll.getChildCount() == 0) return;
            Rect bounds = new Rect(0, 0, target.getWidth(), target.getHeight());
            try { scroll.offsetDescendantRectToMyCoords(target, bounds); }
            catch (IllegalArgumentException ignored) { return; }
            int top = scroll.getPaddingTop();
            int bottom = scroll.getHeight() - scroll.getPaddingBottom();
            if (bounds.top >= top && bounds.bottom <= bottom) return;
            int current = scroll.getScrollY();
            int visibleHeight = Math.max(1, bottom - top);
            int margin = Math.round(8 * target.getResources().getDisplayMetrics().density);
            int destination;
            if (bounds.height() > visibleHeight) destination = current + bounds.top - top - margin;
            else if (bounds.bottom > bottom) destination = current + bounds.bottom - bottom + margin;
            else destination = current + bounds.top - top - margin;
            View child = scroll.getChildAt(0);
            int range = Math.max(0, child.getHeight()
                    - (scroll.getHeight() - scroll.getPaddingTop() - scroll.getPaddingBottom()));
            destination = Math.max(0, Math.min(destination, range));
            if (destination != current) scroll.smoothScrollTo(0, destination);
        });
    }

    static void apply(Activity activity){
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(),false);
        activity.getWindow().setStatusBarColor(Color.TRANSPARENT);
        activity.getWindow().setNavigationBarColor(Color.TRANSPARENT);
        boolean dark=(activity.getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller=WindowCompat.getInsetsController(activity.getWindow(),activity.getWindow().getDecorView());
        if(controller!=null){controller.setAppearanceLightStatusBars(!dark);controller.setAppearanceLightNavigationBars(!dark);}
        View root=activity.findViewById(android.R.id.content);if(root instanceof android.view.ViewGroup&&((android.view.ViewGroup)root).getChildCount()>0)root=((android.view.ViewGroup)root).getChildAt(0);
        View target=root;
        final int pl=target.getPaddingLeft(),pt=target.getPaddingTop(),pr=target.getPaddingRight(),pb=target.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(target,(v,windowInsets)->{
            Insets bars=windowInsets.getInsets(Type.systemBars()|Type.displayCutout());
            Insets stableBottom=windowInsets.getInsetsIgnoringVisibility(Type.navigationBars()|Type.displayCutout());
            Insets ime=windowInsets.getInsets(Type.ime());
            boolean imeVisible=windowInsets.isVisible(Type.ime());
            v.setPadding(pl+bars.left,pt+bars.top,pr+bars.right,pb+stableBottom.bottom);
            applyImeScrollPadding(target,target,imeVisible?ime.bottom:0);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(target);
    }

    private static void applyImeScrollPadding(View root,View view,int imeBottom){
        if(view instanceof ScrollView||view instanceof NestedScrollView){
            Padding original;
            synchronized(SCROLL_PADDING){
                original=SCROLL_PADDING.get(view);
                if(original==null){original=new Padding(view);SCROLL_PADDING.put(view,original);}
            }
            int extra=imeBottom==0?0:overlapWithKeyboard(root,view,imeBottom);
            view.setPadding(original.left,original.top,original.right,original.bottom+extra);
            if(imeBottom>0)view.post(()->bringFocusedViewAboveIme(root,view,imeBottom));
        }
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)applyImeScrollPadding(root,group.getChildAt(i),imeBottom);
        }
    }

    private static int overlapWithKeyboard(View root,View scroll,int imeBottom){
        if(root.getHeight()==0||scroll.getHeight()==0)return 0;
        int[] rootLocation=new int[2],scrollLocation=new int[2];
        root.getLocationOnScreen(rootLocation);scroll.getLocationOnScreen(scrollLocation);
        int keyboardTop=rootLocation[1]+root.getHeight()-imeBottom;
        int scrollBottom=scrollLocation[1]+scroll.getHeight();
        return Math.max(0,scrollBottom-keyboardTop);
    }

    private static void bringFocusedViewAboveIme(View root,View scroll,int imeBottom){
        View focused=root.findFocus();
        if(focused==null||focused==scroll||imeBottom<=0)return;
        android.view.ViewParent parent=focused.getParent();
        while(parent!=null&&parent!=scroll)parent=parent.getParent();
        if(parent!=scroll)return;
        int[] rootLocation=new int[2],scrollLocation=new int[2],focusedLocation=new int[2];
        root.getLocationOnScreen(rootLocation);scroll.getLocationOnScreen(scrollLocation);focused.getLocationOnScreen(focusedLocation);
        int keyboardTop=rootLocation[1]+root.getHeight()-imeBottom;
        int visibleBottom=Math.min(scrollLocation[1]+scroll.getHeight(),keyboardTop);
        int focusedBottom=focusedLocation[1]+focused.getHeight();
        int delta=focusedBottom-visibleBottom;
        if(delta>0)scroll.scrollBy(0,delta+Math.round(8*scroll.getResources().getDisplayMetrics().density));
    }
}
