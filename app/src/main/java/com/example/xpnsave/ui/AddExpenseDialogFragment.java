package com.example.xpnsave.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentManager;

import com.example.xpnsave.MainActivity;
import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.CreditEntry;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.SpendPlanItem;
import com.example.xpnsave.util.DropdownUi;
import com.example.xpnsave.util.KeyboardUtil;
import com.example.xpnsave.util.TransactionTimestampPicker;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class AddExpenseDialogFragment extends AppDialogFragment {

  private static final String ARG_CATEGORY_ID = "category_id";
  private static final String ARG_CREDIT_ID = "credit_id";

  public static void show(FragmentManager fragmentManager) {
    show(fragmentManager, -1, -1);
  }

  public static void show(FragmentManager fragmentManager, long categoryId) {
    show(fragmentManager, categoryId, -1);
  }

  public static void showForCredit(FragmentManager fragmentManager, long creditId) {
    show(fragmentManager, -1, creditId);
  }

  public static void show(FragmentManager fragmentManager, long categoryId, long creditId) {
    AddExpenseDialogFragment fragment = new AddExpenseDialogFragment();
    if (categoryId > 0 || creditId > 0) {
      Bundle args = new Bundle();
      if (categoryId > 0) {
        args.putLong(ARG_CATEGORY_ID, categoryId);
      }
      if (creditId > 0) {
        args.putLong(ARG_CREDIT_ID, creditId);
      }
      fragment.setArguments(args);
    }
    fragment.show(fragmentManager, "add_expense");
  }

  @NonNull
  @Override
  public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
    ExpenseRepository repository =
        ((XpnsaveApp) requireActivity().getApplication()).getRepository();

    List<PaymentSource> sources = repository.getPaymentSources();

    if (sources.isEmpty()) {
      return new AlertDialog.Builder(requireContext())
          .setMessage(R.string.setup_needed_sources)
          .setPositiveButton(android.R.string.ok, null)
          .create();
    }

    android.view.View view = getLayoutInflater().inflate(R.layout.dialog_add_expense, null);
    TextInputEditText description =
        view.findViewById(R.id.expenseDescription);
    TextInputEditText amount = view.findViewById(R.id.expenseAmount);
    MaterialAutoCompleteTextView categoryDropdown =
        view.findViewById(R.id.expenseCategoryDropdown);
    MaterialAutoCompleteTextView sourceDropdown = view.findViewById(R.id.expenseSourceDropdown);
    TextInputEditText planSummary = view.findViewById(R.id.expensePlanSummary);
    com.google.android.material.textfield.TextInputLayout planLayout =
        view.findViewById(R.id.expensePlanLayout);
    MaterialAutoCompleteTextView creditDropdown = view.findViewById(R.id.expenseCreditDropdown);
    MaterialButton pickDate = view.findViewById(R.id.pickTransactionDateButton);
    TextView dateSummary = view.findViewById(R.id.transactionDateSummary);
    TransactionTimestampPicker timestampPicker =
        TransactionTimestampPicker.attach(requireContext(), pickDate, dateSummary);

    List<String> sourceNames = new ArrayList<>();
    for (PaymentSource s : sources) {
      sourceNames.add(s.name);
    }
    sourceDropdown.setAdapter(
        new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, sourceNames));
    DropdownUi.limitDropDownHeight(sourceDropdown);

    if (!sourceNames.isEmpty()) {
      sourceDropdown.setText(sourceNames.get(0), false);
    }

    long initialSourceId = sources.isEmpty() ? -1 : sources.get(0).id;
    ArrayAdapter<String> categoryAdapter =
        new ArrayAdapter<>(
            requireContext(),
            android.R.layout.simple_list_item_1,
            CategoryPickerHelper.categoryNamesForExpensePicker(repository, initialSourceId));
    categoryDropdown.setAdapter(categoryAdapter);
    DropdownUi.limitDropDownHeight(categoryDropdown);

    long presetCategoryId = -1;
    long presetCreditId = -1;
    if (getArguments() != null) {
      presetCategoryId = getArguments().getLong(ARG_CATEGORY_ID, -1);
      presetCreditId = getArguments().getLong(ARG_CREDIT_ID, -1);
    }

    final ExpensePlanPickerHelper planPicker =
        ExpensePlanPickerHelper.attach(
            this,
            repository,
            planSummary,
            planLayout,
            -1,
            planId -> applySpendPlanPrefill(repository, planId, description, amount));
    final ExpenseCreditPickerHelper creditPicker =
        ExpenseCreditPickerHelper.bind(
            requireContext(), repository, creditDropdown, presetCreditId);
    if (presetCreditId > 0) {
      CreditEntry credit = repository.getCreditEntry(presetCreditId);
      if (credit != null) {
        if (TextUtils.isEmpty(description.getText())) {
          description.setText(getString(R.string.credit_payment_description, credit.creditorName));
        }
        if (TextUtils.isEmpty(amount.getText()) && credit.amountOwed > 0) {
          amount.setText(String.valueOf(credit.amountOwed));
        }
      }
    }

    KeyboardUtil.dismissKeyboardWhenUsingDropdown(creditDropdown, amount, description, categoryDropdown);
    if (presetCategoryId > 0) {
      for (Category c : repository.getCategories()) {
        if (c.id == presetCategoryId) {
          categoryDropdown.setText(c.name, false);
          break;
        }
      }
    } else if (categoryAdapter.getCount() > 0) {
      categoryDropdown.setText(categoryAdapter.getItem(0), false);
    }

    sourceDropdown.setOnItemClickListener(
        (parent, v, position, id) -> {
          long sourceId = sources.get(position).id;
          List<String> names =
              CategoryPickerHelper.categoryNamesForExpensePicker(repository, sourceId);
          categoryAdapter.clear();
          categoryAdapter.addAll(names);
          if (!names.isEmpty() && TextUtils.isEmpty(categoryDropdown.getText())) {
            categoryDropdown.setText(names.get(0), false);
          }
        });

    KeyboardUtil.setupEditableExposedDropdown(categoryDropdown, amount, description);
    KeyboardUtil.dismissKeyboardWhenUsingDropdown(
        sourceDropdown, creditDropdown, amount, description, categoryDropdown);

    return new AlertDialog.Builder(requireContext())
        .setTitle(R.string.add_expense)
        .setView(view)
        .setPositiveButton(
            R.string.save,
            (dialog, which) -> {
              String desc = description.getText() != null ? description.getText().toString().trim() : "";
              String amountStr = amount.getText() != null ? amount.getText().toString().trim() : "";
              String categoryName = categoryDropdown.getText().toString().trim();
              String sourceName = sourceDropdown.getText().toString().trim();

              if (TextUtils.isEmpty(amountStr)) {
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

              long categoryId =
                  CategoryPickerHelper.resolveCategoryIdOrWarn(
                      requireContext(), repository, categoryName);
              if (categoryId < 0) {
                return;
              }
              long sourceId = -1;
              for (PaymentSource s : sources) {
                if (s.name.equals(sourceName)) {
                  sourceId = s.id;
                  break;
                }
              }

              if (sourceId < 0) {
                return;
              }

              if (TextUtils.isEmpty(desc)) {
                desc = categoryName;
              }

              long when = TransactionTimestampPicker.resolveOrNow(timestampPicker);
              long linkedCreditId =
                  creditPicker.creditIdForLabel(
                      creditDropdown.getText() != null
                          ? creditDropdown.getText().toString()
                          : "");
              Long creditEntryId =
                  linkedCreditId > 0 ? linkedCreditId : null;
              long linkedPlanId = planPicker.getSelectedPlanItemId();
              Long spendPlanItemId = linkedPlanId > 0 ? linkedPlanId : null;
              repository.addExpense(
                  desc, value, categoryId, sourceId, when, creditEntryId, spendPlanItemId);

              if (requireActivity() instanceof MainActivity) {
                MainActivity activity = (MainActivity) requireActivity();
                activity.refreshCurrentTab();
                activity.refreshHomeIfNeeded();
                activity.refreshCreditIfNeeded();
                activity.refreshPlanIfNeeded();
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .create();
  }

  private static void applySpendPlanPrefill(
      ExpenseRepository repository,
      long planId,
      TextInputEditText description,
      TextInputEditText amount) {
    if (planId <= 0) {
      return;
    }
    SpendPlanItem item = repository.getSpendPlanItem(planId);
    if (item == null) {
      return;
    }
    if (TextUtils.isEmpty(description.getText())) {
      description.setText(item.title);
    }
    if (item.remainingAmount() > 0.005 && TextUtils.isEmpty(amount.getText())) {
      amount.setText(String.valueOf(item.remainingAmount()));
    }
  }
}