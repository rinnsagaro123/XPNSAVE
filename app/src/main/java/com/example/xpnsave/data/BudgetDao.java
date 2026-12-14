package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface BudgetDao {

  @Query("SELECT * FROM category_budgets")
  List<CategoryBudget> getAll();

  @Query("SELECT * FROM category_budgets WHERE categoryId = :categoryId LIMIT 1")
  CategoryBudget getByCategory(long categoryId);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  long upsert(CategoryBudget budget);

  @Update
  void update(CategoryBudget budget);

  @Delete
  void delete(CategoryBudget budget);
}
