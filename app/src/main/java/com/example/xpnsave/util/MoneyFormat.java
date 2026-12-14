package com.example.xpnsave.util;

import java.text.NumberFormat;
import java.util.Locale;

public final class MoneyFormat {

  private static final NumberFormat PHP = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));

  public static final String HIDDEN = "******";

  private MoneyFormat() {}

  public static String format(double amount) {
    return PHP.format(amount);
  }

  public static String format(double amount, boolean visible) {
    return visible ? format(amount) : HIDDEN;
  }
}
