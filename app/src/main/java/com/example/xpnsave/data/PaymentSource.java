package com.example.xpnsave.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "payment_sources")
public class PaymentSource {

  @PrimaryKey(autoGenerate = true)
  public long id;

  public String name;

  /** Current balance for this wallet / account. */
  public double balance;

  /** Amount the user entered when the wallet was created (shown in wallet history). */
  public double openingBalance;

  public PaymentSource() {}

  public PaymentSource(String name, double balance) {
    this.name = name;
    this.balance = balance;
    this.openingBalance = balance;
  }
}
