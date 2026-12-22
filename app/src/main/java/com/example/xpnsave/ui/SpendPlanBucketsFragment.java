package com.example.xpnsave.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.SpendPlanGroup;
import com.example.xpnsave.data.SpendPlanItem;
import com.example.xpnsave.ui.plan.PlanTabRefreshable;
import com.example.xpnsave.ui.plan.SpendPlanGroupDialog;
import com.example.xpnsave.ui.plan.SpendPlanGroupRowAdapter;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.MoneyFormat;
import com.example.xpnsave.util.RecyclerViewMeasureUtil;
import com.example.xpnsave.util.SpendPlanTotals;
import com.example.xpnsave.util.SystemBars;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SpendPlanBucketsFragment extends Fragment
    implements SpendPlanGroupRowAdapter.Listener, PlanTabRefreshable {

  private ExpenseRepository repository;
  private SpendPlanGroupRowAdapter adapter;
  private TextView totalPlanned;
  private TextView totalPaid;
  private TextView totalRemaining;
  private TextView openCount;
  private TextView emptyText;
  private View listDivider;
  private RecyclerView list;

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.fragment_spend_plan_buckets, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    repository = ((XpnsaveApp) requireActivity().getApplication()).getRepository();

    totalPlanned = view.findViewById(R.id.spendPlanTotalPlanned);
    totalPaid = view.findViewById(R.id.spendPlanTotalPaid);
    totalRemaining = view.findViewById(R.id.spendPlanTotalRemaining);
    openCount = view.findViewById(R.id.spendPlanOpenCount);
    emptyText = view.findViewById(R.id.spendPlanEmpty);
    listDivider = view.findViewById(R.id.spendPlanListDivider);
    list = view.findViewById(R.id.spendPlanGroupList);
    RecyclerViewMeasureUtil.configureForNestedScroll(list);
    list.setLayoutManager(new LinearLayoutManager(requireContext()));
    adapter = new SpendPlanGroupRowAdapter();
    adapter.setListener(this);
    list.setAdapter(adapter);

    FloatingActionButton fab = view.findViewById(R.id.spendPlanAddFab);
    fab.setOnClickListener(v -> showGroupDialog(null));
    SystemBars.applyFabSystemBarMargins(fab);
  }

  @Override
  public void onResume() {
    super.onResume();
    refresh();
  }

  @Override
  public void refresh() {
    if (repository == null || !isAdded()) {
      return;
    }
    List<SpendPlanGroup> groups = repository.getSpendPlanGroups();
    Map<Long, SpendPlanTotals> totalsByGroup = new HashMap<>();
    SpendPlanTotals all = SpendPlanTotals.empty();
    for (SpendPlanGroup group : groups) {
      List<SpendPlanItem> items = repository.getSpendPlanItemsForGroup(group.id);
      SpendPlanTotals t = SpendPlanTotals.from(items);
      totalsByGroup.put(group.id, t);
      all.add(t);
    }
    adapter.setGroups(groups, totalsByGroup);
    totalPlanned.setText(MoneyFormat.format(all.planned));
    totalPaid.setText(MoneyFormat.format(all.paid));
    totalRemaining.setText(MoneyFormat.format(all.remaining));
    openCount.setText(getString(R.string.spend_plan_counts, all.open, all.bought));
    boolean empty = groups.isEmpty();
    emptyText.setVisibility(empty ? View.VISIBLE : View.GONE);
    list.setVisibility(empty ? View.GONE : View.VISIBLE);
    listDivider.setVisibility(empty ? View.GONE : View.VISIBLE);
    list.post(() -> RecyclerViewMeasureUtil.expandToFitChildren(list));
  }

  @Override
  public void onOpen(SpendPlanGroup group) {
    SpendPlanGroupDialog.show(requireContext(), group.id, this::refresh);
  }

  @Override
  public void onEdit(SpendPlanGroup group) {
    showGroupDialog(group);
  }

  private void showGroupDialog(@Nullable SpendPlanGroup existing) {
    View dialogView = getLayoutInflater().inflate(R.layout.dialog_spend_plan_group_form, null);
    TextInputEditText titleField = dialogView.findViewById(R.id.spendPlanGroupTitleInput);
    TextInputEditText budgetField = dialogView.findViewById(R.id.spendPlanGroupBudgetInput);

    if (existing != null) {
      titleField.setText(existing.title);
      if (existing.budgetAmount > 0) {
        budgetField.setText(String.valueOf(existing.budgetAmount));
      }
    }

    int titleRes = existing == null ? R.string.spend_plan_group_add : R.string.spend_plan_group_edit;
    AlertDialog.Builder builder =
        new AlertDialog.Builder(requireContext())
            .setTitle(titleRes)
            .setView(dialogView)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(android.R.string.cancel, null);
    if (existing != null) {
      builder.setNeutralButton(R.string.delete, null);
    }
    AlertDialog dialog = builder.create();
    dialog.setOnShowListener(
        d -> {
          if (existing != null) {
            dialog
                .getButton(AlertDialog.BUTTON_NEUTRAL)
                .setOnClickListener(
                    v ->
                        DialogUi.show(
                            new AlertDialog.Builder(requireContext())
                                .setTitle(R.string.spend_plan_group_delete_title)
                                .setMessage(
                                    getString(
                                        R.string.spend_plan_group_delete_message, existing.title))
                                .setPositiveButton(
                                    R.string.delete,
                                    (dd, w) -> {
                                      repository.deleteSpendPlanGroup(existing);
                                      dialog.dismiss();
                                      refresh();
                                    })
                                .setNegativeButton(android.R.string.cancel, null)));
          }
          dialog
              .getButton(AlertDialog.BUTTON_POSITIVE)
              .setOnClickListener(
                  v -> {
                    String title =
                        titleField.getText() != null
                            ? titleField.getText().toString().trim()
                            : "";
                    String budgetStr =
                        budgetField.getText() != null
                            ? budgetField.getText().toString().trim()
                            : "";
                    if (TextUtils.isEmpty(title)) {
                      titleField.setError(getString(R.string.spend_plan_group_title_required));
                      return;
                    }
                    double budget = 0;
                    if (!TextUtils.isEmpty(budgetStr)) {
                      try {
                        budget = Double.parseDouble(budgetStr);
                      } catch (NumberFormatException e) {
                        budgetField.setError(getString(R.string.credit_amount_invalid));
                        return;
                      }
                      if (budget < 0) {
                        budgetField.setError(getString(R.string.credit_amount_invalid));
                        return;
                      }
                    }
                    if (existing == null) {
                      repository.addSpendPlanGroup(title, budget);
                    } else {
                      existing.title = title;
                      existing.budgetAmount = budget;
                      repository.updateSpendPlanGroup(existing);
                    }
                    dialog.dismiss();
                    refresh();
                  });
        });
    DialogUi.guardModal(dialog);
    dialog.show();
  }
}