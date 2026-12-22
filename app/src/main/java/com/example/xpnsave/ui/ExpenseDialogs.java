package com.example.xpnsave.ui;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;

import com.example.xpnsave.R;
import com.example.xpnsave.data.BudgetWithProgress;
import com.example.xpnsave.data.WalletCategoryBudget;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.DropdownUi;
import com.example.xpnsave.util.KeyboardUtil;
import com.example.xpnsave.util.MoneyFormat;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public final class ExpenseDialogs {

  public interface OnSaved {
    void onSaved();
  }

  private ExpenseDialogs() {}

  public static void showCategoryDialog(
      FragmentActivity host,
      ExpenseRepository repository,
      @Nullable Category existing,
      OnSaved onSaved) {
    android.view.View dialogView =
        LayoutInflater.from(host).inflate(R.layout.dialog_category, null);
    TextInputEditText nameField = dialogView.findViewById(R.id.categoryNameInput);

    if (existing != null) {
      nameField.setText(existing.name);
    }

    DialogUi.show(
        new AlertDialog.Builder(host)
            .setTitle(existing == null ? R.string.add_category : R.string.edit_category)
            .setView(dialogView)
            .setPositiveButton(
                existing == null ? R.string.add : R.string.save,
                (d, w) -> {
                  String name =
                      nameField.getText() != null ? nameField.getText().toString().trim() : "";
                  if (TextUtils.isEmpty(name)) {
                    return;
                  }
                  if (existing == null) {
                    repository.addCategory(name, Category.DEFAULT_COLOR_HEX);
                  } else {
                    existing.name = name;
                    repository.updateCategory(existing);
                  }
                  if (onSaved != null) {
                    onSaved.onSaved();
                  }
                })
            .setNegativeButton(android.R.string.cancel, null));
  }

  public static void showBudgetDialog(
      FragmentActivity host,
      ExpenseRepository repository,
      @Nullable Category existing,
      OnSaved onSaved) {
    android.view.View dialogView =
        LayoutInflater.from(host).inflate(R.layout.dialog_budget, null);
    MaterialAutoCompleteTextView categoryDropdown =
        dialogView.findViewById(R.id.budgetCategoryDropdown);
    TextInputEditText limitField = dialogView.findViewById(R.id.budgetLimitInput);

    List<Category> categories = repository.getCategories();
    List<String> names = new ArrayList<>();
    for (Category c : categories) {
      names.add(c.name);
    }
    categoryDropdown.setAdapter(
        new ArrayAdapter<>(host, android.R.layout.simple_list_item_1, names));
    DropdownUi.limitDropDownHeight(categoryDropdown);

    if (existing != null) {
      categoryDropdown.setText(existing.name, false);
      for (BudgetWithProgress row : repository.getBudgetsWithProgress()) {
        if (row.category != null && row.category.id == existing.id) {
          limitField.setText(String.valueOf(row.budget.monthlyLimit));
          break;
        }
      }
    } else if (!names.isEmpty()) {
      categoryDropdown.setText(names.get(0), false);
    }

    DialogUi.show(
        new AlertDialog.Builder(host)
            .setTitle(R.string.set_budget)
            .setView(dialogView)
            .setPositiveButton(
                R.string.save,
                (d, w) -> {
                  String name = categoryDropdown.getText().toString().trim();
                  String limitStr =
                      limitField.getText() != null ? limitField.getText().toString().trim() : "";
                  long categoryId = -1;
                  for (Category c : categories) {
                    if (c.name.equals(name)) {
                      categoryId = c.id;
                      break;
                    }
                  }
                  if (categoryId < 0) {
                    return;
                  }
                  double limit;
                  try {
                    limit = Double.parseDouble(limitStr);
                  } catch (NumberFormatException e) {
                    return;
                  }
                  repository.setCategoryBudget(categoryId, limit);
                  if (onSaved != null) {
                    onSaved.onSaved();
                  }
                })
            .setNegativeButton(android.R.string.cancel, null));
  }

  public static void showWalletBudgetDialog(
      FragmentActivity host,
      ExpenseRepository repository,
      long sourceId,
      long groupId,
      @Nullable Category existing,
      OnSaved onSaved) {
    PaymentSource wallet = repository.getPaymentSource(sourceId);
    String walletName = wallet != null ? wallet.name : "—";

    android.view.View dialogView =
        LayoutInflater.from(host).inflate(R.layout.dialog_wallet_budget, null);
    TextView hint = dialogView.findViewById(R.id.walletBudgetDialogHint);
    hint.setText(host.getString(R.string.wallet_budget_dialog_hint, walletName));

    MaterialAutoCompleteTextView categoryDropdown =
        dialogView.findViewById(R.id.budgetCategoryDropdown);
    TextInputEditText limitField = dialogView.findViewById(R.id.budgetLimitInput);
    TextInputEditText budgetDescription =
        dialogView.findViewById(R.id.walletBudgetDescriptionInput);

    List<String> names =
        CategoryPickerHelper.categoryNamesForExpensePicker(repository, sourceId);
    categoryDropdown.setAdapter(
        new ArrayAdapter<>(host, android.R.layout.simple_list_item_1, names));
    DropdownUi.limitDropDownHeight(categoryDropdown);
    KeyboardUtil.setupEditableExposedDropdown(categoryDropdown, limitField, budgetDescription);

    boolean editing = existing != null;
    final long originalCategoryId = editing ? existing.id : -1L;
    if (editing) {
      categoryDropdown.setText(existing.name, false);
      WalletCategoryBudget budget = repository.getWalletCategoryBudget(sourceId, existing.id);
      if (budget != null) {
        limitField.setText(String.valueOf(budget.monthlyLimit));
        if (budget.description != null && !budget.description.isEmpty()) {
          budgetDescription.setText(budget.description);
        }
      }
    } else if (!names.isEmpty()) {
      categoryDropdown.setText(names.get(0), false);
    }

    AlertDialog.Builder builder =
        new AlertDialog.Builder(host)
            .setTitle(host.getString(R.string.wallet_budget_dialog_title, walletName))
            .setView(dialogView)
            .setPositiveButton(
                R.string.save,
                (d, w) -> {
                  String name = categoryDropdown.getText().toString().trim();
                  String limitStr =
                      limitField.getText() != null ? limitField.getText().toString().trim() : "";
                  String note =
                      budgetDescription.getText() != null
                          ? budgetDescription.getText().toString().trim()
                          : "";
                  if (TextUtils.isEmpty(name)) {
                    Toast.makeText(host, R.string.category_name_required, Toast.LENGTH_SHORT)
                        .show();
                    return;
                  }
                  long categoryId;
                  if (editing) {
                    categoryId = originalCategoryId;
                    if (!name.equalsIgnoreCase(existing.name)) {
                      if (repository.isCategoryNameTaken(name, existing.id)) {
                        Toast.makeText(host, R.string.category_name_taken, Toast.LENGTH_SHORT)
                            .show();
                        return;
                      }
                      existing.name = name;
                      repository.updateCategory(existing);
                    }
                  } else {
                    categoryId = repository.resolveOrCreateCategoryId(name);
                    if (categoryId < 0) {
                      return;
                    }
                    if (repository.getWalletCategoryBudget(sourceId, categoryId) != null) {
                      Toast.makeText(host, R.string.wallet_budget_duplicate, Toast.LENGTH_SHORT)
                          .show();
                      return;
                    }
                  }
                  double limit;
                  try {
                    limit = Double.parseDouble(limitStr);
                  } catch (NumberFormatException e) {
                    return;
                  }
                  if (limit <= 0) {
                    return;
                  }
                  if (!editing && groupId <= 0) {
                    Toast.makeText(host, R.string.wallet_budget_group_required, Toast.LENGTH_SHORT)
                        .show();
                    return;
                  }
                  repository.setWalletCategoryBudget(sourceId, groupId, categoryId, limit, note);
                  if (onSaved != null) {
                    onSaved.onSaved();
                  }
                })
            .setNegativeButton(android.R.string.cancel, null);

    if (editing) {
      builder.setNeutralButton(
          R.string.delete,
          (d, w) ->
              DialogUi.show(
                  new AlertDialog.Builder(host)
                      .setTitle(R.string.delete_wallet_budget_title)
                      .setMessage(
                          host.getString(
                              R.string.delete_wallet_budget_message, existing.name, walletName))
                      .setPositiveButton(
                          R.string.delete,
                          (confirm, which) -> {
                            repository.deleteWalletCategoryBudget(sourceId, existing.id);
                            if (onSaved != null) {
                              onSaved.onSaved();
                            }
                          })
                      .setNegativeButton(android.R.string.cancel, null)));
    }

    DialogUi.show(builder);
  }

  private static long resolveCategoryId(List<Category> categories, String name) {
    String trimmed = name.trim();
    for (Category c : categories) {
      if (c.name.equals(trimmed)) {
        return c.id;
      }
    }
    return -1;
  }

  private static long resolveSourceId(List<PaymentSource> sources, String name) {
    String trimmed = name.trim();
    for (PaymentSource s : sources) {
      if (s.name.equals(trimmed)) {
        return s.id;
      }
    }
    return -1;
  }
}
