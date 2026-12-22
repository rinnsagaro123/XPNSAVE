package com.example.xpnsave.ui.plan;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.SpendPlanGroup;
import com.example.xpnsave.util.MoneyFormat;
import com.example.xpnsave.util.SpendPlanTotals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SpendPlanGroupRowAdapter extends RecyclerView.Adapter<SpendPlanGroupRowAdapter.Holder> {

  public interface Listener {
    void onOpen(SpendPlanGroup group);

    void onEdit(SpendPlanGroup group);
  }

  private final List<SpendPlanGroup> groups = new ArrayList<>();
  private final Map<Long, SpendPlanTotals> totalsByGroup = new HashMap<>();
  private Listener listener;

  public void setGroups(List<SpendPlanGroup> groups, Map<Long, SpendPlanTotals> totalsByGroup) {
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
            .inflate(R.layout.item_spend_plan_group, parent, false);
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
      title = itemView.findViewById(R.id.spendPlanGroupTitle);
      budget = itemView.findViewById(R.id.spendPlanGroupBudget);
      stats = itemView.findViewById(R.id.spendPlanGroupStats);
      ImageButton edit = itemView.findViewById(R.id.spendPlanGroupEdit);
      itemView.setOnClickListener(v -> dispatchOpen());
      edit.setOnClickListener(
          v -> {
            if (listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
              listener.onEdit(groups.get(pos));
            }
          });
    }

    void bind(SpendPlanGroup group) {
      title.setText(group.title);
      if (group.budgetAmount > 0.005) {
        budget.setVisibility(View.VISIBLE);
        budget.setText(
            itemView
                .getContext()
                .getString(R.string.spend_plan_group_budget_label, MoneyFormat.format(group.budgetAmount)));
      } else {
        budget.setVisibility(View.GONE);
      }
      SpendPlanTotals totals = totalsByGroup.get(group.id);
      if (totals == null) {
        totals = SpendPlanTotals.empty();
      }
      stats.setText(
          itemView
              .getContext()
              .getString(
                  R.string.spend_plan_group_row_stats,
                  MoneyFormat.format(totals.planned),
                  MoneyFormat.format(totals.paid),
                  MoneyFormat.format(totals.remaining),
                  totals.open + totals.bought));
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
  }
}