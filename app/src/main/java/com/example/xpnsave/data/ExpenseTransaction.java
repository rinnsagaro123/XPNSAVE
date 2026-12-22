package com.example.xpnsave.data;



import androidx.annotation.Nullable;

import androidx.room.Entity;

import androidx.room.ForeignKey;

import androidx.room.Index;

import androidx.room.PrimaryKey;



@Entity(

    tableName = "transactions",

    foreignKeys = {

      @ForeignKey(

          entity = Category.class,

          parentColumns = "id",

          childColumns = "categoryId",

          onDelete = ForeignKey.RESTRICT),

      @ForeignKey(

          entity = PaymentSource.class,

          parentColumns = "id",

          childColumns = "sourceId",

          onDelete = ForeignKey.RESTRICT)

    },

    indices = {
      @Index("categoryId"),
      @Index("sourceId"),
      @Index("transactionType"),
      @Index("transferToSourceId"),
      @Index("archivedAtMillis"),
      @Index("creditEntryId"),
      @Index("spendPlanItemId")
    })

public class ExpenseTransaction {



  @PrimaryKey(autoGenerate = true)

  public long id;



  public String description;



  public double amount;



  @Nullable public Long categoryId;



  public long sourceId;



  public long timestampMillis;



  public String transactionType = TransactionTypes.EXPENSE;

  /** Destination wallet when {@link #transactionType} is {@link TransactionTypes#TRANSFER}. */
  @Nullable public Long transferToSourceId;

  /** When greater than 0, row is hidden from active lists but kept in Archive. */
  public long archivedAtMillis = 0;

  /** When set, this expense payment reduces the linked {@link CreditEntry}. */
  @Nullable public Long creditEntryId;

  /** When set, this expense counts toward the linked {@link SpendPlanItem} paid amount. */
  @Nullable public Long spendPlanItemId;

  public ExpenseTransaction() {}



  public ExpenseTransaction(

      String description,

      double amount,

      long categoryId,

      long sourceId,

      long timestampMillis) {

    this.description = description;

    this.amount = amount;

    this.categoryId = categoryId;

    this.sourceId = sourceId;

    this.timestampMillis = timestampMillis;

    this.transactionType = TransactionTypes.EXPENSE;

  }



  public boolean isIncome() {
    return TransactionTypes.INCOME.equals(transactionType);
  }

  public boolean isExpense() {
    return TransactionTypes.EXPENSE.equals(transactionType);
  }

  public boolean isTransfer() {
    return TransactionTypes.TRANSFER.equals(transactionType);
  }

  public boolean isArchived() {
    return archivedAtMillis > 0;
  }
}
