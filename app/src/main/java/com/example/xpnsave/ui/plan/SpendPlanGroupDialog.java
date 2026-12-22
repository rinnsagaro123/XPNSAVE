package com.example.xpnsave.ui.plan;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.SpendPlanGroup;
import com.example.xpnsave.data.SpendPlanItem;

import java.util.List;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.MoneyFormat;
import com.example.xpnsave.util.SpendPlanTotals;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public final class SpendPlanGroupDialog implements SpendPlanAdapter.Listener {

  private SpendPlanGroupDialog() {}

  public static void show(
      @NonNull Context context, long groupId, @Nullable Runnable onChanged) {
    ExpenseRepository repository =
        ((XpnsaveApp) context.getApplicationContext()).getRepository();
    SpendPlanGroup group = repository.getSpendPlanGroup(groupId);
    if (group == null) {
      return;
    }

    View view = LayoutInflater.from(context).inflate(R.layout.dialog_spend_plan_group, null, false);
    view.setLayoutParams(
        new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
    TextView title = view.findViewById(R.id.spendPlanGroupDialogTitle);
    TextView budgetLine = view.findViewById(R.id.spendPlanGroupDialogBudget);
    TextView planned = view.findViewById(R.id.spendPlanGroupDialogPlanned);
    TextView paid = view.findViewById(R.id.spendPlanGroupDialogPaid);
    TextView remaining = view.findViewById(R.id.spendPlanGroupDialogRemaining);
    TextView empty = view.findViewById(R.id.spendPlanGroupDialogEmpty);
    TextView itemCount = view.findViewById(R.id.spendPlanGroupDialogItemCount);
    TextView tapHint = view.findViewById(R.id.spendPlanGroupDialogTapHint);
    RecyclerView list = view.findViewById(R.id.spendPlanGroupDialogList);
    MaterialButton addItem = view.findViewById(R.id.spendPlanGroupDialogAddItem);

    SpendPlanAdapter adapter = new SpendPlanAdapter();
    list.setLayoutManager(new LinearLayoutManager(context));
    list.setAdapter(adapter);

    SpendPlanGroupDialog host = new SpendPlanGroupDialog();
    host.repository = repository;
    host.groupId = groupId;
    host.context = context;
    host.adapter = adapter;

    adapter.setListener(host);

    Runnable refresh =
        () -> {
          SpendPlanGroup g = repository.getSpendPlanGroup(groupId);
          if (g == null) {
            return;
          }
          title.setText(g.title);
          if (g.budgetAmount > 0.005) {
            budgetLine.setVisibility(View.VISIBLE);
            budgetLine.setText(
                context.getString(
                    R.string.spend_plan_group_budget_label, MoneyFormat.format(g.budgetAmount)));
          } else {
            budgetLine.setVisibility(View.GONE);
          }
          List<SpendPlanItem> items = repository.getSpendPlanItemsForGroup(groupId);
          adapter.setItems(items);
          SpendPlanTotals totals = SpendPlanTotals.from(items);
          planned.setText(MoneyFormat.format(totals.planned));
          paid.setText(MoneyFormat.format(totals.paid));
          remaining.setText(MoneyFormat.format(totals.remaining));
          itemCount.setText(
              context.getString(R.string.spend_plan_counts, totals.open, totals.bought));
          itemCount.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
          boolean isEmpty = items.isEmpty();
          empty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
          list.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
          tapHint.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
          if (onChanged != null) {
            onChanged.run();
          }
        };

    host.refresh = refresh;
    addItem.setOnClickListener(v -> host.showItemDialog(null));

    BottomSheetDialog sheet = new BottomSheetDialog(context);
    sheet.setContentView(view);
    sheet.setCanceledOnTouchOutside(false);
    view.findViewById(R.id.spendPlanGroupDialogClose).setOnClickListener(v -> sheet.dismiss());
    sheet.setOnShowListener(
        d -> {
          FrameLayout bottomSheet =
              sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
          if (bottomSheet != null) {
            bottomSheet.setBackgroundColor(ContextCompat.getColor(context, R.color.white));
            BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
            behavior.setSkipCollapsed(true);
            int screenH = context.getResources().getDisplayMetrics().heightPixels;
            behavior.setPeekHeight((int) (screenH * 0.92f));
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
          }
        });

    sheet.show();
    refresh.run();
  }

  private ExpenseRepository repository;
  private long groupId;
  private Context context;
  private Runnable refresh;
  private SpendPlanAdapter adapter;

  @Override
  public void onLogPurchase(SpendPlanItem item) {
    showLogDialog(item);
  }

  @Override
  public void onMarkBought(SpendPlanItem item) {
    repository.markSpendPlanBought(item);
    refresh.run();
  }

  @Override
  public void onEdit(SpendPlanItem item) {
    showItemDialog(item);
  }

  @Override
  public void onDelete(SpendPlanItem item) {
    DialogUi.show(
        new AlertDialog.Builder(context)
            .setTitle(R.string.spend_plan_delete_title)
            .setMessage(context.getString(R.string.spend_plan_delete_message, item.title))
            .setPositiveButton(
                R.string.delete,
                (d, w) -> {
                  repository.deleteSpendPlanItem(item);
                  refresh.run();
                })
            .setNegativeButton(android.R.string.cancel, null));
  }

  private void showLogDialog(SpendPlanItem item) {
    View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_spend_plan_log, null);
    TextInputEditText amountField = dialogView.findViewById(R.id.spendPlanLogAmountInput);
    double left = item.remainingAmount();
    if (left > 0.005) {
      amountField.setText(String.valueOf(left));
      amountField.setSelection(amountField.getText().length());
    }

    AlertDialog dialog =
        new AlertDialog.Builder(context)
            .setTitle(R.string.spend_plan_log_title)
            .setMessage(item.title)
            .setView(dialogView)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create();
    dialog.setOnShowListener(
        d ->
            dialog
                .getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(
                    v -> {
                      String amountStr =
                          amountField.getText() != null
                              ? amountField.getText().toString().trim()
                              : "";
                      if (TextUtils.isEmpty(amountStr)) {
                        amountField.setError(context.getString(R.string.credit_amount_invalid));
                        return;
                      }
                      double amount;
                      try {
                        amount = Double.parseDouble(amountStr);
                      } catch (NumberFormatException e) {
                        amountField.setError(context.getString(R.string.credit_amount_invalid));
                        return;
                      }
                      if (amount <= 0) {
                        amountField.setError(context.getString(R.string.credit_amount_invalid));
                        return;
                      }
                      repository.logSpendPlanPurchase(item, amount);
                      dialog.dismiss();
                      refresh.run();
                    }));
    DialogUi.guardModal(dialog);
    dialog.show();
  }

  private void showItemDialog(@Nullable SpendPlanItem existing) {
    View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_spend_plan_item, null);
    TextInputEditText titleField = dialogView.findViewById(R.id.spendPlanTitleInput);
    TextInputEditText amountField = dialogView.findViewById(R.id.spendPlanAmountInput);
    TextInputEditText paidField = dialogView.findViewById(R.id.spendPlanPaidInput);
    TextInputEditText noteField = dialogView.findViewById(R.id.spendPlanNoteInput);

    if (existing != null) {
      titleField.setText(existing.title);
      if (existing.estimatedAmount > 0) {
        amountField.setText(String.valueOf(existing.estimatedAmount));
      }
      if (existing.paidAmount > 0.005) {
        paidField.setText(String.valueOf(existing.paidAmount));
      }
      if (!TextUtils.isEmpty(existing.note)) {
        noteField.setText(existing.note);
      }
    }

    int titleRes = existing == null ? R.string.spend_plan_add : R.string.spend_plan_edit;
    AlertDialog dialog =
        new AlertDialog.Builder(context)
            .setTitle(titleRes)
            .setView(dialogView)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create();
    dialog.setOnShowListener(
        d ->
            dialog
                .getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(
                    v -> {
                      String title =
                          titleField.getText() != null
                              ? titleField.getText().toString().trim()
                              : "";
                      String amountStr =
                          amountField.getText() != null
                              ? amountField.getText().toString().trim()
                              : "";
                      String note =
                          noteField.getText() != null
                              ? noteField.getText().toString().trim()
                              : "";
                      String paidStr =
                          paidField.getText() != null
                              ? paidField.getText().toString().trim()
                              : "";
                      if (TextUtils.isEmpty(title)) {
                        titleField.setError(
                            context.getString(R.string.spend_plan_title_required));
                        return;
                      }
                      double amount = 0;
                      if (!TextUtils.isEmpty(amountStr)) {
                        try {
                          amount = Double.parseDouble(amountStr);
                        } catch (NumberFormatException e) {
                          amountField.setError(
                              context.getString(R.string.credit_amount_invalid));
                          return;
                        }
                        if (amount < 0) {
                          amountField.setError(
                              context.getString(R.string.credit_amount_invalid));
                          return;
                        }
                      }
                      double paid = 0;
                      if (!TextUtils.isEmpty(paidStr)) {
                        try {
                          paid = Double.parseDouble(paidStr);
                        } catch (NumberFormatException e) {
                          paidField.setError(
                              context.getString(R.string.credit_amount_invalid));
                          return;
                        }
                        if (paid < 0) {
                          paidField.setError(
                              context.getString(R.string.credit_amount_invalid));
                          return;
                        }
                      }
                      if (existing == null) {
                        repository.addSpendPlanItem(groupId, title, amount, note, paid);
                      } else {
                        existing.title = title;
                        existing.estimatedAmount = amount;
                        existing.note = note;
                        existing.paidAmount = paid;
                        if (existing.hasPlannedAmount()
                            && existing.paidAmount > existing.estimatedAmount) {
                          existing.paidAmount = existing.estimatedAmount;
                        }
                        existing.done = existing.isFullyBought();
                        repository.updateSpendPlanItem(existing);
                      }
                      dialog.dismiss();
                      refresh.run();
                    }));
    DialogUi.guardModal(dialog);
    dialog.show();
  }
}