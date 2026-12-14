package com.example.xpnsave.data;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "salary_settings",
    indices = {@Index("sourceId")})
public class SalarySettings {

  public static final String INTERVAL_MONTHLY = "MONTHLY";
  public static final String INTERVAL_BIWEEKLY = "BIWEEKLY";

  public static final long SINGLETON_ID = 1;

  @PrimaryKey
  public long id = SINGLETON_ID;

  public boolean active;

  public double amount;

  /** Wallet that receives salary; 0 = unset */
  public long sourceId;

  /** MONTHLY or BIWEEKLY */
  public String intervalType;

  /** 1–28 when monthly */
  public int dayOfMonth;

  /** Midnight millis of first bi-weekly payday (when interval is bi-weekly) */
  public long biweeklyAnchorMillis;

  /** When true, recurring expenses run when salary is deposited (same cycle). */
  public boolean deductRecurringOnSalary;

  public long lastPostedMillis;

  public SalarySettings() {
    this.active = false;
    this.amount = 0;
    this.sourceId = 0;
    this.intervalType = INTERVAL_MONTHLY;
    this.dayOfMonth = 15;
    this.biweeklyAnchorMillis = 0;
    this.deductRecurringOnSalary = true;
    this.lastPostedMillis = 0;
  }
}
