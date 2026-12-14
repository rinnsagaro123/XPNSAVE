package com.example.xpnsave.ui.categories;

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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CategorySpendingAdapter extends RecyclerView.Adapter<CategorySpendingAdapter.Holder> {

  private final List<TransactionWithDetails> items = new ArrayList<>();
  private final Map<Long, String> walletNames = new HashMap<>();
  private final DateFormat dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);

  public void setWalletNames(Map<Long, String> names) {
    walletNames.clear();
    if (names != null) {
      walletNames.putAll(names);
    }
  }

  public void setItems(List<TransactionWithDetails> items) {
    this.items.clear();
    if (items != null) {
      this.items.addAll(items);
    }
    notifyDataSetChanged();
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    View view =
        LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_category_spending_row, parent, false);
    return new Holder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    TransactionWithDetails row = items.get(position);
    holder.desc.setText(row.transaction.description);
    holder.amount.setText(MoneyFormat.format(row.transaction.amount));
    String wallet =
        row.paymentSource != null
            ? row.paymentSource.name
            : walletNames.getOrDefault(row.transaction.sourceId, "—");
    String when = dateFormat.format(new Date(row.transaction.timestampMillis));
    holder.meta.setText(holder.itemView.getContext().getString(R.string.category_spending_row_meta, wallet, when));
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  static class Holder extends RecyclerView.ViewHolder {
    final TextView desc;
    final TextView amount;
    final TextView meta;

    Holder(@NonNull View itemView) {
      super(itemView);
      desc = itemView.findViewById(R.id.categorySpendingDesc);
      amount = itemView.findViewById(R.id.categorySpendingAmount);
      meta = itemView.findViewById(R.id.categorySpendingMeta);
    }
  }
}