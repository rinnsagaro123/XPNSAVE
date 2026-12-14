package com.example.xpnsave.onboarding;

import android.content.Context;
import android.content.SharedPreferences;

public final class OnboardingPrefs {

  private static final String PREFS = "xpnsave_prefs";
  private static final String KEY_COMPLETE = "onboarding_complete";

  private OnboardingPrefs() {}

  public static boolean isComplete(Context context) {
    return prefs(context).getBoolean(KEY_COMPLETE, false);
  }

  public static void setComplete(Context context) {
    prefs(context).edit().putBoolean(KEY_COMPLETE, true).apply();
  }

  private static SharedPreferences prefs(Context context) {
    return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }
}
