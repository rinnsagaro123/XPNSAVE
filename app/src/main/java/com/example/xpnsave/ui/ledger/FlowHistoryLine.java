package com.example.xpnsave.ui.ledger;

import com.example.xpnsave.data.TransactionWithDetails;

/** One history row with running balance before and after the transaction. */
public class FlowHistoryLine {

  public final TransactionWithDetails row;
  public final double balanceBefore;
  public final double balanceAfter;

  public FlowHistoryLine(
      TransactionWithDetails row, double balanceBefore, double balanceAfter) {
    this.row = row;
    this.balanceBefore = balanceBefore;
    this.balanceAfter = balanceAfter;
  }
}