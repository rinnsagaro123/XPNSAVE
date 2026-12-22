package com.example.xpnsave.ui.home;

import android.content.Context;
import android.content.SharedPreferences;

/** Period for Profile global budget spent amounts. */
public final class ProfileBudgetPeriodPrefs {

  private static final String PREFS = "period_prefs";
  private static final String KEY = "profile_budget_period";

  private ProfileBudgetPeriodPrefs() {}

  public static DashboardPeriod getPeriod(Context context) {
    SharedPreferences prefs = prefs(context);
    PeriodPrefsMigration.migrateLegacyTotalsPeriodIfNeeded(context);
    return HomeLogPeriodPrefs.parse(prefs.getString(KEY, DashboardPeriod.MONTH.name()));
  }

  public static void setPeriod(Context context, DashboardPeriod period) {
    prefs(context).edit().putString(KEY, period.name()).commit();
  }

  private static SharedPreferences prefs(Context context) {
    return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }
}