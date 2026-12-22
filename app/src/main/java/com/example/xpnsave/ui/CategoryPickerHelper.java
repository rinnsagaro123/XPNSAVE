package com.example.xpnsave.ui;

import android.content.Context;
import android.widget.Toast;

import com.example.xpnsave.R;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.WalletCategoryBudget;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Resolve purpose/category names when logging or budgeting (pick existing or create new). */
public final class CategoryPickerHelper {

  private CategoryPickerHelper() {}

  public static List<String> categoryNamesForExpensePicker(
      ExpenseRepository repository, long preferredSourceId) {
    Set<String> names = new LinkedHashSet<>();
    if (preferredSourceId > 0) {
      for (WalletCategoryBudget budget : repository.getWalletCategoryBudgets(preferredSourceId)) {
        Category category = findCategory(repository, budget.categoryId);
        if (category != null) {
          names.add(category.name);
        }
      }
    }
    for (Category category : repository.getCategories()) {
      names.add(category.name);
    }
    return new ArrayList<>(names);
  }

  private static Category findCategory(ExpenseRepository repository, long categoryId) {
    for (Category category : repository.getCategories()) {
      if (category.id == categoryId) {
        return category;
      }
    }
    return null;
  }

  public static long findCategoryId(ExpenseRepository repository, String categoryName) {
    if (categoryName == null || categoryName.trim().isEmpty()) {
      return -1;
    }
    String trimmed = categoryName.trim();
    for (Category category : repository.getCategories()) {
      if (category.name.equals(trimmed)) {
        return category.id;
      }
    }
    return -1;
  }

  public static long resolveCategoryIdOrWarn(
      Context context, ExpenseRepository repository, String categoryName) {
    long id = repository.resolveOrCreateCategoryId(categoryName);
    if (id < 0) {
      Toast.makeText(context, R.string.category_name_required, Toast.LENGTH_SHORT).show();
    }
    return id;
  }
}