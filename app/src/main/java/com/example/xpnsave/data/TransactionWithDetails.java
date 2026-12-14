package com.example.xpnsave.data;

import androidx.room.Embedded;
import androidx.room.Relation;

public class TransactionWithDetails {

  @Embedded public ExpenseTransaction transaction;

  @Relation(parentColumn = "categoryId", entityColumn = "id")
  public Category category;

  @Relation(parentColumn = "sourceId", entityColumn = "id")
  public PaymentSource paymentSource;
}
