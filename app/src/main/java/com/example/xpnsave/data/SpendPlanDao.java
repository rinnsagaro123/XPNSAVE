package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface SpendPlanDao {

  @Query(
      "SELECT * FROM spend_plan_items ORDER BY done ASC, updatedAtMillis DESC, id DESC")
  List<SpendPlanItem> getAll();

  @Query(
      "SELECT * FROM spend_plan_items WHERE groupId = :groupId "
          + "ORDER BY done ASC, updatedAtMillis DESC, id DESC")
  List<SpendPlanItem> getByGroup(long groupId);

  @Query("DELETE FROM spend_plan_items WHERE groupId = :groupId")
  void deleteByGroup(long groupId);

  @Query("SELECT * FROM spend_plan_items WHERE id = :id LIMIT 1")
  SpendPlanItem getById(long id);

  @Query("SELECT COALESCE(SUM(estimatedAmount), 0) FROM spend_plan_items WHERE done = 0")
  double totalEstimatedOpen();

  @Insert
  long insert(SpendPlanItem item);

  @Update
  void update(SpendPlanItem item);

  @Delete
  void delete(SpendPlanItem item);
}