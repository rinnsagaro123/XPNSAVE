package com.example.xpnsave.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Amount set aside in one wallet toward a {@link PlanCategoryFund}. */
@Entity(
    tableName = "plan_category_fund_wallets",
    foreignKeys = {
      @ForeignKey(
          entity = PlanCategoryFund.class,
          parentColumns = "id",
          childColumns = "fundId",
          onDelete = ForeignKey.CASCADE),
      @ForeignKey(
          entity = PaymentSource.class,
          parentColumns = "id",
          childColumns = "sourceId",
          onDelete = ForeignKey.CASCADE)
    },
    indices = {@Index(value = {"fundId", "sourceId"}, unique = true)})
public class PlanCategoryFundWallet {

  @PrimaryKey(autoGenerate = true)
  public long id;

  public long fundId;

  public long sourceId;

  public double amount;

  @NonNull
  @ColumnInfo(defaultValue = "''")
  public String note = "";

  public PlanCategoryFundWallet() {}

  public PlanCategoryFundWallet(long fundId, long sourceId, double amount, String note) {
    this.fundId = fundId;
    this.sourceId = sourceId;
    this.amount = amount;
    this.note = note != null ? note : "";
  }
}