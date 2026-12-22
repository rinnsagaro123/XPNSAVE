package com.example.xpnsave.ui.credit;

import com.example.xpnsave.data.CreditEntry;
import com.example.xpnsave.data.CreditPaymentHelper;
import com.example.xpnsave.ui.expenses.ExpenseListHelper;
import com.example.xpnsave.ui.expenses.LedgerListPeriod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class CreditListHelper {

  private CreditListHelper() {}

  public static long entryDateMillis(CreditEntry entry) {
    if (entry == null) {
      return 0;
    }
    return entry.dateMillis > 0 ? entry.dateMillis : entry.updatedAtMillis;
  }

  public static List<CreditEntry> filterByPeriod(List<CreditEntry> all, LedgerListPeriod period) {
    List<CreditEntry> out = new ArrayList<>();
    if (all == null) {
      return out;
    }
    for (CreditEntry entry : all) {
      if (ExpenseListHelper.isInPeriod(entryDateMillis(entry), period)) {
        out.add(entry);
      }
    }
    out.sort(comparator());
    return out;
  }

  public static double sumOriginalInPeriod(List<CreditEntry> filtered) {
    double sum = 0;
    if (filtered == null) {
      return sum;
    }
    for (CreditEntry entry : filtered) {
      sum += CreditPaymentHelper.originalAmount(entry);
    }
    return sum;
  }

  public static double sumPaidInPeriod(List<CreditEntry> filtered) {
    double sum = 0;
    if (filtered == null) {
      return sum;
    }
    for (CreditEntry entry : filtered) {
      sum += CreditPaymentHelper.paidSoFar(entry);
    }
    return sum;
  }

  public static double sumRemainingInPeriod(List<CreditEntry> filtered) {
    double sum = 0;
    if (filtered == null) {
      return sum;
    }
    for (CreditEntry entry : filtered) {
      if (!CreditPaymentHelper.isPaid(entry)) {
        sum += Math.max(entry.amountOwed, 0);
      }
    }
    return sum;
  }

  private static Comparator<CreditEntry> comparator() {
    return (a, b) -> {
      int paidA = CreditPaymentHelper.isPaid(a) ? 1 : 0;
      int paidB = CreditPaymentHelper.isPaid(b) ? 1 : 0;
      if (paidA != paidB) {
        return Integer.compare(paidA, paidB);
      }
      int byDate = Long.compare(entryDateMillis(b), entryDateMillis(a));
      if (byDate != 0) {
        return byDate;
      }
      return Long.compare(b.id, a.id);
    };
  }
}