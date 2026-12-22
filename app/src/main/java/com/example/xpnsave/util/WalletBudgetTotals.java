package com.example.xpnsave.util;

import com.example.xpnsave.data.WalletBudgetWithProgress;

import java.util.List;

public final class WalletBudgetTotals {

  public double planned;
  public double spent;
  public double remaining;
  public int lineCount;

  private WalletBudgetTotals() {}

  public static WalletBudgetTotals empty() {
    return new WalletBudgetTotals();
  }

  public static WalletBudgetTotals from(List<WalletBudgetWithProgress> rows) {
    WalletBudgetTotals t = new WalletBudgetTotals();
    if (rows == null || rows.isEmpty()) {
      return t;
    }
    for (WalletBudgetWithProgress row : rows) {
      t.lineCount++;
      double plan = row.budget != null ? row.budget.monthlyLimit : 0;
      t.planned += plan;
      t.spent += row.spentInPeriod;
    }
    t.remaining = t.planned - t.spent;
    return t;
  }

  public void add(WalletBudgetTotals other) {
    if (other == null) {
      return;
    }
    planned += other.planned;
    spent += other.spent;
    remaining += other.remaining;
    lineCount += other.lineCount;
  }
}