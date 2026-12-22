package com.example.xpnsave.ui.plan;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.PlanCategoryFundWalletLine;
import com.example.xpnsave.util.MoneyFormat;

import java.util.ArrayList;
import java.util.List;

public class PlanCategoryFundWalletRowAdapter
    extends RecyclerView.Adapter<PlanCategoryFundWalletRowAdapter.Holder> {

  public interface Listener {
    void onEdit(PlanCategoryFundWalletLine line);

    void onDelete(PlanCategoryFundWalletLine line);
  }

  private final List<PlanCategoryFundWalletLine> items = new ArrayList<>();
  private Listener listener;

  public void setItems(List<PlanCategoryFundWalletLine> items) {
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
            .inflate(R.layout.item_plan_category_fund_wallet_row, parent, false);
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
    final TextView name;
    final TextView note;
    final TextView amount;
    final ImageButton edit;
    final ImageButton delete;

    Holder(@NonNull View itemView) {
      super(itemView);
      name = itemView.findViewById(R.id.planCategoryFundWalletName);
      note = itemView.findViewById(R.id.planCategoryFundWalletNote);
      amount = itemView.findViewById(R.id.planCategoryFundWalletAmount);
      edit = itemView.findViewById(R.id.planCategoryFundWalletEdit);
      delete = itemView.findViewById(R.id.planCategoryFundWalletDelete);
    }

    void bind(PlanCategoryFundWalletLine line) {
      String walletName = line.wallet != null ? line.wallet.name : "—";
      name.setText(walletName);
      amount.setText(MoneyFormat.format(line.displayAmount));
      String n = line.row.note != null ? line.row.note.trim() : "";
      if (!TextUtils.isEmpty(n)) {
        note.setVisibility(View.VISIBLE);
        note.setText(n);
      } else {
        note.setVisibility(View.GONE);
      }
      edit.setOnClickListener(
          v -> {
            if (listener != null) {
              listener.onEdit(line);
            }
          });
      delete.setOnClickListener(
          v -> {
            if (listener != null) {
              listener.onDelete(line);
            }
          });
    }
  }
}