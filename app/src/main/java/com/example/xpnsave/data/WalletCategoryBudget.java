package com.example.xpnsave.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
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
          entity = WalletBudgetGroup.class,
          parentColumns = "id",
          childColumns = "groupId",
          onDelete = ForeignKey.CASCADE),
      @ForeignKey(
          entity = Category.class,
          parentColumns = "id",
          childColumns = "categoryId",
          onDelete = ForeignKey.CASCADE)
    },
    indices = {
      @Index(value = {"sourceId", "categoryId"}, unique = true),
      @Index("groupId")
    })
public class WalletCategoryBudget {

  @PrimaryKey(autoGenerate = true)
  public long id;

  public long sourceId;

  public long groupId;

  public long categoryId;

  public double monthlyLimit;

  /** Optional note for this wallet budget line (shown on wallet detail). */
  @NonNull
  @ColumnInfo(defaultValue = "''")
  public String description = "";

  public WalletCategoryBudget() {}

  public WalletCategoryBudget(long sourceId, long groupId, long categoryId, double monthlyLimit) {
    this.sourceId = sourceId;
    this.groupId = groupId;
    this.categoryId = categoryId;
    this.monthlyLimit = monthlyLimit;
    this.description = "";
  }
}