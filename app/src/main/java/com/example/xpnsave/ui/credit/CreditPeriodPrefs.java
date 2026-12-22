package com.example.xpnsave.ui.credit;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.xpnsave.ui.expenses.LedgerListPeriod;

public final class CreditPeriodPrefs {

  private static final String PREFS = "credit_period_prefs";
  private static final String KEY_PERIOD = "list_period";

  private CreditPeriodPrefs() {}

  public static LedgerListPeriod getPeriod(Context context) {
    SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    return parse(prefs.getString(KEY_PERIOD, LedgerListPeriod.MONTH.name()));
  }

  public static void setPeriod(Context context, LedgerListPeriod period) {
    context
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_PERIOD, period.name())
        .apply();
  }

  private static LedgerListPeriod parse(String value) {
    if (value == null || value.isEmpty()) {
      return LedgerListPeriod.MONTH;
    }
    if ("DAY".equals(value) || "TODAY".equals(value)) {
      return LedgerListPeriod.DAY;
    }
    if ("ALL".equals(value) || "ALL_TIME".equals(value)) {
      return LedgerListPeriod.ALL_TIME;
    }
    try {
      return LedgerListPeriod.valueOf(value);
    } catch (IllegalArgumentException e) {
      return LedgerListPeriod.MONTH;
    }
  }
}