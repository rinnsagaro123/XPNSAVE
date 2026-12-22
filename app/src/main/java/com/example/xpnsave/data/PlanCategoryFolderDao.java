package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface PlanCategoryFolderDao {

  @Query("SELECT * FROM plan_category_folders ORDER BY sortOrder ASC, id ASC")
  List<PlanCategoryFolder> getAll();

  @Query("SELECT * FROM plan_category_folders WHERE id = :id LIMIT 1")
  PlanCategoryFolder getById(long id);

  @Insert
  long insert(PlanCategoryFolder folder);

  @Update
  void update(PlanCategoryFolder folder);

  @Delete
  void delete(PlanCategoryFolder folder);
}