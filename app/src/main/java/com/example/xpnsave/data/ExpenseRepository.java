package com.example.xpnsave.data;

import androidx.annotation.Nullable;

import com.example.xpnsave.util.PayScheduleHelper;



import java.util.ArrayList;

import java.util.Calendar;

import java.util.Collections;

import java.util.HashMap;

import java.util.List;

import java.util.Map;



public class ExpenseRepository {



  private final AppDatabase database;



  public ExpenseRepository(AppDatabase database) {

    this.database = database;

  }



  /** No default wallets or categories — users add their own (onboarding or Profile/Wallet). */

  public void seedDefaultsIfNeeded() {

    // Intentionally empty

  }



  public void removeCategoryBudget(long categoryId) {

    CategoryBudget existing = database.budgetDao().getByCategory(categoryId);

    if (existing != null) {

      database.budgetDao().delete(existing);

    }

  }



  public List<Category> getCategories() {

    return database.categoryDao().getAll();

  }



  public long addCategory(String name, String colorHex) {

    return database.categoryDao().insert(new Category(name, colorHex));

  }

  /** Match existing category by name (ignore case) or create a new one. */
  public long resolveOrCreateCategoryId(String name) {
    if (name == null) {
      return -1;
    }
    String trimmed = name.trim();
    if (trimmed.isEmpty()) {
      return -1;
    }
    for (Category category : database.categoryDao().getAll()) {
      if (category.name.equalsIgnoreCase(trimmed)) {
        return category.id;
      }
    }
    return addCategory(trimmed, Category.DEFAULT_COLOR_HEX);
  }

  public boolean isCategoryNameTaken(String name, long excludeCategoryId) {
    if (name == null) {
      return false;
    }
    String trimmed = name.trim();
    for (Category category : database.categoryDao().getAll()) {
      if (category.id != excludeCategoryId && category.name.equalsIgnoreCase(trimmed)) {
        return true;
      }
    }
    return false;
  }



  public void updateCategory(Category category) {

    database.categoryDao().update(category);

  }



  public boolean deleteCategory(Category category) {

    if (database.expenseDao().countByCategory(category.id) > 0) {

      return false;

    }

    database.categoryDao().delete(category);

    return true;

  }



  public List<PaymentSource> getPaymentSources() {

    return database.paymentSourceDao().getAll();

  }



  public long addPaymentSource(String name, double balance) {
    PaymentSource source = new PaymentSource(name, balance);
    source.openingBalance = Math.max(0, balance);
    return database.runInTransaction(
        () -> {
          long id = database.paymentSourceDao().insert(source);
          if (balance > 0) {
            insertIncomeLedgerOnly(
                id, balance, OPENING_BALANCE_DESCRIPTION, System.currentTimeMillis());
          }
          return id;
        });
  }

  /** Income row for history only — wallet balance already includes this amount. */
  public void insertIncomeLedgerOnly(
      long sourceId, double amount, String description, long timestampMillis) {
    if (amount <= 0) {
      return;
    }
    ExpenseTransaction tx = new ExpenseTransaction();
    tx.description = description;
    tx.amount = amount;
    tx.categoryId = null;
    tx.sourceId = sourceId;
    tx.timestampMillis = timestampMillis;
    tx.transactionType = TransactionTypes.INCOME;
    database.expenseDao().insert(tx);
  }

  public static final String OPENING_BALANCE_DESCRIPTION = "Opening balance";



  public void updatePaymentSource(PaymentSource source) {

    database.paymentSourceDao().update(source);

  }



  /**

   * Records money received and updates the wallet balance. Prefer this over silent {@link

   * #addFunds(long, double)}.

   */

  public void addTransfer(
      String description,
      double amount,
      long fromSourceId,
      long toSourceId,
      long timestampMillis) {
    if (fromSourceId == toSourceId || amount <= 0) {
      return;
    }
    database.runInTransaction(
        () -> {
          PaymentSource from = database.paymentSourceDao().getById(fromSourceId);
          PaymentSource to = database.paymentSourceDao().getById(toSourceId);
          if (from == null || to == null) {
            return;
          }
          from.balance -= amount;
          to.balance += amount;
          database.paymentSourceDao().update(from);
          database.paymentSourceDao().update(to);

          ExpenseTransaction tx = new ExpenseTransaction();
          tx.description =
              description != null && !description.isEmpty() ? description : "Transfer";
          tx.amount = amount;
          tx.categoryId = null;
          tx.sourceId = fromSourceId;
          tx.transferToSourceId = toSourceId;
          tx.timestampMillis = timestampMillis;
          tx.transactionType = TransactionTypes.TRANSFER;
          database.expenseDao().insert(tx);
        });
  }

  public void addIncome(

      String description, double amount, long sourceId, long timestampMillis) {

    PaymentSource source = database.paymentSourceDao().getById(sourceId);

    if (source == null || amount <= 0) {

      return;

    }

    source.balance += amount;

    database.paymentSourceDao().update(source);

    ExpenseTransaction tx = new ExpenseTransaction();

    tx.description = description;

    tx.amount = amount;

    tx.categoryId = null;

    tx.sourceId = sourceId;

    tx.timestampMillis = timestampMillis;

    tx.transactionType = TransactionTypes.INCOME;

    database.expenseDao().insert(tx);

  }



  /** @deprecated Use {@link #addIncome(String, double, long, long)} so it appears on the dashboard. */

  public void addFunds(long sourceId, double amount) {

    addIncome("Funds added", amount, sourceId, System.currentTimeMillis());

  }



  public boolean deletePaymentSource(PaymentSource source) {

    if (database.expenseDao().countBySource(source.id) > 0) {

      return false;

    }

    database.paymentSourceDao().delete(source);

    return true;

  }



  public List<TransactionWithDetails> getExpenseTransactions() {

    return database.expenseDao().getExpensesWithDetails();

  }



  public List<TransactionWithDetails> getIncomeTransactions() {

    return database.expenseDao().getIncomeWithDetails();

  }

  public List<TransactionWithDetails> getTransferTransactions() {
    return database.expenseDao().getTransfersWithDetails();
  }

  public List<TransactionWithDetails> getExpensesForCategory(long categoryId) {
    return database.expenseDao().getExpensesForCategoryWithDetails(categoryId);
  }

  public List<TransactionWithDetails> getExpensesForCategoryWalletInRange(
      long categoryId, long sourceId, long startMillis, long endMillis) {
    List<TransactionWithDetails> rows =
        database
            .expenseDao()
            .getExpensesForCategoryWalletInRange(categoryId, sourceId, startMillis, endMillis);
    return filterExpensesInRange(rows, startMillis, endMillis);
  }

  public List<TransactionWithDetails> getExpensesForCategoryInRange(
      long categoryId, long startMillis, long endMillis) {
    List<TransactionWithDetails> rows =
        database.expenseDao().getExpensesForCategoryInRange(categoryId, startMillis, endMillis);
    return filterExpensesInRange(rows, startMillis, endMillis);
  }

  private static List<TransactionWithDetails> filterExpensesInRange(
      List<TransactionWithDetails> rows, long startInclusive, long endExclusive) {
    List<TransactionWithDetails> filtered = new ArrayList<>();
    for (TransactionWithDetails row : rows) {
      if (row == null || row.transaction == null) {
        continue;
      }
      long when = row.transaction.timestampMillis;
      if (when >= startInclusive && when < endExclusive) {
        filtered.add(row);
      }
    }
    return filtered;
  }

  /** Newest-first, all active types (expense, income, transfer). */
  public List<TransactionWithDetails> getRecentFlowLog(int limit, int offset) {
    return database.expenseDao().getRecentWithDetails(limit, offset);
  }

  public List<TransactionWithDetails> getFlowLogInRange(
      int limit, int offset, long startMillis, long endMillis) {
    return database
        .expenseDao()
        .getRecentWithDetailsBetween(limit, offset, startMillis, endMillis);
  }

  public int countActiveTransactions() {
    return database.expenseDao().countActive();
  }

  public int countActiveTransactionsInRange(long startMillis, long endMillis) {
    return database.expenseDao().countActiveBetween(startMillis, endMillis);
  }

  public List<TransactionWithDetails> getWalletHistory(long sourceId) {
    return database.expenseDao().getForWalletWithDetails(sourceId);
  }

  public List<TransactionWithDetails> getWalletHistory(long sourceId, int limit, int offset) {
    return database.expenseDao().getForWalletWithDetailsPaged(sourceId, limit, offset);
  }

  public int countWalletHistory(long sourceId) {
    return database.expenseDao().countForWallet(sourceId);
  }

  public List<TransactionWithDetails> getWalletHistoryInRange(
      long sourceId, int limit, int offset, long startMillis, long endMillis) {
    return database
        .expenseDao()
        .getForWalletWithDetailsPagedInRange(sourceId, limit, offset, startMillis, endMillis);
  }

  public int countWalletHistoryInRange(long sourceId, long startMillis, long endMillis) {
    return database.expenseDao().countForWalletInRange(sourceId, startMillis, endMillis);
  }

  /** Ensures an opening-balance income row exists when {@link PaymentSource#openingBalance} is set. */
  public void ensureOpeningBalanceInHistory(long sourceId) {
    PaymentSource source = database.paymentSourceDao().getById(sourceId);
    if (source == null || source.openingBalance <= 0) {
      return;
    }
    for (TransactionWithDetails row : getWalletHistory(sourceId)) {
      if (row.transaction.isIncome()
          && OPENING_BALANCE_DESCRIPTION.equals(row.transaction.description)) {
        return;
      }
    }
    insertIncomeLedgerOnly(
        sourceId, source.openingBalance, OPENING_BALANCE_DESCRIPTION, 1L);
  }

  public void recordOpeningBalance(long sourceId, double amount) {
    if (amount <= 0) {
      return;
    }
    database.runInTransaction(
        () -> {
          PaymentSource source = database.paymentSourceDao().getById(sourceId);
          if (source == null) {
            return;
          }
          source.openingBalance = amount;
          database.paymentSourceDao().update(source);
          for (TransactionWithDetails row : getWalletHistory(sourceId)) {
            if (row.transaction.isIncome()
                && OPENING_BALANCE_DESCRIPTION.equals(row.transaction.description)) {
              return;
            }
          }
          insertIncomeLedgerOnly(sourceId, amount, OPENING_BALANCE_DESCRIPTION, 1L);
        });
  }



  /** All types; use {@link #getExpenseTransactions()} or {@link #getIncomeTransactions()} in UI. */

  public List<TransactionWithDetails> getTransactions() {

    return database.expenseDao().getAllWithDetails();

  }



  public void addExpense(

      String description, double amount, long categoryId, long sourceId, long timestampMillis) {

    addExpense(description, amount, categoryId, sourceId, timestampMillis, null, null);

  }

  public void addExpense(
      String description,
      double amount,
      long categoryId,
      long sourceId,
      long timestampMillis,
      @Nullable Long creditEntryId) {
    addExpense(
        description, amount, categoryId, sourceId, timestampMillis, creditEntryId, null);
  }

  public void addExpense(
      String description,
      double amount,
      long categoryId,
      long sourceId,
      long timestampMillis,
      @Nullable Long creditEntryId,
      @Nullable Long spendPlanItemId) {

    if (amount <= 0) {
      return;
    }
    database.runInTransaction(
        () -> {
          PaymentSource source = database.paymentSourceDao().getById(sourceId);
          if (source == null) {
            return;
          }
          source.balance -= amount;
          database.paymentSourceDao().update(source);

          ExpenseTransaction tx =
              new ExpenseTransaction(description, amount, categoryId, sourceId, timestampMillis);
          if (creditEntryId != null && creditEntryId > 0) {
            tx.creditEntryId = creditEntryId;
          }
          if (spendPlanItemId != null && spendPlanItemId > 0) {
            tx.spendPlanItemId = spendPlanItemId;
          }
          database.expenseDao().insert(tx);

          if (tx.creditEntryId != null) {
            CreditPaymentHelper.applyPayment(database.creditDao(), tx.creditEntryId, amount);
          }
          if (tx.spendPlanItemId != null) {
            SpendPlanPaymentHelper.applyPayment(
                database.spendPlanDao(), tx.spendPlanItemId, amount);
          }
        });
  }

  @Nullable
  public SpendPlanItem getSpendPlanItem(long itemId) {
    return database.spendPlanDao().getById(itemId);
  }



  /** Moves a transaction to Archive (balances are reversed like a delete). */
  public void archiveTransaction(TransactionWithDetails row) {
    if (row == null || row.transaction == null) {
      return;
    }
    long id = row.transaction.id;
    database.runInTransaction(
        () -> {
          TransactionWithDetails fresh = database.expenseDao().getByIdWithDetails(id);
          if (fresh == null || fresh.transaction.isArchived()) {
            return;
          }
          ExpenseTransaction tx = fresh.transaction;
          reverseActiveTransactionBalances(tx);
          if (tx.isExpense() && tx.creditEntryId != null) {
            CreditPaymentHelper.reversePayment(
                database.creditDao(), tx.creditEntryId, tx.amount);
          }
          if (tx.isExpense() && tx.spendPlanItemId != null) {
            SpendPlanPaymentHelper.reversePayment(
                database.spendPlanDao(), tx.spendPlanItemId, tx.amount);
          }
          tx.archivedAtMillis = System.currentTimeMillis();
          database.expenseDao().update(tx);
        });
  }

  public void deleteTransaction(TransactionWithDetails row) {
    archiveTransaction(row);
  }

  public void deleteExpense(TransactionWithDetails row) {
    archiveTransaction(row);
  }

  public List<TransactionWithDetails> getArchivedTransactions() {
    return database.expenseDao().getArchivedWithDetails();
  }

  public int getArchivedCount() {
    return database.expenseDao().countArchived();
  }

  public void restoreArchivedTransaction(TransactionWithDetails row) {
    if (row == null || row.transaction == null) {
      return;
    }
    long id = row.transaction.id;
    database.runInTransaction(
        () -> {
          TransactionWithDetails fresh = database.expenseDao().getByIdWithDetails(id);
          if (fresh == null || !fresh.transaction.isArchived()) {
            return;
          }
          ExpenseTransaction tx = fresh.transaction;
          applyActiveTransactionBalances(tx);
          if (tx.isExpense() && tx.creditEntryId != null) {
            CreditPaymentHelper.applyPayment(database.creditDao(), tx.creditEntryId, tx.amount);
          }
          if (tx.isExpense() && tx.spendPlanItemId != null) {
            SpendPlanPaymentHelper.applyPayment(
                database.spendPlanDao(), tx.spendPlanItemId, tx.amount);
          }
          tx.archivedAtMillis = 0;
          database.expenseDao().update(tx);
        });
  }

  /** Removes an archived row permanently; balances stay as they are after archive. */
  public void permanentlyDeleteArchived(TransactionWithDetails row) {
    if (row == null || !row.transaction.isArchived()) {
      return;
    }
    database.expenseDao().delete(row.transaction);
  }



  public TransactionWithDetails getTransactionById(long id) {
    return database.expenseDao().getByIdWithDetails(id);
  }



  public void updateExpense(

      long transactionId,

      String description,

      double amount,

      long categoryId,

      long sourceId,

      long timestampMillis) {

    updateExpenseTransaction(
        transactionId, description, amount, categoryId, sourceId, timestampMillis, null, null);

  }

  public void updateExpense(
      long transactionId,
      String description,
      double amount,
      long categoryId,
      long sourceId,
      long timestampMillis,
      @Nullable Long creditEntryId) {
    updateExpenseTransaction(
        transactionId,
        description,
        amount,
        categoryId,
        sourceId,
        timestampMillis,
        creditEntryId,
        null);
  }

  public void updateExpense(
      long transactionId,
      String description,
      double amount,
      long categoryId,
      long sourceId,
      long timestampMillis,
      @Nullable Long creditEntryId,
      @Nullable Long spendPlanItemId) {
    updateExpenseTransaction(
        transactionId,
        description,
        amount,
        categoryId,
        sourceId,
        timestampMillis,
        creditEntryId,
        spendPlanItemId);
  }

  public void updateExpenseTransaction(

      long transactionId,

      String description,

      double amount,

      long categoryId,

      long sourceId,

      long timestampMillis) {

    updateExpenseTransaction(
        transactionId, description, amount, categoryId, sourceId, timestampMillis, null, null);

  }

  public void updateExpenseTransaction(
      long transactionId,
      String description,
      double amount,
      long categoryId,
      long sourceId,
      long timestampMillis,
      @Nullable Long creditEntryId) {
    updateExpenseTransaction(
        transactionId,
        description,
        amount,
        categoryId,
        sourceId,
        timestampMillis,
        creditEntryId,
        null);
  }

  public void updateExpenseTransaction(
      long transactionId,
      String description,
      double amount,
      long categoryId,
      long sourceId,
      long timestampMillis,
      @Nullable Long creditEntryId,
      @Nullable Long spendPlanItemId) {

    database.runInTransaction(
        () -> {
          TransactionWithDetails row = getTransactionById(transactionId);
          if (row == null || amount <= 0) {
            return;
          }

          ExpenseTransaction tx = row.transaction;
          if (tx.isTransfer() || tx.isArchived()) {
            return;
          }

          PaymentSource oldSource = database.paymentSourceDao().getById(tx.sourceId);
          if (oldSource == null) {
            return;
          }

          Long oldCreditId = tx.isExpense() ? tx.creditEntryId : null;
          Long oldPlanId = tx.isExpense() ? tx.spendPlanItemId : null;
          double oldAmount = tx.amount;

          reverseBalanceEffect(oldSource, tx);
          database.paymentSourceDao().update(oldSource);

          if (tx.sourceId != sourceId) {
            PaymentSource newSource = database.paymentSourceDao().getById(sourceId);
            if (newSource == null) {
              applyBalanceEffect(oldSource, tx.amount, tx.isIncome());
              database.paymentSourceDao().update(oldSource);
              return;
            }
            applyBalanceEffect(newSource, amount, tx.isIncome());
            database.paymentSourceDao().update(newSource);
          } else {
            applyBalanceEffect(oldSource, amount, tx.isIncome());
            database.paymentSourceDao().update(oldSource);
          }

          if (tx.isExpense() && oldCreditId != null) {
            CreditPaymentHelper.reversePayment(database.creditDao(), oldCreditId, oldAmount);
          }
          if (tx.isExpense() && oldPlanId != null) {
            SpendPlanPaymentHelper.reversePayment(
                database.spendPlanDao(), oldPlanId, oldAmount);
          }

          tx.description = description;
          tx.amount = amount;
          tx.sourceId = sourceId;
          tx.timestampMillis = timestampMillis;

          if (tx.isExpense()) {
            tx.categoryId = categoryId;
            if (creditEntryId != null && creditEntryId > 0) {
              tx.creditEntryId = creditEntryId;
            } else {
              tx.creditEntryId = null;
            }
            if (spendPlanItemId != null && spendPlanItemId > 0) {
              tx.spendPlanItemId = spendPlanItemId;
            } else {
              tx.spendPlanItemId = null;
            }
          }

          database.expenseDao().update(tx);

          if (tx.isExpense() && tx.creditEntryId != null) {
            CreditPaymentHelper.applyPayment(database.creditDao(), tx.creditEntryId, amount);
          }
          if (tx.isExpense() && tx.spendPlanItemId != null) {
            SpendPlanPaymentHelper.applyPayment(
                database.spendPlanDao(), tx.spendPlanItemId, amount);
          }
        });
  }



  public void updateIncomeTransaction(

      long transactionId, String description, double amount, long sourceId, long timestampMillis) {

    updateExpenseTransaction(transactionId, description, amount, 0, sourceId, timestampMillis);

  }

  public void updateTransferTransaction(
      long transactionId,
      String description,
      double amount,
      long fromSourceId,
      long toSourceId,
      long timestampMillis) {
    if (fromSourceId == toSourceId || amount <= 0) {
      return;
    }
    database.runInTransaction(
        () -> {
          TransactionWithDetails row = getTransactionById(transactionId);
          if (row == null || !row.transaction.isTransfer()) {
            return;
          }
          ExpenseTransaction tx = row.transaction;

          reverseTransferBalances(tx);

          PaymentSource newFrom = database.paymentSourceDao().getById(fromSourceId);
          PaymentSource newTo = database.paymentSourceDao().getById(toSourceId);
          if (newFrom == null || newTo == null) {
            applyTransferBalances(tx);
            return;
          }

          newFrom.balance -= amount;
          newTo.balance += amount;
          database.paymentSourceDao().update(newFrom);
          database.paymentSourceDao().update(newTo);

          tx.description =
              description != null && !description.isEmpty() ? description : "Transfer";
          tx.amount = amount;
          tx.sourceId = fromSourceId;
          tx.transferToSourceId = toSourceId;
          tx.timestampMillis = timestampMillis;
          database.expenseDao().update(tx);
        });
  }

  private void reverseTransferBalances(ExpenseTransaction tx) {
    PaymentSource from = database.paymentSourceDao().getById(tx.sourceId);
    if (from != null) {
      from.balance += tx.amount;
      database.paymentSourceDao().update(from);
    }
    Long toId = tx.transferToSourceId;
    if (toId != null) {
      PaymentSource to = database.paymentSourceDao().getById(toId);
      if (to != null) {
        to.balance -= tx.amount;
        database.paymentSourceDao().update(to);
      }
    }
  }

  private void applyTransferBalances(ExpenseTransaction tx) {
    PaymentSource from = database.paymentSourceDao().getById(tx.sourceId);
    if (from != null) {
      from.balance -= tx.amount;
      database.paymentSourceDao().update(from);
    }
    Long toId = tx.transferToSourceId;
    if (toId != null) {
      PaymentSource to = database.paymentSourceDao().getById(toId);
      if (to != null) {
        to.balance += tx.amount;
        database.paymentSourceDao().update(to);
      }
    }
  }



  private static void reverseBalanceEffect(PaymentSource source, ExpenseTransaction tx) {

    if (tx.isIncome()) {

      source.balance -= tx.amount;

    } else {

      source.balance += tx.amount;

    }

  }



  private static void applyBalanceEffect(

      PaymentSource source, double amount, boolean income) {

    if (income) {

      source.balance += amount;

    } else {

      source.balance -= amount;

    }

  }

  private void reverseActiveTransactionBalances(ExpenseTransaction tx) {
    if (tx.isTransfer()) {
      PaymentSource from = database.paymentSourceDao().getById(tx.sourceId);
      if (from != null) {
        from.balance += tx.amount;
        database.paymentSourceDao().update(from);
      }
      Long toId = tx.transferToSourceId;
      if (toId != null) {
        PaymentSource to = database.paymentSourceDao().getById(toId);
        if (to != null) {
          to.balance -= tx.amount;
          database.paymentSourceDao().update(to);
        }
      }
    } else {
      PaymentSource source = database.paymentSourceDao().getById(tx.sourceId);
      if (source != null) {
        reverseBalanceEffect(source, tx);
        database.paymentSourceDao().update(source);
      }
    }
  }

  private void applyActiveTransactionBalances(ExpenseTransaction tx) {
    if (tx.isTransfer()) {
      applyTransferBalances(tx);
    } else {
      PaymentSource source = database.paymentSourceDao().getById(tx.sourceId);
      if (source != null) {
        applyBalanceEffect(source, tx.amount, tx.isIncome());
        database.paymentSourceDao().update(source);
      }
    }
  }



  public double getTodayExpenses() {

    long start = startOfTodayMillis();

    return database.expenseDao().sumExpensesBetween(start, start + DAY_MILLIS);

  }



  public int getTodayTransactionCount() {

    long start = startOfTodayMillis();

    return database.expenseDao().countExpensesBetween(start, start + DAY_MILLIS);

  }



  public List<CategorySpending> getCategorySpendingThisMonth() {
    long monthStart = startOfCurrentMonthMillis();
    long monthEnd = monthStart + daysInCurrentMonth() * DAY_MILLIS;
    return getCategorySpendingInRange(monthStart, monthEnd);
  }

  public List<CategorySpending> getCategorySpendingInRange(long startMillis, long endMillis) {
    Map<Long, Double> totals = new HashMap<>();
    Map<Long, Category> categoriesById = new HashMap<>();
    for (Category category : database.categoryDao().getAll()) {
      categoriesById.put(category.id, category);
    }
    for (TransactionWithDetails row : database.expenseDao().getExpensesWithDetails()) {
      long ts = row.transaction.timestampMillis;
      if (ts < startMillis || ts >= endMillis) {
        continue;
      }
      Long catId = row.transaction.categoryId;
      if (catId == null) {
        continue;
      }
      totals.put(catId, totals.getOrDefault(catId, 0.0) + row.transaction.amount);
    }
    List<CategorySpending> result = new ArrayList<>();
    for (Map.Entry<Long, Double> entry : totals.entrySet()) {
      Category category = categoriesById.get(entry.getKey());
      if (category != null && entry.getValue() > 0) {
        result.add(new CategorySpending(category, entry.getValue()));
      }
    }
    Collections.sort(result, (a, b) -> Double.compare(b.amount, a.amount));
    return result;
  }

  private static int daysInCurrentMonth() {
    Calendar cal = Calendar.getInstance();
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH);
  }



  public List<BudgetWithProgress> getBudgetsWithProgress() {
    long monthStart = startOfCurrentMonthMillis();
    Calendar end = Calendar.getInstance();
    end.setTimeInMillis(monthStart);
    end.add(Calendar.MONTH, 1);
    return getBudgetsWithProgress(monthStart, end.getTimeInMillis());
  }

  public CategoryBudget getCategoryBudget(long categoryId) {
    return database.budgetDao().getByCategory(categoryId);
  }

  public double sumExpensesForCategoryBetween(
      long categoryId, long periodStartInclusive, long periodEndExclusive) {
    return database
        .expenseDao()
        .sumByCategoryBetween(categoryId, periodStartInclusive, periodEndExclusive);
  }

  public double sumExpensesForSourceCategoryBetween(
      long sourceId,
      long categoryId,
      long periodStartInclusive,
      long periodEndExclusive) {
    return database
        .expenseDao()
        .sumExpensesBySourceCategoryBetween(
            sourceId, categoryId, periodStartInclusive, periodEndExclusive);
  }

  public List<BudgetWithProgress> getBudgetsWithProgress(
      long periodStartInclusive, long periodEndExclusive) {
    List<BudgetWithProgress> result = new ArrayList<>();
    for (CategoryBudget budget : database.budgetDao().getAll()) {
      BudgetWithProgress row = new BudgetWithProgress();
      row.budget = budget;
      for (Category category : database.categoryDao().getAll()) {
        if (category.id == budget.categoryId) {
          row.category = category;
          break;
        }
      }
      row.spentThisMonth =
          database
              .expenseDao()
              .sumByCategoryBetween(budget.categoryId, periodStartInclusive, periodEndExclusive);
      result.add(row);
    }
    return result;
  }

  public List<CategoryMoneySummary> getCategoryMoneySummaries(
      long periodStartInclusive, long periodEndExclusive) {
    Map<Long, Category> categoriesById = new HashMap<>();
    for (Category category : database.categoryDao().getAll()) {
      categoriesById.put(category.id, category);
    }
    Map<Long, Double> walletPlanned = new HashMap<>();
    for (CategoryAmountSum row : database.walletBudgetDao().sumPlannedGroupedByCategory()) {
      walletPlanned.put(row.categoryId, row.total);
    }
    Map<Long, Double> profilePlanned = new HashMap<>();
    for (CategoryBudget budget : database.budgetDao().getAll()) {
      profilePlanned.put(budget.categoryId, budget.monthlyLimit);
    }
    Map<Long, Double> spentByCategory = new HashMap<>();
    for (CategoryAmountSum row :
        database
            .expenseDao()
            .sumExpensesGroupedByCategoryBetween(periodStartInclusive, periodEndExclusive)) {
      spentByCategory.put(row.categoryId, row.total);
    }
    java.util.HashSet<Long> categoryIds = new java.util.HashSet<>();
    categoryIds.addAll(walletPlanned.keySet());
    categoryIds.addAll(profilePlanned.keySet());
    categoryIds.addAll(spentByCategory.keySet());
    List<CategoryMoneySummary> result = new ArrayList<>();
    for (Long categoryId : categoryIds) {
      Category category = categoriesById.get(categoryId);
      if (category == null) {
        continue;
      }
      CategoryMoneySummary row = new CategoryMoneySummary();
      row.category = category;
      row.walletPlanned = walletPlanned.getOrDefault(categoryId, 0.0);
      row.profilePlanned = profilePlanned.getOrDefault(categoryId, 0.0);
      row.spent = spentByCategory.getOrDefault(categoryId, 0.0);
      if (!row.isEmpty()) {
        result.add(row);
      }
    }
    result.sort(
        (a, b) -> {
          int bySpent = Double.compare(b.spent, a.spent);
          if (bySpent != 0) {
            return bySpent;
          }
          return a.category.name.compareToIgnoreCase(b.category.name);
        });
    return result;
  }

  public void setCategoryBudget(long categoryId, double monthlyLimit) {

    if (monthlyLimit <= 0) {

      CategoryBudget existing = database.budgetDao().getByCategory(categoryId);

      if (existing != null) {

        database.budgetDao().delete(existing);

      }

      return;

    }

    database.budgetDao().upsert(new CategoryBudget(categoryId, monthlyLimit));

  }

  public void setWalletCategoryBudget(long sourceId, long categoryId, double monthlyLimit) {
    setWalletCategoryBudget(sourceId, categoryId, monthlyLimit, null);
  }

  public void setWalletCategoryBudget(
      long sourceId, long categoryId, double monthlyLimit, @Nullable String description) {
    setWalletCategoryBudget(sourceId, -1L, categoryId, monthlyLimit, description);
  }

  public void setWalletCategoryBudget(
      long sourceId,
      long groupId,
      long categoryId,
      double monthlyLimit,
      @Nullable String description) {
    if (monthlyLimit <= 0) {
      database.walletBudgetDao().deleteBySourceAndCategory(sourceId, categoryId);
      return;
    }
    String note = description != null ? description.trim() : "";
    WalletCategoryBudget existing =
        database.walletBudgetDao().getBySourceAndCategory(sourceId, categoryId);
    long resolvedGroupId = groupId;
    if (resolvedGroupId <= 0) {
      if (existing != null) {
        resolvedGroupId = existing.groupId;
      } else {
        return;
      }
    }
    if (existing == null) {
      WalletCategoryBudget row =
          new WalletCategoryBudget(sourceId, resolvedGroupId, categoryId, monthlyLimit);
      row.description = note;
      database.walletBudgetDao().insert(row);
    } else {
      existing.monthlyLimit = monthlyLimit;
      existing.description = note;
      existing.groupId = resolvedGroupId;
      database.walletBudgetDao().update(existing);
    }
  }

  public PaymentSource getPaymentSource(long sourceId) {
    return database.paymentSourceDao().getById(sourceId);
  }

  public WalletCategoryBudget getWalletCategoryBudget(long sourceId, long categoryId) {
    return database.walletBudgetDao().getBySourceAndCategory(sourceId, categoryId);
  }

  public void deleteWalletCategoryBudget(long sourceId, long categoryId) {
    database.walletBudgetDao().deleteBySourceAndCategory(sourceId, categoryId);
  }

  public List<WalletCategoryBudget> getWalletCategoryBudgets(long sourceId) {
    return database.walletBudgetDao().getBySource(sourceId);
  }

  public List<WalletBudgetGroup> getWalletBudgetGroups(long sourceId) {
    return database.walletBudgetGroupDao().getBySource(sourceId);
  }

  @Nullable
  public WalletBudgetGroup getWalletBudgetGroup(long groupId) {
    return database.walletBudgetGroupDao().getById(groupId);
  }

  public long addWalletBudgetGroup(long sourceId, String title, double budgetAmount) {
    int order = database.walletBudgetGroupDao().getBySource(sourceId).size();
    return database
        .walletBudgetGroupDao()
        .insert(new WalletBudgetGroup(sourceId, title, budgetAmount, order));
  }

  public void updateWalletBudgetGroup(WalletBudgetGroup group) {
    database.walletBudgetGroupDao().update(group);
  }

  public void deleteWalletBudgetGroup(WalletBudgetGroup group) {
    database.walletBudgetDao().deleteByGroup(group.id);
    database.walletBudgetGroupDao().delete(group);
  }

  public List<WalletBudgetWithProgress> getWalletBudgetsWithProgress(
      long sourceId, long periodStartInclusive, long periodEndExclusive) {
    return getWalletBudgetsWithProgressForBudgets(
        database.walletBudgetDao().getBySource(sourceId),
        sourceId,
        periodStartInclusive,
        periodEndExclusive);
  }

  public List<WalletBudgetWithProgress> getWalletBudgetsWithProgressForGroup(
      long sourceId,
      long groupId,
      long periodStartInclusive,
      long periodEndExclusive) {
    return getWalletBudgetsWithProgressForBudgets(
        database.walletBudgetDao().getByGroup(groupId),
        sourceId,
        periodStartInclusive,
        periodEndExclusive);
  }

  private List<WalletBudgetWithProgress> getWalletBudgetsWithProgressForBudgets(
      List<WalletCategoryBudget> budgets,
      long sourceId,
      long periodStartInclusive,
      long periodEndExclusive) {
    List<WalletBudgetWithProgress> result = new ArrayList<>();
    Map<Long, Category> categoriesById = new HashMap<>();
    for (Category category : database.categoryDao().getAll()) {
      categoriesById.put(category.id, category);
    }
    for (WalletCategoryBudget budget : budgets) {
      WalletBudgetWithProgress row = new WalletBudgetWithProgress();
      row.budget = budget;
      row.category = categoriesById.get(budget.categoryId);
      row.spentInPeriod =
          database
              .expenseDao()
              .sumExpensesBySourceCategoryBetween(
                  sourceId, budget.categoryId, periodStartInclusive, periodEndExclusive);
      result.add(row);
    }
    return result;
  }

  public SalarySettings getSalarySettings() {

    SalarySettings row = database.salarySettingsDao().get();

    return row != null ? row : new SalarySettings();

  }



  public void saveSalarySettings(SalarySettings settings) {

    settings.id = SalarySettings.SINGLETON_ID;

    SalarySettings existing = database.salarySettingsDao().get();

    if (existing == null) {

      database.salarySettingsDao().insert(settings);

    } else {

      if (settings.lastPostedMillis == 0 && existing.lastPostedMillis > 0) {

        settings.lastPostedMillis = existing.lastPostedMillis;

      }

      database.salarySettingsDao().update(settings);

    }

  }






  private static long startOfTodayMillis() {

    Calendar calendar = Calendar.getInstance();

    calendar.set(Calendar.HOUR_OF_DAY, 0);

    calendar.set(Calendar.MINUTE, 0);

    calendar.set(Calendar.SECOND, 0);

    calendar.set(Calendar.MILLISECOND, 0);

    return calendar.getTimeInMillis();

  }



  private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;



  public double getTotalExpenses() {

    return database.expenseDao().totalExpenses();

  }



  public double getTotalIncome() {

    return database.expenseDao().totalIncome();

  }

  public double sumExpensesInRange(long startMillis, long endMillis) {

    return database.expenseDao().sumExpensesBetween(startMillis, endMillis);

  }

  public double sumIncomeInRange(long startMillis, long endMillis) {

    return database.expenseDao().sumIncomeBetween(startMillis, endMillis);

  }



  public double getTotalBalance() {

    return database.paymentSourceDao().totalBalance();

  }



  public double getThisMonthExpenses() {

    return database.expenseDao().totalExpensesSince(startOfCurrentMonthMillis());

  }



  public double getThisMonthIncome() {

    return database.expenseDao().totalIncomeSince(startOfCurrentMonthMillis());

  }



  public int getThisMonthTransactionCount() {

    return database.expenseDao().countExpensesSince(startOfCurrentMonthMillis());

  }



  private static long startOfCurrentMonthMillis() {

    Calendar calendar = Calendar.getInstance();

    calendar.set(Calendar.DAY_OF_MONTH, 1);

    calendar.set(Calendar.HOUR_OF_DAY, 0);

    calendar.set(Calendar.MINUTE, 0);

    calendar.set(Calendar.SECOND, 0);

    calendar.set(Calendar.MILLISECOND, 0);

    return calendar.getTimeInMillis();

  }

  public List<CreditEntry> getCreditEntries() {
    return database.creditDao().getAll();
  }

  public List<CreditEntry> getOpenCreditEntries() {
    return database.creditDao().getOpenCredits();
  }

  @Nullable
  public CreditEntry getCreditEntry(long id) {
    return database.creditDao().getById(id);
  }

  public double getTotalCreditOwed() {
    return database.creditDao().totalOwed();
  }

  public long addCreditEntry(String creditorName, double amountOwed, String note) {
    return addCreditEntry(creditorName, amountOwed, note, System.currentTimeMillis());
  }

  public long addCreditEntry(String creditorName, double amountOwed, String note, long dateMillis) {
    CreditEntry entry = new CreditEntry(creditorName, amountOwed);
    if (note != null) {
      entry.note = note.trim();
    }
    entry.originalAmount = amountOwed;
    long now = System.currentTimeMillis();
    entry.updatedAtMillis = now;
    entry.dateMillis = dateMillis > 0 ? dateMillis : now;
    return database.creditDao().insert(entry);
  }

  public void updateCreditEntry(CreditEntry entry) {
    if (entry.originalAmount < entry.amountOwed) {
      entry.originalAmount = entry.amountOwed;
    }
    if (entry.amountOwed > EPSILON) {
      entry.paidAtMillis = 0;
    }
    entry.updatedAtMillis = System.currentTimeMillis();
    if (entry.dateMillis <= 0) {
      entry.dateMillis = entry.updatedAtMillis;
    }
    database.creditDao().update(entry);
  }

  private static final double EPSILON = 0.000_001;

  public void deleteCreditEntry(CreditEntry entry) {
    database.creditDao().delete(entry);
  }

  public List<SpendPlanGroup> getSpendPlanGroups() {
    return database.spendPlanGroupDao().getAll();
  }

  @Nullable
  public SpendPlanGroup getSpendPlanGroup(long groupId) {
    return database.spendPlanGroupDao().getById(groupId);
  }

  public long addSpendPlanGroup(String title, double budgetAmount) {
    int order = database.spendPlanGroupDao().getAll().size();
    return database
        .spendPlanGroupDao()
        .insert(new SpendPlanGroup(title, budgetAmount, order));
  }

  public void updateSpendPlanGroup(SpendPlanGroup group) {
    database.spendPlanGroupDao().update(group);
  }

  public void deleteSpendPlanGroup(SpendPlanGroup group) {
    database.spendPlanDao().deleteByGroup(group.id);
    database.spendPlanGroupDao().delete(group);
  }

  public List<SpendPlanItem> getSpendPlanItems() {
    return database.spendPlanDao().getAll();
  }

  public List<SpendPlanItem> getSpendPlanItemsForGroup(long groupId) {
    return database.spendPlanDao().getByGroup(groupId);
  }

  public double getSpendPlanEstimatedOpenTotal() {
    return database.spendPlanDao().totalEstimatedOpen();
  }

  public long addSpendPlanItem(long groupId, String title, double estimatedAmount, String note) {
    return addSpendPlanItem(groupId, title, estimatedAmount, note, 0);
  }

  public long addSpendPlanItem(
      long groupId, String title, double estimatedAmount, String note, double paidAmount) {
    SpendPlanItem item = new SpendPlanItem(groupId, title, estimatedAmount, note);
    item.paidAmount = Math.max(0, paidAmount);
    item.done = item.isFullyBought();
    return database.spendPlanDao().insert(item);
  }

  public void setSpendPlanPaidAmount(SpendPlanItem item, double paidAmount) {
    item.paidAmount = Math.max(0, paidAmount);
    if (item.hasPlannedAmount() && item.paidAmount > item.estimatedAmount) {
      item.paidAmount = item.estimatedAmount;
    }
    item.done = item.isFullyBought();
    updateSpendPlanItem(item);
  }

  public void updateSpendPlanItem(SpendPlanItem item) {
    item.updatedAtMillis = System.currentTimeMillis();
    database.spendPlanDao().update(item);
  }

  public void deleteSpendPlanItem(SpendPlanItem item) {
    database.spendPlanDao().delete(item);
  }

  public void logSpendPlanPurchase(SpendPlanItem item, double amount) {
    if (amount <= 0) {
      return;
    }
    item.paidAmount += amount;
    if (item.hasPlannedAmount() && item.paidAmount >= item.estimatedAmount - EPSILON) {
      item.paidAmount = item.estimatedAmount;
      item.done = true;
    } else {
      item.done = item.isFullyBought();
    }
    updateSpendPlanItem(item);
  }

  public void markSpendPlanBought(SpendPlanItem item) {
    if (item.hasPlannedAmount()) {
      item.paidAmount = item.estimatedAmount;
    }
    item.done = true;
    updateSpendPlanItem(item);
  }

  public List<PlanCategoryFund> getPlanCategoryFunds() {
    return database.planCategoryFundDao().getAll();
  }

  @Nullable
  public PlanCategoryFund getPlanCategoryFund(long fundId) {
    return database.planCategoryFundDao().getById(fundId);
  }

  @Nullable
  public PlanCategoryFund getPlanCategoryFundByCategory(long categoryId) {
    return database.planCategoryFundDao().getByCategoryId(categoryId);
  }

  public List<PlanCategoryFolder> getPlanCategoryFolders() {
    return database.planCategoryFolderDao().getAll();
  }

  @Nullable
  public PlanCategoryFolder getPlanCategoryFolder(long folderId) {
    return database.planCategoryFolderDao().getById(folderId);
  }

  public long addPlanCategoryFolder(String title) {
    int order = database.planCategoryFolderDao().getAll().size();
    return database
        .planCategoryFolderDao()
        .insert(new PlanCategoryFolder(title.trim(), order));
  }

  public void updatePlanCategoryFolder(PlanCategoryFolder folder) {
    database.planCategoryFolderDao().update(folder);
  }

  public void deletePlanCategoryFolder(PlanCategoryFolder folder) {
    database.planCategoryFolderDao().delete(folder);
  }

  public long addPlanCategoryFund(long categoryId, long folderId) {
    if (folderId <= 0 || getPlanCategoryFundByCategory(categoryId) != null) {
      return -1;
    }
    int order = database.planCategoryFundDao().getByFolder(folderId).size();
    return database
        .planCategoryFundDao()
        .insert(new PlanCategoryFund(categoryId, folderId, 0, order));
  }

  /** Sum budget left (planned − spent in period) for wallets chosen for this plan category. */
  public double sumPlanCategoryFundAllocated(
      long fundId, long periodStartInclusive, long periodEndExclusive) {
    PlanCategoryFund fund = database.planCategoryFundDao().getById(fundId);
    if (fund == null) {
      return 0;
    }
    double total = 0;
    for (PlanCategoryFundWallet row : database.planCategoryFundWalletDao().getByFund(fundId)) {
      total +=
          planCategoryWalletLeft(
              fund.categoryId, row, periodStartInclusive, periodEndExclusive);
    }
    return total;
  }

  public double planCategoryWalletLeft(
      long categoryId,
      PlanCategoryFundWallet row,
      long periodStartInclusive,
      long periodEndExclusive) {
    WalletCategoryBudget budget =
        database.walletBudgetDao().getBySourceAndCategory(row.sourceId, categoryId);
    if (budget == null) {
      return 0;
    }
    double spent =
        database
            .expenseDao()
            .sumExpensesBySourceCategoryBetween(
                row.sourceId, categoryId, periodStartInclusive, periodEndExclusive);
    return budget.monthlyLimit - spent;
  }

  public List<WalletCategoryBudget> getWalletBudgetsForCategory(long categoryId) {
    return database.walletBudgetDao().getByCategory(categoryId);
  }

  /** Links every wallet that has a budget line for this category (skips already linked). */
  public int linkAllWalletBudgetsForPlanCategory(long fundId, long categoryId) {
    int added = 0;
    for (WalletCategoryBudget budget : database.walletBudgetDao().getByCategory(categoryId)) {
      if (database.planCategoryFundWalletDao().getByFundAndSource(fundId, budget.sourceId) != null) {
        continue;
      }
      setPlanCategoryFundWalletAmount(fundId, budget.sourceId, 1, null);
      added++;
    }
    return added;
  }

  public double getCompiledTotalForFolder(
      long folderId, long periodStartInclusive, long periodEndExclusive) {
    double total = 0;
    for (PlanCategoryFund fund : database.planCategoryFundDao().getByFolder(folderId)) {
      total += sumPlanCategoryFundAllocated(fund.id, periodStartInclusive, periodEndExclusive);
    }
    return total;
  }

  public List<PlanCategoryFolderSummary> getPlanCategoryFolderSummaries(
      long periodStartInclusive, long periodEndExclusive) {
    List<PlanCategoryFolderSummary> result = new ArrayList<>();
    for (PlanCategoryFolder folder : database.planCategoryFolderDao().getAll()) {
      PlanCategoryFolderSummary row = new PlanCategoryFolderSummary();
      row.folder = folder;
      List<PlanCategoryFund> funds = database.planCategoryFundDao().getByFolder(folder.id);
      row.categoryCount = funds.size();
      row.compiledTotal =
          getCompiledTotalForFolder(folder.id, periodStartInclusive, periodEndExclusive);
      result.add(row);
    }
    return result;
  }

  public List<PlanCategoryFundSummary> getPlanCategoryFundSummariesForFolder(
      long folderId, long periodStartInclusive, long periodEndExclusive) {
    List<PlanCategoryFundSummary> result = new ArrayList<>();
    for (PlanCategoryFund fund : database.planCategoryFundDao().getByFolder(folderId)) {
      PlanCategoryFundSummary summary =
          getPlanCategoryFundSummary(fund.id, periodStartInclusive, periodEndExclusive);
      if (summary != null) {
        result.add(summary);
      }
    }
    return result;
  }

  public void updatePlanCategoryFund(PlanCategoryFund fund) {
    database.planCategoryFundDao().update(fund);
  }

  public void deletePlanCategoryFund(PlanCategoryFund fund) {
    database.planCategoryFundWalletDao().deleteByFund(fund.id);
    database.planCategoryFundDao().delete(fund);
  }

  public void setPlanCategoryFundWalletAmount(
      long fundId, long sourceId, double amount, @Nullable String note) {
    if (amount <= 0) {
      PlanCategoryFundWallet existing =
          database.planCategoryFundWalletDao().getByFundAndSource(fundId, sourceId);
      if (existing != null) {
        database.planCategoryFundWalletDao().delete(existing);
      }
      return;
    }
    String n = note != null ? note.trim() : "";
    PlanCategoryFundWallet existing =
        database.planCategoryFundWalletDao().getByFundAndSource(fundId, sourceId);
    if (existing == null) {
      database
          .planCategoryFundWalletDao()
          .insert(new PlanCategoryFundWallet(fundId, sourceId, amount, n));
    } else {
      existing.amount = amount;
      existing.note = n;
      database.planCategoryFundWalletDao().update(existing);
    }
  }

  public PlanCategoryFundSummary getPlanCategoryFundSummary(
      long fundId, long periodStartInclusive, long periodEndExclusive) {
    PlanCategoryFund fund = database.planCategoryFundDao().getById(fundId);
    if (fund == null) {
      return null;
    }
    PlanCategoryFundSummary summary = new PlanCategoryFundSummary();
    summary.fund = fund;
    for (Category c : database.categoryDao().getAll()) {
      if (c.id == fund.categoryId) {
        summary.category = c;
        break;
      }
    }
    double allocated = 0;
    for (PlanCategoryFundWallet row : database.planCategoryFundWalletDao().getByFund(fundId)) {
      PaymentSource wallet = database.paymentSourceDao().getById(row.sourceId);
      PlanCategoryFundWalletLine line = new PlanCategoryFundWalletLine(row, wallet);
      line.displayAmount =
          planCategoryWalletLeft(
              fund.categoryId, row, periodStartInclusive, periodEndExclusive);
      summary.walletLines.add(line);
      allocated += line.displayAmount;
    }
    summary.allocated = allocated;
    return summary;
  }

  @Nullable
  public CategoryWalletBudgetCompile compileWalletBudgetForCategory(long categoryId) {
    Category category = null;
    for (Category c : database.categoryDao().getAll()) {
      if (c.id == categoryId) {
        category = c;
        break;
      }
    }
    if (category == null) {
      return null;
    }
    Map<Long, PaymentSource> walletsById = new HashMap<>();
    for (PaymentSource source : database.paymentSourceDao().getAll()) {
      walletsById.put(source.id, source);
    }
    CategoryWalletBudgetCompile row = new CategoryWalletBudgetCompile();
    row.category = category;
    for (WalletCategoryBudget budget : database.walletBudgetDao().getByCategory(categoryId)) {
      row.walletLines.add(
          new WalletBudgetCategoryLine(budget, walletsById.get(budget.sourceId)));
      row.totalAmount += budget.monthlyLimit;
    }
    return row;
  }

  public double getPlanCategoryCompiledGrandTotal(
      long periodStartInclusive, long periodEndExclusive) {
    double total = 0;
    for (PlanCategoryFund fund : database.planCategoryFundDao().getAll()) {
      total += sumPlanCategoryFundAllocated(fund.id, periodStartInclusive, periodEndExclusive);
    }
    return total;
  }

  /** Sums wallet budget line amounts per category (all wallets combined). */
  public List<CategoryWalletBudgetCompile> getWalletBudgetCompiledByCategory() {
    Map<Long, Category> categoriesById = new HashMap<>();
    for (Category category : database.categoryDao().getAll()) {
      categoriesById.put(category.id, category);
    }
    Map<Long, PaymentSource> walletsById = new HashMap<>();
    for (PaymentSource source : database.paymentSourceDao().getAll()) {
      walletsById.put(source.id, source);
    }
    List<CategoryWalletBudgetCompile> result = new ArrayList<>();
    for (CategoryAmountSum sum : database.walletBudgetDao().sumPlannedGroupedByCategory()) {
      Category category = categoriesById.get(sum.categoryId);
      if (category == null) {
        continue;
      }
      CategoryWalletBudgetCompile row = new CategoryWalletBudgetCompile();
      row.category = category;
      row.totalAmount = sum.total;
      for (WalletCategoryBudget budget : database.walletBudgetDao().getByCategory(sum.categoryId)) {
        row.walletLines.add(
            new WalletBudgetCategoryLine(budget, walletsById.get(budget.sourceId)));
      }
      result.add(row);
    }
    result.sort(
        (a, b) -> {
          int byTotal = Double.compare(b.totalAmount, a.totalAmount);
          if (byTotal != 0) {
            return byTotal;
          }
          return a.category.name.compareToIgnoreCase(b.category.name);
        });
    return result;
  }

  public double getWalletBudgetCompiledGrandTotal() {
    double total = 0;
    for (CategoryAmountSum sum : database.walletBudgetDao().sumPlannedGroupedByCategory()) {
      total += sum.total;
    }
    return total;
  }

  public String exportBackupJson() throws Exception {
    return com.example.xpnsave.backup.DataBackup.exportJson(database);
  }

  public void importBackupJson(String json) throws Exception {
    com.example.xpnsave.backup.DataBackup.importJson(database, json);
  }

}
