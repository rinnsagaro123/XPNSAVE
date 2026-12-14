package com.example.xpnsave.data;

public class BudgetWithProgress {

  public CategoryBudget budget;
  public Category category;
  public double spentThisMonth;

  public double progressFraction() {
    if (budget == null || budget.monthlyLimit <= 0) {
      return 0;
    }
    return Math.min(1.0, spentThisMonth / budget.monthlyLimit);
  }
}
