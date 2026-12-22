package com.example.xpnsave.ui.plan;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.CategoryWalletBudgetCompile;
import com.example.xpnsave.data.WalletBudgetCategoryLine;
import com.example.xpnsave.util.MoneyFormat;

import java.util.ArrayList;
import java.util.List;

public class CategoryWalletBudgetCompileAdapter
    extends RecyclerView.Adapter<CategoryWalletBudgetCompileAdapter.Holder> {

  public interface Listener {
    void onOpen(CategoryWalletBudgetCompile row);
  }

  private final List<CategoryWalletBudgetCompile> items = new ArrayList<>();
  private Listener listener;

  public void setItems(List<CategoryWalletBudgetCompile> items) {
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
            .inflate(R.layout.item_plan_category_fund_row, parent, false);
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
    final TextView stats;
    final TextView wallets;
    final View editBtn;

    Holder(@NonNull View itemView) {
      super(itemView);
      colorDot = itemView.findViewById(R.id.planCategoryFundColorDot);
      name = itemView.findViewById(R.id.planCategoryFundName);
      stats = itemView.findViewById(R.id.planCategoryFundStats);
      wallets = itemView.findViewById(R.id.planCategoryFundWallets);
      editBtn = itemView.findViewById(R.id.planCategoryFundEdit);
      editBtn.setVisibility(View.GONE);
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

    void bind(CategoryWalletBudgetCompile row) {
      if (row.category == null) {
        return;
      }
      name.setText(row.category.name);
      if (colorDot.getBackground() != null) {
        try {
          colorDot.getBackground().setTint(Color.parseColor(row.category.colorHex));
        } catch (IllegalArgumentException e) {
          colorDot.getBackground().setTint(Color.GRAY);
        }
      }
      stats.setText(
          itemView
              .getContext()
              .getString(
                  R.string.plan_category_compile_total, MoneyFormat.format(row.totalAmount)));
      StringBuilder walletText = new StringBuilder();
      for (int i = 0; i < row.walletLines.size(); i++) {
        WalletBudgetCategoryLine line = row.walletLines.get(i);
        if (i > 0) {
          walletText.append(" · ");
        }
        String wName = line.wallet != null ? line.wallet.name : "—";
        double amt = line.budget != null ? line.budget.monthlyLimit : 0;
        walletText.append(wName).append(" ").append(MoneyFormat.format(amt));
      }
      wallets.setText(walletText.toString());
    }
  }
}