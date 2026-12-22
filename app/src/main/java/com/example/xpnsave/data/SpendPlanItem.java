package com.example.xpnsave.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Memo / checklist for planned future spending (not a logged expense until you add one). */
@Entity(tableName = "spend_plan_items")
public class SpendPlanItem {

  @PrimaryKey(autoGenerate = true)
  public long id;

  public long groupId;

  public String title;

  /** Optional estimate; 0 if unknown. */
  public double estimatedAmount;

  /** Amount logged as already spent toward this plan item. */
  public double paidAmount;

  public String note;

  public boolean done;

  public long createdAtMillis;

  public long updatedAtMillis;

  public SpendPlanItem() {
    this.note = "";
    this.paidAmount = 0;
  }

  public SpendPlanItem(long groupId, String title, double estimatedAmount, String note) {
    this.groupId = groupId;
    this.title = title;
    this.estimatedAmount = estimatedAmount;
    this.note = note != null ? note : "";
    long now = System.currentTimeMillis();
    this.createdAtMillis = now;
    this.updatedAtMillis = now;
    this.done = false;
    this.paidAmount = 0;
  }

  public boolean hasPlannedAmount() {
    return estimatedAmount > 0.005;
  }

  public double remainingAmount() {
    if (!hasPlannedAmount()) {
      return 0;
    }
    return Math.max(0, estimatedAmount - paidAmount);
  }

  public boolean isFullyBought() {
    if (hasPlannedAmount()) {
      return paidAmount >= estimatedAmount - 0.005;
    }
    return done;
  }
}