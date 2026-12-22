package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface PlanCategoryFundWalletDao {

  @Query("SELECT * FROM plan_category_fund_wallets WHERE fundId = :fundId ORDER BY id ASC")
  List<PlanCategoryFundWallet> getByFund(long fundId);

  @Query(
      "SELECT * FROM plan_category_fund_wallets WHERE fundId = :fundId AND sourceId = :sourceId LIMIT 1")
  PlanCategoryFundWallet getByFundAndSource(long fundId, long sourceId);

  @Insert
  long insert(PlanCategoryFundWallet row);

  @Update
  void update(PlanCategoryFundWallet row);

  @Delete
  void delete(PlanCategoryFundWallet row);

  @Query("DELETE FROM plan_category_fund_wallets WHERE fundId = :fundId")
  void deleteByFund(long fundId);

  @Query("SELECT * FROM plan_category_fund_wallets ORDER BY fundId ASC, id ASC")
  List<PlanCategoryFundWallet> getAllForBackup();
}