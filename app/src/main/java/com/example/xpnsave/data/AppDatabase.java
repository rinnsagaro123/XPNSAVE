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
      SalarySettings.class,
      WalletCategoryBudget.class,
      WalletBudgetGroup.class,
      CreditEntry.class,
      SpendPlanItem.class,
      SpendPlanGroup.class,
      PlanCategoryFund.class,
      PlanCategoryFundWallet.class,
      PlanCategoryFolder.class
    },
    version = 26,
    exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

  private static volatile AppDatabase INSTANCE;

  private static final Migration MIGRATION_9_10 =
      new Migration(9, 10) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          addDescriptionColumnIfMissing(db);
        }
      };

  /** Normalize description column (NOT NULL DEFAULT '') for Room schema validation. */
  private static final Migration MIGRATION_10_11 =
      new Migration(10, 11) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          rebuildWalletCategoryBudgetsWithDescription(db);
        }
      };

  private static final Migration MIGRATION_11_12 =
      new Migration(11, 12) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          rebuildWalletCategoryBudgetsWithDescription(db);
        }
      };

  private static final Migration MIGRATION_12_13 =
      new Migration(12, 13) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          createCreditEntriesTable(db);
        }
      };

  /** Fixes credit_entries column nullability / defaults to match the Room entity. */
  private static final Migration MIGRATION_13_14 =
      new Migration(13, 14) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          rebuildCreditEntriesTable(db);
        }
      };

  private static final Migration MIGRATION_14_15 =
      new Migration(14, 15) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          if (!transactionsHasColumn(db, "creditEntryId")) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN creditEntryId INTEGER");
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_transactions_creditEntryId "
                    + "ON transactions (creditEntryId)");
          }
          if (!creditEntriesHasColumn(db, "paidAtMillis")) {
            db.execSQL(
                "ALTER TABLE credit_entries ADD COLUMN paidAtMillis INTEGER NOT NULL DEFAULT 0");
          }
        }
      };

  private static final Migration MIGRATION_15_16 =
      new Migration(15, 16) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          if (!creditEntriesHasColumn(db, "originalAmount")) {
            db.execSQL(
                "ALTER TABLE credit_entries ADD COLUMN originalAmount REAL NOT NULL DEFAULT 0");
            db.execSQL(
                "UPDATE credit_entries SET originalAmount = amountOwed WHERE amountOwed > 0");
          }
        }
      };

  private static final Migration MIGRATION_16_17 =
      new Migration(16, 17) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          if (!creditEntriesHasColumn(db, "dateMillis")) {
            db.execSQL(
                "ALTER TABLE credit_entries ADD COLUMN dateMillis INTEGER NOT NULL DEFAULT 0");
            db.execSQL(
                "UPDATE credit_entries SET dateMillis = updatedAtMillis WHERE dateMillis = 0");
          }
        }
      };

  private static final Migration MIGRATION_17_18 =
      new Migration(17, 18) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          db.execSQL(
              "CREATE TABLE IF NOT EXISTS spend_plan_items ("
                  + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                  + "title TEXT, "
                  + "estimatedAmount REAL NOT NULL, "
                  + "note TEXT, "
                  + "done INTEGER NOT NULL, "
                  + "createdAtMillis INTEGER NOT NULL, "
                  + "updatedAtMillis INTEGER NOT NULL)");
        }
      };

  private static final Migration MIGRATION_18_19 =
      new Migration(18, 19) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          if (!spendPlanItemsHasColumn(db, "paidAmount")) {
            db.execSQL(
                "ALTER TABLE spend_plan_items ADD COLUMN paidAmount REAL NOT NULL DEFAULT 0");
            db.execSQL(
                "UPDATE spend_plan_items SET paidAmount = estimatedAmount "
                    + "WHERE done = 1 AND estimatedAmount > 0");
          }
        }
      };

  private static final Migration MIGRATION_19_20 =
      new Migration(19, 20) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          db.execSQL(
              "CREATE TABLE IF NOT EXISTS spend_plan_groups ("
                  + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                  + "title TEXT, "
                  + "budgetAmount REAL NOT NULL, "
                  + "sortOrder INTEGER NOT NULL, "
                  + "createdAtMillis INTEGER NOT NULL)");
          if (!spendPlanItemsHasColumn(db, "groupId")) {
            db.execSQL(
                "ALTER TABLE spend_plan_items ADD COLUMN groupId INTEGER NOT NULL DEFAULT 1");
            db.execSQL("UPDATE spend_plan_items SET groupId = 1");
            try (android.database.Cursor itemCount =
                db.query("SELECT COUNT(*) FROM spend_plan_items")) {
              if (itemCount.moveToFirst() && itemCount.getInt(0) > 0) {
                long now = System.currentTimeMillis();
                db.execSQL(
                    "INSERT INTO spend_plan_groups (title, budgetAmount, sortOrder, "
                        + "createdAtMillis) VALUES ('Planned spending', 0, 0, "
                        + now
                        + ")");
              }
            }
          }
        }
      };

  private static final Migration MIGRATION_20_21 =
      new Migration(20, 21) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          if (!transactionsHasColumn(db, "spendPlanItemId")) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN spendPlanItemId INTEGER");
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_transactions_spendPlanItemId "
                    + "ON transactions (spendPlanItemId)");
          }
        }
      };

  private static final Migration MIGRATION_21_22 =
      new Migration(21, 22) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          migrateWalletBudgetGroups(db);
        }
      };

  private static final Migration MIGRATION_23_24 =
      new Migration(23, 24) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          db.execSQL(
              "CREATE TABLE IF NOT EXISTS plan_category_folders ("
                  + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                  + "title TEXT NOT NULL, "
                  + "sortOrder INTEGER NOT NULL, "
                  + "createdAtMillis INTEGER NOT NULL)");
          if (!planCategoryFundsHasColumn(db, "folderId")) {
            db.execSQL(
                "ALTER TABLE plan_category_funds ADD COLUMN folderId INTEGER NOT NULL DEFAULT 0");
          }
          db.execSQL(
              "CREATE INDEX IF NOT EXISTS index_plan_category_funds_folderId "
                  + "ON plan_category_funds (folderId)");
          long defaultFolderId = 0;
          android.database.Cursor count =
              db.query("SELECT COUNT(*) FROM plan_category_funds WHERE folderId = 0");
          try {
            if (count.moveToFirst() && count.getInt(0) > 0) {
              db.execSQL(
                  "INSERT INTO plan_category_folders (title, sortOrder, createdAtMillis) "
                      + "VALUES ('My categories', 0, "
                      + System.currentTimeMillis()
                      + ")");
              android.database.Cursor idCur =
                  db.query("SELECT last_insert_rowid()");
              try {
                if (idCur.moveToFirst()) {
                  defaultFolderId = idCur.getLong(0);
                }
              } finally {
                idCur.close();
              }
              if (defaultFolderId > 0) {
                db.execSQL(
                    "UPDATE plan_category_funds SET folderId = "
                        + defaultFolderId
                        + " WHERE folderId = 0");
              }
            }
          } finally {
            count.close();
          }
        }
      };

  private static boolean planCategoryFundsHasColumn(SupportSQLiteDatabase db, String column) {
    if (!sqliteTableExists(db, "plan_category_funds")) {
      return false;
    }
    try (android.database.Cursor c = db.query("PRAGMA table_info(plan_category_funds)")) {
      int nameIdx = c.getColumnIndex("name");
      while (c.moveToNext()) {
        if (column.equals(c.getString(nameIdx))) {
          return true;
        }
      }
      return false;
    }
  }

  /** Align plan category tables with Room schema (folder FK + nullable title). */
  private static void rebuildPlanCategoryTablesForRoom(SupportSQLiteDatabase db) {
    if (!sqliteTableExists(db, "plan_category_folders")) {
      db.execSQL(
          "CREATE TABLE plan_category_folders ("
              + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
              + "title TEXT, "
              + "sortOrder INTEGER NOT NULL, "
              + "createdAtMillis INTEGER NOT NULL)");
    } else {
      db.execSQL("DROP TABLE IF EXISTS plan_category_folders_room");
      db.execSQL(
          "CREATE TABLE plan_category_folders_room ("
              + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
              + "title TEXT, "
              + "sortOrder INTEGER NOT NULL, "
              + "createdAtMillis INTEGER NOT NULL)");
      db.execSQL(
          "INSERT INTO plan_category_folders_room (id, title, sortOrder, createdAtMillis) "
              + "SELECT id, title, sortOrder, createdAtMillis FROM plan_category_folders");
      db.execSQL("DROP TABLE plan_category_folders");
      db.execSQL("ALTER TABLE plan_category_folders_room RENAME TO plan_category_folders");
    }

    if (!sqliteTableExists(db, "plan_category_funds")) {
      return;
    }
    if (!planCategoryFundsHasColumn(db, "folderId")) {
      db.execSQL(
          "ALTER TABLE plan_category_funds ADD COLUMN folderId INTEGER NOT NULL DEFAULT 0");
    }
    assignOrphanPlanCategoryFundsToDefaultFolder(db);

    db.execSQL("PRAGMA foreign_keys=OFF");
    db.execSQL("DROP TABLE IF EXISTS plan_category_funds_room");
    db.execSQL(
        "CREATE TABLE plan_category_funds_room ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
            + "categoryId INTEGER NOT NULL, "
            + "folderId INTEGER NOT NULL, "
            + "targetAmount REAL NOT NULL, "
            + "sortOrder INTEGER NOT NULL, "
            + "createdAtMillis INTEGER NOT NULL, "
            + "FOREIGN KEY(categoryId) REFERENCES categories(id) ON DELETE CASCADE, "
            + "FOREIGN KEY(folderId) REFERENCES plan_category_folders(id) ON DELETE CASCADE)");
    db.execSQL(
        "INSERT INTO plan_category_funds_room "
            + "(id, categoryId, folderId, targetAmount, sortOrder, createdAtMillis) "
            + "SELECT id, categoryId, folderId, targetAmount, sortOrder, createdAtMillis "
            + "FROM plan_category_funds");
    db.execSQL("DROP TABLE plan_category_funds");
    db.execSQL("ALTER TABLE plan_category_funds_room RENAME TO plan_category_funds");
    db.execSQL(
        "CREATE UNIQUE INDEX IF NOT EXISTS index_plan_category_funds_categoryId "
            + "ON plan_category_funds (categoryId)");
    db.execSQL(
        "CREATE INDEX IF NOT EXISTS index_plan_category_funds_folderId "
            + "ON plan_category_funds (folderId)");
    db.execSQL("PRAGMA foreign_keys=ON");
  }

  private static void assignOrphanPlanCategoryFundsToDefaultFolder(SupportSQLiteDatabase db) {
    if (!sqliteTableExists(db, "plan_category_funds")) {
      return;
    }
    try (android.database.Cursor count =
        db.query("SELECT COUNT(*) FROM plan_category_funds WHERE folderId = 0 OR folderId IS NULL")) {
      if (!count.moveToFirst() || count.getInt(0) <= 0) {
        return;
      }
    }
    long folderId;
    try (android.database.Cursor folders = db.query("SELECT id FROM plan_category_folders ORDER BY id LIMIT 1")) {
      if (folders.moveToFirst()) {
        folderId = folders.getLong(0);
      } else {
        db.execSQL(
            "INSERT INTO plan_category_folders (title, sortOrder, createdAtMillis) "
                + "VALUES ('My categories', 0, "
                + System.currentTimeMillis()
                + ")");
        try (android.database.Cursor idCur = db.query("SELECT last_insert_rowid()")) {
          if (!idCur.moveToFirst()) {
            return;
          }
          folderId = idCur.getLong(0);
        }
      }
    }
    if (folderId > 0) {
      db.execSQL(
          "UPDATE plan_category_funds SET folderId = "
              + folderId
              + " WHERE folderId = 0 OR folderId IS NULL");
    }
  }

  private static final Migration MIGRATION_24_25 =
      new Migration(24, 25) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          rebuildPlanCategoryTablesForRoom(db);
        }
      };

  private static final Migration MIGRATION_25_26 =
      new Migration(25, 26) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          SpendPlanLegacySeeds.clearEmptyLegacySeedGroups(db);
        }
      };

  private static final Migration MIGRATION_22_23 =
      new Migration(22, 23) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          db.execSQL(
              "CREATE TABLE IF NOT EXISTS plan_category_funds ("
                  + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                  + "categoryId INTEGER NOT NULL, "
                  + "targetAmount REAL NOT NULL, "
                  + "sortOrder INTEGER NOT NULL, "
                  + "createdAtMillis INTEGER NOT NULL, "
                  + "FOREIGN KEY(categoryId) REFERENCES categories(id) ON DELETE CASCADE)");
          db.execSQL(
              "CREATE UNIQUE INDEX IF NOT EXISTS index_plan_category_funds_categoryId "
                  + "ON plan_category_funds (categoryId)");
          db.execSQL(
              "CREATE TABLE IF NOT EXISTS plan_category_fund_wallets ("
                  + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                  + "fundId INTEGER NOT NULL, "
                  + "sourceId INTEGER NOT NULL, "
                  + "amount REAL NOT NULL, "
                  + "note TEXT NOT NULL DEFAULT '', "
                  + "FOREIGN KEY(fundId) REFERENCES plan_category_funds(id) ON DELETE CASCADE, "
                  + "FOREIGN KEY(sourceId) REFERENCES payment_sources(id) ON DELETE CASCADE)");
          db.execSQL(
              "CREATE UNIQUE INDEX IF NOT EXISTS index_plan_category_fund_wallets_fundId_sourceId "
                  + "ON plan_category_fund_wallets (fundId, sourceId)");
        }
      };

  private static void migrateWalletBudgetGroups(SupportSQLiteDatabase db) {
    db.execSQL(
        "CREATE TABLE IF NOT EXISTS wallet_budget_groups ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
            + "sourceId INTEGER NOT NULL, "
            + "title TEXT, "
            + "budgetAmount REAL NOT NULL, "
            + "sortOrder INTEGER NOT NULL, "
            + "createdAtMillis INTEGER NOT NULL, "
            + "FOREIGN KEY(sourceId) REFERENCES payment_sources(id) ON DELETE CASCADE)");
    db.execSQL(
        "CREATE INDEX IF NOT EXISTS index_wallet_budget_groups_sourceId "
            + "ON wallet_budget_groups (sourceId)");

    if (!sqliteTableExists(db, "wallet_category_budgets")) {
      db.execSQL(
          "CREATE TABLE IF NOT EXISTS wallet_category_budgets ("
              + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
              + "sourceId INTEGER NOT NULL, "
              + "groupId INTEGER NOT NULL, "
              + "categoryId INTEGER NOT NULL, "
              + "monthlyLimit REAL NOT NULL, "
              + "description TEXT NOT NULL DEFAULT '', "
              + "FOREIGN KEY(sourceId) REFERENCES payment_sources(id) ON DELETE CASCADE, "
              + "FOREIGN KEY(groupId) REFERENCES wallet_budget_groups(id) ON DELETE CASCADE, "
              + "FOREIGN KEY(categoryId) REFERENCES categories(id) ON DELETE CASCADE)");
      db.execSQL(
          "CREATE UNIQUE INDEX IF NOT EXISTS index_wallet_category_budgets_sourceId_categoryId "
              + "ON wallet_category_budgets (sourceId, categoryId)");
      db.execSQL(
          "CREATE INDEX IF NOT EXISTS index_wallet_category_budgets_groupId "
              + "ON wallet_category_budgets (groupId)");
      return;
    }
    if (walletBudgetsHasColumn(db, "groupId")) {
      return;
    }

    long now = System.currentTimeMillis();
    java.util.HashMap<Long, Long> defaultGroupIdBySource = new java.util.HashMap<>();
    try (android.database.Cursor c =
        db.query("SELECT DISTINCT sourceId FROM wallet_category_budgets")) {
      while (c.moveToNext()) {
        long sourceId = c.getLong(0);
        db.execSQL(
            "INSERT INTO wallet_budget_groups (sourceId, title, budgetAmount, sortOrder, "
                + "createdAtMillis) VALUES ("
                + sourceId
                + ", 'My budgets', 0, 0, "
                + now
                + ")");
        try (android.database.Cursor idCursor =
            db.query(
                "SELECT id FROM wallet_budget_groups WHERE sourceId = ? ORDER BY id DESC LIMIT 1",
                new Object[] {sourceId})) {
          if (idCursor.moveToFirst()) {
            defaultGroupIdBySource.put(sourceId, idCursor.getLong(0));
          }
        }
      }
    }

    db.execSQL("DROP TABLE IF EXISTS wallet_category_budgets_mig");
    db.execSQL(
        "CREATE TABLE wallet_category_budgets_mig ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
            + "sourceId INTEGER NOT NULL, "
            + "groupId INTEGER NOT NULL, "
            + "categoryId INTEGER NOT NULL, "
            + "monthlyLimit REAL NOT NULL, "
            + "description TEXT NOT NULL DEFAULT '', "
            + "FOREIGN KEY(sourceId) REFERENCES payment_sources(id) ON DELETE CASCADE, "
            + "FOREIGN KEY(groupId) REFERENCES wallet_budget_groups(id) ON DELETE CASCADE, "
            + "FOREIGN KEY(categoryId) REFERENCES categories(id) ON DELETE CASCADE)");
    try (android.database.Cursor rows =
        db.query(
            "SELECT id, sourceId, categoryId, monthlyLimit, description "
                + "FROM wallet_category_budgets")) {
      while (rows.moveToNext()) {
        long id = rows.getLong(0);
        long sourceId = rows.getLong(1);
        long categoryId = rows.getLong(2);
        double limit = rows.getDouble(3);
        String description = rows.getString(4);
        Long groupId = defaultGroupIdBySource.get(sourceId);
        if (groupId == null) {
          continue;
        }
        String descSql = description != null ? description.replace("'", "''") : "";
        db.execSQL(
            "INSERT INTO wallet_category_budgets_mig (id, sourceId, groupId, categoryId, "
                + "monthlyLimit, description) VALUES ("
                + id
                + ", "
                + sourceId
                + ", "
                + groupId
                + ", "
                + categoryId
                + ", "
                + limit
                + ", '"
                + descSql
                + "')");
      }
    }
    db.execSQL("DROP TABLE wallet_category_budgets");
    db.execSQL("ALTER TABLE wallet_category_budgets_mig RENAME TO wallet_category_budgets");
    db.execSQL(
        "CREATE UNIQUE INDEX IF NOT EXISTS index_wallet_category_budgets_sourceId_categoryId "
            + "ON wallet_category_budgets (sourceId, categoryId)");
    db.execSQL(
        "CREATE INDEX IF NOT EXISTS index_wallet_category_budgets_groupId "
            + "ON wallet_category_budgets (groupId)");
  }

  private static boolean spendPlanItemsHasColumn(SupportSQLiteDatabase db, String name) {
    try (android.database.Cursor c = db.query("PRAGMA table_info(spend_plan_items)")) {
      int colName = c.getColumnIndex("name");
      if (colName < 0) {
        return false;
      }
      while (c.moveToNext()) {
        if (name.equals(c.getString(colName))) {
          return true;
        }
      }
    }
    return false;
  }

  private static boolean transactionsHasColumn(SupportSQLiteDatabase db, String name) {
    try (android.database.Cursor c = db.query("PRAGMA table_info(transactions)")) {
      int colName = c.getColumnIndex("name");
      if (colName < 0) {
        return false;
      }
      while (c.moveToNext()) {
        if (name.equals(c.getString(colName))) {
          return true;
        }
      }
    }
    return false;
  }

  private static boolean creditEntriesHasColumn(SupportSQLiteDatabase db, String name) {
    try (android.database.Cursor c = db.query("PRAGMA table_info(credit_entries)")) {
      int colName = c.getColumnIndex("name");
      if (colName < 0) {
        return false;
      }
      while (c.moveToNext()) {
        if (name.equals(c.getString(colName))) {
          return true;
        }
      }
    }
    return false;
  }

  private static void createCreditEntriesTable(SupportSQLiteDatabase db) {
    db.execSQL("DROP TABLE IF EXISTS credit_entries");
    db.execSQL(
        "CREATE TABLE credit_entries ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
            + "creditorName TEXT, "
            + "amountOwed REAL NOT NULL, "
            + "note TEXT, "
            + "updatedAtMillis INTEGER NOT NULL, "
            + "paidAtMillis INTEGER NOT NULL DEFAULT 0, "
            + "originalAmount REAL NOT NULL DEFAULT 0, "
            + "dateMillis INTEGER NOT NULL DEFAULT 0)");
  }

  private static void rebuildCreditEntriesTable(SupportSQLiteDatabase db) {
    db.execSQL("DROP TABLE IF EXISTS credit_entries_fix");
    db.execSQL(
        "CREATE TABLE credit_entries_fix ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
            + "creditorName TEXT, "
            + "amountOwed REAL NOT NULL, "
            + "note TEXT, "
            + "updatedAtMillis INTEGER NOT NULL, "
            + "paidAtMillis INTEGER NOT NULL DEFAULT 0, "
            + "originalAmount REAL NOT NULL DEFAULT 0, "
            + "dateMillis INTEGER NOT NULL DEFAULT 0)");
    if (sqliteTableExists(db, "credit_entries")) {
      boolean hasPaid = creditEntriesHasColumn(db, "paidAtMillis");
      boolean hasOriginal = creditEntriesHasColumn(db, "originalAmount");
      boolean hasDate = creditEntriesHasColumn(db, "dateMillis");
      if (hasPaid && hasOriginal && hasDate) {
        db.execSQL(
            "INSERT INTO credit_entries_fix (id, creditorName, amountOwed, note, updatedAtMillis, paidAtMillis, originalAmount, dateMillis) "
                + "SELECT id, creditorName, amountOwed, note, updatedAtMillis, paidAtMillis, originalAmount, dateMillis FROM credit_entries");
      } else if (hasPaid && hasOriginal) {
        db.execSQL(
            "INSERT INTO credit_entries_fix (id, creditorName, amountOwed, note, updatedAtMillis, paidAtMillis, originalAmount, dateMillis) "
                + "SELECT id, creditorName, amountOwed, note, updatedAtMillis, paidAtMillis, originalAmount, updatedAtMillis FROM credit_entries");
      } else if (hasPaid) {
        db.execSQL(
            "INSERT INTO credit_entries_fix (id, creditorName, amountOwed, note, updatedAtMillis, paidAtMillis, originalAmount, dateMillis) "
                + "SELECT id, creditorName, amountOwed, note, updatedAtMillis, paidAtMillis, "
                + "CASE WHEN amountOwed > 0 THEN amountOwed ELSE 0 END, updatedAtMillis FROM credit_entries");
      } else {
        db.execSQL(
            "INSERT INTO credit_entries_fix (id, creditorName, amountOwed, note, updatedAtMillis, paidAtMillis, originalAmount, dateMillis) "
                + "SELECT id, creditorName, amountOwed, note, updatedAtMillis, 0, "
                + "CASE WHEN amountOwed > 0 THEN amountOwed ELSE 0 END, updatedAtMillis FROM credit_entries");
      }
      db.execSQL("DROP TABLE credit_entries");
    }
    db.execSQL("ALTER TABLE credit_entries_fix RENAME TO credit_entries");
  }

  private static boolean sqliteTableExists(SupportSQLiteDatabase db, String table) {
    try (android.database.Cursor c =
        db.query(
            "SELECT name FROM sqlite_master WHERE type='table' AND name=?",
            new Object[] {table})) {
      return c.moveToFirst();
    }
  }

  private static void addDescriptionColumnIfMissing(SupportSQLiteDatabase db) {
    if (!walletBudgetsHasColumn(db, "description")) {
      db.execSQL(
          "ALTER TABLE wallet_category_budgets ADD COLUMN description TEXT NOT NULL DEFAULT ''");
    }
  }

  private static void rebuildWalletCategoryBudgetsWithDescription(SupportSQLiteDatabase db) {
    if (!walletBudgetsHasColumn(db, "description")) {
      db.execSQL(
          "ALTER TABLE wallet_category_budgets ADD COLUMN description TEXT NOT NULL DEFAULT ''");
      return;
    }
    db.execSQL("DROP TABLE IF EXISTS wallet_category_budgets_fix");
    db.execSQL(
        "CREATE TABLE IF NOT EXISTS wallet_category_budgets_fix ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
            + "sourceId INTEGER NOT NULL, "
            + "categoryId INTEGER NOT NULL, "
            + "monthlyLimit REAL NOT NULL, "
            + "description TEXT NOT NULL DEFAULT '', "
            + "FOREIGN KEY(sourceId) REFERENCES payment_sources(id) ON DELETE CASCADE, "
            + "FOREIGN KEY(categoryId) REFERENCES categories(id) ON DELETE CASCADE)");
    db.execSQL(
        "INSERT INTO wallet_category_budgets_fix (id, sourceId, categoryId, monthlyLimit, description) "
            + "SELECT id, sourceId, categoryId, monthlyLimit, COALESCE(description, '') "
            + "FROM wallet_category_budgets");
    db.execSQL("DROP TABLE wallet_category_budgets");
    db.execSQL("ALTER TABLE wallet_category_budgets_fix RENAME TO wallet_category_budgets");
    db.execSQL(
        "CREATE UNIQUE INDEX IF NOT EXISTS index_wallet_category_budgets_sourceId_categoryId "
            + "ON wallet_category_budgets (sourceId, categoryId)");
  }

  private static boolean walletBudgetsHasColumn(SupportSQLiteDatabase db, String name) {
    try (android.database.Cursor c = db.query("PRAGMA table_info(wallet_category_budgets)")) {
      int colName = c.getColumnIndex("name");
      if (colName < 0) {
        return false;
      }
      while (c.moveToNext()) {
        if (name.equals(c.getString(colName))) {
          return true;
        }
      }
    }
    return false;
  }

  private static final Migration MIGRATION_8_9 =
      new Migration(8, 9) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
          db.execSQL("DROP TABLE IF EXISTS recurring_expenses");
        }
      };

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

  public abstract WalletBudgetGroupDao walletBudgetGroupDao();

  public abstract SalarySettingsDao salarySettingsDao();

  public abstract CreditDao creditDao();

  public abstract SpendPlanDao spendPlanDao();

  public abstract SpendPlanGroupDao spendPlanGroupDao();

  public abstract PlanCategoryFundDao planCategoryFundDao();

  public abstract PlanCategoryFundWalletDao planCategoryFundWalletDao();

  public abstract PlanCategoryFolderDao planCategoryFolderDao();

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
                      MIGRATION_7_8,
                      MIGRATION_8_9,
                      MIGRATION_9_10,
                      MIGRATION_10_11,
                      MIGRATION_11_12,
                      MIGRATION_12_13,
                      MIGRATION_13_14,
                      MIGRATION_14_15,
                      MIGRATION_15_16,
                      MIGRATION_16_17,
                      MIGRATION_17_18,
                      MIGRATION_18_19,
                      MIGRATION_19_20,
                      MIGRATION_20_21,
                      MIGRATION_21_22,
                      MIGRATION_22_23,
                      MIGRATION_23_24,
                      MIGRATION_24_25,
                      MIGRATION_25_26)
                  .allowMainThreadQueries()
                  .build();
        }
      }
    }
    return INSTANCE;
  }
}
