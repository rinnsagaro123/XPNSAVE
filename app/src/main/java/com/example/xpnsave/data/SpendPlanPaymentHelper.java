package com.example.xpnsave.data;

/** Applies expense amounts to spend plan item paid totals. */
public final class SpendPlanPaymentHelper {

  private static final double EPSILON = 0.000_001;

  private SpendPlanPaymentHelper() {}

  public static void applyPayment(SpendPlanDao dao, long itemId, double amount) {
    if (amount <= 0) {
      return;
    }
    SpendPlanItem item = dao.getById(itemId);
    if (item == null) {
      return;
    }
    item.paidAmount += amount;
    if (item.hasPlannedAmount() && item.paidAmount >= item.estimatedAmount - EPSILON) {
      item.paidAmount = item.estimatedAmount;
      item.done = true;
    } else {
      item.done = item.isFullyBought();
    }
    item.updatedAtMillis = System.currentTimeMillis();
    dao.update(item);
  }

  public static void reversePayment(SpendPlanDao dao, long itemId, double amount) {
    if (amount <= 0) {
      return;
    }
    SpendPlanItem item = dao.getById(itemId);
    if (item == null) {
      return;
    }
    item.paidAmount = Math.max(0, item.paidAmount - amount);
    item.done = item.isFullyBought();
    item.updatedAtMillis = System.currentTimeMillis();
    dao.update(item);
  }
}