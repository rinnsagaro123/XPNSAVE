package com.example.xpnsave.data;

public class WalletBudgetCategoryLine {
  public WalletCategoryBudget budget;
  public PaymentSource wallet;

  public WalletBudgetCategoryLine(WalletCategoryBudget budget, PaymentSource wallet) {
    this.budget = budget;
    this.wallet = wallet;
  }
}