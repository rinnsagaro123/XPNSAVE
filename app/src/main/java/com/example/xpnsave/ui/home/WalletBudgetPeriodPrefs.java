package com.example.xpnsave.ui.home;

import android.content.Context;
import android.content.SharedPreferences;

/** Period for wallet detail budget compare (independent from dashboard). */
public final class WalletBudgetPeriodPrefs {

  private static final String PREFS = "period_prefs";
  private static final String KEY = "wallet_budget_period";

  private WalletBudgetPeriodPrefs() {}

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