package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface CreditDao {

  @Query(
      "SELECT * FROM credit_entries ORDER BY "
          + "CASE WHEN paidAtMillis > 0 AND amountOwed <= 0 THEN 1 ELSE 0 END, "
          + "dateMillis DESC, id DESC")
  List<CreditEntry> getAll();

  @Query(
      "SELECT * FROM credit_entries WHERE amountOwed > 0 "
          + "ORDER BY creditorName COLLATE NOCASE ASC")
  List<CreditEntry> getOpenCredits();

  @Query("SELECT COALESCE(SUM(amountOwed), 0) FROM credit_entries")
  double totalOwed();

  @Query("SELECT * FROM credit_entries WHERE id = :id LIMIT 1")
  CreditEntry getById(long id);

  @Insert
  long insert(CreditEntry entry);

  @Update
  void update(CreditEntry entry);

  @Delete
  void delete(CreditEntry entry);
}