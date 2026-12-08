package com.example.petcare;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.petcare.model.User;

public class SessionManager {
    private static final String PREFERENCES_NAME = "user_session";
    private static final String KEY_USER = "user";

    private final SharedPreferences preferences;

    public SessionManager(Context context) {
        preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
    }

    // Slaptažodis niekada nesaugomas, tik atsakymas su tokenu
    public void saveUser(String response) {
        User user = Utils.GSON.fromJson(response, User.class);
        preferences.edit().putString(KEY_USER, Utils.GSON.toJson(user)).apply();
        Utils.token = user.getToken();
    }

    public User getCurrentUser() {
        String json = preferences.getString(KEY_USER, null);
        if (json == null) {
            return null;
        }
        return Utils.GSON.fromJson(json, User.class);
    }

    public void clearSession() {
        preferences.edit().remove(KEY_USER).apply();
        Utils.token = null;
    }
}
