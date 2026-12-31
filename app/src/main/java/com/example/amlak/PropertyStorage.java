
package com.example.amlak;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class PropertyStorage {
    private static final String PREF = "amlak_storage";
    private static final String LEGACY_PREF = "amlak_preferences";
    private static final String KEY = "properties";

    private PropertyStorage() {}

    public static JSONArray getProperties(Context c) {
        SharedPreferences p = c.getSharedPreferences(
                PREF, Context.MODE_PRIVATE);

        try {
            String value = p.getString(KEY, null);

            if (value == null) {
                value = c.getSharedPreferences(
                        LEGACY_PREF, Context.MODE_PRIVATE)
                        .getString(KEY, "[]");
            }

            return new JSONArray(value == null ? "[]" : value);

        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static void saveProperties(Context c, JSONArray a) {
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY, a.toString())
                .apply();
    }

    public static void addProperty(Context c, JSONObject item) {
        JSONArray a = getProperties(c);
        a.put(item);
        saveProperties(c, a);
    }

    public static void updateProperty(
            Context c, int index, JSONObject item) {

        JSONArray a = getProperties(c);

        if (index >= 0 && index < a.length()) {
            try {
                a.put(index, item);
                saveProperties(c, a);

            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
    }

    public static void deleteProperty(Context c, int index) {
        JSONArray old = getProperties(c);
        JSONArray fresh = new JSONArray();

        for (int i = 0; i < old.length(); i++) {
            if (i != index) {
                fresh.put(old.optJSONObject(i));
            }
        }

        saveProperties(c, fresh);
    }
}
