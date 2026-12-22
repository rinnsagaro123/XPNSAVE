package com.example.xpnsave.ui.wallet;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.WalletBudgetGroup;
import com.example.xpnsave.util.MoneyFormat;
import com.example.xpnsave.util.WalletBudgetTotals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WalletBudgetGroupRowAdapter
    extends RecyclerView.Adapter<WalletBudgetGroupRowAdapter.Holder> {

  public interface Listener {
    void onOpen(WalletBudgetGroup group);

    void onEdit(WalletBudgetGroup group);
  }

  private final List<WalletBudgetGroup> groups = new ArrayList<>();
  private final Map<Long, WalletBudgetTotals> totalsByGroup = new HashMap<>();
  private Listener listener;

  public void setGroups(List<WalletBudgetGroup> groups, Map<Long, WalletBudgetTotals> totalsByGroup) {
    this.groups.clear();
    if (groups != null) {
      this.groups.addAll(groups);
    }
    this.totalsByGroup.clear();
    if (totalsByGroup != null) {
      this.totalsByGroup.putAll(totalsByGroup);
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
            .inflate(R.layout.item_wallet_budget_group, parent, false);
    return new Holder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    holder.bind(groups.get(position));
  }

  @Override
  public int getItemCount() {
    return groups.size();
  }

  class Holder extends RecyclerView.ViewHolder {
    final TextView title;
    final TextView budget;
    final TextView stats;

    Holder(@NonNull View itemView) {
      super(itemView);
      title = itemView.findViewById(R.id.walletBudgetGroupTitle);
      budget = itemView.findViewById(R.id.walletBudgetGroupCap);
      stats = itemView.findViewById(R.id.walletBudgetGroupStats);
      ImageButton edit = itemView.findViewById(R.id.walletBudgetGroupEdit);
      itemView.setOnClickListener(v -> dispatchOpen());
      edit.setOnClickListener(v -> dispatchEdit());
    }

    void bind(WalletBudgetGroup group) {
      title.setText(group.title);
      if (group.budgetAmount > 0.005) {
        budget.setVisibility(View.VISIBLE);
        budget.setText(
            itemView.getContext()
                .getString(
                    R.string.wallet_budget_group_cap_label, MoneyFormat.format(group.budgetAmount)));
      } else {
        budget.setVisibility(View.GONE);
      }
      WalletBudgetTotals t = totalsByGroup.get(group.id);
      if (t == null) {
        t = WalletBudgetTotals.empty();
      }
      stats.setText(
          itemView
              .getContext()
              .getString(
                  R.string.wallet_budget_group_row_stats,
                  MoneyFormat.format(t.planned),
                  MoneyFormat.format(t.spent),
                  MoneyFormat.format(t.remaining),
                  t.lineCount));
    }

    private void dispatchOpen() {
      if (listener == null) {
        return;
      }
      int pos = getBindingAdapterPosition();
      if (pos != RecyclerView.NO_POSITION) {
        listener.onOpen(groups.get(pos));
      }
    }

    private void dispatchEdit() {
      if (listener == null) {
        return;
      }
      int pos = getBindingAdapterPosition();
      if (pos != RecyclerView.NO_POSITION) {
        listener.onEdit(groups.get(pos));
      }
    }
  }
}