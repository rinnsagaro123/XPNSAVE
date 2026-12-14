package com.example.xpnsave.ui.ledger;

import com.example.xpnsave.data.TransactionWithDetails;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Computes before/after balances walking history newest → oldest. */
public final class BalanceTimelineHelper {

  private BalanceTimelineHelper() {}

  public static List<FlowHistoryLine> forWallet(
      List<TransactionWithDetails> newestFirst, long walletId, double currentWalletBalance) {
    List<FlowHistoryLine> out = new ArrayList<>();
    double after = currentWalletBalance;
    for (TransactionWithDetails row : newestFirst) {
      double before = walletBalanceBefore(row, walletId, after);
      out.add(new FlowHistoryLine(row, before, after));
      after = before;
    }
    return out;
  }

  public static List<FlowHistoryLine> forTotalMoney(
      List<TransactionWithDetails> newestFirst, double currentTotalBalance) {
    List<FlowHistoryLine> out = new ArrayList<>();
    double after = currentTotalBalance;
    for (TransactionWithDetails row : newestFirst) {
      double before = totalBalanceBefore(row, after);
      out.add(new FlowHistoryLine(row, before, after));
      after = before;
    }
    return out;
  }

  private static double walletBalanceBefore(
      TransactionWithDetails row, long walletId, double balanceAfter) {
    var t = row.transaction;
    if (t.isTransfer()) {
      Long toId = t.transferToSourceId;
      if (toId != null && toId == walletId) {
        return balanceAfter - t.amount;
      }
      if (t.sourceId == walletId) {
        return balanceAfter + t.amount;
      }
      return balanceAfter;
    }
    if (t.isIncome() && t.sourceId == walletId) {
      return balanceAfter - t.amount;
    }
    if (t.isExpense() && t.sourceId == walletId) {
      return balanceAfter + t.amount;
    }
    return balanceAfter;
  }

  private static double totalBalanceBefore(TransactionWithDetails row, double totalAfter) {
    var t = row.transaction;
    if (t.isTransfer()) {
      return totalAfter;
    }
    if (t.isIncome()) {
      return totalAfter - t.amount;
    }
    if (t.isExpense()) {
      return totalAfter + t.amount;
    }
    return totalAfter;
  }

  public static Map<Long, FlowHistoryLine> indexByTransactionId(List<FlowHistoryLine> lines) {
    Map<Long, FlowHistoryLine> map = new HashMap<>();
    if (lines == null) {
      return map;
    }
    for (FlowHistoryLine line : lines) {
      if (line.row != null && line.row.transaction != null) {
        map.put(line.row.transaction.id, line);
      }
    }
    return map;
  }
}