package com.example.xpnsave.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Named bucket for planned spending (e.g. initial future vs next year), with its own budget. */
@Entity(tableName = "spend_plan_groups")
public class SpendPlanGroup {

  @PrimaryKey(autoGenerate = true)
  public long id;

  public String title;

  /** Spending cap / budget for this bucket; 0 if not set. */
  public double budgetAmount;

  public int sortOrder;

  public long createdAtMillis;

  public SpendPlanGroup() {}

  public SpendPlanGroup(String title, double budgetAmount, int sortOrder) {
    this.title = title;
    this.budgetAmount = budgetAmount;
    this.sortOrder = sortOrder;
    this.createdAtMillis = System.currentTimeMillis();
  }
}