package com.example.xpnsave.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(
    entities = {
      Category.class,
      PaymentSource.class,
      ExpenseTransaction.class,
      CategoryBudget.class,
      RecurringExpense.class,
      SalarySettings.class,
      WalletCategoryBudget.class
    },
    version = 8,
    exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

  private static volatile AppDatabase INSTANCE;

  private static final Migration MIGRATION_7_8 =
      new Migration(7, 8) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          db.execSQL(
              "ALTER TABLE payment_sources ADD COLUMN openingBalance REAL NOT NULL DEFAULT 0");
        }
      };

  private static final Migration MIGRATION_6_7 =
      new Migration(6, 7) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          db.execSQL(
              "ALTER TABLE transactions ADD COLUMN archivedAtMillis INTEGER NOT NULL DEFAULT 0");
          db.execSQL(
              "CREATE INDEX IF NOT EXISTS index_transactions_archivedAtMillis ON transactions (archivedAtMillis)");
        }
      };

  private static final Migration MIGRATION_5_6 =
      new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          db.execSQL("ALTER TABLE transactions ADD COLUMN transferToSourceId INTEGER");
          db.execSQL(
              "CREATE INDEX IF NOT EXISTS index_transactions_transferToSourceId ON transactions (transferToSourceId)");
        }
      };

  private static final Migration MIGRATION_4_5 =
      new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          db.execSQL(
              "CREATE TABLE IF NOT EXISTS wallet_category_budgets ("
                  + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                  + "sourceId INTEGER NOT NULL, "
                  + "categoryId INTEGER NOT NULL, "
                  + "monthlyLimit REAL NOT NULL, "
                  + "FOREIGN KEY(sourceId) REFERENCES payment_sources(id) ON DELETE CASCADE, "
                  + "FOREIGN KEY(categoryId) REFERENCES categories(id) ON DELETE CASCADE)");
          db.execSQL(
              "CREATE UNIQUE INDEX IF NOT EXISTS index_wallet_category_budgets_sourceId_categoryId ON wallet_category_budgets (sourceId, categoryId)");
        }
      };

  private static final Migration MIGRATION_3_4 =
      new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          db.execSQL(
              "CREATE TABLE IF NOT EXISTS transactions_new ("
                  + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                  + "description TEXT, "
                  + "amount REAL NOT NULL, "
                  + "categoryId INTEGER, "
                  + "sourceId INTEGER NOT NULL, "
                  + "timestampMillis INTEGER NOT NULL, "
                  + "transactionType TEXT NOT NULL DEFAULT 'EXPENSE', "
                  + "FOREIGN KEY(categoryId) REFERENCES categories(id) ON DELETE RESTRICT, "
                  + "FOREIGN KEY(sourceId) REFERENCES payment_sources(id) ON DELETE RESTRICT)");
          db.execSQL(
              "INSERT INTO transactions_new (id, description, amount, categoryId, sourceId, timestampMillis, transactionType) "
                  + "SELECT id, description, amount, categoryId, sourceId, timestampMillis, 'EXPENSE' FROM transactions");
          db.execSQL("DROP TABLE transactions");
          db.execSQL("ALTER TABLE transactions_new RENAME TO transactions");
          db.execSQL(
              "CREATE INDEX IF NOT EXISTS index_transactions_categoryId ON transactions (categoryId)");
          db.execSQL(
              "CREATE INDEX IF NOT EXISTS index_transactions_sourceId ON transactions (sourceId)");
          db.execSQL(
              "CREATE INDEX IF NOT EXISTS index_transactions_transactionType ON transactions (transactionType)");
        }
      };

  private static final Migration MIGRATION_1_2 =
      new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          db.execSQL(
              "CREATE TABLE IF NOT EXISTS category_budgets ("
                  + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                  + "categoryId INTEGER NOT NULL, "
                  + "monthlyLimit REAL NOT NULL, "
                  + "FOREIGN KEY(categoryId) REFERENCES categories(id) ON DELETE CASCADE)");
          db.execSQL(
              "CREATE UNIQUE INDEX IF NOT EXISTS index_category_budgets_categoryId ON category_budgets (categoryId)");
          db.execSQL(
              "CREATE TABLE IF NOT EXISTS recurring_expenses ("
                  + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                  + "description TEXT, "
                  + "amount REAL NOT NULL, "
                  + "categoryId INTEGER NOT NULL, "
                  + "sourceId INTEGER NOT NULL, "
                  + "intervalType TEXT, "
                  + "dayOfMonth INTEGER NOT NULL, "
                  + "dayOfWeek INTEGER NOT NULL, "
                  + "active INTEGER NOT NULL, "
                  + "lastPostedMillis INTEGER NOT NULL, "
                  + "FOREIGN KEY(categoryId) REFERENCES categories(id) ON DELETE RESTRICT, "
                  + "FOREIGN KEY(sourceId) REFERENCES payment_sources(id) ON DELETE RESTRICT)");
          db.execSQL(
              "CREATE INDEX IF NOT EXISTS index_recurring_expenses_categoryId ON recurring_expenses (categoryId)");
          db.execSQL(
              "CREATE INDEX IF NOT EXISTS index_recurring_expenses_sourceId ON recurring_expenses (sourceId)");
        }
      };

  private static final Migration MIGRATION_2_3 =
      new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          db.execSQL(
              "CREATE TABLE IF NOT EXISTS salary_settings ("
                  + "id INTEGER PRIMARY KEY NOT NULL, "
                  + "active INTEGER NOT NULL, "
                  + "amount REAL NOT NULL, "
                  + "sourceId INTEGER NOT NULL, "
                  + "intervalType TEXT, "
                  + "dayOfMonth INTEGER NOT NULL, "
                  + "biweeklyAnchorMillis INTEGER NOT NULL, "
                  + "deductRecurringOnSalary INTEGER NOT NULL, "
                  + "lastPostedMillis INTEGER NOT NULL)");
          db.execSQL("CREATE INDEX IF NOT EXISTS index_salary_settings_sourceId ON salary_settings (sourceId)");
        }
      };

  public abstract CategoryDao categoryDao();

  public abstract PaymentSourceDao paymentSourceDao();

  public abstract ExpenseDao expenseDao();

  public abstract BudgetDao budgetDao();

  public abstract WalletBudgetDao walletBudgetDao();

  public abstract RecurringExpenseDao recurringExpenseDao();

  public abstract SalarySettingsDao salarySettingsDao();

  public static AppDatabase getInstance(Context context) {
    if (INSTANCE == null) {
      synchronized (AppDatabase.class) {
        if (INSTANCE == null) {
          INSTANCE =
              Room.databaseBuilder(
                      context.getApplicationContext(), AppDatabase.class, "xpnsave.db")
                  .addMigrations(
                      MIGRATION_1_2,
                      MIGRATION_2_3,
                      MIGRATION_3_4,
                      MIGRATION_4_5,
                      MIGRATION_5_6,
                      MIGRATION_6_7,
                      MIGRATION_7_8)
                  .allowMainThreadQueries()
                  .build();
        }
      }
    }
    return INSTANCE;
  }
}
