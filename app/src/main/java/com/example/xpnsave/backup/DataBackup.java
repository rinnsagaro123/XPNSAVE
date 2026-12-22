package com.example.xpnsave.backup;

import com.example.xpnsave.data.AppDatabase;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.CategoryBudget;
import com.example.xpnsave.data.CreditEntry;
import com.example.xpnsave.data.ExpenseTransaction;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.SalarySettings;
import com.example.xpnsave.data.PlanCategoryFolder;
import com.example.xpnsave.data.PlanCategoryFund;
import com.example.xpnsave.data.PlanCategoryFundWallet;
import com.example.xpnsave.data.SpendPlanGroup;
import com.example.xpnsave.data.SpendPlanItem;
import com.example.xpnsave.data.SpendPlanLegacySeeds;
import com.example.xpnsave.data.WalletBudgetGroup;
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
        "walletBudgetGroups",
        toJsonArray(database.walletBudgetGroupDao().getAll(), DataBackup::walletBudgetGroupToJson));
    root.put(
        "walletCategoryBudgets",
        toJsonArray(database.walletBudgetDao().getAll(), DataBackup::walletBudgetToJson));
    SalarySettings salary = database.salarySettingsDao().get();
    if (salary != null) {
      root.put("salarySettings", salaryToJson(salary));
    }
    root.put("credits", toJsonArray(database.creditDao().getAll(), DataBackup::creditToJson));
    root.put(
        "spendPlanGroups",
        toJsonArray(database.spendPlanGroupDao().getAll(), DataBackup::spendPlanGroupToJson));
    root.put(
        "spendPlanItems",
        toJsonArray(database.spendPlanDao().getAll(), DataBackup::spendPlanToJson));
    root.put(
        "planCategoryFolders",
        toJsonArray(
            database.planCategoryFolderDao().getAll(), DataBackup::planCategoryFolderToJson));
    root.put(
        "planCategoryFunds",
        toJsonArray(database.planCategoryFundDao().getAll(), DataBackup::planCategoryFundToJson));
    root.put(
        "planCategoryFundWallets",
        toJsonArray(
            database.planCategoryFundWalletDao().getAllForBackup(),
            DataBackup::planCategoryFundWalletToJson));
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
    if (root.has("walletBudgetGroups") && !root.isNull("walletBudgetGroups")) {
      JSONArray walletGroups = root.getJSONArray("walletBudgetGroups");
      for (int i = 0; i < walletGroups.length(); i++) {
        database
            .walletBudgetGroupDao()
            .insert(walletBudgetGroupFromJson(walletGroups.getJSONObject(i)));
      }
    }
    JSONArray walletBudgets = root.getJSONArray("walletCategoryBudgets");
    java.util.HashMap<Long, Long> legacyGroupIdBySource = new java.util.HashMap<>();
    for (int i = 0; i < walletBudgets.length(); i++) {
      WalletCategoryBudget b = walletBudgetFromJson(walletBudgets.getJSONObject(i));
      if (b.groupId <= 0) {
        Long cached = legacyGroupIdBySource.get(b.sourceId);
        if (cached == null) {
          WalletBudgetGroup legacy =
              new WalletBudgetGroup(b.sourceId, "My budgets", 0, 0);
          legacy.createdAtMillis = System.currentTimeMillis();
          long id = database.walletBudgetGroupDao().insert(legacy);
          legacyGroupIdBySource.put(b.sourceId, id);
          b.groupId = id;
        } else {
          b.groupId = cached;
        }
      }
      database.walletBudgetDao().insert(b);
    }
    if (root.has("salarySettings") && !root.isNull("salarySettings")) {
      database.salarySettingsDao().insert(salaryFromJson(root.getJSONObject("salarySettings")));
    }
    if (root.has("credits") && !root.isNull("credits")) {
      JSONArray credits = root.getJSONArray("credits");
      for (int i = 0; i < credits.length(); i++) {
        database.creditDao().insert(creditFromJson(credits.getJSONObject(i)));
      }
    }
    if (root.has("spendPlanGroups") && !root.isNull("spendPlanGroups")) {
      JSONArray groups = root.getJSONArray("spendPlanGroups");
      for (int i = 0; i < groups.length(); i++) {
        database.spendPlanGroupDao().insert(spendPlanGroupFromJson(groups.getJSONObject(i)));
      }
    }
    if (root.has("spendPlanItems") && !root.isNull("spendPlanItems")) {
      JSONArray plans = root.getJSONArray("spendPlanItems");
      for (int i = 0; i < plans.length(); i++) {
        database.spendPlanDao().insert(spendPlanFromJson(plans.getJSONObject(i)));
      }
    }
    SpendPlanLegacySeeds.clearEmptyLegacySeedGroups(database);
    if (root.has("planCategoryFolders") && !root.isNull("planCategoryFolders")) {
      JSONArray folders = root.getJSONArray("planCategoryFolders");
      for (int i = 0; i < folders.length(); i++) {
        database
            .planCategoryFolderDao()
            .insert(planCategoryFolderFromJson(folders.getJSONObject(i)));
      }
    }
    if (root.has("planCategoryFunds") && !root.isNull("planCategoryFunds")) {
      JSONArray funds = root.getJSONArray("planCategoryFunds");
      long legacyFolderId = ensureLegacyPlanCategoryFolder(database);
      for (int i = 0; i < funds.length(); i++) {
        PlanCategoryFund fund = planCategoryFundFromJson(funds.getJSONObject(i));
        if (fund.folderId <= 0) {
          fund.folderId = legacyFolderId;
        }
        database.planCategoryFundDao().insert(fund);
      }
    }
    if (root.has("planCategoryFundWallets") && !root.isNull("planCategoryFundWallets")) {
      JSONArray rows = root.getJSONArray("planCategoryFundWallets");
      for (int i = 0; i < rows.length(); i++) {
        database
            .planCategoryFundWalletDao()
            .insert(planCategoryFundWalletFromJson(rows.getJSONObject(i)));
      }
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
    if (t.creditEntryId != null) {
      o.put("creditEntryId", t.creditEntryId);
    } else {
      o.put("creditEntryId", JSONObject.NULL);
    }
    if (t.spendPlanItemId != null) {
      o.put("spendPlanItemId", t.spendPlanItemId);
    } else {
      o.put("spendPlanItemId", JSONObject.NULL);
    }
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
    if (o.isNull("creditEntryId")) {
      t.creditEntryId = null;
    } else {
      t.creditEntryId = o.getLong("creditEntryId");
    }
    if (o.isNull("spendPlanItemId")) {
      t.spendPlanItemId = null;
    } else {
      t.spendPlanItemId = o.getLong("spendPlanItemId");
    }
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

  private static JSONObject walletBudgetGroupToJson(WalletBudgetGroup g) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", g.id);
    o.put("sourceId", g.sourceId);
    o.put("title", g.title);
    o.put("budgetAmount", g.budgetAmount);
    o.put("sortOrder", g.sortOrder);
    o.put("createdAtMillis", g.createdAtMillis);
    return o;
  }

  private static WalletBudgetGroup walletBudgetGroupFromJson(JSONObject o) throws Exception {
    WalletBudgetGroup g = new WalletBudgetGroup();
    g.id = o.getLong("id");
    g.sourceId = o.getLong("sourceId");
    g.title = o.getString("title");
    g.budgetAmount = o.getDouble("budgetAmount");
    g.sortOrder = o.getInt("sortOrder");
    g.createdAtMillis = o.getLong("createdAtMillis");
    return g;
  }

  private static JSONObject walletBudgetToJson(WalletCategoryBudget b) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", b.id);
    o.put("sourceId", b.sourceId);
    o.put("groupId", b.groupId);
    o.put("categoryId", b.categoryId);
    o.put("monthlyLimit", b.monthlyLimit);
    if (b.description != null && !b.description.isEmpty()) {
      o.put("description", b.description);
    }
    return o;
  }

  private static WalletCategoryBudget walletBudgetFromJson(JSONObject o) throws Exception {
    WalletCategoryBudget b = new WalletCategoryBudget();
    b.id = o.getLong("id");
    b.sourceId = o.getLong("sourceId");
    b.groupId = o.optLong("groupId", 0);
    b.categoryId = o.getLong("categoryId");
    b.monthlyLimit = o.getDouble("monthlyLimit");
    if (o.has("description") && !o.isNull("description")) {
      b.description = o.getString("description");
    }
    return b;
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

  private static JSONObject creditToJson(CreditEntry c) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", c.id);
    o.put("creditorName", c.creditorName);
    o.put("amountOwed", c.amountOwed);
    o.put("note", c.note != null ? c.note : "");
    o.put("updatedAtMillis", c.updatedAtMillis);
    o.put("paidAtMillis", c.paidAtMillis);
    o.put("originalAmount", c.originalAmount);
    o.put("dateMillis", c.dateMillis);
    return o;
  }

  private static CreditEntry creditFromJson(JSONObject o) throws Exception {
    CreditEntry c = new CreditEntry();
    c.id = o.getLong("id");
    c.creditorName = o.getString("creditorName");
    c.amountOwed = o.getDouble("amountOwed");
    c.note = o.optString("note", "");
    c.updatedAtMillis = o.optLong("updatedAtMillis", 0);
    c.paidAtMillis = o.optLong("paidAtMillis", 0);
    c.originalAmount = o.optDouble("originalAmount", c.amountOwed);
    if (c.originalAmount <= 0 && c.amountOwed > 0) {
      c.originalAmount = c.amountOwed;
    }
    c.dateMillis = o.optLong("dateMillis", c.updatedAtMillis);
    if (c.dateMillis <= 0) {
      c.dateMillis = c.updatedAtMillis > 0 ? c.updatedAtMillis : System.currentTimeMillis();
    }
    return c;
  }

  private static JSONObject spendPlanGroupToJson(SpendPlanGroup group) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", group.id);
    o.put("title", group.title);
    o.put("budgetAmount", group.budgetAmount);
    o.put("sortOrder", group.sortOrder);
    o.put("createdAtMillis", group.createdAtMillis);
    return o;
  }

  private static SpendPlanGroup spendPlanGroupFromJson(JSONObject o) throws Exception {
    SpendPlanGroup group = new SpendPlanGroup();
    group.id = o.getLong("id");
    group.title = o.getString("title");
    group.budgetAmount = o.optDouble("budgetAmount", 0);
    group.sortOrder = o.optInt("sortOrder", 0);
    group.createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis());
    return group;
  }

  private static JSONObject spendPlanToJson(SpendPlanItem item) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", item.id);
    o.put("groupId", item.groupId);
    o.put("title", item.title);
    o.put("estimatedAmount", item.estimatedAmount);
    o.put("paidAmount", item.paidAmount);
    o.put("note", item.note != null ? item.note : "");
    o.put("done", item.done);
    o.put("createdAtMillis", item.createdAtMillis);
    o.put("updatedAtMillis", item.updatedAtMillis);
    return o;
  }

  private static SpendPlanItem spendPlanFromJson(JSONObject o) throws Exception {
    SpendPlanItem item = new SpendPlanItem();
    item.id = o.getLong("id");
    item.groupId = o.optLong("groupId", 1);
    item.title = o.getString("title");
    item.estimatedAmount = o.optDouble("estimatedAmount", 0);
    item.paidAmount = o.optDouble("paidAmount", 0);
    if (item.paidAmount <= 0 && item.done && item.estimatedAmount > 0) {
      item.paidAmount = item.estimatedAmount;
    }
    item.note = o.optString("note", "");
    item.done = o.optBoolean("done", false);
    item.createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis());
    item.updatedAtMillis = o.optLong("updatedAtMillis", item.createdAtMillis);
    return item;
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

  private static long ensureLegacyPlanCategoryFolder(AppDatabase database) {
    List<PlanCategoryFolder> folders = database.planCategoryFolderDao().getAll();
    if (!folders.isEmpty()) {
      return folders.get(0).id;
    }
    return database
        .planCategoryFolderDao()
        .insert(new PlanCategoryFolder("My categories", 0));
  }

  private static JSONObject planCategoryFolderToJson(PlanCategoryFolder folder) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", folder.id);
    o.put("title", folder.title);
    o.put("sortOrder", folder.sortOrder);
    o.put("createdAtMillis", folder.createdAtMillis);
    return o;
  }

  private static PlanCategoryFolder planCategoryFolderFromJson(JSONObject o) throws Exception {
    PlanCategoryFolder folder = new PlanCategoryFolder();
    folder.id = o.getLong("id");
    folder.title = o.getString("title");
    folder.sortOrder = o.getInt("sortOrder");
    folder.createdAtMillis = o.getLong("createdAtMillis");
    return folder;
  }

  private static JSONObject planCategoryFundToJson(PlanCategoryFund f) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", f.id);
    o.put("categoryId", f.categoryId);
    o.put("folderId", f.folderId);
    o.put("targetAmount", f.targetAmount);
    o.put("sortOrder", f.sortOrder);
    o.put("createdAtMillis", f.createdAtMillis);
    return o;
  }

  private static PlanCategoryFund planCategoryFundFromJson(JSONObject o) throws Exception {
    PlanCategoryFund f = new PlanCategoryFund();
    f.id = o.getLong("id");
    f.categoryId = o.getLong("categoryId");
    f.folderId = o.optLong("folderId", 0);
    f.targetAmount = o.getDouble("targetAmount");
    f.sortOrder = o.getInt("sortOrder");
    f.createdAtMillis = o.getLong("createdAtMillis");
    return f;
  }

  private static JSONObject planCategoryFundWalletToJson(PlanCategoryFundWallet row)
      throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", row.id);
    o.put("fundId", row.fundId);
    o.put("sourceId", row.sourceId);
    o.put("amount", row.amount);
    if (row.note != null && !row.note.isEmpty()) {
      o.put("note", row.note);
    }
    return o;
  }

  private static PlanCategoryFundWallet planCategoryFundWalletFromJson(JSONObject o)
      throws Exception {
    PlanCategoryFundWallet row = new PlanCategoryFundWallet();
    row.id = o.getLong("id");
    row.fundId = o.getLong("fundId");
    row.sourceId = o.getLong("sourceId");
    row.amount = o.getDouble("amount");
    if (o.has("note") && !o.isNull("note")) {
      row.note = o.getString("note");
    }
    return row;
  }
}