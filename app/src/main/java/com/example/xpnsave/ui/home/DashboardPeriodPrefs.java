package com.example.xpnsave.ui.home;

import android.content.Context;
import android.content.SharedPreferences;

public final class DashboardPeriodPrefs {

  private static final String PREFS = "dashboard_period_prefs";
  private static final String KEY_PERIOD = "totals_period";

  private DashboardPeriodPrefs() {}

  public static DashboardPeriod getPeriod(Context context) {
    SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    String value = prefs.getString(KEY_PERIOD, DashboardPeriod.MONTH.name());
    try {
      return DashboardPeriod.valueOf(value);
    } catch (IllegalArgumentException e) {
      return DashboardPeriod.MONTH;
    }
  }

  public static void setPeriod(Context context, DashboardPeriod period) {
    context
        .getApplicationContext()
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_PERIOD, period.name())
        .apply();
  }
}