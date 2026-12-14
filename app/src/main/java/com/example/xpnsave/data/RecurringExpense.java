package com.example.xpnsave.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "recurring_expenses",
    foreignKeys = {
      @ForeignKey(
          entity = Category.class,
          parentColumns = "id",
          childColumns = "categoryId",
          onDelete = ForeignKey.RESTRICT),
      @ForeignKey(
          entity = PaymentSource.class,
          parentColumns = "id",
          childColumns = "sourceId",
          onDelete = ForeignKey.RESTRICT)
    },
    indices = {@Index("categoryId"), @Index("sourceId")})
public class RecurringExpense {

  public static final String INTERVAL_WEEKLY = "WEEKLY";
  public static final String INTERVAL_BIWEEKLY = "BIWEEKLY";
  public static final String INTERVAL_MONTHLY = "MONTHLY";

  @PrimaryKey(autoGenerate = true)
  public long id;

  public String description;

  public double amount;

  public long categoryId;

  public long sourceId;

  /** WEEKLY or MONTHLY */
  public String intervalType;

  /** 1–28 when monthly; ignored when weekly */
  public int dayOfMonth;

  /** Calendar day-of-week 1–7 (Sunday=1) when weekly */
  public int dayOfWeek;

  public boolean active;

  public long lastPostedMillis;

  public RecurringExpense() {}

  public RecurringExpense(
      String description,
      double amount,
      long categoryId,
      long sourceId,
      String intervalType,
      int dayOfMonth,
      int dayOfWeek) {
    this.description = description;
    this.amount = amount;
    this.categoryId = categoryId;
    this.sourceId = sourceId;
    this.intervalType = intervalType;
    this.dayOfMonth = dayOfMonth;
    this.dayOfWeek = dayOfWeek;
    this.active = true;
    this.lastPostedMillis = 0;
  }
}
