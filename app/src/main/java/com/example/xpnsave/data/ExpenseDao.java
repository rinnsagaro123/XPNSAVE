package com.example.xpnsave.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ExpenseDao {

  String ACTIVE = "archivedAtMillis = 0";

  @Transaction
  @Query("SELECT * FROM transactions WHERE " + ACTIVE + " ORDER BY timestampMillis DESC")
  List<TransactionWithDetails> getAllWithDetails();

  @Transaction
  @Query(
      "SELECT * FROM transactions WHERE "
          + ACTIVE
          + " ORDER BY timestampMillis DESC LIMIT :limit OFFSET :offset")
  List<TransactionWithDetails> getRecentWithDetails(int limit, int offset);

  @Query("SELECT COUNT(*) FROM transactions WHERE " + ACTIVE)
  int countActive();

  @Query(
      "SELECT COUNT(*) FROM transactions WHERE "
          + ACTIVE
          + " AND timestampMillis >= :startMillis AND timestampMillis < :endMillis")
  int countActiveBetween(long startMillis, long endMillis);

  @Transaction
  @Query(
      "SELECT * FROM transactions WHERE "
          + ACTIVE
          + " AND timestampMillis >= :startMillis AND timestampMillis < :endMillis "
          + "ORDER BY timestampMillis DESC LIMIT :limit OFFSET :offset")
  List<TransactionWithDetails> getRecentWithDetailsBetween(
      int limit, int offset, long startMillis, long endMillis);

  @Query("SELECT * FROM transactions ORDER BY id ASC")
  List<ExpenseTransaction> getAllForBackup();

  @Transaction
  @Query(
      "SELECT * FROM transactions WHERE transactionType = 'EXPENSE' AND "
          + ACTIVE
          + " ORDER BY timestampMillis DESC")
  List<TransactionWithDetails> getExpensesWithDetails();

  @Transaction
  @Query(
      "SELECT * FROM transactions WHERE transactionType = 'EXPENSE' AND "
          + ACTIVE
          + " AND categoryId = :categoryId ORDER BY timestampMillis DESC")
  List<TransactionWithDetails> getExpensesForCategoryWithDetails(long categoryId);

  @Transaction
  @Query(
      "SELECT * FROM transactions WHERE transactionType = 'EXPENSE' AND "
          + ACTIVE
          + " AND categoryId = :categoryId AND sourceId = :sourceId AND timestampMillis >= :startMillis AND timestampMillis < :endMillis ORDER BY timestampMillis DESC")
  List<TransactionWithDetails> getExpensesForCategoryWalletInRange(
      long categoryId, long sourceId, long startMillis, long endMillis);

  @Transaction
  @Query(
      "SELECT * FROM transactions WHERE transactionType = 'INCOME' AND "
          + ACTIVE
          + " ORDER BY timestampMillis DESC")
  List<TransactionWithDetails> getIncomeWithDetails();

  @Transaction
  @Query(
      "SELECT * FROM transactions WHERE transactionType = 'TRANSFER' AND "
          + ACTIVE
          + " ORDER BY timestampMillis DESC")
  List<TransactionWithDetails> getTransfersWithDetails();

  @Transaction
  @Query("SELECT * FROM transactions WHERE archivedAtMillis > 0 ORDER BY archivedAtMillis DESC")
  List<TransactionWithDetails> getArchivedWithDetails();

  @Transaction
  @Query(
      "SELECT * FROM transactions WHERE "
          + ACTIVE
          + " AND (sourceId = :sourceId OR transferToSourceId = :sourceId) ORDER BY timestampMillis DESC")
  List<TransactionWithDetails> getForWalletWithDetails(long sourceId);

  @Transaction
  @Query(
      "SELECT * FROM transactions WHERE "
          + ACTIVE
          + " AND (sourceId = :sourceId OR transferToSourceId = :sourceId) ORDER BY timestampMillis DESC LIMIT :limit OFFSET :offset")
  List<TransactionWithDetails> getForWalletWithDetailsPaged(long sourceId, int limit, int offset);

  @Query(
      "SELECT COUNT(*) FROM transactions WHERE "
          + ACTIVE
          + " AND (sourceId = :sourceId OR transferToSourceId = :sourceId)")
  int countForWallet(long sourceId);

  @Query(
      "SELECT COUNT(*) FROM transactions WHERE "
          + ACTIVE
          + " AND (sourceId = :sourceId OR transferToSourceId = :sourceId)"
          + " AND timestampMillis >= :startMillis AND timestampMillis < :endMillis")
  int countForWalletInRange(
      long sourceId, long startMillis, long endMillis);

  @Transaction
  @Query(
      "SELECT * FROM transactions WHERE "
          + ACTIVE
          + " AND (sourceId = :sourceId OR transferToSourceId = :sourceId)"
          + " AND timestampMillis >= :startMillis AND timestampMillis < :endMillis "
          + "ORDER BY timestampMillis DESC LIMIT :limit OFFSET :offset")
  List<TransactionWithDetails> getForWalletWithDetailsPagedInRange(
      long sourceId, int limit, int offset, long startMillis, long endMillis);

  @Transaction
  @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
  TransactionWithDetails getByIdWithDetails(long id);

  @Query("SELECT COUNT(*) FROM transactions WHERE archivedAtMillis > 0")
  int countArchived();

  @Query(
      "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType = 'EXPENSE' AND "
          + ACTIVE)
  double totalExpenses();

  @Query(
      "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType = 'INCOME' AND "
          + ACTIVE)
  double totalIncome();

  @Query(
      "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType = 'EXPENSE' AND "
          + ACTIVE
          + " AND timestampMillis >= :startMillis")
  double totalExpensesSince(long startMillis);

  @Query(
      "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType = 'INCOME' AND "
          + ACTIVE
          + " AND timestampMillis >= :startMillis")
  double totalIncomeSince(long startMillis);

  @Query(
      "SELECT COUNT(*) FROM transactions WHERE transactionType = 'EXPENSE' AND "
          + ACTIVE
          + " AND timestampMillis >= :startMillis")
  int countExpensesSince(long startMillis);

  @Query(
      "SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId AND transactionType = 'EXPENSE' AND "
          + ACTIVE)
  int countByCategory(long categoryId);

  @Query(
      "SELECT COUNT(*) FROM transactions WHERE "
          + ACTIVE
          + " AND (sourceId = :sourceId OR transferToSourceId = :sourceId)")
  int countBySource(long sourceId);

  @Insert
  long insert(ExpenseTransaction transaction);

  @Update
  void update(ExpenseTransaction transaction);

  @Delete
  void delete(ExpenseTransaction transaction);

  @Query(
      "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE categoryId = :categoryId AND transactionType = 'EXPENSE' AND "
          + ACTIVE
          + " AND timestampMillis >= :startMillis")
  double sumByCategorySince(long categoryId, long startMillis);

  @Query(
      "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE categoryId = :categoryId AND transactionType = 'EXPENSE' AND "
          + ACTIVE
          + " AND timestampMillis >= :startMillis AND timestampMillis < :endMillis")
  double sumByCategoryBetween(long categoryId, long startMillis, long endMillis);

  @Transaction
  @Query(
      "SELECT * FROM transactions WHERE transactionType = 'EXPENSE' AND "
          + ACTIVE
          + " AND categoryId = :categoryId AND timestampMillis >= :startMillis AND timestampMillis < :endMillis ORDER BY timestampMillis DESC")
  List<TransactionWithDetails> getExpensesForCategoryInRange(
      long categoryId, long startMillis, long endMillis);

  @Query(
      "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType = 'EXPENSE' AND "
          + ACTIVE
          + " AND timestampMillis >= :startMillis AND timestampMillis < :endMillis")
  double sumExpensesBetween(long startMillis, long endMillis);

  @Query(
      "SELECT COUNT(*) FROM transactions WHERE transactionType = 'EXPENSE' AND "
          + ACTIVE
          + " AND timestampMillis >= :startMillis AND timestampMillis < :endMillis")
  int countExpensesBetween(long startMillis, long endMillis);

  @Query(
      "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType = 'INCOME' AND "
          + ACTIVE
          + " AND timestampMillis >= :startMillis AND timestampMillis < :endMillis")
  double sumIncomeBetween(long startMillis, long endMillis);

  @Query(
      "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType = 'EXPENSE' AND "
          + ACTIVE
          + " AND sourceId = :sourceId AND categoryId = :categoryId AND timestampMillis >= :startMillis AND timestampMillis < :endMillis")
  double sumExpensesBySourceCategoryBetween(
      long sourceId, long categoryId, long startMillis, long endMillis);

  @Query(
      "SELECT categoryId, COALESCE(SUM(amount), 0) AS total FROM transactions "
          + "WHERE transactionType = 'EXPENSE' AND "
          + ACTIVE
          + " AND categoryId IS NOT NULL "
          + "AND timestampMillis >= :startMillis AND timestampMillis < :endMillis "
          + "GROUP BY categoryId")
  java.util.List<CategoryAmountSum> sumExpensesGroupedByCategoryBetween(
      long startMillis, long endMillis);
}