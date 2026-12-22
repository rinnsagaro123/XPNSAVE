package com.example.xpnsave.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Plan tab: savings goal per category (amounts held per wallet are child rows). */
@Entity(
    tableName = "plan_category_funds",
    foreignKeys = {
      @ForeignKey(
          entity = Category.class,
          parentColumns = "id",
          childColumns = "categoryId",
          onDelete = ForeignKey.CASCADE),
      @ForeignKey(
          entity = PlanCategoryFolder.class,
          parentColumns = "id",
          childColumns = "folderId",
          onDelete = ForeignKey.CASCADE)
    },
    indices = {
      @Index(value = {"categoryId"}, unique = true),
      @Index(value = {"folderId"})
    })
public class PlanCategoryFund {

  @PrimaryKey(autoGenerate = true)
  public long id;

  public long categoryId;

  public long folderId;

  /** Optional target; 0 means track allocated amounts only. */
  public double targetAmount;

  public int sortOrder;

  public long createdAtMillis;

  public PlanCategoryFund() {}

  public PlanCategoryFund(long categoryId, long folderId, double targetAmount, int sortOrder) {
    this.categoryId = categoryId;
    this.folderId = folderId;
    this.targetAmount = targetAmount;
    this.sortOrder = sortOrder;
    this.createdAtMillis = System.currentTimeMillis();
  }
}