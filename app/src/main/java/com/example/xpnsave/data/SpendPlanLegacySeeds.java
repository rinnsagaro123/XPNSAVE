package com.example.xpnsave.data;

import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.List;

/** Legacy default spend-plan buckets from migration 19→20; removed when still empty. */
public final class SpendPlanLegacySeeds {

  public static final String TITLE_INITIAL_FUTURE = "Initial future expenses";
  public static final String TITLE_NEXT_YEAR = "Next year expenses";

  private SpendPlanLegacySeeds() {}

  public static void clearEmptyLegacySeedGroups(SupportSQLiteDatabase db) {
    db.execSQL(
        "DELETE FROM spend_plan_groups "
            + "WHERE title IN ('"
            + TITLE_INITIAL_FUTURE
            + "', '"
            + TITLE_NEXT_YEAR
            + "') "
            + "AND budgetAmount = 0 "
            + "AND id NOT IN (SELECT DISTINCT groupId FROM spend_plan_items)");
  }

  public static void clearEmptyLegacySeedGroups(AppDatabase database) {
    for (SpendPlanGroup group : database.spendPlanGroupDao().getAll()) {
      if (!isLegacySeedTitle(group.title)) {
        continue;
      }
      if (group.budgetAmount > 0.005) {
        continue;
      }
      List<SpendPlanItem> items = database.spendPlanDao().getByGroup(group.id);
      if (items.isEmpty()) {
        database.spendPlanGroupDao().delete(group);
      }
    }
  }

  private static boolean isLegacySeedTitle(String title) {
    return TITLE_INITIAL_FUTURE.equals(title) || TITLE_NEXT_YEAR.equals(title);
  }
}