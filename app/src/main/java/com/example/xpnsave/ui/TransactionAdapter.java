package com.example.xpnsave.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.util.MoneyFormat;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

  public interface OnTransactionLongClick {
    void onLongClick(TransactionWithDetails item);
  }

  private final List<TransactionWithDetails> items = new ArrayList<>();
  private final DateFormat dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
  private OnTransactionLongClick longClickListener;

  public void setItems(List<TransactionWithDetails> items) {
    this.items.clear();
    if (items != null) {
      this.items.addAll(items);
    }
    notifyDataSetChanged();
  }

  public void setOnTransactionLongClick(OnTransactionLongClick listener) {
    longClickListener = listener;
  }

  @NonNull
  @Override
  public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    View view =
        LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_transaction, parent, false);
    return new ViewHolder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
    TransactionWithDetails row = items.get(position);
    holder.description.setText(row.transaction.description);
    holder.amount.setText(MoneyFormat.format(row.transaction.amount));
    holder.category.setText(row.category != null ? row.category.name : "—");
    holder.source.setText(row.paymentSource != null ? row.paymentSource.name : "—");
    holder.date.setText(dateFormat.format(new Date(row.transaction.timestampMillis)));
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  class ViewHolder extends RecyclerView.ViewHolder {
    final TextView description;
    final TextView amount;
    final TextView category;
    final TextView source;
    final TextView date;

    ViewHolder(@NonNull View itemView) {
      super(itemView);
      description = itemView.findViewById(R.id.transactionDescription);
      amount = itemView.findViewById(R.id.transactionAmount);
      category = itemView.findViewById(R.id.transactionCategory);
      source = itemView.findViewById(R.id.transactionSource);
      date = itemView.findViewById(R.id.transactionDate);

      itemView.setOnLongClickListener(
          v -> {
            if (longClickListener != null) {
              int pos = getBindingAdapterPosition();
              if (pos != RecyclerView.NO_POSITION) {
                longClickListener.onLongClick(items.get(pos));
              }
            }
            return true;
          });
    }
  }
}
