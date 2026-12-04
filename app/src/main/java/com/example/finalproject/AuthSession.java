package com.example.finalproject;

import android.content.Context;
import android.content.Intent;

public final class AuthSession {

    private static final String PREFS = "auth_session";
    private static final String KEY_LOGGED_IN = "logged_in";
    private static final String KEY_ROLE = "role";

    private AuthSession() {
    }

    public static void signIn(Context context, String role) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_LOGGED_IN, true)
                .putString(KEY_ROLE, role)
                .apply();
    }

    public static boolean isLoggedIn(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_LOGGED_IN, false);
    }

    public static String getRole(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_ROLE, "");
    }

    public static void logOut(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply();

        Intent intent = new Intent(context, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
    }
}
