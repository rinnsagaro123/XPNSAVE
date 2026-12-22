package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface SpendPlanGroupDao {

  @Query("SELECT * FROM spend_plan_groups ORDER BY sortOrder ASC, id ASC")
  List<SpendPlanGroup> getAll();

  @Query("SELECT * FROM spend_plan_groups WHERE id = :id LIMIT 1")
  SpendPlanGroup getById(long id);

  @Insert
  long insert(SpendPlanGroup group);

  @Update
  void update(SpendPlanGroup group);

  @Delete
  void delete(SpendPlanGroup group);
}