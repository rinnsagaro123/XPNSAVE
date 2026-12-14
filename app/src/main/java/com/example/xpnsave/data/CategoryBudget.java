package com.example.xpnsave.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "category_budgets",
    foreignKeys =
        @ForeignKey(
            entity = Category.class,
            parentColumns = "id",
            childColumns = "categoryId",
            onDelete = ForeignKey.CASCADE),
    indices = {@Index(value = "categoryId", unique = true)})
public class CategoryBudget {

  @PrimaryKey(autoGenerate = true)
  public long id;

  public long categoryId;

  public double monthlyLimit;

  public CategoryBudget() {}

  public CategoryBudget(long categoryId, double monthlyLimit) {
    this.categoryId = categoryId;
    this.monthlyLimit = monthlyLimit;
  }
}
