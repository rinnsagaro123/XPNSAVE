package com.example.xpnsave.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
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
import com.example.xpnsave.util.DropdownUi;
import com.example.xpnsave.util.KeyboardUtil;
import com.example.xpnsave.util.TransactionTimestampPicker;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class AddReceiveDialogFragment extends DialogFragment {

  private static final String ARG_SOURCE_ID = "source_id";

  public static void show(FragmentManager fragmentManager) {
    show(fragmentManager, -1);
  }

  public static void show(FragmentManager fragmentManager, long sourceId) {
    AddReceiveDialogFragment fragment = new AddReceiveDialogFragment();
    if (sourceId > 0) {
      Bundle args = new Bundle();
      args.putLong(ARG_SOURCE_ID, sourceId);
      fragment.setArguments(args);
    }
    fragment.show(fragmentManager, "add_receive");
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

    android.view.View view = getLayoutInflater().inflate(R.layout.dialog_add_income, null);
    TextInputEditText description = view.findViewById(R.id.incomeDescription);
    TextInputEditText amount = view.findViewById(R.id.incomeAmount);
    MaterialAutoCompleteTextView sourceDropdown = view.findViewById(R.id.incomeSourceDropdown);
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

    long presetSourceId = -1;
    if (getArguments() != null) {
      presetSourceId = getArguments().getLong(ARG_SOURCE_ID, -1);
    }
    if (presetSourceId > 0) {
      for (PaymentSource s : sources) {
        if (s.id == presetSourceId) {
          sourceDropdown.setText(s.name, false);
          break;
        }
      }
    } else if (!sourceNames.isEmpty()) {
      sourceDropdown.setText(sourceNames.get(0), false);
    }

    KeyboardUtil.dismissKeyboardWhenUsingDropdown(
        sourceDropdown, amount, description);

    return new AlertDialog.Builder(requireContext())
        .setTitle(R.string.add_receive)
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
              repository.addIncome(desc, value, sourceId, when);

              if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).refreshCurrentTab();
                ((MainActivity) requireActivity()).refreshHomeIfNeeded();
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .create();
  }
}