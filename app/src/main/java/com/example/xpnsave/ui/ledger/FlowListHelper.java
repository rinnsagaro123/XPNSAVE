package com.example.xpnsave.ui.ledger;

import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.ui.expenses.ExpenseListHelper;
import com.example.xpnsave.ui.expenses.ExpensePeriod;
import com.example.xpnsave.ui.expenses.ExpenseSort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class FlowListHelper {

  private FlowListHelper() {}

  public static List<TransactionWithDetails> filterIncome(
      List<TransactionWithDetails> all,
      ExpensePeriod period,
      long sourceId,
      String searchQuery,
      ExpenseSort sort) {
    return filterByType(all, true, false, period, sourceId, searchQuery, sort);
  }

  public static List<TransactionWithDetails> filterTransfers(
      List<TransactionWithDetails> all,
      ExpensePeriod period,
      long sourceId,
      String searchQuery,
      ExpenseSort sort) {
    return filterByType(all, false, true, period, sourceId, searchQuery, sort);
  }

  private static List<TransactionWithDetails> filterByType(
      List<TransactionWithDetails> all,
      boolean income,
      boolean transfer,
      ExpensePeriod period,
      long sourceId,
      String searchQuery,
      ExpenseSort sort) {
    List<TransactionWithDetails> result = new ArrayList<>();
    long periodStart = ExpenseListHelper.periodStartMillis(period);
    String query =
        searchQuery != null ? searchQuery.trim().toLowerCase(Locale.getDefault()) : "";

    for (TransactionWithDetails row : all) {
      if (income && !row.transaction.isIncome()) {
        continue;
      }
      if (transfer && !row.transaction.isTransfer()) {
        continue;
      }
      if (period != ExpensePeriod.ALL && row.transaction.timestampMillis < periodStart) {
        continue;
      }
      if (sourceId > 0 && row.transaction.sourceId != sourceId) {
        if (!transfer
            || row.transaction.transferToSourceId == null
            || row.transaction.transferToSourceId != sourceId) {
          continue;
        }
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
        comparator = Comparator.comparingLong(a -> a.transaction.timestampMillis);
        break;
      case AMOUNT_HIGH:
        comparator = (a, b) -> Double.compare(b.transaction.amount, a.transaction.amount);
        break;
      case AMOUNT_LOW:
        comparator = Comparator.comparingDouble(a -> a.transaction.amount);
        break;
      case NEWEST:
      default:
        comparator = (a, b) -> Long.compare(b.transaction.timestampMillis, a.transaction.timestampMillis);
        break;
    }
    Collections.sort(result, comparator);
    return result;
  }
}