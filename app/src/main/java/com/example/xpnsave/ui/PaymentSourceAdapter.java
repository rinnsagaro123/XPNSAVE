package com.example.xpnsave.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.util.MoneyFormat;

import java.util.ArrayList;
import java.util.List;

public class PaymentSourceAdapter extends RecyclerView.Adapter<PaymentSourceAdapter.ViewHolder> {

  public interface Listener {
    void onOpen(PaymentSource source);

    void onAddFunds(PaymentSource source);

    void onTransfer(PaymentSource source);

    void onEdit(PaymentSource source);

    void onDelete(PaymentSource source);
  }

  private final List<PaymentSource> items = new ArrayList<>();
  private Listener listener;

  public void setItems(List<PaymentSource> items) {
    this.items.clear();
    if (items != null) {
      this.items.addAll(items);
    }
    notifyDataSetChanged();
  }

  public void setListener(Listener listener) {
    this.listener = listener;
  }

  @NonNull
  @Override
  public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    View view =
        LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_payment_source, parent, false);
    return new ViewHolder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
    PaymentSource source = items.get(position);
    holder.name.setText(source.name);
    holder.balance.setText(MoneyFormat.format(source.balance));
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  class ViewHolder extends RecyclerView.ViewHolder {
    final TextView name;
    final TextView balance;

    ViewHolder(@NonNull View itemView) {
      super(itemView);
      name = itemView.findViewById(R.id.sourceName);
      balance = itemView.findViewById(R.id.sourceBalance);
      itemView.setOnClickListener(
          v -> {
            if (listener != null) {
              int pos = getBindingAdapterPosition();
              if (pos != RecyclerView.NO_POSITION) {
                listener.onOpen(items.get(pos));
              }
            }
          });
      itemView.findViewById(R.id.addFundsSource).setOnClickListener(v -> {
        if (listener != null) {
          int pos = getBindingAdapterPosition();
          if (pos != RecyclerView.NO_POSITION) {
            listener.onAddFunds(items.get(pos));
          }
        }
      });
      itemView.findViewById(R.id.transferSource).setOnClickListener(v -> {
        if (listener != null) {
          int pos = getBindingAdapterPosition();
          if (pos != RecyclerView.NO_POSITION) {
            listener.onTransfer(items.get(pos));
          }
        }
      });
      itemView.findViewById(R.id.editSource).setOnClickListener(v -> {
        if (listener != null) {
          int pos = getBindingAdapterPosition();
          if (pos != RecyclerView.NO_POSITION) {
            listener.onEdit(items.get(pos));
          }
        }
      });
      itemView.findViewById(R.id.deleteSource).setOnClickListener(v -> {
        if (listener != null) {
          int pos = getBindingAdapterPosition();
          if (pos != RecyclerView.NO_POSITION) {
            listener.onDelete(items.get(pos));
          }
        }
      });
    }
  }
}
