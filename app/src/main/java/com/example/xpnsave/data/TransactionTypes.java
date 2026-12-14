package com.example.xpnsave.data;

public final class TransactionTypes {

  public static final String EXPENSE = "EXPENSE";
  public static final String INCOME = "INCOME";
  /** Money moved between wallets; not counted as expense or income. */
  public static final String TRANSFER = "TRANSFER";

  private TransactionTypes() {}
}