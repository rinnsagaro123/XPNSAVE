package com.example.xpnsave.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "wallet_category_budgets",
    foreignKeys = {
      @ForeignKey(
          entity = PaymentSource.class,
          parentColumns = "id",
          childColumns = "sourceId",
          onDelete = ForeignKey.CASCADE),
      @ForeignKey(
          entity = Category.class,
          parentColumns = "id",
          childColumns = "categoryId",
          onDelete = ForeignKey.CASCADE)
    },
    indices = {@Index(value = {"sourceId", "categoryId"}, unique = true)})
public class WalletCategoryBudget {

  @PrimaryKey(autoGenerate = true)
  public long id;

  public long sourceId;

  public long categoryId;

  public double monthlyLimit;

  public WalletCategoryBudget() {}

  public WalletCategoryBudget(long sourceId, long categoryId, double monthlyLimit) {
    this.sourceId = sourceId;
    this.categoryId = categoryId;
    this.monthlyLimit = monthlyLimit;
  }
}