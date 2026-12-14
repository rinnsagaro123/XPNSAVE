package com.example.xpnsave.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import com.example.xpnsave.MainActivity;
import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.util.DropdownUi;
import com.example.xpnsave.util.KeyboardUtil;
import com.example.xpnsave.util.TransactionTimestampPicker;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class AddExpenseDialogFragment extends DialogFragment {

  private static final String ARG_CATEGORY_ID = "category_id";

  public static void show(FragmentManager fragmentManager) {
    show(fragmentManager, -1);
  }

  public static void show(FragmentManager fragmentManager, long categoryId) {
    AddExpenseDialogFragment fragment = new AddExpenseDialogFragment();
    if (categoryId > 0) {
      Bundle args = new Bundle();
      args.putLong(ARG_CATEGORY_ID, categoryId);
      fragment.setArguments(args);
    }
    fragment.show(fragmentManager, "add_expense");
  }

  @NonNull
  @Override
  public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
    ExpenseRepository repository =
        ((XpnsaveApp) requireActivity().getApplication()).getRepository();

    List<Category> categories = repository.getCategories();
    List<PaymentSource> sources = repository.getPaymentSources();

    if (categories.isEmpty() || sources.isEmpty()) {
      int message =
          categories.isEmpty()
              ? R.string.setup_needed_categories
              : R.string.setup_needed_sources;
      return new AlertDialog.Builder(requireContext())
          .setMessage(message)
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
    MaterialButton pickDate = view.findViewById(R.id.pickTransactionDateButton);
    TextView dateSummary = view.findViewById(R.id.transactionDateSummary);
    TransactionTimestampPicker timestampPicker =
        TransactionTimestampPicker.attach(requireContext(), pickDate, dateSummary);

    List<String> categoryNames = new ArrayList<>();
    for (Category c : categories) {
      categoryNames.add(c.name);
    }
    List<String> sourceNames = new ArrayList<>();
    for (PaymentSource s : sources) {
      sourceNames.add(s.name);
    }

    categoryDropdown.setAdapter(
        new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, categoryNames));
    sourceDropdown.setAdapter(
        new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, sourceNames));
    DropdownUi.limitDropDownHeight(categoryDropdown);
    DropdownUi.limitDropDownHeight(sourceDropdown);

    long presetCategoryId = -1;
    if (getArguments() != null) {
      presetCategoryId = getArguments().getLong(ARG_CATEGORY_ID, -1);
    }
    if (presetCategoryId > 0) {
      for (Category c : categories) {
        if (c.id == presetCategoryId) {
          categoryDropdown.setText(c.name, false);
          break;
        }
      }
    } else if (!categoryNames.isEmpty()) {
      categoryDropdown.setText(categoryNames.get(0), false);
    }
    if (!sourceNames.isEmpty()) {
      sourceDropdown.setText(sourceNames.get(0), false);
    }

    KeyboardUtil.dismissKeyboardWhenUsingDropdown(
        categoryDropdown, amount, description);
    KeyboardUtil.dismissKeyboardWhenUsingDropdown(
        sourceDropdown, amount, description);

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

              long categoryId = -1;
              for (Category c : categories) {
                if (c.name.equals(categoryName)) {
                  categoryId = c.id;
                  break;
                }
              }
              long sourceId = -1;
              for (PaymentSource s : sources) {
                if (s.name.equals(sourceName)) {
                  sourceId = s.id;
                  break;
                }
              }

              if (categoryId < 0 || sourceId < 0) {
                return;
              }

              long when = TransactionTimestampPicker.resolveOrNow(timestampPicker);
              repository.addExpense(desc, value, categoryId, sourceId, when);

              if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).refreshCurrentTab();
                ((MainActivity) requireActivity()).refreshHomeIfNeeded();
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .create();
  }
}
