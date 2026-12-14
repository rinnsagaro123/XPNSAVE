package com.example.xpnsave.util;

import android.content.Context;
import android.content.SharedPreferences;

/** Whether dashboard Total money shows as masked asterisks. */
public final class BalanceVisibilityPrefs {

  private static final String PREFS = "xpnsave_balance_visibility";
  private static final String KEY_HIDDEN = "amounts_hidden";

  private BalanceVisibilityPrefs() {}

  public static boolean isAmountsHidden(Context context) {
    return prefs(context).getBoolean(KEY_HIDDEN, false);
  }

  public static void setAmountsHidden(Context context, boolean hidden) {
    prefs(context).edit().putBoolean(KEY_HIDDEN, hidden).apply();
  }

  private static SharedPreferences prefs(Context context) {
    return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }
}