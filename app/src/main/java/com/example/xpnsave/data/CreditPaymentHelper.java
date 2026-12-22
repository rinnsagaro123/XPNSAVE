package com.example.xpnsave.data;

/** Applies expense payments to {@link CreditEntry} balances. */
public final class CreditPaymentHelper {

  private static final double EPSILON = 0.000_001;

  private CreditPaymentHelper() {}

  public static void applyPayment(CreditDao creditDao, long creditEntryId, double paymentAmount) {
    if (creditDao == null || creditEntryId <= 0 || paymentAmount <= 0) {
      return;
    }
    CreditEntry entry = creditDao.getById(creditEntryId);
    if (entry == null) {
      return;
    }
    entry.amountOwed = Math.max(0, entry.amountOwed - paymentAmount);
    if (entry.amountOwed <= EPSILON) {
      entry.amountOwed = 0;
      entry.paidAtMillis = System.currentTimeMillis();
    } else {
      entry.paidAtMillis = 0;
    }
    entry.updatedAtMillis = System.currentTimeMillis();
    creditDao.update(entry);
  }

  public static void reversePayment(CreditDao creditDao, long creditEntryId, double paymentAmount) {
    if (creditDao == null || creditEntryId <= 0 || paymentAmount <= 0) {
      return;
    }
    CreditEntry entry = creditDao.getById(creditEntryId);
    if (entry == null) {
      return;
    }
    entry.amountOwed += paymentAmount;
    if (entry.amountOwed > EPSILON) {
      entry.paidAtMillis = 0;
    }
    entry.updatedAtMillis = System.currentTimeMillis();
    creditDao.update(entry);
  }

  public static boolean isPaid(CreditEntry entry) {
    return entry != null && entry.paidAtMillis > 0 && entry.amountOwed <= EPSILON;
  }

  public static double originalAmount(CreditEntry entry) {
    if (entry == null) {
      return 0;
    }
    if (entry.originalAmount > EPSILON) {
      return entry.originalAmount;
    }
    return Math.max(entry.amountOwed, 0);
  }

  public static double paidSoFar(CreditEntry entry) {
    if (entry == null) {
      return 0;
    }
    return Math.max(0, originalAmount(entry) - Math.max(entry.amountOwed, 0));
  }
}