package com.example.xpnsave.util;

import android.content.Context;
import android.content.SharedPreferences;

public final class CalculatorFabPrefs {

  private static final String PREFS = "calculator_fab_prefs";
  private static final String KEY_X = "pos_x_v3";
  private static final String KEY_Y = "pos_y_v3";

  private CalculatorFabPrefs() {}

  public static void savePosition(Context context, float x, float y) {
    context
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit()
        .putFloat(KEY_X, x)
        .putFloat(KEY_Y, y)
        .apply();
  }

  public static float getX(Context context) {
    return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_X, -1f);
  }

  public static float getY(Context context) {
    return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_Y, -1f);
  }
}