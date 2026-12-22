package com.example.xpnsave.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** A debt entry: amount owed and who or where (creditor). */
@Entity(tableName = "credit_entries")
public class CreditEntry {

  @PrimaryKey(autoGenerate = true)
  public long id;

  /** Person, bank, store, etc. */
  public String creditorName;

  public double amountOwed;

  /** Starting balance when the debt was added (for remaining vs paid). */
  public double originalAmount;

  public String note;

  public long updatedAtMillis;

  /** Date used for lists and period filters (defaults to create time). */
  public long dateMillis;

  /** Set when {@link #amountOwed} reaches zero from linked expense payments. */
  public long paidAtMillis;

  public CreditEntry() {
    this.note = "";
  }

  public CreditEntry(String creditorName, double amountOwed) {
    this.creditorName = creditorName;
    this.amountOwed = amountOwed;
    this.originalAmount = amountOwed;
    this.note = "";
    long now = System.currentTimeMillis();
    this.updatedAtMillis = now;
    this.dateMillis = now;
  }
}