package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

@Dao
public interface SalarySettingsDao {

  @Query("SELECT * FROM salary_settings WHERE id = 1 LIMIT 1")
  SalarySettings get();

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void insert(SalarySettings settings);

  @Update
  void update(SalarySettings settings);
}
