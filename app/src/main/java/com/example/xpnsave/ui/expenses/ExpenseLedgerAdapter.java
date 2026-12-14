package com.example.xpnsave.ui.expenses;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.ui.ledger.MoneyFlowLogBinder;
import com.example.xpnsave.util.MoneyFormat;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class ExpenseLedgerAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

  public interface Listener {
    void onTransactionClick(TransactionWithDetails item);

    void onTransactionLongClick(TransactionWithDetails item);

    void onTransactionArchive(TransactionWithDetails item);
  }

  private final List<ExpenseListItem> items = new ArrayList<>();
  private final DateFormat timeFormat =
      DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
  private Listener listener;
  private boolean walletScopedBalance;

  public void setItems(List<ExpenseListItem> items) {
    this.items.clear();
    if (items != null) {
      this.items.addAll(items);
    }
    notifyDataSetChanged();
  }

  public void setListener(Listener listener) {
    this.listener = listener;
  }

  public void setWalletScopedBalance(boolean walletScoped) {
    this.walletScopedBalance = walletScoped;
  }

  @Override
  public int getItemViewType(int position) {
    return items.get(position).type;
  }

  @NonNull
  @Override
  public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    LayoutInflater inflater = LayoutInflater.from(parent.getContext());
    if (viewType == ExpenseListItem.TYPE_HEADER) {
      return new HeaderHolder(
          inflater.inflate(R.layout.item_expense_date_header, parent, false));
    }
    return new TransactionHolder(inflater.inflate(R.layout.item_transaction, parent, false));
  }

  @Override
  public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
    ExpenseListItem item = items.get(position);
    if (holder instanceof HeaderHolder) {
      ((HeaderHolder) holder).title.setText(item.headerLabel);
      return;
    }
    TransactionWithDetails row = item.transaction;
    TransactionHolder tx = (TransactionHolder) holder;
    tx.description.setText(row.transaction.description);
    tx.amount.setText(MoneyFormat.format(row.transaction.amount));
    tx.category.setText(row.category != null ? row.category.name : "—");
    tx.source.setText(row.paymentSource != null ? row.paymentSource.name : "—");
    tx.date.setText(timeFormat.format(new Date(row.transaction.timestampMillis)));

    if (item.hasBalanceTimeline()) {
      MoneyFlowLogBinder.bindBalanceLine(
          tx.itemView.getContext(),
          tx.balance,
          item.balanceBefore,
          item.balanceAfter,
          walletScopedBalance);
    } else {
      MoneyFlowLogBinder.hideBalanceLine(tx.balance);
    }

  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  class HeaderHolder extends RecyclerView.ViewHolder {
    final TextView title;

    HeaderHolder(@NonNull View itemView) {
      super(itemView);
      title = itemView.findViewById(R.id.dateHeaderTitle);
    }
  }

  class TransactionHolder extends RecyclerView.ViewHolder {
    final TextView description;
    final TextView amount;
    final TextView category;
    final TextView source;
    final TextView date;
    final TextView balance;

    TransactionHolder(@NonNull View itemView) {
      super(itemView);
      description = itemView.findViewById(R.id.transactionDescription);
      amount = itemView.findViewById(R.id.transactionAmount);
      category = itemView.findViewById(R.id.transactionCategory);
      source = itemView.findViewById(R.id.transactionSource);
      date = itemView.findViewById(R.id.transactionDate);
      balance = itemView.findViewById(R.id.transactionBalance);
      ImageButton archive = itemView.findViewById(R.id.transactionArchive);

      archive.setOnClickListener(
          v -> {
            if (listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) {
              return;
            }
            ExpenseListItem item = items.get(pos);
            if (item.type == ExpenseListItem.TYPE_TRANSACTION) {
              listener.onTransactionArchive(item.transaction);
            }
          });

      itemView.setOnClickListener(
          v -> {
            if (listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) {
              return;
            }
            ExpenseListItem item = items.get(pos);
            if (item.type == ExpenseListItem.TYPE_TRANSACTION) {
              listener.onTransactionClick(item.transaction);
            }
          });

      itemView.setOnLongClickListener(
          v -> {
            if (listener == null) {
              return false;
            }
            int pos = getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) {
              return false;
            }
            ExpenseListItem item = items.get(pos);
            if (item.type == ExpenseListItem.TYPE_TRANSACTION) {
              listener.onTransactionLongClick(item.transaction);
            }
            return true;
          });
    }
  }
}
