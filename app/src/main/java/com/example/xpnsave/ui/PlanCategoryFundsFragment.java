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
import com.example.xpnsave.data.PlanCategoryFolder;
import com.example.xpnsave.data.PlanCategoryFolderSummary;
import com.example.xpnsave.ui.plan.PlanCategoryFolderDialog;
import com.example.xpnsave.ui.plan.PlanCategoryFolderRowAdapter;
import com.example.xpnsave.ui.plan.PlanCategoryPeriodHelper;
import com.example.xpnsave.ui.plan.PlanTabRefreshable;
import com.example.xpnsave.ui.home.DashboardPeriodHelper;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.MoneyFormat;
import com.example.xpnsave.util.RecyclerViewMeasureUtil;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class PlanCategoryFundsFragment extends Fragment
    implements PlanCategoryFolderRowAdapter.Listener, PlanTabRefreshable {

  private ExpenseRepository repository;
  private PlanCategoryFolderRowAdapter adapter;
  private TextView grandTotal;
  private TextView emptyView;
  private RecyclerView list;

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.fragment_plan_category_funds, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    repository = ((XpnsaveApp) requireActivity().getApplication()).getRepository();
    grandTotal = view.findViewById(R.id.planCategoryFundsGrandTotal);
    emptyView = view.findViewById(R.id.planCategoryFundsEmpty);
    list = view.findViewById(R.id.planCategoryFundsList);
    FloatingActionButton fab = view.findViewById(R.id.planCategoryFundsAddFab);
    fab.setOnClickListener(v -> showFolderDialog(null));
    RecyclerViewMeasureUtil.configureForNestedScroll(list);
    list.setLayoutManager(new LinearLayoutManager(requireContext()));
    adapter = new PlanCategoryFolderRowAdapter();
    adapter.setListener(this);
    list.setAdapter(adapter);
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
    DashboardPeriodHelper.Range range = PlanCategoryPeriodHelper.range(requireContext());
    List<PlanCategoryFolderSummary> rows =
        repository.getPlanCategoryFolderSummaries(range.startInclusive, range.endExclusive);
    adapter.setItems(rows);
    grandTotal.setText(
        MoneyFormat.format(
            repository.getPlanCategoryCompiledGrandTotal(
                range.startInclusive, range.endExclusive)));
    boolean empty = rows.isEmpty();
    emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
    list.setVisibility(empty ? View.GONE : View.VISIBLE);
    list.post(() -> RecyclerViewMeasureUtil.expandToFitChildren(list));
  }

  @Override
  public void onOpen(PlanCategoryFolderSummary row) {
    if (row.folder != null) {
      PlanCategoryFolderDialog.show(requireContext(), row.folder.id, this::refresh);
    }
  }

  @Override
  public void onEdit(PlanCategoryFolderSummary row) {
    if (row.folder != null) {
      showFolderDialog(row.folder);
    }
  }

  private void showFolderDialog(@Nullable PlanCategoryFolder existing) {
    View dialogView = getLayoutInflater().inflate(R.layout.dialog_plan_category_folder_form, null);
    TextInputEditText titleField = dialogView.findViewById(R.id.planCategoryFolderTitleInput);
    if (existing != null) {
      titleField.setText(existing.title);
    }
    int titleRes =
        existing == null ? R.string.plan_category_folder_add : R.string.plan_category_folder_edit;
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
                                .setTitle(R.string.plan_category_folder_delete_title)
                                .setMessage(
                                    getString(
                                        R.string.plan_category_folder_delete_message,
                                        existing.title))
                                .setPositiveButton(
                                    R.string.delete,
                                    (dd, w) -> {
                                      repository.deletePlanCategoryFolder(existing);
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
                    if (TextUtils.isEmpty(title)) {
                      titleField.setError(getString(R.string.spend_plan_group_title_required));
                      return;
                    }
                    if (existing == null) {
                      long id = repository.addPlanCategoryFolder(title);
                      dialog.dismiss();
                      refresh();
                      if (id > 0) {
                        PlanCategoryFolderDialog.show(
                            requireContext(), id, this::refresh);
                      }
                    } else {
                      existing.title = title;
                      repository.updatePlanCategoryFolder(existing);
                      dialog.dismiss();
                      refresh();
                    }
                  });
        });
    DialogUi.guardModal(dialog);
    dialog.show();
  }
}