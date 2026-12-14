package com.example.xpnsave.data;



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
    return database.expenseDao().getExpensesForCategoryWalletInRange(
        categoryId, sourceId, startMillis, endMillis);
  }

  /** Newest-first, all active types (expense, income, transfer). */
  public List<TransactionWithDetails> getRecentFlowLog(int limit, int offset) {
    return database.expenseDao().getRecentWithDetails(limit, offset);
  }

  public int countActiveTransactions() {
    return database.expenseDao().countActive();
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

    PaymentSource source = database.paymentSourceDao().getById(sourceId);

    if (source == null || amount <= 0) {

      return;

    }

    source.balance -= amount;

    database.paymentSourceDao().update(source);

    database

        .expenseDao()

        .insert(

            new ExpenseTransaction(description, amount, categoryId, sourceId, timestampMillis));

  }



  /** Moves a transaction to Archive (balances are reversed like a delete). */
  public void archiveTransaction(TransactionWithDetails row) {
    if (row == null || row.transaction.isArchived()) {
      return;
    }
    database.runInTransaction(
        () -> {
          ExpenseTransaction tx = row.transaction;
          reverseActiveTransactionBalances(tx);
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
    if (row == null || !row.transaction.isArchived()) {
      return;
    }
    database.runInTransaction(
        () -> {
          ExpenseTransaction tx = row.transaction;
          applyActiveTransactionBalances(tx);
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

        transactionId, description, amount, categoryId, sourceId, timestampMillis);

  }



  public void updateExpenseTransaction(

      long transactionId,

      String description,

      double amount,

      long categoryId,

      long sourceId,

      long timestampMillis) {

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



    tx.description = description;

    tx.amount = amount;

    tx.sourceId = sourceId;

    tx.timestampMillis = timestampMillis;

    if (tx.isExpense()) {

      tx.categoryId = categoryId;

    }

    database.expenseDao().update(tx);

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

          database.expenseDao().sumByCategorySince(budget.categoryId, monthStart);

      result.add(row);

    }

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
    if (monthlyLimit <= 0) {
      database.walletBudgetDao().deleteBySourceAndCategory(sourceId, categoryId);
      return;
    }
    WalletCategoryBudget existing =
        database.walletBudgetDao().getBySourceAndCategory(sourceId, categoryId);
    if (existing == null) {
      database.walletBudgetDao().insert(new WalletCategoryBudget(sourceId, categoryId, monthlyLimit));
    } else {
      existing.monthlyLimit = monthlyLimit;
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

  public List<WalletBudgetWithProgress> getWalletBudgetsWithProgress(
      long sourceId, long periodStartInclusive, long periodEndExclusive) {
    List<WalletBudgetWithProgress> result = new ArrayList<>();
    Map<Long, Category> categoriesById = new HashMap<>();
    for (Category category : database.categoryDao().getAll()) {
      categoriesById.put(category.id, category);
    }
    for (WalletCategoryBudget budget : database.walletBudgetDao().getBySource(sourceId)) {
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

  public List<RecurringExpense> getRecurringExpenses() {

    return database.recurringExpenseDao().getAll();

  }



  public long addRecurring(RecurringExpense recurring) {

    return database.recurringExpenseDao().insert(recurring);

  }



  public void updateRecurring(RecurringExpense recurring) {

    database.recurringExpenseDao().update(recurring);

  }



  public void deleteRecurring(RecurringExpense recurring) {

    database.recurringExpenseDao().delete(recurring);

  }



  public void postRecurringNow(RecurringExpense recurring) {

    String desc = recurring.description + " (Recurring)";

    addExpense(

        desc, recurring.amount, recurring.categoryId, recurring.sourceId, System.currentTimeMillis());

    recurring.lastPostedMillis = System.currentTimeMillis();

    database.recurringExpenseDao().update(recurring);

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



  /** Runs salary deposit (when due) and recurring expenses per settings. */

  public void processAutomaticPayCycle() {

    SalarySettings salary = database.salarySettingsDao().get();

    Calendar now = Calendar.getInstance();

    boolean salaryPosted = false;

    if (salary != null && PayScheduleHelper.isSalaryDue(salary, now)) {

      depositSalary(salary, now);

      salaryPosted = true;

    }

    if (salary != null && salary.active && salary.deductRecurringOnSalary) {

      if (salaryPosted) {

        long cycleStart = PayScheduleHelper.cycleStartForSalary(salary, now);

        for (RecurringExpense recurring : database.recurringExpenseDao().getActive()) {

          if (PayScheduleHelper.isRecurringDueInCycle(recurring, cycleStart, now)) {

            postRecurringNow(recurring);

          }

        }

      }

    } else {

      processDueRecurring();

    }

  }



  public void depositSalaryNow() {

    SalarySettings salary = database.salarySettingsDao().get();

    if (salary == null || salary.amount <= 0 || salary.sourceId <= 0) {

      return;

    }

    Calendar now = Calendar.getInstance();

    depositSalary(salary, now);

    if (salary.deductRecurringOnSalary) {

      long cycleStart = PayScheduleHelper.cycleStartForSalary(salary, now);

      for (RecurringExpense recurring : database.recurringExpenseDao().getActive()) {

        if (PayScheduleHelper.isRecurringDueInCycle(recurring, cycleStart, now)) {

          postRecurringNow(recurring);

        }

      }

    }

  }



  private void depositSalary(SalarySettings salary, Calendar now) {

    long ts = PayScheduleHelper.startOfDayMillis(now);

    addIncome("Salary", salary.amount, salary.sourceId, ts);

    salary.lastPostedMillis = ts;

    database.salarySettingsDao().update(salary);

  }



  public void processDueRecurring() {

    Calendar now = Calendar.getInstance();

    long monthStart = startOfCurrentMonthMillis();

    long weekStart = startOfWeekMillis(now);

    SalarySettings salary = database.salarySettingsDao().get();

    if (salary != null && salary.active && salary.deductRecurringOnSalary) {

      return;

    }



    for (RecurringExpense recurring : database.recurringExpenseDao().getActive()) {

      boolean due = false;

      if (RecurringExpense.INTERVAL_MONTHLY.equals(recurring.intervalType)) {

        int today = now.get(Calendar.DAY_OF_MONTH);

        int dueDay = Math.max(1, Math.min(28, recurring.dayOfMonth));

        due = today >= dueDay && recurring.lastPostedMillis < monthStart;

      } else if (RecurringExpense.INTERVAL_WEEKLY.equals(recurring.intervalType)) {

        due = recurring.lastPostedMillis < weekStart;

      } else if (RecurringExpense.INTERVAL_BIWEEKLY.equals(recurring.intervalType)) {

        if (recurring.lastPostedMillis > 0) {

          long nextDue = recurring.lastPostedMillis + 14L * DAY_MILLIS;

          due =

              PayScheduleHelper.startOfDayMillis(now)

                  >= PayScheduleHelper.startOfDayMillis(nextDue);

        }

      }

      if (due) {

        postRecurringNow(recurring);

      }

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



  private static long startOfWeekMillis(Calendar reference) {

    Calendar cal = (Calendar) reference.clone();

    cal.set(Calendar.HOUR_OF_DAY, 0);

    cal.set(Calendar.MINUTE, 0);

    cal.set(Calendar.SECOND, 0);

    cal.set(Calendar.MILLISECOND, 0);

    cal.set(Calendar.DAY_OF_WEEK, cal.getFirstDayOfWeek());

    return cal.getTimeInMillis();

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

  public String exportBackupJson() throws Exception {
    return com.example.xpnsave.backup.DataBackup.exportJson(database);
  }

  public void importBackupJson(String json) throws Exception {
    com.example.xpnsave.backup.DataBackup.importJson(database, json);
  }

}
