package com.example.xpnsave.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import com.example.xpnsave.MainActivity;
import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.util.KeyboardUtil;
import com.example.xpnsave.util.TransactionTimestampPicker;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class AddTransferDialogFragment extends DialogFragment {

  private static final String ARG_FROM_SOURCE_ID = "from_source_id";

  public static void show(FragmentManager fragmentManager) {
    show(fragmentManager, -1);
  }

  public static void show(FragmentManager fragmentManager, long fromSourceId) {
    AddTransferDialogFragment fragment = new AddTransferDialogFragment();
    if (fromSourceId > 0) {
      Bundle args = new Bundle();
      args.putLong(ARG_FROM_SOURCE_ID, fromSourceId);
      fragment.setArguments(args);
    }
    fragment.show(fragmentManager, "add_transfer");
  }

  @NonNull
  @Override
  public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
    ExpenseRepository repository =
        ((XpnsaveApp) requireActivity().getApplication()).getRepository();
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

    TransferDialogHelper.bindWalletDropdowns(
        requireContext(), fromDropdown, toDropdown, sources);

    long presetFrom = -1;
    if (getArguments() != null) {
      presetFrom = getArguments().getLong(ARG_FROM_SOURCE_ID, -1);
    }
    TransferDialogHelper.presetFrom(sources, fromDropdown, presetFrom);
    long fromId =
        TransferDialogHelper.resolveSourceId(sources, fromDropdown.getText().toString().trim());
    TransferDialogHelper.presetToSecondWallet(sources, toDropdown, fromId);

    KeyboardUtil.dismissKeyboardWhenUsingDropdown(
        fromDropdown, amount, description);
    KeyboardUtil.dismissKeyboardWhenUsingDropdown(
        toDropdown, amount, description);

    return new AlertDialog.Builder(requireContext())
        .setTitle(R.string.transfer_between_wallets)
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

              String fromName = fromDropdown.getText().toString().trim();
              String toName = toDropdown.getText().toString().trim();
              long fromSourceId = TransferDialogHelper.resolveSourceId(sources, fromName);
              long toSourceId = TransferDialogHelper.resolveSourceId(sources, toName);
              if (fromSourceId < 0 || toSourceId < 0) {
                return;
              }
              if (!TransferDialogHelper.validateDistinctWallets(
                  requireContext(), fromSourceId, toSourceId, toDropdown)) {
                return;
              }

              String desc =
                  TransferDialogHelper.optionalDescription(
                      description.getText() != null ? description.getText().toString().trim() : "");
              long when = TransactionTimestampPicker.resolveOrNow(timestampPicker);
              repository.addTransfer(desc, value, fromSourceId, toSourceId, when);

              if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).refreshCurrentTab();
                ((MainActivity) requireActivity()).refreshHomeIfNeeded();
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .create();
  }
}