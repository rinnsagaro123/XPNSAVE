package com.example.xpnsave.data;

import java.util.ArrayList;
import java.util.List;

/** Wallet budget amounts for one category, summed across wallets. */
public class CategoryWalletBudgetCompile {

  public Category category;
  public double totalAmount;
  public final List<WalletBudgetCategoryLine> walletLines = new ArrayList<>();
}