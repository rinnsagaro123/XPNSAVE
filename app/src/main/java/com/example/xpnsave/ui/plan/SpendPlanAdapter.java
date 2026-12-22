package com.example.xpnsave.ui.plan;

import android.graphics.Paint;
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
import com.example.xpnsave.data.SpendPlanItem;
import com.example.xpnsave.util.MoneyFormat;

import java.util.ArrayList;
import java.util.List;

public class SpendPlanAdapter extends RecyclerView.Adapter<SpendPlanAdapter.Holder> {

  public interface Listener {
    void onLogPurchase(SpendPlanItem item);

    void onMarkBought(SpendPlanItem item);

    void onEdit(SpendPlanItem item);

    void onDelete(SpendPlanItem item);
  }

  private final List<SpendPlanItem> items = new ArrayList<>();
  private Listener listener;

  public void setItems(List<SpendPlanItem> items) {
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
        LayoutInflater.from(parent.getContext()).inflate(R.layout.item_spend_plan, parent, false);
    return new Holder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    holder.bind(items.get(position));
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  class Holder extends RecyclerView.ViewHolder {
    final TextView title;
    final TextView amounts;
    final TextView note;
    final ImageButton logBtn;
    final ImageButton markBoughtBtn;

    Holder(@NonNull View itemView) {
      super(itemView);
      title = itemView.findViewById(R.id.spendPlanTitle);
      amounts = itemView.findViewById(R.id.spendPlanAmounts);
      note = itemView.findViewById(R.id.spendPlanNote);
      logBtn = itemView.findViewById(R.id.spendPlanLog);
      markBoughtBtn = itemView.findViewById(R.id.spendPlanMarkBought);
      ImageButton edit = itemView.findViewById(R.id.spendPlanEdit);
      ImageButton delete = itemView.findViewById(R.id.spendPlanDelete);
      edit.setOnClickListener(v -> dispatchEdit());
      delete.setOnClickListener(v -> dispatchDelete());
      amounts.setOnClickListener(v -> dispatchEdit());
      logBtn.setOnClickListener(v -> dispatchLog());
      markBoughtBtn.setOnClickListener(v -> dispatchMarkBought());
    }

    void bind(SpendPlanItem item) {
      title.setText(item.title);
      boolean bought = item.isFullyBought();
      boolean canLog = item.hasPlannedAmount() && !bought;
      boolean canMark = !item.hasPlannedAmount() && !bought;

      title.setAlpha(bought ? 0.55f : 1f);
      int flags = title.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG;
      if (bought) {
        flags |= Paint.STRIKE_THRU_TEXT_FLAG;
      }
      title.setPaintFlags(flags);

      if (canLog) {
        title.setClickable(true);
        title.setFocusable(true);
        title.setOnClickListener(v -> dispatchLog());
        title.setContentDescription(
            itemView.getContext().getString(R.string.spend_plan_log_purchase));
      } else if (canMark) {
        title.setClickable(true);
        title.setFocusable(true);
        title.setOnClickListener(v -> dispatchMarkBought());
        title.setContentDescription(
            itemView.getContext().getString(R.string.spend_plan_mark_bought));
      } else {
        title.setClickable(false);
        title.setFocusable(false);
        title.setOnClickListener(null);
        title.setContentDescription(item.title);
      }

      if (item.hasPlannedAmount()) {
        amounts.setVisibility(View.VISIBLE);
        if (bought) {
          amounts.setText(
              itemView
                  .getContext()
                  .getString(
                      R.string.spend_plan_row_bought,
                      MoneyFormat.format(item.estimatedAmount),
                      MoneyFormat.format(item.paidAmount)));
        } else {
          amounts.setText(
              itemView
                  .getContext()
                  .getString(
                      R.string.spend_plan_row_progress,
                      MoneyFormat.format(item.estimatedAmount),
                      MoneyFormat.format(item.paidAmount),
                      MoneyFormat.format(item.remainingAmount())));
        }
        amounts.setAlpha(bought ? 0.55f : 1f);
        amounts.setClickable(!bought);
        amounts.setOnClickListener(bought ? null : v -> dispatchEdit());
      } else if (bought) {
        amounts.setVisibility(View.VISIBLE);
        amounts.setText(R.string.spend_plan_row_no_amount_bought);
        amounts.setAlpha(0.55f);
        amounts.setClickable(false);
        amounts.setOnClickListener(null);
      } else {
        amounts.setVisibility(View.GONE);
        amounts.setClickable(false);
        amounts.setOnClickListener(null);
      }

      String noteText = item.note != null ? item.note.trim() : "";
      if (!TextUtils.isEmpty(noteText)) {
        note.setVisibility(View.VISIBLE);
        note.setText(noteText);
        note.setAlpha(bought ? 0.55f : 1f);
      } else {
        note.setVisibility(View.GONE);
      }

      logBtn.setVisibility(canLog ? View.VISIBLE : View.GONE);
      markBoughtBtn.setVisibility(canMark ? View.VISIBLE : View.GONE);

      int accent = ContextCompat.getColor(itemView.getContext(), R.color.balance_green);
      if (canLog) {
        logBtn.setColorFilter(accent);
      }
      if (canMark) {
        markBoughtBtn.setColorFilter(accent);
      }
    }

    private void dispatchLog() {
      if (listener == null) {
        return;
      }
      int pos = getBindingAdapterPosition();
      if (pos != RecyclerView.NO_POSITION) {
        listener.onLogPurchase(items.get(pos));
      }
    }

    private void dispatchMarkBought() {
      if (listener == null) {
        return;
      }
      int pos = getBindingAdapterPosition();
      if (pos != RecyclerView.NO_POSITION) {
        listener.onMarkBought(items.get(pos));
      }
    }

    private void dispatchEdit() {
      if (listener == null) {
        return;
      }
      int pos = getBindingAdapterPosition();
      if (pos != RecyclerView.NO_POSITION) {
        listener.onEdit(items.get(pos));
      }
    }

    private void dispatchDelete() {
      if (listener == null) {
        return;
      }
      int pos = getBindingAdapterPosition();
      if (pos != RecyclerView.NO_POSITION) {
        listener.onDelete(items.get(pos));
      }
    }
  }
}