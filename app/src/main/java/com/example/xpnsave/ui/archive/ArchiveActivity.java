package com.example.xpnsave.ui.archive;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.SystemBars;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ArchiveActivity extends AppCompatActivity {

  private ExpenseRepository repository;
  private ArchivedTransactionAdapter adapter;
  private RecyclerView list;
  private TextView empty;

  @Override
  protected void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_archive);

    SystemBars.enable(this);
    SystemBars.applyToolbarActivity(findViewById(R.id.archiveRoot), findViewById(R.id.archiveToolbar), null);

    MaterialToolbar toolbar = findViewById(R.id.archiveToolbar);
    toolbar.setNavigationOnClickListener(v -> finish());

    repository = ((XpnsaveApp) getApplication()).getRepository();
    list = findViewById(R.id.archiveList);
    empty = findViewById(R.id.archiveEmpty);
    list.setLayoutManager(new LinearLayoutManager(this));
    adapter = new ArchivedTransactionAdapter();
    adapter.setListener(
        new ArchivedTransactionAdapter.Listener() {
          @Override
          public void onRestore(TransactionWithDetails row) {
            confirmRestore(row);
          }

          @Override
          public void onDeleteForever(TransactionWithDetails row) {
            confirmDeleteForever(row);
          }
        });
    list.setAdapter(adapter);
  }

  @Override
  protected void onResume() {
    super.onResume();
    refresh();
  }

  private void refresh() {
    Map<Long, String> walletNames = new HashMap<>();
    for (PaymentSource source : repository.getPaymentSources()) {
      walletNames.put(source.id, source.name);
    }
    adapter.setWalletNames(walletNames);
    List<TransactionWithDetails> archived = repository.getArchivedTransactions();
    adapter.setItems(archived);
    boolean isEmpty = archived.isEmpty();
    list.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    empty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
  }

  private void confirmRestore(TransactionWithDetails row) {
    DialogUi.show(
        new AlertDialog.Builder(this)
            .setTitle(R.string.restore_transaction_title)
            .setMessage(R.string.restore_transaction_message)
            .setPositiveButton(
                R.string.restore,
                (d, w) -> {
                  repository.restoreArchivedTransaction(row);
                  refresh();
                })
            .setNegativeButton(android.R.string.cancel, null));
  }

  private void confirmDeleteForever(TransactionWithDetails row) {
    DialogUi.show(
        new AlertDialog.Builder(this)
            .setTitle(R.string.delete_forever_title)
            .setMessage(R.string.delete_forever_message)
            .setPositiveButton(
                R.string.delete_forever,
                (d, w) -> {
                  repository.permanentlyDeleteArchived(row);
                  refresh();
                })
            .setNegativeButton(android.R.string.cancel, null));
  }
}