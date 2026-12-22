package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface PlanCategoryFundDao {

  @Query("SELECT * FROM plan_category_funds ORDER BY sortOrder ASC, id ASC")
  List<PlanCategoryFund> getAll();

  @Query("SELECT * FROM plan_category_funds WHERE id = :id LIMIT 1")
  PlanCategoryFund getById(long id);

  @Query("SELECT * FROM plan_category_funds WHERE categoryId = :categoryId LIMIT 1")
  PlanCategoryFund getByCategoryId(long categoryId);

  @Query(
      "SELECT * FROM plan_category_funds WHERE folderId = :folderId ORDER BY sortOrder ASC, id ASC")
  List<PlanCategoryFund> getByFolder(long folderId);

  @Insert
  long insert(PlanCategoryFund fund);

  @Update
  void update(PlanCategoryFund fund);

  @Delete
  void delete(PlanCategoryFund fund);
}