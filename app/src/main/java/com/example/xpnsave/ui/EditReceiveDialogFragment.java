package com.example.xpnsave.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentManager;

import com.example.xpnsave.MainActivity;
import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.util.DropdownUi;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.KeyboardUtil;
import com.example.xpnsave.util.TransactionTimestampPicker;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class EditReceiveDialogFragment extends AppDialogFragment {

  private static final String ARG_TRANSACTION_ID = "transaction_id";

  public static void show(FragmentManager fragmentManager, long transactionId) {
    EditReceiveDialogFragment fragment = new EditReceiveDialogFragment();
    Bundle args = new Bundle();
    args.putLong(ARG_TRANSACTION_ID, transactionId);
    fragment.setArguments(args);
    fragment.show(fragmentManager, "edit_receive");
  }

  @NonNull
  @Override
  public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
    long transactionId = requireArguments().getLong(ARG_TRANSACTION_ID);
    ExpenseRepository repository =
        ((XpnsaveApp) requireActivity().getApplication()).getRepository();
    TransactionWithDetails row = repository.getTransactionById(transactionId);
    if (row == null || !row.transaction.isIncome()) {
      return new AlertDialog.Builder(requireContext())
          .setMessage(R.string.transaction_not_found)
          .setPositiveButton(android.R.string.ok, null)
          .create();
    }
    final TransactionWithDetails incomeRow = row;

    List<PaymentSource> sources = repository.getPaymentSources();

    android.view.View view = getLayoutInflater().inflate(R.layout.dialog_add_income, null);
    TextInputEditText description = view.findViewById(R.id.incomeDescription);
    TextInputEditText amount = view.findViewById(R.id.incomeAmount);
    MaterialAutoCompleteTextView sourceDropdown = view.findViewById(R.id.incomeSourceDropdown);
    MaterialButton pickDate = view.findViewById(R.id.pickTransactionDateButton);
    TextView dateSummary = view.findViewById(R.id.transactionDateSummary);
    TransactionTimestampPicker timestampPicker =
        TransactionTimestampPicker.attach(requireContext(), pickDate, dateSummary);
    timestampPicker.setInitialMillis(row.transaction.timestampMillis);

    List<String> sourceNames = new ArrayList<>();
    for (PaymentSource s : sources) {
      sourceNames.add(s.name);
    }
    sourceDropdown.setAdapter(
        new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, sourceNames));
    DropdownUi.limitDropDownHeight(sourceDropdown);

    description.setText(row.transaction.description);
    amount.setText(String.valueOf(row.transaction.amount));
    if (row.paymentSource != null) {
      sourceDropdown.setText(row.paymentSource.name, false);
    }

    KeyboardUtil.dismissKeyboardWhenUsingDropdown(
        sourceDropdown, amount, description);

    return new AlertDialog.Builder(requireContext())
        .setTitle(R.string.edit_receive)
        .setView(view)
        .setPositiveButton(
            R.string.save,
            (dialog, which) -> {
              String desc =
                  description.getText() != null ? description.getText().toString().trim() : "";
              String amountStr = amount.getText() != null ? amount.getText().toString().trim() : "";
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

              long when = TransactionTimestampPicker.resolveOrNow(timestampPicker);
              repository.updateIncomeTransaction(transactionId, desc, value, sourceId, when);

              if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).refreshCurrentTab();
                ((MainActivity) requireActivity()).refreshHomeIfNeeded();
              }
            })
        .setNeutralButton(
            R.string.archive_action,
            (dialog, which) ->
                DialogUi.show(
                    new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.archive_receive_title)
                        .setMessage(R.string.archive_receive_message)
                        .setPositiveButton(
                            R.string.archive_action,
                            (d, w) -> {
                              repository.archiveTransaction(incomeRow);
                              dismiss();
                              if (requireActivity() instanceof MainActivity) {
                                MainActivity activity = (MainActivity) requireActivity();
                                activity.refreshCurrentTab();
                                activity.refreshHomeIfNeeded();
                              }
                            })
                        .setNegativeButton(android.R.string.cancel, null)))
        .setNegativeButton(android.R.string.cancel, null)
        .create();
  }
}