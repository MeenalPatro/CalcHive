package com.equalora.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.List;

/** Stores the ordered World Clock city list separately from theme and other tool data. */
final class WorldClockStore {
    private static final String PREFERENCES = "calchive_world_clock_v1";
    private static final String CITY_IDS = "city_ids";

    private WorldClockStore() { }

    static List<WorldClockCity> load(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        boolean hasSavedList = preferences.contains(CITY_IDS);
        return WorldClockCitySelection.restore(preferences.getString(CITY_IDS, null), hasSavedList);
    }

    static void save(Context context, List<WorldClockCity> cities) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
                .putString(CITY_IDS, WorldClockCitySelection.encode(cities))
                .apply();
    }
}
