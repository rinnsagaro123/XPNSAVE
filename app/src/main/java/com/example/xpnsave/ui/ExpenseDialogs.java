package com.example.xpnsave.ui;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.widget.ArrayAdapter;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;

import com.example.xpnsave.R;
import com.example.xpnsave.data.BudgetWithProgress;
import com.example.xpnsave.data.WalletCategoryBudget;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.RecurringExpense;
import com.example.xpnsave.data.SalarySettings;
import com.example.xpnsave.util.DropdownUi;
import com.example.xpnsave.util.MoneyFormat;
import com.example.xpnsave.util.PayScheduleHelper;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import android.app.DatePickerDialog;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.switchmaterial.SwitchMaterial;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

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
        .setNegativeButton(android.R.string.cancel, null)
        .show();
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
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  public static void showWalletBudgetDialog(
      FragmentActivity host,
      ExpenseRepository repository,
      long sourceId,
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
    TextInputLayout categoryLayout = dialogView.findViewById(R.id.walletBudgetCategoryLayout);
    TextInputEditText limitField = dialogView.findViewById(R.id.budgetLimitInput);

    List<Category> categories = repository.getCategories();
    List<String> names = new ArrayList<>();
    for (Category c : categories) {
      names.add(c.name);
    }
    categoryDropdown.setAdapter(
        new ArrayAdapter<>(host, android.R.layout.simple_list_item_1, names));
    DropdownUi.limitDropDownHeight(categoryDropdown);

    boolean editing = existing != null;
    if (editing) {
      categoryDropdown.setText(existing.name, false);
      categoryDropdown.setEnabled(false);
      categoryLayout.setEnabled(false);
      WalletCategoryBudget budget = repository.getWalletCategoryBudget(sourceId, existing.id);
      if (budget != null) {
        limitField.setText(String.valueOf(budget.monthlyLimit));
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
                  long categoryId = editing ? existing.id : -1;
                  if (!editing) {
                    for (Category c : categories) {
                      if (c.name.equals(name)) {
                        categoryId = c.id;
                        break;
                      }
                    }
                  }
                  if (categoryId < 0) {
                    return;
                  }
                  if (!editing && repository.getWalletCategoryBudget(sourceId, categoryId) != null) {
                    Toast.makeText(host, R.string.wallet_budget_duplicate, Toast.LENGTH_SHORT)
                        .show();
                    return;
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
                  repository.setWalletCategoryBudget(sourceId, categoryId, limit);
                  if (onSaved != null) {
                    onSaved.onSaved();
                  }
                })
            .setNegativeButton(android.R.string.cancel, null);

    if (editing) {
      builder.setNeutralButton(
          R.string.delete,
          (d, w) ->
              new AlertDialog.Builder(host)
                  .setTitle(R.string.delete_wallet_budget_title)
                  .setMessage(
                      host.getString(R.string.delete_wallet_budget_message, existing.name, walletName))
                  .setPositiveButton(
                      R.string.delete,
                      (confirm, which) -> {
                        repository.deleteWalletCategoryBudget(sourceId, existing.id);
                        if (onSaved != null) {
                          onSaved.onSaved();
                        }
                      })
                  .setNegativeButton(android.R.string.cancel, null)
                  .show());
    }

    builder.show();
  }

  public static void showRecurringDialog(
      FragmentActivity host,
      ExpenseRepository repository,
      @Nullable RecurringExpense existing,
      OnSaved onSaved) {
    List<Category> categories = repository.getCategories();
    List<PaymentSource> sources = repository.getPaymentSources();
    if (categories.isEmpty() || sources.isEmpty()) {
      int message =
          categories.isEmpty()
              ? R.string.setup_needed_categories
              : R.string.setup_needed_sources;
      new AlertDialog.Builder(host)
          .setMessage(message)
          .setPositiveButton(android.R.string.ok, null)
          .show();
      return;
    }

    android.view.View dialogView =
        LayoutInflater.from(host).inflate(R.layout.dialog_recurring, null);
    TextInputEditText description = dialogView.findViewById(R.id.recurringDescription);
    TextInputEditText amount = dialogView.findViewById(R.id.recurringAmount);
    MaterialAutoCompleteTextView categoryDropdown =
        dialogView.findViewById(R.id.recurringCategoryDropdown);
    MaterialAutoCompleteTextView sourceDropdown =
        dialogView.findViewById(R.id.recurringSourceDropdown);
    MaterialAutoCompleteTextView intervalDropdown =
        dialogView.findViewById(R.id.recurringIntervalDropdown);
    TextInputLayout dayLayout = dialogView.findViewById(R.id.recurringDayLayout);
    TextInputEditText dayOfMonth = dialogView.findViewById(R.id.recurringDayOfMonth);

    List<String> categoryNames = new ArrayList<>();
    for (Category c : categories) {
      categoryNames.add(c.name);
    }
    List<String> sourceNames = new ArrayList<>();
    for (PaymentSource s : sources) {
      sourceNames.add(s.name);
    }
    List<String> intervals =
        Arrays.asList(
            host.getString(R.string.recurrence_monthly),
            host.getString(R.string.recurrence_biweekly),
            host.getString(R.string.recurrence_weekly));

    categoryDropdown.setAdapter(
        new ArrayAdapter<>(host, android.R.layout.simple_list_item_1, categoryNames));
    sourceDropdown.setAdapter(
        new ArrayAdapter<>(host, android.R.layout.simple_list_item_1, sourceNames));
    intervalDropdown.setAdapter(
        new ArrayAdapter<>(host, android.R.layout.simple_list_item_1, intervals));
    DropdownUi.limitDropDownHeight(categoryDropdown);
    DropdownUi.limitDropDownHeight(sourceDropdown);
    DropdownUi.limitDropDownHeight(intervalDropdown);

    intervalDropdown.setOnItemClickListener(
        (parent, view, position, id) -> {
          boolean monthly = position == 0;
          dayLayout.setVisibility(monthly ? android.view.View.VISIBLE : android.view.View.GONE);
        });

    if (existing != null) {
      description.setText(existing.description);
      amount.setText(String.valueOf(existing.amount));
      for (Category c : categories) {
        if (c.id == existing.categoryId) {
          categoryDropdown.setText(c.name, false);
          break;
        }
      }
      for (PaymentSource s : sources) {
        if (s.id == existing.sourceId) {
          sourceDropdown.setText(s.name, false);
          break;
        }
      }
      if (RecurringExpense.INTERVAL_MONTHLY.equals(existing.intervalType)) {
        intervalDropdown.setText(host.getString(R.string.recurrence_monthly), false);
        dayLayout.setVisibility(android.view.View.VISIBLE);
        dayOfMonth.setText(String.valueOf(existing.dayOfMonth));
      } else if (RecurringExpense.INTERVAL_BIWEEKLY.equals(existing.intervalType)) {
        intervalDropdown.setText(host.getString(R.string.recurrence_biweekly), false);
        dayLayout.setVisibility(android.view.View.GONE);
      } else {
        intervalDropdown.setText(host.getString(R.string.recurrence_weekly), false);
        dayLayout.setVisibility(android.view.View.GONE);
      }
    } else {
      if (!categoryNames.isEmpty()) {
        categoryDropdown.setText(categoryNames.get(0), false);
      }
      if (!sourceNames.isEmpty()) {
        sourceDropdown.setText(sourceNames.get(0), false);
      }
      intervalDropdown.setText(host.getString(R.string.recurrence_monthly), false);
      dayLayout.setVisibility(android.view.View.VISIBLE);
      int today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
      dayOfMonth.setText(String.valueOf(Math.min(28, today)));
    }

    new AlertDialog.Builder(host)
        .setTitle(existing == null ? R.string.add_recurring : R.string.edit_recurring)
        .setView(dialogView)
        .setPositiveButton(
            R.string.save,
            (d, w) -> {
              String desc =
                  description.getText() != null ? description.getText().toString().trim() : "";
              String amountStr = amount.getText() != null ? amount.getText().toString().trim() : "";
              if (TextUtils.isEmpty(desc) || TextUtils.isEmpty(amountStr)) {
                return;
              }
              double value;
              try {
                value = Double.parseDouble(amountStr);
              } catch (NumberFormatException e) {
                return;
              }
              if (value <= 0) {
                return;
              }

              long categoryId = resolveCategoryId(categories, categoryDropdown.getText().toString());
              long sourceId = resolveSourceId(sources, sourceDropdown.getText().toString());
              if (categoryId < 0 || sourceId < 0) {
                return;
              }

              String interval =
                  resolveRecurringInterval(host, intervalDropdown.getText().toString().trim());
              boolean monthly = RecurringExpense.INTERVAL_MONTHLY.equals(interval);
              int day = 1;
              if (monthly) {
                try {
                  day =
                      Integer.parseInt(
                          dayOfMonth.getText() != null ? dayOfMonth.getText().toString() : "1");
                } catch (NumberFormatException ignored) {
                  day = 1;
                }
                day = Math.max(1, Math.min(28, day));
              }

              if (existing == null) {
                RecurringExpense recurring =
                    new RecurringExpense(
                        desc,
                        value,
                        categoryId,
                        sourceId,
                        interval,
                        day,
                        Calendar.getInstance().get(Calendar.DAY_OF_WEEK));
                repository.addRecurring(recurring);
              } else {
                existing.description = desc;
                existing.amount = value;
                existing.categoryId = categoryId;
                existing.sourceId = sourceId;
                existing.intervalType = interval;
                existing.dayOfMonth = day;
                repository.updateRecurring(existing);
              }
              if (onSaved != null) {
                onSaved.onSaved();
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  public static void showSalaryDialog(
      FragmentActivity host, ExpenseRepository repository, OnSaved onSaved) {
    List<PaymentSource> sources = repository.getPaymentSources();
    if (sources.isEmpty()) {
      Toast.makeText(host, R.string.salary_pick_wallet, Toast.LENGTH_SHORT).show();
      return;
    }

    SalarySettings settings = repository.getSalarySettings();
    android.view.View dialogView = LayoutInflater.from(host).inflate(R.layout.dialog_salary, null);
    TextInputEditText amountField = dialogView.findViewById(R.id.salaryAmountInput);
    MaterialAutoCompleteTextView walletDropdown =
        dialogView.findViewById(R.id.salaryWalletDropdown);
    MaterialAutoCompleteTextView intervalDropdown =
        dialogView.findViewById(R.id.salaryIntervalDropdown);
    TextInputLayout dayLayout = dialogView.findViewById(R.id.salaryDayLayout);
    TextInputEditText dayOfMonth = dialogView.findViewById(R.id.salaryDayOfMonth);
    LinearLayout biweeklyLayout = dialogView.findViewById(R.id.salaryBiweeklyLayout);
    TextView biweeklyDateLabel = dialogView.findViewById(R.id.salaryBiweeklyDateLabel);
    android.view.View pickBiweekly = dialogView.findViewById(R.id.salaryPickBiweeklyDate);
    SwitchMaterial deductRecurring = dialogView.findViewById(R.id.salaryDeductRecurringSwitch);

    List<String> walletNames = new ArrayList<>();
    for (PaymentSource s : sources) {
      walletNames.add(s.name);
    }
    walletDropdown.setAdapter(
        new ArrayAdapter<>(host, android.R.layout.simple_list_item_1, walletNames));

    List<String> intervals =
        Arrays.asList(
            host.getString(R.string.salary_interval_monthly),
            host.getString(R.string.salary_interval_biweekly));
    intervalDropdown.setAdapter(
        new ArrayAdapter<>(host, android.R.layout.simple_list_item_1, intervals));
    DropdownUi.limitDropDownHeight(walletDropdown);
    DropdownUi.limitDropDownHeight(intervalDropdown);

    final long[] biweeklyAnchor = {settings.biweeklyAnchorMillis};
    DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault());

    Runnable refreshScheduleUi =
        () -> {
          boolean monthly =
              host.getString(R.string.salary_interval_monthly)
                  .contentEquals(intervalDropdown.getText().toString().trim());
          dayLayout.setVisibility(monthly ? android.view.View.VISIBLE : android.view.View.GONE);
          biweeklyLayout.setVisibility(monthly ? android.view.View.GONE : android.view.View.VISIBLE);
          if (!monthly) {
            if (biweeklyAnchor[0] > 0) {
              biweeklyDateLabel.setText(dateFormat.format(new Date(biweeklyAnchor[0])));
            } else {
              biweeklyDateLabel.setText("—");
            }
          }
        };

    intervalDropdown.setOnItemClickListener((p, v, pos, id) -> refreshScheduleUi.run());

    pickBiweekly.setOnClickListener(
        v -> {
          Calendar cal = Calendar.getInstance();
          if (biweeklyAnchor[0] > 0) {
            cal.setTimeInMillis(biweeklyAnchor[0]);
          }
          new DatePickerDialog(
                  host,
                  (view, year, month, dayOfMonth1) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(year, month, dayOfMonth1, 0, 0, 0);
                    picked.set(Calendar.MILLISECOND, 0);
                    biweeklyAnchor[0] = PayScheduleHelper.startOfDayMillis(picked);
                    refreshScheduleUi.run();
                  },
                  cal.get(Calendar.YEAR),
                  cal.get(Calendar.MONTH),
                  cal.get(Calendar.DAY_OF_MONTH))
              .show();
        });

    if (settings.amount > 0) {
      amountField.setText(String.valueOf(settings.amount));
    }
    for (PaymentSource s : sources) {
      if (s.id == settings.sourceId) {
        walletDropdown.setText(s.name, false);
        break;
      }
    }
    if (settings.sourceId <= 0 && !walletNames.isEmpty()) {
      walletDropdown.setText(walletNames.get(0), false);
    }
    if (SalarySettings.INTERVAL_BIWEEKLY.equals(settings.intervalType)) {
      intervalDropdown.setText(host.getString(R.string.salary_interval_biweekly), false);
    } else {
      intervalDropdown.setText(host.getString(R.string.salary_interval_monthly), false);
    }
    dayOfMonth.setText(String.valueOf(Math.max(1, Math.min(28, settings.dayOfMonth))));
    deductRecurring.setChecked(settings.deductRecurringOnSalary);
    refreshScheduleUi.run();

    new AlertDialog.Builder(host)
        .setTitle(R.string.salary_configure)
        .setView(dialogView)
        .setPositiveButton(
            R.string.save,
            (d, w) -> {
              String amountStr =
                  amountField.getText() != null ? amountField.getText().toString().trim() : "";
              if (TextUtils.isEmpty(amountStr)) {
                return;
              }
              double amount;
              try {
                amount = Double.parseDouble(amountStr);
              } catch (NumberFormatException e) {
                return;
              }
              if (amount <= 0) {
                return;
              }
              long sourceId = resolveSourceId(sources, walletDropdown.getText().toString());
              if (sourceId < 0) {
                return;
              }
              boolean monthly =
                  host.getString(R.string.salary_interval_monthly)
                      .contentEquals(intervalDropdown.getText().toString().trim());
              settings.amount = amount;
              settings.sourceId = sourceId;
              settings.intervalType =
                  monthly ? SalarySettings.INTERVAL_MONTHLY : SalarySettings.INTERVAL_BIWEEKLY;
              if (monthly) {
                try {
                  settings.dayOfMonth =
                      Integer.parseInt(
                          dayOfMonth.getText() != null ? dayOfMonth.getText().toString() : "15");
                } catch (NumberFormatException ignored) {
                  settings.dayOfMonth = 15;
                }
                settings.dayOfMonth = Math.max(1, Math.min(28, settings.dayOfMonth));
              } else {
                if (biweeklyAnchor[0] <= 0) {
                  Toast.makeText(host, R.string.salary_pick_first_payday, Toast.LENGTH_SHORT).show();
                  return;
                }
                settings.biweeklyAnchorMillis = biweeklyAnchor[0];
              }
              settings.deductRecurringOnSalary = deductRecurring.isChecked();
              repository.saveSalarySettings(settings);
              if (onSaved != null) {
                onSaved.onSaved();
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  private static String resolveRecurringInterval(FragmentActivity host, String label) {
    String trimmed = label.trim();
    if (host.getString(R.string.recurrence_monthly).equals(trimmed)) {
      return RecurringExpense.INTERVAL_MONTHLY;
    }
    if (host.getString(R.string.recurrence_biweekly).equals(trimmed)) {
      return RecurringExpense.INTERVAL_BIWEEKLY;
    }
    return RecurringExpense.INTERVAL_WEEKLY;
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
