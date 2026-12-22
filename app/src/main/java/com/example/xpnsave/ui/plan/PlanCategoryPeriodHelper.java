package com.example.xpnsave.ui.plan;

import android.content.Context;

import com.example.xpnsave.ui.home.DashboardPeriod;
import com.example.xpnsave.ui.home.DashboardPeriodHelper;
import com.example.xpnsave.ui.home.WalletBudgetPeriodPrefs;

import java.util.Calendar;

/** Same period as Wallet → budget compare (plan vs spent). */
public final class PlanCategoryPeriodHelper {

  private PlanCategoryPeriodHelper() {}

  public static DashboardPeriodHelper.Range range(Context context) {
    DashboardPeriod period = WalletBudgetPeriodPrefs.getPeriod(context);
    return DashboardPeriodHelper.rangeFor(period, Calendar.getInstance());
  }
}