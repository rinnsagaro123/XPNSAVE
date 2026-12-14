package com.example.xpnsave.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.util.MoneyFormat;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

public class WalletFragment extends Fragment implements PaymentSourceAdapter.Listener {

  private ExpenseRepository repository;
  private PaymentSourceAdapter adapter;
  private TextView moneyAccountsTotal;

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.fragment_wallet, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    repository = ((XpnsaveApp) requireActivity().getApplication()).getRepository();

    moneyAccountsTotal = view.findViewById(R.id.moneyAccountsTotal);

    RecyclerView list = view.findViewById(R.id.walletAccountsList);
    list.setLayoutManager(new LinearLayoutManager(requireContext()));
    adapter = new PaymentSourceAdapter();
    adapter.setListener(this);
    list.setAdapter(adapter);

    FloatingActionButton fab = view.findViewById(R.id.addSourceFab);
    fab.setOnClickListener(v -> showSourceDialog(null));
  }

  @Override
  public void onResume() {
    super.onResume();
    refresh();
  }

  public void refresh() {
    if (repository == null) {
      return;
    }
    moneyAccountsTotal.setText(MoneyFormat.format(repository.getTotalBalance()));
    adapter.setItems(repository.getPaymentSources());
  }

  @Override
  public void onOpen(PaymentSource source) {
    onEdit(source);
  }

  @Override
  public void onAddFunds(PaymentSource source) {
    showAddFundsDialog(source);
  }

  @Override
  public void onTransfer(PaymentSource source) {
    AddTransferDialogFragment.show(getParentFragmentManager(), source.id);
  }

  @Override
  public void onEdit(PaymentSource source) {
    showSourceDialog(source);
  }

  @Override
  public void onDelete(PaymentSource source) {
    if (!repository.deletePaymentSource(source)) {
      Toast.makeText(requireContext(), R.string.source_in_use, Toast.LENGTH_SHORT).show();
      return;
    }
    refresh();
  }

  private void showAddFundsDialog(PaymentSource source) {
    AddReceiveDialogFragment.show(getParentFragmentManager(), source.id);
  }

  private void showSourceDialog(@Nullable PaymentSource existing) {
    View dialogView = getLayoutInflater().inflate(R.layout.dialog_payment_source, null);
    TextInputEditText nameField = dialogView.findViewById(R.id.sourceNameInput);
    TextInputEditText balanceField = dialogView.findViewById(R.id.sourceBalanceInput);

    if (existing != null) {
      nameField.setText(existing.name);
      balanceField.setText(String.valueOf(existing.balance));
    }

    int title =
        existing == null ? R.string.add_money_account : R.string.edit_payment_source;

    AlertDialog dialog =
        new AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setView(dialogView)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create();
    dialog.setOnShowListener(
        d -> {
          dialog
              .getButton(AlertDialog.BUTTON_POSITIVE)
              .setOnClickListener(
                  v -> {
                    String name =
                        nameField.getText() != null ? nameField.getText().toString().trim() : "";
                    String balanceStr =
                        balanceField.getText() != null
                            ? balanceField.getText().toString().trim()
                            : "0";
                    if (TextUtils.isEmpty(name)) {
                      return;
                    }
                    double balanceValue;
                    try {
                      balanceValue = Double.parseDouble(balanceStr);
                    } catch (NumberFormatException e) {
                      balanceValue = 0;
                    }
                    final double parsedBalance = balanceValue;
                    final String walletName = name;
                    Runnable save =
                        () -> {
                          if (existing == null) {
                            repository.addPaymentSource(walletName, parsedBalance);
                          } else {
                            existing.name = walletName;
                            existing.balance = parsedBalance;
                            repository.updatePaymentSource(existing);
                          }
                          refresh();
                          dialog.dismiss();
                        };
                    if (existing != null
                        && Math.abs(parsedBalance - existing.balance) > 0.009) {
                      new AlertDialog.Builder(requireContext())
                          .setTitle(R.string.edit_wallet_balance_warning_title)
                          .setMessage(R.string.edit_wallet_balance_warning_message)
                          .setPositiveButton(R.string.save, (x, y) -> save.run())
                          .setNegativeButton(android.R.string.cancel, null)
                          .show();
                    } else {
                      save.run();
                    }
                  });
        });
    dialog.show();
  }
}
