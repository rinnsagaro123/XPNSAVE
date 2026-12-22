package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface WalletBudgetGroupDao {

  @Query("SELECT * FROM wallet_budget_groups ORDER BY sourceId ASC, sortOrder ASC, id ASC")
  List<WalletBudgetGroup> getAll();

  @Query(
      "SELECT * FROM wallet_budget_groups WHERE sourceId = :sourceId "
          + "ORDER BY sortOrder ASC, id ASC")
  List<WalletBudgetGroup> getBySource(long sourceId);

  @Query("SELECT * FROM wallet_budget_groups WHERE id = :id LIMIT 1")
  WalletBudgetGroup getById(long id);

  @Insert
  long insert(WalletBudgetGroup group);

  @Update
  void update(WalletBudgetGroup group);

  @Delete
  void delete(WalletBudgetGroup group);
}