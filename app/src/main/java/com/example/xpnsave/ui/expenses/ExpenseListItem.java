package com.example.xpnsave.ui.expenses;

import com.example.xpnsave.data.TransactionWithDetails;

public class ExpenseListItem {

  public static final int TYPE_HEADER = 0;
  public static final int TYPE_TRANSACTION = 1;

  public final int type;
  public final String headerLabel;
  public final TransactionWithDetails transaction;
  public final double balanceBefore;
  public final double balanceAfter;

  private ExpenseListItem(
      int type,
      String headerLabel,
      TransactionWithDetails transaction,
      double balanceBefore,
      double balanceAfter) {
    this.type = type;
    this.headerLabel = headerLabel;
    this.transaction = transaction;
    this.balanceBefore = balanceBefore;
    this.balanceAfter = balanceAfter;
  }

  public static ExpenseListItem header(String label) {
    return new ExpenseListItem(TYPE_HEADER, label, null, Double.NaN, Double.NaN);
  }

  public static ExpenseListItem transaction(TransactionWithDetails row) {
    return new ExpenseListItem(TYPE_TRANSACTION, null, row, Double.NaN, Double.NaN);
  }

  public static ExpenseListItem transaction(
      TransactionWithDetails row, double balanceBefore, double balanceAfter) {
    return new ExpenseListItem(TYPE_TRANSACTION, null, row, balanceBefore, balanceAfter);
  }

  public boolean hasBalanceTimeline() {
    return !Double.isNaN(balanceBefore) && !Double.isNaN(balanceAfter);
  }
}
