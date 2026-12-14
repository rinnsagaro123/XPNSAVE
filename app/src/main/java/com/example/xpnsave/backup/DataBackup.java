package com.example.xpnsave.backup;

import com.example.xpnsave.data.AppDatabase;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.CategoryBudget;
import com.example.xpnsave.data.ExpenseTransaction;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.RecurringExpense;
import com.example.xpnsave.data.SalarySettings;
import com.example.xpnsave.data.WalletCategoryBudget;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/** JSON export/import for local backup files. */
public final class DataBackup {

  public static final int FORMAT_VERSION = 1;

  private DataBackup() {}

  public static String exportJson(AppDatabase database) throws Exception {
    JSONObject root = new JSONObject();
    root.put("version", FORMAT_VERSION);
    root.put("exportedAtMillis", System.currentTimeMillis());
    root.put("categories", toJsonArray(database.categoryDao().getAll(), DataBackup::categoryToJson));
    root.put(
        "paymentSources",
        toJsonArray(database.paymentSourceDao().getAll(), DataBackup::paymentSourceToJson));
    root.put(
        "transactions",
        toJsonArray(database.expenseDao().getAllForBackup(), DataBackup::transactionToJson));
    root.put(
        "categoryBudgets",
        toJsonArray(database.budgetDao().getAll(), DataBackup::categoryBudgetToJson));
    root.put(
        "walletCategoryBudgets",
        toJsonArray(database.walletBudgetDao().getAll(), DataBackup::walletBudgetToJson));
    root.put(
        "recurringExpenses",
        toJsonArray(database.recurringExpenseDao().getAll(), DataBackup::recurringToJson));
    SalarySettings salary = database.salarySettingsDao().get();
    if (salary != null) {
      root.put("salarySettings", salaryToJson(salary));
    }
    return root.toString(2);
  }

  public static void importJson(AppDatabase database, String json) throws Exception {
    JSONObject root = new JSONObject(json);
    int version = root.getInt("version");
    if (version != FORMAT_VERSION) {
      throw new IllegalArgumentException("Unsupported backup version: " + version);
    }
    database.runInTransaction(
        () -> {
          try {
            database.clearAllTables();
            insertAll(database, root);
          } catch (Exception e) {
            throw new RuntimeException(e);
          }
        });
  }

  private static void insertAll(AppDatabase database, JSONObject root) throws Exception {
    JSONArray categories = root.getJSONArray("categories");
    for (int i = 0; i < categories.length(); i++) {
      database.categoryDao().insert(categoryFromJson(categories.getJSONObject(i)));
    }
    JSONArray sources = root.getJSONArray("paymentSources");
    for (int i = 0; i < sources.length(); i++) {
      database.paymentSourceDao().insert(paymentSourceFromJson(sources.getJSONObject(i)));
    }
    JSONArray transactions = root.getJSONArray("transactions");
    for (int i = 0; i < transactions.length(); i++) {
      database.expenseDao().insert(transactionFromJson(transactions.getJSONObject(i)));
    }
    JSONArray categoryBudgets = root.getJSONArray("categoryBudgets");
    for (int i = 0; i < categoryBudgets.length(); i++) {
      database.budgetDao().upsert(categoryBudgetFromJson(categoryBudgets.getJSONObject(i)));
    }
    JSONArray walletBudgets = root.getJSONArray("walletCategoryBudgets");
    for (int i = 0; i < walletBudgets.length(); i++) {
      database.walletBudgetDao().insert(walletBudgetFromJson(walletBudgets.getJSONObject(i)));
    }
    JSONArray recurring = root.getJSONArray("recurringExpenses");
    for (int i = 0; i < recurring.length(); i++) {
      database.recurringExpenseDao().insert(recurringFromJson(recurring.getJSONObject(i)));
    }
    if (root.has("salarySettings") && !root.isNull("salarySettings")) {
      database.salarySettingsDao().insert(salaryFromJson(root.getJSONObject("salarySettings")));
    }
  }

  private interface JsonWriter<T> {
    JSONObject write(T item) throws Exception;
  }

  private static <T> JSONArray toJsonArray(List<T> items, JsonWriter<T> writer) throws Exception {
    JSONArray array = new JSONArray();
    for (T item : items) {
      array.put(writer.write(item));
    }
    return array;
  }

  private static JSONObject categoryToJson(Category c) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", c.id);
    o.put("name", c.name);
    o.put("colorHex", c.colorHex);
    return o;
  }

  private static Category categoryFromJson(JSONObject o) throws Exception {
    Category c = new Category();
    c.id = o.getLong("id");
    c.name = o.getString("name");
    c.colorHex = o.optString("colorHex", "#6B7280");
    return c;
  }

  private static JSONObject paymentSourceToJson(PaymentSource s) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", s.id);
    o.put("name", s.name);
    o.put("balance", s.balance);
    o.put("openingBalance", s.openingBalance);
    return o;
  }

  private static PaymentSource paymentSourceFromJson(JSONObject o) throws Exception {
    PaymentSource s = new PaymentSource();
    s.id = o.getLong("id");
    s.name = o.getString("name");
    s.balance = o.getDouble("balance");
    s.openingBalance = o.optDouble("openingBalance", s.balance);
    return s;
  }

  private static JSONObject transactionToJson(ExpenseTransaction t) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", t.id);
    o.put("description", t.description);
    o.put("amount", t.amount);
    if (t.categoryId != null) {
      o.put("categoryId", t.categoryId);
    } else {
      o.put("categoryId", JSONObject.NULL);
    }
    o.put("sourceId", t.sourceId);
    o.put("timestampMillis", t.timestampMillis);
    o.put("transactionType", t.transactionType);
    if (t.transferToSourceId != null) {
      o.put("transferToSourceId", t.transferToSourceId);
    } else {
      o.put("transferToSourceId", JSONObject.NULL);
    }
    o.put("archivedAtMillis", t.archivedAtMillis);
    return o;
  }

  private static ExpenseTransaction transactionFromJson(JSONObject o) throws Exception {
    ExpenseTransaction t = new ExpenseTransaction();
    t.id = o.getLong("id");
    t.description = o.optString("description", null);
    t.amount = o.getDouble("amount");
    if (o.isNull("categoryId")) {
      t.categoryId = null;
    } else {
      t.categoryId = o.getLong("categoryId");
    }
    t.sourceId = o.getLong("sourceId");
    t.timestampMillis = o.getLong("timestampMillis");
    t.transactionType = o.optString("transactionType", "EXPENSE");
    if (o.isNull("transferToSourceId")) {
      t.transferToSourceId = null;
    } else {
      t.transferToSourceId = o.getLong("transferToSourceId");
    }
    t.archivedAtMillis = o.optLong("archivedAtMillis", 0);
    return t;
  }

  private static JSONObject categoryBudgetToJson(CategoryBudget b) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", b.id);
    o.put("categoryId", b.categoryId);
    o.put("monthlyLimit", b.monthlyLimit);
    return o;
  }

  private static CategoryBudget categoryBudgetFromJson(JSONObject o) throws Exception {
    CategoryBudget b = new CategoryBudget();
    b.id = o.getLong("id");
    b.categoryId = o.getLong("categoryId");
    b.monthlyLimit = o.getDouble("monthlyLimit");
    return b;
  }

  private static JSONObject walletBudgetToJson(WalletCategoryBudget b) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", b.id);
    o.put("sourceId", b.sourceId);
    o.put("categoryId", b.categoryId);
    o.put("monthlyLimit", b.monthlyLimit);
    return o;
  }

  private static WalletCategoryBudget walletBudgetFromJson(JSONObject o) throws Exception {
    WalletCategoryBudget b = new WalletCategoryBudget();
    b.id = o.getLong("id");
    b.sourceId = o.getLong("sourceId");
    b.categoryId = o.getLong("categoryId");
    b.monthlyLimit = o.getDouble("monthlyLimit");
    return b;
  }

  private static JSONObject recurringToJson(RecurringExpense r) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", r.id);
    o.put("description", r.description);
    o.put("amount", r.amount);
    o.put("categoryId", r.categoryId);
    o.put("sourceId", r.sourceId);
    o.put("intervalType", r.intervalType);
    o.put("dayOfMonth", r.dayOfMonth);
    o.put("dayOfWeek", r.dayOfWeek);
    o.put("active", r.active);
    o.put("lastPostedMillis", r.lastPostedMillis);
    return o;
  }

  private static RecurringExpense recurringFromJson(JSONObject o) throws Exception {
    RecurringExpense r = new RecurringExpense();
    r.id = o.getLong("id");
    r.description = o.optString("description", null);
    r.amount = o.getDouble("amount");
    r.categoryId = o.getLong("categoryId");
    r.sourceId = o.getLong("sourceId");
    r.intervalType = o.optString("intervalType", RecurringExpense.INTERVAL_MONTHLY);
    r.dayOfMonth = o.optInt("dayOfMonth", 1);
    r.dayOfWeek = o.optInt("dayOfWeek", 1);
    r.active = o.optBoolean("active", true);
    r.lastPostedMillis = o.optLong("lastPostedMillis", 0);
    return r;
  }

  private static JSONObject salaryToJson(SalarySettings s) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", s.id);
    o.put("active", s.active);
    o.put("amount", s.amount);
    o.put("sourceId", s.sourceId);
    o.put("intervalType", s.intervalType);
    o.put("dayOfMonth", s.dayOfMonth);
    o.put("biweeklyAnchorMillis", s.biweeklyAnchorMillis);
    o.put("deductRecurringOnSalary", s.deductRecurringOnSalary);
    o.put("lastPostedMillis", s.lastPostedMillis);
    return o;
  }

  private static SalarySettings salaryFromJson(JSONObject o) throws Exception {
    SalarySettings s = new SalarySettings();
    s.id = o.optLong("id", SalarySettings.SINGLETON_ID);
    s.active = o.optBoolean("active", false);
    s.amount = o.optDouble("amount", 0);
    s.sourceId = o.optLong("sourceId", 0);
    s.intervalType = o.optString("intervalType", SalarySettings.INTERVAL_MONTHLY);
    s.dayOfMonth = o.optInt("dayOfMonth", 15);
    s.biweeklyAnchorMillis = o.optLong("biweeklyAnchorMillis", 0);
    s.deductRecurringOnSalary = o.optBoolean("deductRecurringOnSalary", true);
    s.lastPostedMillis = o.optLong("lastPostedMillis", 0);
    return s;
  }
}