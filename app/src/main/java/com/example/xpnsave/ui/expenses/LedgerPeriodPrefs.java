package com.example.xpnsave.ui.expenses;

import android.content.Context;

/** Independent period filter on Expenses tab: spent vs received ledgers. */
public final class LedgerPeriodPrefs {

  private static final String PREFS = "ledger_period_prefs";
  private static final String KEY_EXPENSE = "expense_ledger_period";
  private static final String KEY_INCOME = "income_ledger_period";

  private LedgerPeriodPrefs() {}

  public static LedgerListPeriod getExpensePeriod(Context context) {
    return parse(
        context
            .getApplicationContext()
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_EXPENSE, LedgerListPeriod.MONTH.name()));
  }

  public static LedgerListPeriod getIncomePeriod(Context context) {
    return parse(
        context
            .getApplicationContext()
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_INCOME, LedgerListPeriod.MONTH.name()));
  }

  public static void setExpensePeriod(Context context, LedgerListPeriod period) {
    context
        .getApplicationContext()
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_EXPENSE, period.name())
        .commit();
  }

  public static void setIncomePeriod(Context context, LedgerListPeriod period) {
    context
        .getApplicationContext()
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_INCOME, period.name())
        .commit();
  }

  public static LedgerListPeriod getForSection(Context context, LedgerSection section) {
    if (section == LedgerSection.INCOME) {
      return getIncomePeriod(context);
    }
    return getExpensePeriod(context);
  }

  public static void setForSection(
      Context context, LedgerSection section, LedgerListPeriod period) {
    if (section == LedgerSection.INCOME) {
      setIncomePeriod(context, period);
    } else if (section == LedgerSection.EXPENSE) {
      setExpensePeriod(context, period);
    }
  }

  private static LedgerListPeriod parse(String value) {
    if (value == null || value.isEmpty()) {
      return LedgerListPeriod.MONTH;
    }
    switch (value) {
      case "TODAY":
        return LedgerListPeriod.DAY;
      case "ALL":
        return LedgerListPeriod.ALL_TIME;
      default:
        try {
          return LedgerListPeriod.valueOf(value);
        } catch (IllegalArgumentException e) {
          return LedgerListPeriod.MONTH;
        }
    }
  }
}