package com.example.xpnsave.util;

import android.content.Context;
import android.content.SharedPreferences;

public final class AppLockPrefs {

  private static final String PREFS = "xpnsave_app_lock";
  private static final String KEY_ENABLED = "lock_enabled";

  private AppLockPrefs() {}

  public static boolean isLockEnabled(Context context) {
    return prefs(context).getBoolean(KEY_ENABLED, false);
  }

  public static void setLockEnabled(Context context, boolean enabled) {
    prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
  }

  private static SharedPreferences prefs(Context context) {
    return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }
}