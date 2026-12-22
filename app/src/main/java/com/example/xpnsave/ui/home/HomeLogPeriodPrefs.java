package com.example.xpnsave.ui.home;

import android.content.Context;
import android.content.SharedPreferences;

/** Period for dashboard log history only. */
public final class HomeLogPeriodPrefs {

  private static final String PREFS = "period_prefs";
  private static final String KEY = "home_log_period";

  private HomeLogPeriodPrefs() {}

  public static DashboardPeriod getPeriod(Context context) {
    SharedPreferences prefs = prefs(context);
    PeriodPrefsMigration.migrateLegacyTotalsPeriodIfNeeded(context);
    return parse(prefs.getString(KEY, DashboardPeriod.MONTH.name()));
  }

  public static void setPeriod(Context context, DashboardPeriod period) {
    prefs(context).edit().putString(KEY, period.name()).commit();
  }

  private static SharedPreferences prefs(Context context) {
    return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  static DashboardPeriod parse(String value) {
    return PeriodPrefsMigration.parseDashboardPeriod(value);
  }
}