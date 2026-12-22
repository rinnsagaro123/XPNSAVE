package com.example.xpnsave.data;

public class PlanCategoryFundWalletLine {
  public PlanCategoryFundWallet row;
  public PaymentSource wallet;
  /** From wallet budget line when linked; otherwise {@link PlanCategoryFundWallet#amount}. */
  public double displayAmount;

  public PlanCategoryFundWalletLine(PlanCategoryFundWallet row, PaymentSource wallet) {
    this.row = row;
    this.wallet = wallet;
    this.displayAmount = row != null ? row.amount : 0;
  }
}