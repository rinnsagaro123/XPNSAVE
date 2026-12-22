package com.example.xpnsave.ui.home;

import android.content.Context;
import android.content.SharedPreferences;

final class PeriodPrefsMigration {

  private static final String NEW_PREFS = "period_prefs";
  private static final String OLD_PREFS = "dashboard_period_prefs";
  private static final String LEGACY_KEY = "totals_period";
  private static final String MIGRATED_FLAG = "legacy_totals_period_migrated";

  private PeriodPrefsMigration() {}

  static void migrateLegacyTotalsPeriodIfNeeded(Context context) {
    SharedPreferences prefs =
        context.getApplicationContext().getSharedPreferences(NEW_PREFS, Context.MODE_PRIVATE);
    if (prefs.getBoolean(MIGRATED_FLAG, false)) {
      return;
    }
    String legacy = null;
    if (prefs.contains(LEGACY_KEY)) {
      legacy = prefs.getString(LEGACY_KEY, DashboardPeriod.MONTH.name());
    } else {
      SharedPreferences old =
          context.getApplicationContext().getSharedPreferences(OLD_PREFS, Context.MODE_PRIVATE);
      if (old.contains(LEGACY_KEY)) {
        legacy = old.getString(LEGACY_KEY, DashboardPeriod.MONTH.name());
      }
    }
    SharedPreferences.Editor editor = prefs.edit();
    if (legacy != null) {
      if (!prefs.contains("home_log_period")) {
        editor.putString("home_log_period", legacy);
      }
      if (!prefs.contains("wallet_budget_period")) {
        editor.putString("wallet_budget_period", legacy);
      }
      if (!prefs.contains("profile_budget_period")) {
        editor.putString("profile_budget_period", legacy);
      }
    }
    editor.putBoolean(MIGRATED_FLAG, true).apply();
  }

  static DashboardPeriod parseDashboardPeriod(String value) {
    if (value == null || value.isEmpty()) {
      return DashboardPeriod.MONTH;
    }
    if ("PAY_CYCLE".equals(value) || "SALARY_CYCLE".equals(value)) {
      return DashboardPeriod.CUTOFF;
    }
    try {
      return DashboardPeriod.valueOf(value);
    } catch (IllegalArgumentException e) {
      return DashboardPeriod.MONTH;
    }
  }
}