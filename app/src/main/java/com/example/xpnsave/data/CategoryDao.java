package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface CategoryDao {

  @Query("SELECT * FROM categories ORDER BY name ASC")
  List<Category> getAll();

  @Query("SELECT COUNT(*) FROM categories")
  int count();

  @Insert
  long insert(Category category);

  @Update
  void update(Category category);

  @Delete
  void delete(Category category);
}
