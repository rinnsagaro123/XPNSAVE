package com.example.xpnsave.data;

/** Wallet budgets + spending for one category in a period. */
public class CategoryMoneySummary {

  public Category category;
  /** Sum of wallet budget limits for this category (all wallets). */
  public double walletPlanned;
  /** Profile monthly budget limit, if set. */
  public double profilePlanned;
  /** Expenses in the selected period (all wallets). */
  public double spent;

  public double plannedTotal() {
    if (walletPlanned > 0.005) {
      return walletPlanned;
    }
    if (profilePlanned > 0.005) {
      return profilePlanned;
    }
    return 0;
  }

  public double left() {
    double plan = plannedTotal();
    if (plan <= 0.005) {
      return 0;
    }
    return plan - spent;
  }

  public boolean isEmpty() {
    return plannedTotal() <= 0.005 && spent <= 0.005;
  }
}