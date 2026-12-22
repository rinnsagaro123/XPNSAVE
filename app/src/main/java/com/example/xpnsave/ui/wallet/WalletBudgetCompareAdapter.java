package com.example.xpnsave.ui.wallet;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import com.google.android.material.card.MaterialCardView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.WalletBudgetWithProgress;
import com.example.xpnsave.util.MoneyFormat;

import java.util.ArrayList;
import java.util.List;

public class WalletBudgetCompareAdapter
    extends RecyclerView.Adapter<WalletBudgetCompareAdapter.Holder> {

  public interface Listener {
    void onOpen(WalletBudgetWithProgress row);

    void onEdit(WalletBudgetWithProgress row);

    void onDelete(WalletBudgetWithProgress row);
  }

  private final List<WalletBudgetWithProgress> items = new ArrayList<>();
  private Listener listener;

  public void setListener(Listener listener) {
    this.listener = listener;
  }

  public void setItems(List<WalletBudgetWithProgress> items) {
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
            .inflate(R.layout.item_wallet_budget_compare, parent, false);
    return new Holder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    WalletBudgetWithProgress row = items.get(position);
    String name = row.category != null ? row.category.name : "—";
    holder.name.setText(name);
    String budgetNote =
        row.budget != null && row.budget.description != null ? row.budget.description.trim() : "";
    if (!TextUtils.isEmpty(budgetNote)) {
      holder.description.setVisibility(View.VISIBLE);
      holder.description.setText(budgetNote);
      holder.tapHint.setVisibility(View.GONE);
    } else {
      holder.description.setVisibility(View.GONE);
      holder.tapHint.setVisibility(View.VISIBLE);
    }
    double plan = row.budget != null ? row.budget.monthlyLimit : 0;
    holder.plan.setText(MoneyFormat.format(plan));
    double actual = row.spentInPeriod;
    holder.actual.setText(MoneyFormat.format(actual));
    double remaining = plan - actual;
    holder.remaining.setText(MoneyFormat.format(remaining));
    boolean met = plan > 0 && actual >= plan - 0.005 && actual <= plan + 0.005;
    boolean over = plan > 0 && actual > plan + 0.005;
    int red = ContextCompat.getColor(holder.itemView.getContext(), R.color.expense_red);
    int green = ContextCompat.getColor(holder.itemView.getContext(), R.color.balance_green);
    int primary =
        ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary);
    int secondary =
        ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary);
    if (met) {
      holder.plan.setTextColor(red);
      holder.actual.setTextColor(red);
      holder.remaining.setTextColor(red);
    } else if (over) {
      holder.plan.setTextColor(secondary);
      holder.actual.setTextColor(red);
      holder.remaining.setTextColor(red);
    } else {
      holder.plan.setTextColor(secondary);
      holder.actual.setTextColor(primary);
      holder.remaining.setTextColor(remaining >= 0 ? green : red);
    }
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  class Holder extends RecyclerView.ViewHolder {
    final TextView name;
    final TextView description;
    final TextView tapHint;
    final TextView plan;
    final TextView actual;
    final TextView remaining;

    Holder(@NonNull View itemView) {
      super(itemView);
      MaterialCardView card = itemView.findViewById(R.id.walletBudgetRowCard);
      name = itemView.findViewById(R.id.walletBudgetItemName);
      description = itemView.findViewById(R.id.walletBudgetItemDescription);
      tapHint = itemView.findViewById(R.id.walletBudgetItemTapHint);
      card.setOnClickListener(
          v -> {
            if (listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
              listener.onOpen(items.get(pos));
            }
          });
      plan = itemView.findViewById(R.id.walletBudgetPlanAmount);
      actual = itemView.findViewById(R.id.walletBudgetActualAmount);
      remaining = itemView.findViewById(R.id.walletBudgetRemainingAmount);
      ImageButton edit = itemView.findViewById(R.id.walletBudgetEdit);
      ImageButton delete = itemView.findViewById(R.id.walletBudgetDelete);
      edit.setOnClickListener(
          v -> {
            if (listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
              listener.onEdit(items.get(pos));
            }
          });
      delete.setOnClickListener(
          v -> {
            if (listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
              listener.onDelete(items.get(pos));
            }
          });
    }
  }
}