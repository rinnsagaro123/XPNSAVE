package com.example.xpnsave.ui.expenses;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.RecurringExpense;
import com.example.xpnsave.util.MoneyFormat;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.ArrayList;
import java.util.List;

public class RecurringExpenseAdapter extends RecyclerView.Adapter<RecurringExpenseAdapter.Holder> {

  public interface Listener {
    void onToggle(RecurringExpense item, boolean active);

    void onPostNow(RecurringExpense item);

    void onEdit(RecurringExpense item);

    void onDelete(RecurringExpense item);
  }

  private final List<RecurringExpense> items = new ArrayList<>();
  private Listener listener;

  public void setItems(List<RecurringExpense> items) {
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
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    View view =
        LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recurring, parent, false);
    return new Holder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    RecurringExpense item = items.get(position);
    holder.title.setText(item.description);
    holder.subtitle.setText(
        MoneyFormat.format(item.amount)
            + " • "
            + intervalLabel(item));
    holder.activeSwitch.setOnCheckedChangeListener(null);
    holder.activeSwitch.setChecked(item.active);
    holder.activeSwitch.setOnCheckedChangeListener(
        (buttonView, isChecked) -> {
          if (listener != null) {
            listener.onToggle(item, isChecked);
          }
        });
  }

  private static String intervalLabel(RecurringExpense item) {
    if (RecurringExpense.INTERVAL_WEEKLY.equals(item.intervalType)) {
      return "Weekly";
    }
    if (RecurringExpense.INTERVAL_BIWEEKLY.equals(item.intervalType)) {
      return "Every 2 weeks";
    }
    return "Monthly (day " + item.dayOfMonth + ")";
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  class Holder extends RecyclerView.ViewHolder {
    final TextView title;
    final TextView subtitle;
    final SwitchMaterial activeSwitch;

    Holder(@NonNull View itemView) {
      super(itemView);
      title = itemView.findViewById(R.id.recurringTitle);
      subtitle = itemView.findViewById(R.id.recurringSubtitle);
      activeSwitch = itemView.findViewById(R.id.recurringActive);
      itemView.findViewById(R.id.recurringPostNow)
          .setOnClickListener(
              v -> {
                if (listener != null) {
                  int pos = getBindingAdapterPosition();
                  if (pos != RecyclerView.NO_POSITION) {
                    listener.onPostNow(items.get(pos));
                  }
                }
              });
      itemView.findViewById(R.id.recurringEdit)
          .setOnClickListener(
              v -> {
                if (listener != null) {
                  int pos = getBindingAdapterPosition();
                  if (pos != RecyclerView.NO_POSITION) {
                    listener.onEdit(items.get(pos));
                  }
                }
              });
      ImageButton delete = itemView.findViewById(R.id.recurringDelete);
      delete.setOnClickListener(
          v -> {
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
