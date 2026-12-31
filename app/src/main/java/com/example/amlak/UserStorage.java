package com.example.amlak;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

public final class UserStorage {

    private static final String PREF = "amlak_users";
    private static final String KEY = "users";

    private UserStorage() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static JSONArray getUsers(Context c) {
        try {
            return new JSONArray(prefs(c).getString(KEY, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static boolean addUser(Context c, String phone, String code) {
        if (phone == null || code == null ||
                phone.trim().isEmpty() || code.trim().isEmpty()) {
            return false;
        }

        JSONArray users = getUsers(c);

        for (int i = 0; i < users.length(); i++) {
            JSONObject user = users.optJSONObject(i);
            if (user != null && phone.equals(user.optString("phone"))) {
                return false;
            }
        }

        JSONObject user = new JSONObject();

        try {
            user.put("phone", phone.trim());
            user.put("code", code.trim());
            user.put("active", false);
            users.put(user);

            prefs(c).edit().putString(KEY, users.toString()).apply();
            return true;

        } catch (Exception e) {
            return false;
        }
    }

    public static boolean activateUser(Context c, String phone, String code) {
        JSONArray users = getUsers(c);

        for (int i = 0; i < users.length(); i++) {
            JSONObject user = users.optJSONObject(i);

            if (user != null &&
                    phone.equals(user.optString("phone")) &&
                    code.equals(user.optString("code"))) {

                try {
                    user.put("active", true);
                    prefs(c).edit().putString(KEY, users.toString()).apply();
                    return true;
                } catch (Exception e) {
                    return false;
                }
            }
        }

        return false;
    }

    public static boolean isActive(Context c, String phone) {
        JSONArray users = getUsers(c);

        for (int i = 0; i < users.length(); i++) {
            JSONObject user = users.optJSONObject(i);

            if (user != null &&
                    phone.equals(user.optString("phone"))) {
                return user.optBoolean("active", false);
            }
        }

        return false;
    }
}
