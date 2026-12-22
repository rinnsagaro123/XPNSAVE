package com.example.xpnsave.ui.expenses;

import com.example.xpnsave.data.TransactionWithDetails;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.example.xpnsave.ui.home.DashboardPeriodHelper;
import com.example.xpnsave.ui.ledger.FlowHistoryLine;

import android.content.Context;

public final class ExpenseListHelper {

  private ExpenseListHelper() {}

  public static List<TransactionWithDetails> filterAndSort(
      List<TransactionWithDetails> all,
      LedgerListPeriod period,
      long categoryId,
      long sourceId,
      String searchQuery,
      ExpenseSort sort) {

    List<TransactionWithDetails> result = new ArrayList<>();
    String query = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.getDefault()) : "";

    for (TransactionWithDetails row : all) {
      if (!isInPeriod(row.transaction.timestampMillis, period)) {
        continue;
      }
      if (categoryId > 0) {
        Long rowCategoryId = row.transaction.categoryId;
        if (rowCategoryId == null || rowCategoryId != categoryId) {
          continue;
        }
      }
      if (!row.transaction.isExpense()) {
        continue;
      }
      if (sourceId > 0 && row.transaction.sourceId != sourceId) {
        continue;
      }
      if (!query.isEmpty()) {
        String desc = row.transaction.description != null ? row.transaction.description : "";
        if (!desc.toLowerCase(Locale.getDefault()).contains(query)) {
          continue;
        }
      }
      result.add(row);
    }

    Comparator<TransactionWithDetails> comparator;
    switch (sort) {
      case OLDEST:
        comparator =
            Comparator.comparingLong((TransactionWithDetails a) -> a.transaction.timestampMillis);
        break;
      case AMOUNT_HIGH:
        comparator =
            (a, b) -> Double.compare(b.transaction.amount, a.transaction.amount);
        break;
      case AMOUNT_LOW:
        comparator =
            Comparator.comparingDouble(a -> a.transaction.amount);
        break;
      case NEWEST:
      default:
        comparator =
            (a, b) -> Long.compare(b.transaction.timestampMillis, a.transaction.timestampMillis);
        break;
    }
    Collections.sort(result, comparator);
    return result;
  }

  public static List<ExpenseListItem> withDateHeaders(List<TransactionWithDetails> transactions) {
    return withDateHeaders(transactions, null);
  }

  public static List<ExpenseListItem> withDateHeaders(
      List<TransactionWithDetails> transactions, Map<Long, FlowHistoryLine> balanceById) {
    List<ExpenseListItem> items = new ArrayList<>();
    SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault());
    String lastHeader = null;

    for (TransactionWithDetails row : transactions) {
      String header = dayHeaderLabel(row.transaction.timestampMillis, dayFormat);
      if (!header.equals(lastHeader)) {
        items.add(ExpenseListItem.header(header));
        lastHeader = header;
      }
      if (balanceById != null) {
        FlowHistoryLine line = balanceById.get(row.transaction.id);
        if (line != null) {
          items.add(
              ExpenseListItem.transaction(
                  row, line.balanceBefore, line.balanceAfter));
          continue;
        }
      }
      items.add(ExpenseListItem.transaction(row));
    }
    return items;
  }

  public static double sum(List<TransactionWithDetails> transactions) {
    double total = 0;
    for (TransactionWithDetails row : transactions) {
      total += row.transaction.amount;
    }
    return total;
  }

  public static String dayHeaderForTimestamp(long millis) {
    SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault());
    return dayHeaderLabel(millis, dayFormat);
  }

  private static String dayHeaderLabel(long millis, SimpleDateFormat dayFormat) {
    Calendar cal = Calendar.getInstance();
    cal.set(Calendar.HOUR_OF_DAY, 0);
    cal.set(Calendar.MINUTE, 0);
    cal.set(Calendar.SECOND, 0);
    cal.set(Calendar.MILLISECOND, 0);
    long todayStart = cal.getTimeInMillis();

    cal.add(Calendar.DAY_OF_YEAR, -1);
    long yesterdayStart = cal.getTimeInMillis();

    if (millis >= todayStart) {
      return "Today";
    }
    if (millis >= yesterdayStart) {
      return "Yesterday";
    }
    return dayFormat.format(new Date(millis));
  }

  public static boolean isInPeriod(long timestampMillis, LedgerListPeriod period) {
    if (period.isAllTime()) {
      return true;
    }
    Calendar now = Calendar.getInstance();
    DashboardPeriodHelper.Range range =
        DashboardPeriodHelper.rangeFor(period.toDashboardPeriod(), now);
    return timestampMillis >= range.startInclusive && timestampMillis < range.endExclusive;
  }

  public static long startOfTodayMillis() {
    DashboardPeriodHelper.Range range =
        DashboardPeriodHelper.rangeFor(
            com.example.xpnsave.ui.home.DashboardPeriod.DAY, Calendar.getInstance());
    return range.startInclusive;
  }

  public static long startOfMonthMillis() {
    DashboardPeriodHelper.Range range =
        DashboardPeriodHelper.rangeFor(
            com.example.xpnsave.ui.home.DashboardPeriod.MONTH, Calendar.getInstance());
    return range.startInclusive;
  }

  public static String periodLabel(Context context, LedgerListPeriod period) {
    if (period.isAllTime()) {
      return context.getString(com.example.xpnsave.R.string.period_all);
    }
    return DashboardPeriodHelper.labelFor(
        context, period.toDashboardPeriod(), Calendar.getInstance());
  }

  public static double sumAmounts(List<TransactionWithDetails> rows) {
    double total = 0;
    if (rows == null) {
      return 0;
    }
    for (TransactionWithDetails row : rows) {
      if (row != null && row.transaction != null) {
        total += row.transaction.amount;
      }
    }
    return total;
  }

  public static double sumExpensesForPeriod(
      List<TransactionWithDetails> expenses, LedgerListPeriod period) {
    double total = 0;
    for (TransactionWithDetails row : expenses) {
      if (row == null || row.transaction == null) {
        continue;
      }
      if (!isInPeriod(row.transaction.timestampMillis, period)) {
        continue;
      }
      total += row.transaction.amount;
    }
    return total;
  }
}
