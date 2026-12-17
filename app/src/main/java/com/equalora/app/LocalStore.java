package com.equalora.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class LocalStore {
    private static final String PREF="equalora_local_v1";
    private static final String HOME_QUICK_ACCESS="home_quick_access";
    private static final String HOME_CATEGORIES="home_categories";
    private static final List<String> DEFAULT_QUICK_ACCESS=Arrays.asList("simple","scientific","percentage","bmi","age");
    private static final List<String> DEFAULT_HOME_CATEGORIES=Arrays.asList("Basic & Scientific","Education & Mathematics","Health & Fitness","Date & Time");
    private static SharedPreferences p(Context c){return c.getSharedPreferences(PREF,Context.MODE_PRIVATE);}
    private static Set<String> storedFavourites(Context c){return new HashSet<>(p(c).getStringSet("favourites",Collections.emptySet()));}
    public static Set<String> favourites(Context c){Set<String> saved=storedFavourites(c);saved.removeIf(id->!ToolCatalog.isAvailable(id));return saved;}
    public static boolean isFavourite(Context c,String id){return favourites(c).contains(id);}
    public static void toggleFavourite(Context c,String id){Set<String>s=storedFavourites(c);boolean changed;if(ToolCatalog.isAvailable(id)){if(!s.add(id))s.remove(id);changed=true;}else changed=s.remove(id);SharedPreferences preferences=p(c);SharedPreferences.Editor edit=preferences.edit().putStringSet("favourites",s);if(changed)edit.putInt("favourites_revision",preferences.getInt("favourites_revision",0)+1);edit.apply();}
    static int favouritesRevision(Context c){return p(c).getInt("favourites_revision",0);}
    private static final Object HISTORY_LOCK = new Object();
    private static volatile JSONArray cachedHistoryRaw = null;
    private static volatile int cachedHistoryRevision = -1;
    private static volatile List<JSONObject> cachedHistoryAll = null;
    private static final ThreadLocal<SimpleDateFormat> TIME_FORMATTER = new ThreadLocal<SimpleDateFormat>() {
        @Override
        protected SimpleDateFormat initialValue() {
            return new SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault());
        }
    };

    public static void saveHistory(Context c,String id,String input,String result){
        saveHistory(c,id,input,result,null);
    }
    public static void saveHistory(Context c,String id,String input,String result,JSONObject extra){
        synchronized (HISTORY_LOCK) {
            try {
                JSONArray a=historyRaw(c);
                JSONObject o=new JSONObject();
                ToolCatalog.Tool t=ToolCatalog.find(id);
                o.put("id",id);
                o.put("name",t.name);
                o.put("category",t.category);
                o.put("input",input);
                o.put("result",result);
                o.put("time",System.currentTimeMillis());
                o.put("entry_id",java.util.UUID.randomUUID().toString());
                if(extra!=null)o.put("extra",extra);
                JSONArray next=new JSONArray();
                int start=Math.max(0,a.length()+1-200);
                for(int i=start;i<a.length();i++)next.put(a.get(i));
                next.put(o);
                SharedPreferences preferences=p(c);
                int newRev=preferences.getInt("history_revision",0)+1;
                preferences.edit().putString("history",next.toString())
                        .putInt("history_revision",newRev).apply();
                cachedHistoryRaw=next;
                cachedHistoryRevision=newRev;
                cachedHistoryAll=null;
            } catch(JSONException ignored){}
        }
    }
    public static JSONObject getHistoryEntry(Context c,String entryId){
        if(entryId==null||entryId.isEmpty())return null;
        synchronized (HISTORY_LOCK) {
            JSONArray a=historyRaw(c);
            for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null&&entryId.equals(o.optString("entry_id")))return o;}
            return null;
        }
    }
    static int historyRevision(Context c){return p(c).getInt("history_revision",0);}
    private static JSONArray historyRaw(Context c){
        synchronized (HISTORY_LOCK) {
            int currentRev=historyRevision(c);
            if(cachedHistoryRaw!=null&&cachedHistoryRevision==currentRev){
                return cachedHistoryRaw;
            }
            SharedPreferences preferences=p(c);
            JSONArray entries;
            try{entries=new JSONArray(preferences.getString("history","[]"));}catch(JSONException e){entries=new JSONArray();}
            Set<String>ids=new HashSet<>();boolean migrated=false;
            for(int i=0;i<entries.length();i++){
                JSONObject entry=entries.optJSONObject(i);if(entry==null)continue;
                String entryId=entry.optString("entry_id","");
                if(entryId.isEmpty()||ids.contains(entryId)){
                    do{entryId=java.util.UUID.randomUUID().toString();}while(ids.contains(entryId));
                    try{entry.put("entry_id",entryId);migrated=true;}catch(JSONException ignored){continue;}
                }
                ids.add(entryId);
            }
            if(migrated){
                currentRev=preferences.getInt("history_revision",0)+1;
                preferences.edit().putString("history",entries.toString())
                        .putInt("history_revision",currentRev).apply();
            }
            cachedHistoryRaw=entries;
            cachedHistoryRevision=currentRev;
            cachedHistoryAll=null;
            return entries;
        }
    }
    public static List<JSONObject> history(Context c,String query,String category){
        synchronized (HISTORY_LOCK) {
            JSONArray a=historyRaw(c);
            boolean isAll=(query==null||query.trim().isEmpty())&&(category==null||"All".equalsIgnoreCase(category));
            if(isAll&&cachedHistoryAll!=null){
                return new ArrayList<>(cachedHistoryAll);
            }
            List<JSONObject>out=new ArrayList<>(a.length());
            for(int i=a.length()-1;i>=0;i--){
                JSONObject o=a.optJSONObject(i);if(o==null)continue;
                String cat=o.optString("category"),id=o.optString("id");
                if(!ToolCatalog.matchesFilter(id,cat,category))continue;
                if(!matchesHistoryText(o.optString("name",o.optString("title")),cat,o.optString("expression"),o.optString("input"),o.optString("result"),query))continue;
                out.add(o);
            }
            if(isAll){
                cachedHistoryAll=new ArrayList<>(out);
            }
            return out;
        }
    }
    static boolean matchesHistoryText(String name,String category,String expression,String input,String result,String query){
        if(SearchMatcher.normalize(query).isEmpty())return true;
        return SearchMatcher.contains(query,name,category,expression,input,result);
    }
    // Keep the original helper signature available to existing callers/tests.
    static boolean matchesHistoryText(String name,String category,String input,String result,String query){
        return matchesHistoryText(name,category,"",input,result,query);
    }
    public static boolean removeHistory(Context c,String entryId){
        if(entryId==null||entryId.isEmpty())return false;
        synchronized (HISTORY_LOCK) {
            JSONArray old=historyRaw(c),next=new JSONArray();boolean removed=false;
            for(int i=0;i<old.length();i++){
                JSONObject entry=old.optJSONObject(i);if(entry==null)continue;
                if(!removed&&entryId.equals(entry.optString("entry_id"))){removed=true;continue;}
                next.put(entry);
            }
            if(!removed)return false;
            SharedPreferences preferences=p(c);
            int newRev=preferences.getInt("history_revision",0)+1;
            preferences.edit().putString("history",next.toString())
                    .putInt("history_revision",newRev).apply();
            cachedHistoryRaw=next;
            cachedHistoryRevision=newRev;
            cachedHistoryAll=null;
            return true;
        }
    }
    public static void removeHistory(Context c,String entryId,long time){
        if(entryId!=null&&!entryId.isEmpty()){removeHistory(c,entryId);return;}
        synchronized (HISTORY_LOCK) {
            JSONArray old=historyRaw(c),next=new JSONArray();boolean removed=false;
            for(int i=0;i<old.length();i++){
                JSONObject entry=old.optJSONObject(i);if(entry==null)continue;
                if(!removed&&entry.optLong("time")==time){removed=true;continue;}
                next.put(entry);
            }
            if(!removed)return;
            SharedPreferences preferences=p(c);
            int newRev=preferences.getInt("history_revision",0)+1;
            preferences.edit().putString("history",next.toString())
                    .putInt("history_revision",newRev).apply();
            cachedHistoryRaw=next;
            cachedHistoryRevision=newRev;
            cachedHistoryAll=null;
        }
    }
    public static void removeHistory(Context c,long time){removeHistory(c,null,time);}
    public static void clearHistory(Context c){
        synchronized (HISTORY_LOCK) {
            SharedPreferences preferences=p(c);
            SharedPreferences.Editor edit=preferences.edit().remove("history");
            int newRev=preferences.getInt("history_revision",0)+1;
            edit.putInt("history_revision",newRev).apply();
            cachedHistoryRaw=new JSONArray();
            cachedHistoryRevision=newRev;
            cachedHistoryAll=new ArrayList<>();
        }
    }
    public static String time(long millis){
        SimpleDateFormat sdf=TIME_FORMATTER.get();
        if(sdf==null){
            sdf=new SimpleDateFormat("dd MMM, h:mm a",Locale.getDefault());
        }
        return sdf.format(new Date(millis));
    }
    public static int decimals(Context c){return p(c).getInt("decimals",2);} public static void decimals(Context c,int d){p(c).edit().putInt("decimals",d).apply();}
    public static String theme(Context c){return p(c).getString("theme","Light");}
    /** Persist the selected appearance before AppCompat recreates activities for the new mode. */
    public static void theme(Context c,String v){p(c).edit().putString("theme",v).commit();}
    public static void clearLegacyToolsQuery(Context c){SharedPreferences preferences=p(c);if(preferences.contains("tools_query"))preferences.edit().remove("tools_query").apply();}
    public static boolean toolsSortDescending(Context c){return p(c).getBoolean("tools_sort_descending",false);} public static void toolsSortDescending(Context c,boolean descending){p(c).edit().putBoolean("tools_sort_descending",descending).apply();}
    public static List<String> homeQuickAccess(Context c){return readHomeOrder(c,HOME_QUICK_ACCESS,DEFAULT_QUICK_ACCESS,true);}
    public static void saveHomeQuickAccess(Context c,List<String> ids){saveHomeOrder(c,HOME_QUICK_ACCESS,ids,true);}
    public static void restoreDefaultHomeQuickAccess(Context c){p(c).edit().remove(HOME_QUICK_ACCESS).apply();}
    public static List<String> homeCategories(Context c){return readHomeOrder(c,HOME_CATEGORIES,DEFAULT_HOME_CATEGORIES,false);}
    public static void saveHomeCategories(Context c,List<String> categories){saveHomeOrder(c,HOME_CATEGORIES,categories,false);}
    public static void restoreDefaultHomeCategories(Context c){p(c).edit().remove(HOME_CATEGORIES).apply();}
    private static List<String> readHomeOrder(Context c,String key,List<String> defaults,boolean tools){
        String stored=p(c).getString(key,null);
        if(stored==null)return new ArrayList<>(defaults);
        JSONArray array;try{array=new JSONArray(stored);}catch(JSONException ignored){return new ArrayList<>(defaults);}
        List<String> result=new ArrayList<>();Set<String>seen=new HashSet<>();List<String> allowed=new ArrayList<>();
        if(tools){for(ToolCatalog.Tool tool:ToolCatalog.all())allowed.add(tool.id);}else allowed.addAll(ToolCatalog.categories());
        for(int i=0;i<array.length();i++){
            String value=array.optString(i,"");
            if(!value.isEmpty()&&allowed.contains(value)&&seen.add(value))result.add(value);
        }
        return result;
    }
    private static void saveHomeOrder(Context c,String key,List<String> values,boolean tools){
        List<String> allowed=new ArrayList<>();if(tools){for(ToolCatalog.Tool tool:ToolCatalog.all())allowed.add(tool.id);}else allowed.addAll(ToolCatalog.categories());
        JSONArray array=new JSONArray();Set<String>seen=new HashSet<>();
        if(values!=null)for(String value:values)if(value!=null&&allowed.contains(value)&&seen.add(value))array.put(value);
        p(c).edit().putString(key,array.toString()).apply();
    }
    public static boolean vibration(Context c){return p(c).getBoolean("vibration",true);} public static void vibration(Context c,boolean v){p(c).edit().putBoolean("vibration",v).apply();}
    public static boolean onboardingDone(Context c){return p(c).getBoolean("onboarding_done",false);}
    public static void setOnboardingDone(Context c,boolean done){p(c).edit().putBoolean("onboarding_done",done).apply();}
    public static String format(Context c,double n){return String.format(Locale.getDefault(),"% ."+decimals(c)+"f",n).trim();}
}

