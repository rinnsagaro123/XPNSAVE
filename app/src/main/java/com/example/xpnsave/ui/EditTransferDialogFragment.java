package com.example.xpnsave.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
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
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.KeyboardUtil;
import com.example.xpnsave.util.TransactionTimestampPicker;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class EditTransferDialogFragment extends AppDialogFragment {

  private static final String ARG_TRANSACTION_ID = "transaction_id";

  public static void show(FragmentManager fragmentManager, long transactionId) {
    EditTransferDialogFragment fragment = new EditTransferDialogFragment();
    Bundle args = new Bundle();
    args.putLong(ARG_TRANSACTION_ID, transactionId);
    fragment.setArguments(args);
    fragment.show(fragmentManager, "edit_transfer");
  }

  @NonNull
  @Override
  public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
    long transactionId = requireArguments().getLong(ARG_TRANSACTION_ID);
    ExpenseRepository repository =
        ((XpnsaveApp) requireActivity().getApplication()).getRepository();
    TransactionWithDetails row = repository.getTransactionById(transactionId);
    if (row == null || !row.transaction.isTransfer()) {
      return new AlertDialog.Builder(requireContext())
          .setMessage(R.string.transaction_not_found)
          .setPositiveButton(android.R.string.ok, null)
          .create();
    }

    List<PaymentSource> sources = repository.getPaymentSources();
    if (sources.size() < 2) {
      return new AlertDialog.Builder(requireContext())
          .setMessage(R.string.transfer_need_two_wallets)
          .setPositiveButton(android.R.string.ok, null)
          .create();
    }

    android.view.View view = getLayoutInflater().inflate(R.layout.dialog_transfer, null);
    TextInputEditText description = view.findViewById(R.id.transferDescription);
    TextInputEditText amount = view.findViewById(R.id.transferAmount);
    MaterialAutoCompleteTextView fromDropdown = view.findViewById(R.id.transferFromDropdown);
    MaterialAutoCompleteTextView toDropdown = view.findViewById(R.id.transferToDropdown);
    MaterialButton pickDate = view.findViewById(R.id.pickTransactionDateButton);
    TextView dateSummary = view.findViewById(R.id.transactionDateSummary);
    TransactionTimestampPicker timestampPicker =
        TransactionTimestampPicker.attach(requireContext(), pickDate, dateSummary);
    timestampPicker.setInitialMillis(row.transaction.timestampMillis);

    TransferDialogHelper.bindWalletDropdowns(
        requireContext(), fromDropdown, toDropdown, sources);

    String desc = row.transaction.description;
    if (desc != null && !"Transfer".equals(desc)) {
      description.setText(desc);
    }
    amount.setText(String.valueOf(row.transaction.amount));
    if (row.paymentSource != null) {
      fromDropdown.setText(row.paymentSource.name, false);
    }
    Long toId = row.transaction.transferToSourceId;
    if (toId != null) {
      PaymentSource to = repository.getPaymentSource(toId);
      if (to != null) {
        toDropdown.setText(to.name, false);
      }
    }

    KeyboardUtil.dismissKeyboardWhenUsingDropdown(
        fromDropdown, amount, description);
    KeyboardUtil.dismissKeyboardWhenUsingDropdown(
        toDropdown, amount, description);

    return new AlertDialog.Builder(requireContext())
        .setTitle(R.string.edit_transfer)
        .setView(view)
        .setPositiveButton(
            R.string.save,
            (dialog, which) -> {
              String amountStr = amount.getText() != null ? amount.getText().toString().trim() : "";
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

              long fromSourceId =
                  TransferDialogHelper.resolveSourceId(
                      sources, fromDropdown.getText().toString().trim());
              long toSourceId =
                  TransferDialogHelper.resolveSourceId(
                      sources, toDropdown.getText().toString().trim());
              if (fromSourceId < 0 || toSourceId < 0) {
                return;
              }
              if (!TransferDialogHelper.validateDistinctWallets(
                  requireContext(), fromSourceId, toSourceId, toDropdown)) {
                return;
              }

              String note =
                  TransferDialogHelper.optionalDescription(
                      description.getText() != null ? description.getText().toString().trim() : "");
              long when = TransactionTimestampPicker.resolveOrNow(timestampPicker);
              repository.updateTransferTransaction(
                  transactionId, note, value, fromSourceId, toSourceId, when);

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
                        .setTitle(R.string.delete_transfer_title)
                        .setMessage(R.string.delete_transfer_message)
                        .setPositiveButton(
                            R.string.archive_action,
                            (d, w) -> {
                              repository.archiveTransaction(row);
                              dismiss();
                              if (requireActivity() instanceof MainActivity) {
                                ((MainActivity) requireActivity()).refreshCurrentTab();
                                ((MainActivity) requireActivity()).refreshHomeIfNeeded();
                              }
                            })
                        .setNegativeButton(android.R.string.cancel, null)))
        .setNegativeButton(android.R.string.cancel, null)
        .create();
  }
}