package dev.calscumator;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;

final class HistoryStore {
    private static final String SAVED_HISTORY = "calculation_history";

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE);
    }

    static ArrayList<String> load(Context context) {
        ArrayList<String> entries = new ArrayList<>();
        try {
            JSONArray saved = new JSONArray(preferences(context).getString(SAVED_HISTORY, "[]"));
            for (int i = 0; i < saved.length(); i++) entries.add(saved.getString(i));
        } catch (JSONException invalidHistory) {
            entries.clear();
        }
        return entries;
    }

    static void save(Context context, List<String> entries) {
        preferences(context).edit()
                .putString(SAVED_HISTORY, new JSONArray(entries).toString()).apply();
    }
}
