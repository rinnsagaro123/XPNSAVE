package com.example.xpnsave.ui.home;

import android.content.Context;

import com.example.xpnsave.R;
import com.example.xpnsave.util.PayScheduleHelper;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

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

  public static Range rangeFor(DashboardPeriod period, Calendar now) {
    Calendar cal = (Calendar) now.clone();
    switch (period) {
      case DAY:
        return dayRange(cal);
      case WEEK:
        return weekRange(cal);
      case BIWEEKLY:
        return biweeklyRange(cal);
      case CUTOFF:
        return semimonthlyCutoffRange(cal);
      case YEAR:
        return yearRange(cal);
      case MONTH:
      default:
        return monthRange(cal);
    }
  }

  public static String labelFor(Context context, DashboardPeriod period) {
    return labelFor(context, period, null);
  }

  /** Use {@code now} for a specific cutoff span label (1–15 vs 16–end). */
  public static String labelFor(Context context, DashboardPeriod period, Calendar now) {
    switch (period) {
      case DAY:
        if (now != null) {
          return context.getString(R.string.dashboard_period_day_today);
        }
        return context.getString(R.string.dashboard_period_day);
      case WEEK:
        if (now != null) {
          return context.getString(R.string.dashboard_period_week_rolling);
        }
        return context.getString(R.string.dashboard_period_week);
      case BIWEEKLY:
        return context.getString(R.string.dashboard_period_biweekly);
      case CUTOFF:
        if (now != null) {
          return cutoffLabelFor(context, now);
        }
        return context.getString(R.string.dashboard_period_cutoff);
      case YEAR:
        return context.getString(R.string.dashboard_period_year);
      case MONTH:
      default:
        if (now != null) {
          return context.getString(R.string.dashboard_period_this_month);
        }
        return context.getString(R.string.dashboard_period_month);
    }
  }

  /** Semimonthly pay periods: day 1–15 and day 16 through last day of month. */
  public static Range semimonthlyCutoffRange(Calendar now) {
    Calendar cal = (Calendar) now.clone();
    zeroTime(cal);
    int dayOfMonth = cal.get(Calendar.DAY_OF_MONTH);
    if (dayOfMonth <= 15) {
      long start = PayScheduleHelper.startOfMonthMillis(cal);
      Calendar end = (Calendar) cal.clone();
      zeroTime(end);
      end.set(Calendar.DAY_OF_MONTH, 16);
      return new Range(start, end.getTimeInMillis());
    }
    Calendar startCal = (Calendar) cal.clone();
    zeroTime(startCal);
    startCal.set(Calendar.DAY_OF_MONTH, 16);
    long start = startCal.getTimeInMillis();
    Calendar end = (Calendar) cal.clone();
    zeroTime(end);
    end.set(Calendar.DAY_OF_MONTH, 1);
    end.add(Calendar.MONTH, 1);
    return new Range(start, end.getTimeInMillis());
  }

  public static String cutoffLabelFor(Context context, Calendar now) {
    DateFormat monthFormat = new SimpleDateFormat("MMMM", Locale.getDefault());
    String month = monthFormat.format(now.getTime());
    if (now.get(Calendar.DAY_OF_MONTH) <= 15) {
      return context.getString(R.string.dashboard_period_cutoff_month_range, month, 1, 15);
    }
    int lastDay = now.getActualMaximum(Calendar.DAY_OF_MONTH);
    return context.getString(R.string.dashboard_period_cutoff_month_range, month, 16, lastDay);
  }

  private static void zeroTime(Calendar cal) {
    cal.set(Calendar.HOUR_OF_DAY, 0);
    cal.set(Calendar.MINUTE, 0);
    cal.set(Calendar.SECOND, 0);
    cal.set(Calendar.MILLISECOND, 0);
  }

  /** Today from local midnight through tomorrow 00:00 (exclusive). */
  private static Range dayRange(Calendar cal) {
    return rollingDaysEndingToday(cal, 1);
  }

  /** Last 7 calendar days including today (local midnights). */
  private static Range weekRange(Calendar cal) {
    return rollingDaysEndingToday(cal, 7);
  }

  private static Range rollingDaysEndingToday(Calendar now, int days) {
    int span = Math.max(1, days);
    Calendar end = (Calendar) now.clone();
    zeroTime(end);
    end.add(Calendar.DAY_OF_MONTH, 1);
    long endExclusive = end.getTimeInMillis();
    Calendar start = (Calendar) now.clone();
    zeroTime(start);
    start.add(Calendar.DAY_OF_MONTH, -(span - 1));
    return new Range(start.getTimeInMillis(), endExclusive);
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

  /** Calendar 14-day blocks within the month (1–14, 15–end). */
  private static Range biweeklyRange(Calendar now) {
    int day = now.get(Calendar.DAY_OF_MONTH);
    if (day <= 14) {
      long start = PayScheduleHelper.startOfMonthMillis(now);
      Calendar end = (Calendar) now.clone();
      zeroTime(end);
      end.set(Calendar.DAY_OF_MONTH, 15);
      return new Range(start, end.getTimeInMillis());
    }
    Calendar startCal = (Calendar) now.clone();
    zeroTime(startCal);
    startCal.set(Calendar.DAY_OF_MONTH, 15);
    long start = startCal.getTimeInMillis();
    Calendar end = (Calendar) now.clone();
    zeroTime(end);
    end.set(Calendar.DAY_OF_MONTH, 1);
    end.add(Calendar.MONTH, 1);
    return new Range(start, end.getTimeInMillis());
  }
}