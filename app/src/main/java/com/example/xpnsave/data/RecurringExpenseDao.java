package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface RecurringExpenseDao {

  @Query("SELECT * FROM recurring_expenses ORDER BY description ASC")
  List<RecurringExpense> getAll();

  @Query("SELECT * FROM recurring_expenses WHERE active = 1")
  List<RecurringExpense> getActive();

  @Insert
  long insert(RecurringExpense recurring);

  @Update
  void update(RecurringExpense recurring);

  @Delete
  void delete(RecurringExpense recurring);
}
