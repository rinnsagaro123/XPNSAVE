package com.example.xpnsave.ui.expenses;

import androidx.annotation.Nullable;

import com.example.xpnsave.ui.home.DashboardPeriod;

/** List filter period: all time or the same ranges as dashboard log period. */
public enum LedgerListPeriod {
  ALL_TIME,
  DAY,
  WEEK,
  BIWEEKLY,
  CUTOFF,
  MONTH,
  YEAR;

  public boolean isAllTime() {
    return this == ALL_TIME;
  }

  @Nullable
  public DashboardPeriod toDashboardPeriod() {
    if (isAllTime()) {
      return null;
    }
    return DashboardPeriod.valueOf(name());
  }

  public static LedgerListPeriod fromDashboard(DashboardPeriod period) {
    return valueOf(period.name());
  }
}