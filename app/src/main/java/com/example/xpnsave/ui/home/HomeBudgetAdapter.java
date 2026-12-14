package com.example.xpnsave.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.BudgetWithProgress;
import com.example.xpnsave.util.MoneyFormat;

import java.util.ArrayList;
import java.util.List;

public class HomeBudgetAdapter extends RecyclerView.Adapter<HomeBudgetAdapter.Holder> {

  public interface Listener {
    void onBudgetClick(BudgetWithProgress row);
  }

  private final List<BudgetWithProgress> items = new ArrayList<>();
  private Listener listener;

  public void setListener(Listener listener) {
    this.listener = listener;
  }

  public void setItems(List<BudgetWithProgress> items) {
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
            .inflate(R.layout.item_home_budget_row, parent, false);
    return new Holder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    BudgetWithProgress row = items.get(position);
    String name = row.category != null ? row.category.name : "—";
    holder.name.setText(name);
    holder.amounts.setText(
        MoneyFormat.format(row.spentThisMonth)
            + " / "
            + MoneyFormat.format(row.budget.monthlyLimit));
    int progress = (int) (row.progressFraction() * 100);
    holder.bar.setProgress(Math.min(100, progress));
    boolean over = row.spentThisMonth > row.budget.monthlyLimit;
    holder.overBudget.setVisibility(over ? View.VISIBLE : View.GONE);
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  class Holder extends RecyclerView.ViewHolder {
    final TextView name;
    final TextView amounts;
    final ProgressBar bar;
    final TextView overBudget;

    Holder(@NonNull View itemView) {
      super(itemView);
      name = itemView.findViewById(R.id.homeBudgetName);
      amounts = itemView.findViewById(R.id.homeBudgetAmounts);
      bar = itemView.findViewById(R.id.homeBudgetProgress);
      overBudget = itemView.findViewById(R.id.homeBudgetOver);
      itemView.setOnClickListener(
          v -> {
            if (listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
              listener.onBudgetClick(items.get(pos));
            }
          });
    }
  }
}
