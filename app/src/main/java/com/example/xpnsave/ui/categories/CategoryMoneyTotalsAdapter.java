package com.example.xpnsave.ui.categories;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.CategoryMoneySummary;
import com.example.xpnsave.util.MoneyFormat;

import java.util.ArrayList;
import java.util.List;

public class CategoryMoneyTotalsAdapter
    extends RecyclerView.Adapter<CategoryMoneyTotalsAdapter.Holder> {

  public interface Listener {
    void onOpen(CategoryMoneySummary row);
  }

  private final List<CategoryMoneySummary> items = new ArrayList<>();
  private Listener listener;

  public void setItems(List<CategoryMoneySummary> items) {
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
        LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_category_money_row, parent, false);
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
    final View colorDot;
    final TextView name;
    final TextView planned;
    final TextView spent;
    final TextView left;

    Holder(@NonNull View itemView) {
      super(itemView);
      colorDot = itemView.findViewById(R.id.categoryMoneyColorDot);
      name = itemView.findViewById(R.id.categoryMoneyName);
      planned = itemView.findViewById(R.id.categoryMoneyPlanned);
      spent = itemView.findViewById(R.id.categoryMoneySpent);
      left = itemView.findViewById(R.id.categoryMoneyLeft);
      itemView.setOnClickListener(
          v -> {
            if (listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
              listener.onOpen(items.get(pos));
            }
          });
    }

    void bind(CategoryMoneySummary row) {
      name.setText(row.category.name);
      if (colorDot.getBackground() != null) {
        try {
          colorDot.getBackground().setTint(Color.parseColor(row.category.colorHex));
        } catch (IllegalArgumentException e) {
          colorDot.getBackground().setTint(Color.GRAY);
        }
      }
      double plan = row.plannedTotal();
      if (plan > 0.005) {
        planned.setVisibility(View.VISIBLE);
        if (row.walletPlanned > 0.005) {
          planned.setText(
              itemView
                  .getContext()
                  .getString(R.string.category_money_row_planned_wallet, MoneyFormat.format(plan)));
        } else {
          planned.setText(
              itemView
                  .getContext()
                  .getString(
                      R.string.category_money_row_planned_profile, MoneyFormat.format(plan)));
        }
      } else {
        planned.setVisibility(View.GONE);
      }
      spent.setText(
          itemView
              .getContext()
              .getString(R.string.category_money_row_spent, MoneyFormat.format(row.spent)));
      if (plan > 0.005) {
        left.setVisibility(View.VISIBLE);
        double remaining = row.left();
        left.setText(
            itemView
                .getContext()
                .getString(R.string.category_money_row_left, MoneyFormat.format(remaining)));
        int green = ContextCompat.getColor(itemView.getContext(), R.color.balance_green);
        int red = ContextCompat.getColor(itemView.getContext(), R.color.expense_red);
        left.setTextColor(remaining >= -0.005 ? green : red);
      } else {
        left.setVisibility(View.GONE);
      }
    }
  }
}