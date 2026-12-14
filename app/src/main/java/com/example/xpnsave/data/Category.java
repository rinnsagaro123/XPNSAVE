package com.example.xpnsave.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "categories")
public class Category {

  public static final String DEFAULT_COLOR_HEX = "#6B7280";

  @PrimaryKey(autoGenerate = true)
  public long id;

  public String name;

  public String colorHex;

  public Category() {}

  public Category(String name, String colorHex) {
    this.name = name;
    this.colorHex = colorHex;
  }
}
