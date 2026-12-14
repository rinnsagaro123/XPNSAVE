package com.example.xpnsave.ui.home;

import android.content.Context;

import com.example.xpnsave.R;
import com.example.xpnsave.data.SalarySettings;
import com.example.xpnsave.util.PayScheduleHelper;

import java.util.Calendar;

public final class DashboardPeriodHelper {

  public static final class Range {
    public final long startInclusive;
    public final long endExclusive;

    public Range(long startInclusive, long endExclusive) {
      this.startInclusive = startInclusive;
      this.endExclusive = endExclusive;
    }
  }

  private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;

  private DashboardPeriodHelper() {}

  public static Range rangeFor(DashboardPeriod period, SalarySettings salary, Calendar now) {
    Calendar cal = (Calendar) now.clone();
    switch (period) {
      case DAY:
        return dayRange(cal);
      case WEEK:
        return weekRange(cal);
      case BIWEEKLY:
        return biweeklyRange(salary, cal);
      case CUTOFF:
        return cutoffRange(salary, cal);
      case YEAR:
        return yearRange(cal);
      case MONTH:
      default:
        return monthRange(cal);
    }
  }

  public static String labelFor(Context context, DashboardPeriod period) {
    switch (period) {
      case DAY:
        return context.getString(R.string.dashboard_period_day);
      case WEEK:
        return context.getString(R.string.dashboard_period_week);
      case BIWEEKLY:
        return context.getString(R.string.dashboard_period_biweekly);
      case CUTOFF:
        return context.getString(R.string.dashboard_period_cutoff);
      case YEAR:
        return context.getString(R.string.dashboard_period_year);
      case MONTH:
      default:
        return context.getString(R.string.dashboard_period_month);
    }
  }

  private static Range dayRange(Calendar cal) {
    long start = PayScheduleHelper.startOfDayMillis(cal);
    return new Range(start, start + DAY_MILLIS);
  }

  private static Range weekRange(Calendar cal) {
    Calendar week = (Calendar) cal.clone();
    week.set(Calendar.HOUR_OF_DAY, 0);
    week.set(Calendar.MINUTE, 0);
    week.set(Calendar.SECOND, 0);
    week.set(Calendar.MILLISECOND, 0);
    week.set(Calendar.DAY_OF_WEEK, week.getFirstDayOfWeek());
    long start = week.getTimeInMillis();
    return new Range(start, start + 7 * DAY_MILLIS);
  }

  private static Range monthRange(Calendar cal) {
    long start = PayScheduleHelper.startOfMonthMillis(cal);
    Calendar next = (Calendar) cal.clone();
    next.setTimeInMillis(start);
    next.add(Calendar.MONTH, 1);
    return new Range(start, next.getTimeInMillis());
  }

  private static Range yearRange(Calendar cal) {
    Calendar year = (Calendar) cal.clone();
    year.set(Calendar.MONTH, Calendar.JANUARY);
    year.set(Calendar.DAY_OF_MONTH, 1);
    long start = PayScheduleHelper.startOfDayMillis(year);
    year.add(Calendar.YEAR, 1);
    return new Range(start, year.getTimeInMillis());
  }

  private static Range biweeklyRange(SalarySettings salary, Calendar now) {
    if (salary != null
        && salary.active
        && SalarySettings.INTERVAL_BIWEEKLY.equals(salary.intervalType)
        && salary.biweeklyAnchorMillis > 0) {
      long start = currentBiweeklyStart(salary, now);
      return new Range(start, start + 14 * DAY_MILLIS);
    }
    return weekRange(now);
  }

  private static Range cutoffRange(SalarySettings salary, Calendar now) {
    if (salary != null && salary.active && salary.sourceId > 0) {
      long start = PayScheduleHelper.cycleStartForSalary(salary, now);
      if (SalarySettings.INTERVAL_BIWEEKLY.equals(salary.intervalType)) {
        return new Range(start, start + 14 * DAY_MILLIS);
      }
      Calendar next = (Calendar) now.clone();
      next.setTimeInMillis(PayScheduleHelper.startOfMonthMillis(now));
      next.add(Calendar.MONTH, 1);
      return new Range(start, next.getTimeInMillis());
    }
    return monthRange(now);
  }

  private static long currentBiweeklyStart(SalarySettings salary, Calendar now) {
    long anchor = PayScheduleHelper.startOfDayMillis(salary.biweeklyAnchorMillis);
    long today = PayScheduleHelper.startOfDayMillis(now);
    if (salary.lastPostedMillis > 0) {
      long last = PayScheduleHelper.startOfDayMillis(salary.lastPostedMillis);
      long nextStart = last;
      while (nextStart + 14 * DAY_MILLIS <= today) {
        nextStart += 14 * DAY_MILLIS;
      }
      return nextStart;
    }
    while (anchor + 14 * DAY_MILLIS <= today) {
      anchor += 14 * DAY_MILLIS;
    }
    return anchor;
  }
}