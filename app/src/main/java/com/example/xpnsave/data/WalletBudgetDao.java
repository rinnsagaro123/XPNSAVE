package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface WalletBudgetDao {

  @Query("SELECT * FROM wallet_category_budgets ORDER BY id ASC")
  List<WalletCategoryBudget> getAll();

  @Query("SELECT * FROM wallet_category_budgets WHERE sourceId = :sourceId ORDER BY id ASC")
  List<WalletCategoryBudget> getBySource(long sourceId);

  @Query("SELECT * FROM wallet_category_budgets WHERE groupId = :groupId ORDER BY id ASC")
  List<WalletCategoryBudget> getByGroup(long groupId);

  @Query("DELETE FROM wallet_category_budgets WHERE groupId = :groupId")
  void deleteByGroup(long groupId);

  @Query(
      "SELECT categoryId, SUM(monthlyLimit) AS total FROM wallet_category_budgets "
          + "GROUP BY categoryId")
  java.util.List<CategoryAmountSum> sumPlannedGroupedByCategory();

  @Query(
      "SELECT * FROM wallet_category_budgets WHERE categoryId = :categoryId ORDER BY sourceId ASC")
  List<WalletCategoryBudget> getByCategory(long categoryId);

  @Query(
      "SELECT * FROM wallet_category_budgets WHERE sourceId = :sourceId AND categoryId = :categoryId LIMIT 1")
  WalletCategoryBudget getBySourceAndCategory(long sourceId, long categoryId);

  @Insert
  long insert(WalletCategoryBudget budget);

  @Update
  void update(WalletCategoryBudget budget);

  @Delete
  void delete(WalletCategoryBudget budget);

  @Query("DELETE FROM wallet_category_budgets WHERE sourceId = :sourceId AND categoryId = :categoryId")
  void deleteBySourceAndCategory(long sourceId, long categoryId);
}