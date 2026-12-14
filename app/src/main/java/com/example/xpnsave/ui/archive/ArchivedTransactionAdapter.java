package com.example.xpnsave.ui.archive;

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
import com.example.xpnsave.util.MoneyFormat;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ArchivedTransactionAdapter
    extends RecyclerView.Adapter<ArchivedTransactionAdapter.Holder> {

  public interface Listener {
    void onRestore(TransactionWithDetails row);

    void onDeleteForever(TransactionWithDetails row);
  }

  private final List<TransactionWithDetails> items = new ArrayList<>();
  private final Map<Long, String> walletNames = new HashMap<>();
  private final DateFormat dateTimeFormat =
      DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault());
  private Listener listener;

  public void setListener(Listener listener) {
    this.listener = listener;
  }

  public void setWalletNames(Map<Long, String> names) {
    walletNames.clear();
    if (names != null) {
      walletNames.putAll(names);
    }
  }

  public void setItems(List<TransactionWithDetails> rows) {
    items.clear();
    if (rows != null) {
      items.addAll(rows);
    }
    notifyDataSetChanged();
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    View view =
        LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_archived_transaction, parent, false);
    return new Holder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    TransactionWithDetails row = items.get(position);
    String wallet = row.paymentSource != null ? row.paymentSource.name : "—";
    String when = dateTimeFormat.format(new Date(row.transaction.timestampMillis));
    String archivedWhen =
        dateTimeFormat.format(new Date(row.transaction.archivedAtMillis));
    String desc = row.transaction.description != null ? row.transaction.description : "—";
    String amount = MoneyFormat.format(row.transaction.amount);

    int primaryColor =
        ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary);
    int green =
        ContextCompat.getColor(holder.itemView.getContext(), R.color.balance_green);
    int red = ContextCompat.getColor(holder.itemView.getContext(), R.color.expense_red);

    if (row.transaction.isTransfer()) {
      holder.typeBadge.setText(R.string.archive_type_transfer);
      String toName = "—";
      Long toId = row.transaction.transferToSourceId;
      if (toId != null && walletNames.containsKey(toId)) {
        toName = walletNames.get(toId);
      }
      String noteSuffix = "";
      if (desc != null && !desc.isEmpty() && !"Transfer".equals(desc) && !"—".equals(desc)) {
        noteSuffix =
            holder.itemView.getContext().getString(R.string.log_transfer_note, desc);
      }
      holder.line.setText(
          holder.itemView
              .getContext()
              .getString(R.string.log_transfer_line, amount, wallet, toName, noteSuffix));
      holder.amount.setText(amount);
      holder.amount.setTextColor(primaryColor);
    } else if (row.transaction.isIncome()) {
      holder.typeBadge.setText(R.string.archive_type_income);
      holder.line.setText(
          holder.itemView.getContext().getString(R.string.log_received_line, amount, desc, wallet));
      holder.amount.setText("+" + amount);
      holder.amount.setTextColor(green);
    } else {
      holder.typeBadge.setText(R.string.archive_type_expense);
      String category = row.category != null ? row.category.name : "—";
      holder.line.setText(
          holder.itemView
              .getContext()
              .getString(R.string.log_spent_line, amount, desc, category, wallet));
      holder.amount.setText("−" + amount);
      holder.amount.setTextColor(red);
    }

    holder.when.setText(when);
    holder.archivedWhen.setText(
        holder.itemView.getContext().getString(R.string.archived_on, archivedWhen));
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  class Holder extends RecyclerView.ViewHolder {
    final TextView line;
    final TextView typeBadge;
    final TextView amount;
    final TextView when;
    final TextView archivedWhen;

    Holder(@NonNull View itemView) {
      super(itemView);
      line = itemView.findViewById(R.id.archiveLine);
      typeBadge = itemView.findViewById(R.id.archiveTypeBadge);
      amount = itemView.findViewById(R.id.archiveAmount);
      when = itemView.findViewById(R.id.archiveWhen);
      archivedWhen = itemView.findViewById(R.id.archiveArchivedWhen);
      ImageButton restore = itemView.findViewById(R.id.archiveRestore);
      ImageButton delete = itemView.findViewById(R.id.archiveDeleteForever);
      restore.setOnClickListener(
          v -> {
            if (listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
              listener.onRestore(items.get(pos));
            }
          });
      delete.setOnClickListener(
          v -> {
            if (listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
              listener.onDeleteForever(items.get(pos));
            }
          });
    }
  }
}