package com.example.xpnsave.util;

import com.example.xpnsave.data.SpendPlanItem;

import java.util.List;

public final class SpendPlanTotals {

  public double planned;
  public double paid;
  public double remaining;
  public int open;
  public int bought;

  public void add(SpendPlanTotals other) {
    if (other == null) {
      return;
    }
    planned += other.planned;
    paid += other.paid;
    remaining += other.remaining;
    open += other.open;
    bought += other.bought;
  }

  private SpendPlanTotals() {}

  public static SpendPlanTotals empty() {
    return new SpendPlanTotals();
  }

  public static SpendPlanTotals from(List<SpendPlanItem> items) {
    SpendPlanTotals t = new SpendPlanTotals();
    if (items == null || items.isEmpty()) {
      return t;
    }
    for (SpendPlanItem item : items) {
      if (item.isFullyBought()) {
        t.bought++;
      } else {
        t.open++;
      }
      if (!item.hasPlannedAmount()) {
        continue;
      }
      t.planned += item.estimatedAmount;
      t.paid += item.paidAmount;
      t.remaining += item.remainingAmount();
    }
    return t;
  }
}