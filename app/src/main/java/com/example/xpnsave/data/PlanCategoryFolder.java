package com.example.xpnsave.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Groups chosen plan categories; folder total = sum of wallet budget amounts in those categories. */
@Entity(tableName = "plan_category_folders")
public class PlanCategoryFolder {

  @PrimaryKey(autoGenerate = true)
  public long id;

  public String title;

  public int sortOrder;

  public long createdAtMillis;

  public PlanCategoryFolder() {}

  public PlanCategoryFolder(String title, int sortOrder) {
    this.title = title;
    this.sortOrder = sortOrder;
    this.createdAtMillis = System.currentTimeMillis();
  }
}