package com.example.xpnsave.util;

import com.example.xpnsave.data.RecurringExpense;
import com.example.xpnsave.data.SalarySettings;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class PayScheduleHelper {

  private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;

  private PayScheduleHelper() {}

  public static boolean isSalaryDue(SalarySettings settings, Calendar now) {
    if (settings == null || !settings.active || settings.amount <= 0 || settings.sourceId <= 0) {
      return false;
    }
    long today = startOfDayMillis(now);
  if (SalarySettings.INTERVAL_MONTHLY.equals(settings.intervalType)) {
      long monthStart = startOfMonthMillis(now);
      int dueDay = Math.max(1, Math.min(28, settings.dayOfMonth));
      int dayOfMonth = now.get(Calendar.DAY_OF_MONTH);
      return dayOfMonth >= dueDay && settings.lastPostedMillis < monthStart;
    }
    if (SalarySettings.INTERVAL_BIWEEKLY.equals(settings.intervalType)) {
      if (settings.biweeklyAnchorMillis <= 0) {
        return false;
      }
      long anchor = startOfDayMillis(settings.biweeklyAnchorMillis);
      if (settings.lastPostedMillis == 0) {
        return today >= anchor;
      }
      long lastPayDay = startOfDayMillis(settings.lastPostedMillis);
      long nextDue = lastPayDay + 14 * DAY_MILLIS;
      return today >= nextDue;
    }
    return false;
  }

  public static long computeNextSalaryMillis(SalarySettings settings, Calendar now) {
    if (settings == null || !settings.active) {
      return 0;
    }
    Calendar cursor = (Calendar) now.clone();
    cursor.set(Calendar.HOUR_OF_DAY, 0);
    cursor.set(Calendar.MINUTE, 0);
    cursor.set(Calendar.SECOND, 0);
    cursor.set(Calendar.MILLISECOND, 0);

    if (SalarySettings.INTERVAL_MONTHLY.equals(settings.intervalType)) {
      int dueDay = Math.max(1, Math.min(28, settings.dayOfMonth));
      Calendar candidate = (Calendar) cursor.clone();
      candidate.set(Calendar.DAY_OF_MONTH, dueDay);
      if (candidate.getTimeInMillis() < cursor.getTimeInMillis()) {
        candidate.add(Calendar.MONTH, 1);
        candidate.set(Calendar.DAY_OF_MONTH, dueDay);
      }
      long monthStart = startOfMonthMillis(candidate);
      if (settings.lastPostedMillis >= monthStart) {
        candidate.add(Calendar.MONTH, 1);
        candidate.set(Calendar.DAY_OF_MONTH, dueDay);
      }
      return candidate.getTimeInMillis();
    }

    if (SalarySettings.INTERVAL_BIWEEKLY.equals(settings.intervalType)) {
      if (settings.biweeklyAnchorMillis <= 0) {
        return 0;
      }
      long anchor = startOfDayMillis(settings.biweeklyAnchorMillis);
      long today = cursor.getTimeInMillis();
      if (settings.lastPostedMillis == 0 && today <= anchor) {
        return anchor;
      }
      long from =
          settings.lastPostedMillis > 0
              ? startOfDayMillis(settings.lastPostedMillis) + 14 * DAY_MILLIS
              : anchor;
      while (from < today) {
        from += 14 * DAY_MILLIS;
      }
      return from;
    }
    return 0;
  }

  public static String formatNextPayDate(SalarySettings settings, Calendar now, DateFormat format) {
    long next = computeNextSalaryMillis(settings, now);
    if (next <= 0) {
      return "";
    }
    return format.format(new Date(next));
  }

  public static long cycleStartForSalary(SalarySettings settings, Calendar now) {
    if (SalarySettings.INTERVAL_BIWEEKLY.equals(settings.intervalType)) {
      long today = startOfDayMillis(now);
      if (settings.lastPostedMillis > 0) {
        return startOfDayMillis(settings.lastPostedMillis);
      }
      return startOfDayMillis(settings.biweeklyAnchorMillis);
    }
    return startOfMonthMillis(now);
  }

  public static boolean isRecurringDueInCycle(
      RecurringExpense recurring, long cycleStartMillis, Calendar now) {
    if (!recurring.active) {
      return false;
    }
    if (recurring.lastPostedMillis >= cycleStartMillis) {
      return false;
    }
    if (RecurringExpense.INTERVAL_MONTHLY.equals(recurring.intervalType)) {
      int dueDay = Math.max(1, Math.min(28, recurring.dayOfMonth));
      return now.get(Calendar.DAY_OF_MONTH) >= dueDay;
    }
    if (RecurringExpense.INTERVAL_BIWEEKLY.equals(recurring.intervalType)) {
      return true;
    }
    if (RecurringExpense.INTERVAL_WEEKLY.equals(recurring.intervalType)) {
      return true;
    }
    return false;
  }

  public static long startOfMonthMillis(Calendar calendar) {
    Calendar cal = (Calendar) calendar.clone();
    cal.set(Calendar.DAY_OF_MONTH, 1);
    cal.set(Calendar.HOUR_OF_DAY, 0);
    cal.set(Calendar.MINUTE, 0);
    cal.set(Calendar.SECOND, 0);
    cal.set(Calendar.MILLISECOND, 0);
    return cal.getTimeInMillis();
  }

  public static long startOfDayMillis(Calendar calendar) {
    Calendar cal = (Calendar) calendar.clone();
    cal.set(Calendar.HOUR_OF_DAY, 0);
    cal.set(Calendar.MINUTE, 0);
    cal.set(Calendar.SECOND, 0);
    cal.set(Calendar.MILLISECOND, 0);
    return cal.getTimeInMillis();
  }

  public static long startOfDayMillis(long millis) {
    Calendar cal = Calendar.getInstance();
    cal.setTimeInMillis(millis);
    return startOfDayMillis(cal);
  }
}
