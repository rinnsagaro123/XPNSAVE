package com.example.xpnsave.ui.wallet;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.WalletBudgetGroup;
import com.example.xpnsave.data.WalletBudgetWithProgress;
import com.example.xpnsave.ui.ExpenseDialogs;
import com.example.xpnsave.ui.categories.CategorySpendingDialog;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.MoneyFormat;
import com.example.xpnsave.util.WalletBudgetTotals;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public final class WalletBudgetGroupDialog implements WalletBudgetCompareAdapter.Listener {

  private WalletBudgetGroupDialog() {}

  public static void show(
      @NonNull FragmentActivity activity,
      long groupId,
      long sourceId,
      long periodStartInclusive,
      long periodEndExclusive,
      @Nullable String walletName,
      @Nullable Runnable onChanged) {
    ExpenseRepository repository = ((XpnsaveApp) activity.getApplicationContext()).getRepository();
    WalletBudgetGroup group = repository.getWalletBudgetGroup(groupId);
    if (group == null) {
      return;
    }

    Context context = activity;
    View view = LayoutInflater.from(context).inflate(R.layout.dialog_wallet_budget_group, null, false);
    view.setLayoutParams(
        new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
    TextView title = view.findViewById(R.id.walletBudgetGroupDialogTitle);
    TextView capLine = view.findViewById(R.id.walletBudgetGroupDialogCap);
    TextView plan = view.findViewById(R.id.walletBudgetGroupDialogPlan);
    TextView spent = view.findViewById(R.id.walletBudgetGroupDialogSpent);
    TextView left = view.findViewById(R.id.walletBudgetGroupDialogLeft);
    TextView empty = view.findViewById(R.id.walletBudgetGroupDialogEmpty);
    TextView lineCount = view.findViewById(R.id.walletBudgetGroupDialogLineCount);
    TextView tapHint = view.findViewById(R.id.walletBudgetGroupDialogTapHint);
    RecyclerView list = view.findViewById(R.id.walletBudgetGroupDialogList);
    MaterialButton addLine = view.findViewById(R.id.walletBudgetGroupDialogAddLine);

    WalletBudgetCompareAdapter adapter = new WalletBudgetCompareAdapter();
    list.setLayoutManager(new LinearLayoutManager(context));
    list.setAdapter(adapter);

    WalletBudgetGroupDialog host = new WalletBudgetGroupDialog();
    host.repository = repository;
    host.groupId = groupId;
    host.sourceId = sourceId;
    host.periodStart = periodStartInclusive;
    host.periodEnd = periodEndExclusive;
    host.context = activity;
    host.walletName = walletName != null ? walletName : "—";
    host.adapter = adapter;

    adapter.setListener(host);

    Runnable refresh =
        () -> {
          WalletBudgetGroup g = repository.getWalletBudgetGroup(groupId);
          if (g == null) {
            return;
          }
          title.setText(g.title);
          if (g.budgetAmount > 0.005) {
            capLine.setVisibility(View.VISIBLE);
            capLine.setText(
                context.getString(
                    R.string.wallet_budget_group_cap_label, MoneyFormat.format(g.budgetAmount)));
          } else {
            capLine.setVisibility(View.GONE);
          }
          List<WalletBudgetWithProgress> rows =
              repository.getWalletBudgetsWithProgressForGroup(
                  sourceId, groupId, periodStartInclusive, periodEndExclusive);
          adapter.setItems(rows);
          WalletBudgetTotals totals = WalletBudgetTotals.from(rows);
          plan.setText(MoneyFormat.format(totals.planned));
          spent.setText(MoneyFormat.format(totals.spent));
          left.setText(MoneyFormat.format(totals.remaining));
          lineCount.setText(
              context.getString(R.string.wallet_budget_group_line_count, totals.lineCount));
          lineCount.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
          boolean isEmpty = rows.isEmpty();
          empty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
          list.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
          tapHint.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
          if (onChanged != null) {
            onChanged.run();
          }
        };

    host.refresh = refresh;
    addLine.setOnClickListener(
        v ->
            ExpenseDialogs.showWalletBudgetDialog(
                activity, repository, sourceId, groupId, null, () -> refresh.run()));

    BottomSheetDialog sheet = new BottomSheetDialog(context);
    sheet.setContentView(view);
    sheet.setCanceledOnTouchOutside(false);
    view.findViewById(R.id.walletBudgetGroupDialogClose).setOnClickListener(v -> sheet.dismiss());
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
  private long sourceId;
  private long periodStart;
  private long periodEnd;
  private FragmentActivity context;
  private String walletName;
  private Runnable refresh;
  private WalletBudgetCompareAdapter adapter;

  @Override
  public void onOpen(WalletBudgetWithProgress row) {
    if (row.category == null) {
      return;
    }
    CategorySpendingDialog.showForWalletDashboardPeriod(
        context, repository, row.category, sourceId, walletName);
  }

  @Override
  public void onEdit(WalletBudgetWithProgress row) {
    if (row.category != null) {
      ExpenseDialogs.showWalletBudgetDialog(
          context, repository, sourceId, groupId, row.category, () -> refresh.run());
    }
  }

  @Override
  public void onDelete(WalletBudgetWithProgress row) {
    if (row.category == null) {
      return;
    }
    DialogUi.show(
        new AlertDialog.Builder(context)
            .setTitle(R.string.delete_wallet_budget_title)
            .setMessage(
                context.getString(
                    R.string.delete_wallet_budget_message, row.category.name, walletName))
            .setPositiveButton(
                R.string.delete,
                (d, w) -> {
                  repository.deleteWalletCategoryBudget(sourceId, row.category.id);
                  refresh.run();
                })
            .setNegativeButton(android.R.string.cancel, null));
  }
}