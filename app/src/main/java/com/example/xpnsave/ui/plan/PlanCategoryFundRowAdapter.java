package com.example.xpnsave.ui.plan;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.PlanCategoryFundSummary;
import com.example.xpnsave.data.PlanCategoryFundWalletLine;
import com.example.xpnsave.util.MoneyFormat;

import java.util.ArrayList;
import java.util.List;

public class PlanCategoryFundRowAdapter
    extends RecyclerView.Adapter<PlanCategoryFundRowAdapter.Holder> {

  public interface Listener {
    void onOpen(PlanCategoryFundSummary row);

    void onEdit(PlanCategoryFundSummary row);
  }

  private final List<PlanCategoryFundSummary> items = new ArrayList<>();
  private Listener listener;

  public void setItems(List<PlanCategoryFundSummary> items) {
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

    Holder(@NonNull View itemView) {
      super(itemView);
      colorDot = itemView.findViewById(R.id.planCategoryFundColorDot);
      name = itemView.findViewById(R.id.planCategoryFundName);
      stats = itemView.findViewById(R.id.planCategoryFundStats);
      wallets = itemView.findViewById(R.id.planCategoryFundWallets);
      ImageButton edit = itemView.findViewById(R.id.planCategoryFundEdit);
      itemView.setOnClickListener(v -> dispatchOpen());
      edit.setOnClickListener(v -> dispatchEdit());
    }

    void bind(PlanCategoryFundSummary row) {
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
              .getString(R.string.plan_category_fund_row_stats, MoneyFormat.format(row.allocated)));
      StringBuilder walletText = new StringBuilder();
      for (int i = 0; i < row.walletLines.size(); i++) {
        PlanCategoryFundWalletLine line = row.walletLines.get(i);
        if (i > 0) {
          walletText.append(" · ");
        }
        String wName = line.wallet != null ? line.wallet.name : "—";
        walletText
            .append(wName)
            .append(" ")
            .append(MoneyFormat.format(line.displayAmount));
      }
      if (walletText.length() > 0) {
        wallets.setVisibility(View.VISIBLE);
        wallets.setText(walletText.toString());
      } else {
        wallets.setVisibility(View.GONE);
      }
    }

    private void dispatchOpen() {
      if (listener == null) {
        return;
      }
      int pos = getBindingAdapterPosition();
      if (pos != RecyclerView.NO_POSITION) {
        listener.onOpen(items.get(pos));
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
  }
}