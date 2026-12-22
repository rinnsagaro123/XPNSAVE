package com.example.xpnsave.data;

import java.util.ArrayList;
import java.util.List;

public class PlanCategoryFundSummary {

  public PlanCategoryFund fund;
  public Category category;
  public double allocated;
  public final List<PlanCategoryFundWalletLine> walletLines = new ArrayList<>();

  /** Per-wallet amounts from wallet budget lines (not manual plan rows). */
  public final List<WalletBudgetCategoryLine> walletBudgetLines = new ArrayList<>();

  public double stillNeed() {
    if (fund == null || fund.targetAmount <= 0.005) {
      return 0;
    }
    return Math.max(0, fund.targetAmount - allocated);
  }
}