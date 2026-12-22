package com.example.xpnsave.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Named budget container for one wallet (like Spend Plan group, scoped to a payment source). */
@Entity(
    tableName = "wallet_budget_groups",
    foreignKeys = {
      @ForeignKey(
          entity = PaymentSource.class,
          parentColumns = "id",
          childColumns = "sourceId",
          onDelete = ForeignKey.CASCADE)
    },
    indices = {@Index("sourceId")})
public class WalletBudgetGroup {

  @PrimaryKey(autoGenerate = true)
  public long id;

  public long sourceId;

  public String title;

  /** Optional cap for the whole container; 0 if not set. */
  public double budgetAmount;

  public int sortOrder;

  public long createdAtMillis;

  public WalletBudgetGroup() {}

  public WalletBudgetGroup(long sourceId, String title, double budgetAmount, int sortOrder) {
    this.sourceId = sourceId;
    this.title = title;
    this.budgetAmount = budgetAmount;
    this.sortOrder = sortOrder;
    this.createdAtMillis = System.currentTimeMillis();
  }
}