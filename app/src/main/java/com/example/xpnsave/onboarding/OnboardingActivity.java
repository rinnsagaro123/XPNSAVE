package com.example.xpnsave.onboarding;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.xpnsave.util.SystemBars;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.MainActivity;
import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.BudgetWithProgress;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.RecurringExpense;
import com.example.xpnsave.ui.ExpenseDialogs;
import com.example.xpnsave.util.MoneyFormat;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import java.util.ArrayList;
import java.util.List;

public class OnboardingActivity extends AppCompatActivity {

  private ExpenseRepository repository;
  private OnboardingRowAdapter walletAdapter;
  private OnboardingRowAdapter categoryAdapter;
  private OnboardingRowAdapter budgetAdapter;
  private OnboardingRowAdapter recurringAdapter;
  private TextView walletsEmpty;
  private TextView categoriesEmpty;
  private TextView budgetsEmpty;
  private TextView recurringEmpty;

  @Override
  protected void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_onboarding);

    SystemBars.enable(this);
    SystemBars.applyFullScreenRoot(findViewById(R.id.onboardingRoot));

    repository = ((XpnsaveApp) getApplication()).getRepository();

    MaterialToolbar toolbar = findViewById(R.id.onboardingToolbar);
    toolbar.setOnMenuItemClickListener(this::onToolbarItem);

    walletsEmpty = findViewById(R.id.onboardingWalletsEmpty);
    categoriesEmpty = findViewById(R.id.onboardingCategoriesEmpty);
    budgetsEmpty = findViewById(R.id.onboardingBudgetsEmpty);
    recurringEmpty = findViewById(R.id.onboardingRecurringEmpty);

    walletAdapter = new OnboardingRowAdapter();
    categoryAdapter = new OnboardingRowAdapter();
    budgetAdapter = new OnboardingRowAdapter();
    recurringAdapter = new OnboardingRowAdapter();

    RecyclerView walletList = findViewById(R.id.onboardingWalletList);
    walletList.setLayoutManager(new LinearLayoutManager(this));
    walletList.setAdapter(walletAdapter);

    RecyclerView categoryList = findViewById(R.id.onboardingCategoryList);
    categoryList.setLayoutManager(new LinearLayoutManager(this));
    categoryList.setAdapter(categoryAdapter);

    RecyclerView budgetList = findViewById(R.id.onboardingBudgetList);
    budgetList.setLayoutManager(new LinearLayoutManager(this));
    budgetList.setAdapter(budgetAdapter);

    RecyclerView recurringList = findViewById(R.id.onboardingRecurringList);
    recurringList.setLayoutManager(new LinearLayoutManager(this));
    recurringList.setAdapter(recurringAdapter);

    findViewById(R.id.onboardingAddWallet).setOnClickListener(v -> showAddWalletDialog());
    findViewById(R.id.onboardingAddCategory).setOnClickListener(v -> showAddCategoryDialog());
    findViewById(R.id.onboardingAddBudget).setOnClickListener(v -> showAddBudgetDialog());
    findViewById(R.id.onboardingAddRecurring)
        .setOnClickListener(v -> showAddRecurringDialog());

    findViewById(R.id.onboardingContinue).setOnClickListener(v -> saveAndFinish());
    findViewById(R.id.onboardingSkip).setOnClickListener(v -> skipAndFinish());

    refreshLists();
  }

  private void refreshLists() {
    List<OnboardingRowAdapter.Row> wallets = new ArrayList<>();
    for (PaymentSource source : repository.getPaymentSources()) {
      PaymentSource snapshot = source;
      wallets.add(
          new OnboardingRowAdapter.Row(
              source.name,
              MoneyFormat.format(source.balance),
              () -> {
                if (!repository.deletePaymentSource(snapshot)) {
                  Toast.makeText(
                          OnboardingActivity.this, R.string.source_in_use, Toast.LENGTH_SHORT)
                      .show();
                  return;
                }
                refreshLists();
              }));
    }
    walletAdapter.setItems(wallets);
    walletsEmpty.setVisibility(wallets.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);

    List<OnboardingRowAdapter.Row> categories = new ArrayList<>();
    for (Category category : repository.getCategories()) {
      Category snapshot = category;
      categories.add(
          new OnboardingRowAdapter.Row(
              category.name,
              "",
              () -> {
                if (!repository.deleteCategory(snapshot)) {
                  Toast.makeText(
                          OnboardingActivity.this, R.string.category_in_use, Toast.LENGTH_SHORT)
                      .show();
                  return;
                }
                repository.removeCategoryBudget(snapshot.id);
                refreshLists();
              }));
    }
    categoryAdapter.setItems(categories);
    categoriesEmpty.setVisibility(
        categories.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);

    List<OnboardingRowAdapter.Row> budgets = new ArrayList<>();
    for (BudgetWithProgress row : repository.getBudgetsWithProgress()) {
      String name = row.category != null ? row.category.name : "—";
      long categoryId = row.category != null ? row.category.id : -1;
      budgets.add(
          new OnboardingRowAdapter.Row(
              name,
              getString(
                  R.string.onboarding_budget_row,
                  MoneyFormat.format(row.budget.monthlyLimit)),
              () -> {
                if (categoryId > 0) {
                  repository.removeCategoryBudget(categoryId);
                  refreshLists();
                }
              }));
    }
    budgetAdapter.setItems(budgets);
    budgetsEmpty.setVisibility(budgets.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);

    List<OnboardingRowAdapter.Row> recurringRows = new ArrayList<>();
    for (RecurringExpense recurring : repository.getRecurringExpenses()) {
      RecurringExpense snapshot = recurring;
      String schedule;
      if (RecurringExpense.INTERVAL_WEEKLY.equals(recurring.intervalType)) {
        schedule = getString(R.string.recurrence_weekly);
      } else {
        schedule = getString(R.string.recurrence_monthly) + " (" + recurring.dayOfMonth + ")";
      }
      recurringRows.add(
          new OnboardingRowAdapter.Row(
              recurring.description,
              getString(
                  R.string.onboarding_recurring_row,
                  MoneyFormat.format(recurring.amount),
                  schedule),
              () -> {
                repository.deleteRecurring(snapshot);
                refreshLists();
              }));
    }
    recurringAdapter.setItems(recurringRows);
    recurringEmpty.setVisibility(
        recurringRows.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
  }

  private void showAddRecurringDialog() {
    if (repository.getCategories().isEmpty() || repository.getPaymentSources().isEmpty()) {
      Toast.makeText(this, R.string.onboarding_setup_recurring, Toast.LENGTH_SHORT).show();
      return;
    }
    ExpenseDialogs.showRecurringDialog(this, repository, null, this::refreshLists);
  }

  private void showAddWalletDialog() {
    android.view.View view = getLayoutInflater().inflate(R.layout.dialog_payment_source, null);
    TextInputEditText nameField = view.findViewById(R.id.sourceNameInput);
    TextInputEditText balanceField = view.findViewById(R.id.sourceBalanceInput);
    balanceField.setText("0");

    new AlertDialog.Builder(this)
        .setTitle(R.string.add_money_account)
        .setView(view)
        .setPositiveButton(
            R.string.add,
            (d, w) -> {
              String name =
                  nameField.getText() != null ? nameField.getText().toString().trim() : "";
              if (TextUtils.isEmpty(name)) {
                return;
              }
              double balance = 0;
              try {
                balance =
                    Double.parseDouble(
                        balanceField.getText() != null
                            ? balanceField.getText().toString().trim()
                            : "0");
              } catch (NumberFormatException ignored) {
              }
              repository.addPaymentSource(name, balance);
              refreshLists();
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  private void showAddCategoryDialog() {
    ExpenseDialogs.showCategoryDialog(this, repository, null, this::refreshLists);
  }

  private void showAddBudgetDialog() {
    List<Category> categories = repository.getCategories();
    if (categories.isEmpty()) {
      Toast.makeText(this, R.string.onboarding_add_category_first, Toast.LENGTH_SHORT).show();
      return;
    }

    android.view.View view = getLayoutInflater().inflate(R.layout.dialog_budget, null);
    MaterialAutoCompleteTextView categoryDropdown =
        view.findViewById(R.id.budgetCategoryDropdown);
    TextInputEditText limitField = view.findViewById(R.id.budgetLimitInput);

    List<String> names = new ArrayList<>();
    for (Category c : categories) {
      names.add(c.name);
    }
    categoryDropdown.setAdapter(
        new android.widget.ArrayAdapter<>(this, android.R.layout.simple_list_item_1, names));
    com.example.xpnsave.util.DropdownUi.limitDropDownHeight(categoryDropdown);
    categoryDropdown.setText(names.get(0), false);

    new AlertDialog.Builder(this)
        .setTitle(R.string.set_budget)
        .setView(view)
        .setPositiveButton(
            R.string.add,
            (d, w) -> {
              String categoryName = categoryDropdown.getText().toString().trim();
              String limitStr =
                  limitField.getText() != null ? limitField.getText().toString().trim() : "";
              long categoryId = -1;
              for (Category c : categories) {
                if (c.name.equals(categoryName)) {
                  categoryId = c.id;
                  break;
                }
              }
              if (categoryId < 0 || TextUtils.isEmpty(limitStr)) {
                return;
              }
              try {
                double limit = Double.parseDouble(limitStr);
                if (limit > 0) {
                  repository.setCategoryBudget(categoryId, limit);
                  refreshLists();
                }
              } catch (NumberFormatException ignored) {
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  private boolean onToolbarItem(MenuItem item) {
    if (item.getItemId() == R.id.action_skip) {
      skipAndFinish();
      return true;
    }
    return false;
  }

  private void skipAndFinish() {
    OnboardingPrefs.setComplete(this);
    goToMain();
  }

  private void saveAndFinish() {
    OnboardingPrefs.setComplete(this);
    goToMain();
  }

  private void goToMain() {
    startActivity(new Intent(this, MainActivity.class));
    finish();
  }
}
