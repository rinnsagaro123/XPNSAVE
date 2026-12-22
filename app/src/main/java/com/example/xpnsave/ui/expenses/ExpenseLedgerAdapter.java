package com.example.xpnsave.ui.expenses;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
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

  public int getLoadedTransactionCount() {
    int count = 0;
    for (ExpenseListItem item : items) {
      if (item.type == ExpenseListItem.TYPE_TRANSACTION) {
        count++;
      }
    }
    return count;
  }

  /** Appends rows; drops a duplicate day header if it matches the list tail. */
  public void appendItems(List<ExpenseListItem> more) {
    if (more == null || more.isEmpty()) {
      return;
    }
    int start = items.size();
    List<ExpenseListItem> toAdd = more;
    if (!items.isEmpty()
        && more.get(0).type == ExpenseListItem.TYPE_HEADER
        && items.get(items.size() - 1).type == ExpenseListItem.TYPE_HEADER
        && items.get(items.size() - 1).headerLabel.equals(more.get(0).headerLabel)) {
      toAdd = more.subList(1, more.size());
      if (toAdd.isEmpty()) {
        return;
      }
    }
    items.addAll(toAdd);
    notifyItemRangeInserted(start, toAdd.size());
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
    String rawDesc =
        row.transaction.description != null ? row.transaction.description.trim() : "";
    String categoryName = row.category != null ? row.category.name : "—";
    if (TextUtils.isEmpty(rawDesc)) {
      tx.description.setText(tx.itemView.getContext().getString(R.string.expense_no_description));
      tx.description.setAlpha(0.55f);
    } else {
      tx.description.setText(rawDesc);
      tx.description.setAlpha(1f);
    }
    String amountText = MoneyFormat.format(row.transaction.amount);
    tx.amount.setText("−" + amountText);
    tx.amount.setTextColor(
        ContextCompat.getColor(tx.itemView.getContext(), R.color.expense_red));
    tx.category.setText(
        tx.itemView.getContext().getString(R.string.expense_row_spent_for, categoryName));
    if (row.paymentSource != null) {
      tx.source.setVisibility(View.VISIBLE);
      tx.source.setText(
          tx.itemView
              .getContext()
              .getString(R.string.expense_row_paid_via, row.paymentSource.name));
    } else {
      tx.source.setVisibility(View.GONE);
    }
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
