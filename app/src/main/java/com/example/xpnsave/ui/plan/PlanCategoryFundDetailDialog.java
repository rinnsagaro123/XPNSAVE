package com.example.xpnsave.ui.plan;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.PlanCategoryFund;
import com.example.xpnsave.data.PlanCategoryFundSummary;
import com.example.xpnsave.data.PlanCategoryFundWalletLine;
import com.example.xpnsave.data.WalletCategoryBudget;
import com.example.xpnsave.ui.home.DashboardPeriodHelper;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.DropdownUi;
import com.example.xpnsave.util.MoneyFormat;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public final class PlanCategoryFundDetailDialog implements PlanCategoryFundWalletRowAdapter.Listener {

  private PlanCategoryFundDetailDialog() {}

  public static void show(
      @NonNull Context context, long fundId, @Nullable Runnable onChanged) {
    ExpenseRepository repository =
        ((XpnsaveApp) context.getApplicationContext()).getRepository();
    DashboardPeriodHelper.Range openRange = PlanCategoryPeriodHelper.range(context);
    PlanCategoryFundSummary summary =
        repository.getPlanCategoryFundSummary(
            fundId, openRange.startInclusive, openRange.endExclusive);
    if (summary == null || summary.category == null) {
      return;
    }

    View view =
        LayoutInflater.from(context).inflate(R.layout.dialog_plan_category_fund_detail, null, false);
    view.setLayoutParams(
        new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
    TextView title = view.findViewById(R.id.planCategoryFundDialogTitle);
    TextView targetLine = view.findViewById(R.id.planCategoryFundDialogTarget);
    View stillNeedChip = view.findViewById(R.id.planCategoryFundDialogStillNeedChip);
    TextView have = view.findViewById(R.id.planCategoryFundDialogHave);
    TextView empty = view.findViewById(R.id.planCategoryFundDialogEmpty);
    RecyclerView list = view.findViewById(R.id.planCategoryFundDialogList);
    MaterialButton addAllWallets = view.findViewById(R.id.planCategoryFundDialogAddAllWallets);
    MaterialButton addWallet = view.findViewById(R.id.planCategoryFundDialogAddWallet);

    PlanCategoryFundWalletRowAdapter adapter = new PlanCategoryFundWalletRowAdapter();
    list.setLayoutManager(new LinearLayoutManager(context));
    list.setAdapter(adapter);

    PlanCategoryFundDetailDialog host = new PlanCategoryFundDetailDialog();
    host.repository = repository;
    host.fundId = fundId;
    host.context = context;
    host.adapter = adapter;
    host.onChanged = onChanged;

    adapter.setListener(host);

    Runnable refresh =
        () -> {
          DashboardPeriodHelper.Range range = PlanCategoryPeriodHelper.range(context);
          PlanCategoryFundSummary s =
              repository.getPlanCategoryFundSummary(
                  fundId, range.startInclusive, range.endExclusive);
          if (s == null || s.category == null) {
            return;
          }
          title.setText(s.category.name);
          targetLine.setVisibility(View.VISIBLE);
          targetLine.setText(R.string.plan_category_fund_detail_tracker_hint);
          if (stillNeedChip != null) {
            stillNeedChip.setVisibility(View.GONE);
          }
          have.setText(MoneyFormat.format(s.allocated));
          adapter.setItems(s.walletLines);
          boolean isEmpty = s.walletLines.isEmpty();
          empty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
          list.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
          if (onChanged != null) {
            onChanged.run();
          }
        };

    host.refresh = refresh;
    addAllWallets.setOnClickListener(
        v -> {
          PlanCategoryFund fund = repository.getPlanCategoryFund(fundId);
          if (fund == null) {
            return;
          }
          int added =
              repository.linkAllWalletBudgetsForPlanCategory(fundId, fund.categoryId);
          if (added == 0) {
            Toast.makeText(context, R.string.plan_category_fund_all_wallets_linked, Toast.LENGTH_SHORT)
                .show();
          }
          refresh.run();
        });
    addWallet.setOnClickListener(v -> host.showWalletDialog(null));

    BottomSheetDialog sheet = new BottomSheetDialog(context);
    sheet.setContentView(view);
    sheet.setCanceledOnTouchOutside(false);
    view.findViewById(R.id.planCategoryFundDialogClose).setOnClickListener(v -> sheet.dismiss());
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
  private long fundId;
  private Context context;
  private Runnable refresh;
  private Runnable onChanged;
  private PlanCategoryFundWalletRowAdapter adapter;

  @Override
  public void onEdit(PlanCategoryFundWalletLine line) {
    showWalletDialog(line);
  }

  @Override
  public void onDelete(PlanCategoryFundWalletLine line) {
    DialogUi.show(
        new AlertDialog.Builder(context)
            .setTitle(R.string.delete)
            .setMessage(
                context.getString(
                    R.string.plan_category_fund_delete_wallet_message,
                    line.wallet != null ? line.wallet.name : "—"))
            .setPositiveButton(
                R.string.delete,
                (d, w) -> {
                  repository.setPlanCategoryFundWalletAmount(
                      fundId, line.row.sourceId, 0, null);
                  refresh.run();
                })
            .setNegativeButton(android.R.string.cancel, null));
  }

  private void showWalletDialog(@Nullable PlanCategoryFundWalletLine existing) {
    PlanCategoryFund fund = repository.getPlanCategoryFund(fundId);
    if (fund == null) {
      return;
    }
    long categoryId = fund.categoryId;
    View dialogView =
        LayoutInflater.from(context).inflate(R.layout.dialog_plan_category_fund_wallet, null);
    MaterialAutoCompleteTextView walletDropdown =
        dialogView.findViewById(R.id.planCategoryFundWalletDropdown);
    TextInputEditText amountField = dialogView.findViewById(R.id.planCategoryFundAmountInput);
    TextInputEditText noteField = dialogView.findViewById(R.id.planCategoryFundWalletNoteInput);

    List<String> walletNames = new ArrayList<>();
    java.util.Map<String, Long> sourceIdByName = new java.util.HashMap<>();
    for (WalletCategoryBudget budget : repository.getWalletBudgetsForCategory(categoryId)) {
      PaymentSource source = repository.getPaymentSource(budget.sourceId);
      if (source == null || walletNames.contains(source.name)) {
        continue;
      }
      walletNames.add(source.name);
      sourceIdByName.put(source.name, source.id);
    }
    if (walletNames.isEmpty()) {
      Toast.makeText(context, R.string.plan_category_fund_no_wallet_budgets, Toast.LENGTH_LONG)
          .show();
      return;
    }
    walletDropdown.setAdapter(
        new ArrayAdapter<>(context, android.R.layout.simple_list_item_1, walletNames));
    DropdownUi.limitDropDownHeight(walletDropdown);
    amountField.setFocusable(false);
    amountField.setClickable(false);

    Runnable fillAmountFromWallet =
        () -> {
          String walletName = walletDropdown.getText().toString().trim();
          Long sourceId = sourceIdByName.get(walletName);
          if (sourceId == null) {
            return;
          }
          DashboardPeriodHelper.Range range = PlanCategoryPeriodHelper.range(context);
          com.example.xpnsave.data.PlanCategoryFundWallet marker =
              new com.example.xpnsave.data.PlanCategoryFundWallet();
          marker.sourceId = sourceId;
          double left =
              repository.planCategoryWalletLeft(
                  categoryId, marker, range.startInclusive, range.endExclusive);
          amountField.setText(String.valueOf(left));
        };

    walletDropdown.setOnItemClickListener((parent, view, position, id) -> fillAmountFromWallet.run());

    final long originalSourceId = existing != null ? existing.row.sourceId : -1L;
    if (existing != null && existing.wallet != null) {
      walletDropdown.setText(existing.wallet.name, false);
      amountField.setText(String.valueOf(existing.displayAmount));
      if (!TextUtils.isEmpty(existing.row.note)) {
        noteField.setText(existing.row.note);
      }
    } else {
      walletDropdown.setText(walletNames.get(0), false);
      fillAmountFromWallet.run();
    }

    int titleRes =
        existing == null
            ? R.string.plan_category_fund_add_wallet
            : R.string.plan_category_fund_edit_wallet;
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
                      String walletName = walletDropdown.getText().toString().trim();
                      if (TextUtils.isEmpty(walletName)) {
                        Toast.makeText(
                                context, R.string.plan_category_fund_wallet_required, Toast.LENGTH_SHORT)
                            .show();
                        return;
                      }
                      Long sourceId = sourceIdByName.get(walletName);
                      if (sourceId == null) {
                        Toast.makeText(
                                context, R.string.plan_category_fund_wallet_required, Toast.LENGTH_SHORT)
                            .show();
                        return;
                      }
                      DashboardPeriodHelper.Range range = PlanCategoryPeriodHelper.range(context);
                      PlanCategoryFundSummary currentSummary =
                          repository.getPlanCategoryFundSummary(
                              fundId, range.startInclusive, range.endExclusive);
                      if (existing == null && currentSummary != null) {
                        for (PlanCategoryFundWalletLine line : currentSummary.walletLines) {
                          if (line.row.sourceId == sourceId) {
                            Toast.makeText(
                                    context, R.string.plan_category_fund_wallet_duplicate, Toast.LENGTH_SHORT)
                                .show();
                            return;
                          }
                        }
                      }
                      String note =
                          noteField.getText() != null ? noteField.getText().toString().trim() : "";
                      if (existing != null && sourceId != originalSourceId) {
                        repository.setPlanCategoryFundWalletAmount(
                            fundId, originalSourceId, 0, null);
                      }
                      repository.setPlanCategoryFundWalletAmount(fundId, sourceId, 1, note);
                      dialog.dismiss();
                      refresh.run();
                    }));
    DialogUi.guardModal(dialog);
    dialog.show();
  }

  private long resolveSourceId(String name) {
    for (PaymentSource source : repository.getPaymentSources()) {
      if (source.name.equalsIgnoreCase(name.trim())) {
        return source.id;
      }
    }
    return -1;
  }
}