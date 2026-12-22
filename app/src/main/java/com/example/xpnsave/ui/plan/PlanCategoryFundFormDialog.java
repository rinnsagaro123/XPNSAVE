package com.example.xpnsave.ui.plan;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.PlanCategoryFund;
import com.example.xpnsave.data.PlanCategoryFundWallet;
import com.example.xpnsave.data.WalletCategoryBudget;
import com.example.xpnsave.ui.home.DashboardPeriodHelper;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.DropdownUi;
import com.example.xpnsave.util.MoneyFormat;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PlanCategoryFundFormDialog {

  private PlanCategoryFundFormDialog() {}

  public static void showAdd(
      @NonNull Context context, long folderId, @Nullable Runnable onSaved) {
    if (folderId <= 0) {
      return;
    }
    ExpenseRepository repository =
        ((XpnsaveApp) context.getApplicationContext()).getRepository();
    View dialogView =
        LayoutInflater.from(context).inflate(R.layout.dialog_plan_category_fund_form, null);
    TextInputLayout categoryLayout = dialogView.findViewById(R.id.planCategoryFundCategoryLayout);
    MaterialAutoCompleteTextView categoryDropdown =
        dialogView.findViewById(R.id.planCategoryFundCategoryDropdown);
    TextView walletsPreview = dialogView.findViewById(R.id.planCategoryFundWalletsPreview);
    TextView totalLeftPreview = dialogView.findViewById(R.id.planCategoryFundTotalLeftPreview);

    List<Category> available = new ArrayList<>();
    Map<String, Long> idByName = new HashMap<>();
    for (Category category : repository.getCategories()) {
      if (repository.getPlanCategoryFundByCategory(category.id) != null) {
        continue;
      }
      if (repository.getWalletBudgetsForCategory(category.id).isEmpty()) {
        continue;
      }
      available.add(category);
      idByName.put(category.name, category.id);
    }
    if (available.isEmpty()) {
      Toast.makeText(context, R.string.plan_category_fund_no_categories, Toast.LENGTH_LONG).show();
      return;
    }
    List<String> names = new ArrayList<>();
    for (Category category : available) {
      names.add(category.name);
    }
    categoryDropdown.setAdapter(
        new ArrayAdapter<>(context, android.R.layout.simple_list_item_1, names));
    DropdownUi.limitDropDownHeight(categoryDropdown);
    categoryDropdown.setText(names.get(0), false);

    Runnable refreshPreview =
        () -> {
          String catName = categoryDropdown.getText().toString().trim();
          Long categoryId = idByName.get(catName);
          if (categoryId == null) {
            walletsPreview.setText("");
            totalLeftPreview.setText("");
            return;
          }
          DashboardPeriodHelper.Range range = PlanCategoryPeriodHelper.range(context);
          StringBuilder lines = new StringBuilder();
          double totalLeft = 0;
          int count = 0;
          for (WalletCategoryBudget budget : repository.getWalletBudgetsForCategory(categoryId)) {
            PaymentSource source = repository.getPaymentSource(budget.sourceId);
            if (source == null) {
              continue;
            }
            PlanCategoryFundWallet marker = new PlanCategoryFundWallet();
            marker.sourceId = budget.sourceId;
            double left =
                repository.planCategoryWalletLeft(
                    categoryId, marker, range.startInclusive, range.endExclusive);
            if (count > 0) {
              lines.append("\n");
            }
            lines.append("• ").append(source.name).append("  ").append(MoneyFormat.format(left));
            totalLeft += left;
            count++;
          }
          if (count == 0) {
            walletsPreview.setText(context.getString(R.string.plan_category_fund_no_wallet_budgets));
            totalLeftPreview.setText("");
          } else {
            walletsPreview.setText(lines.toString());
            totalLeftPreview.setText(
                context.getString(
                    R.string.plan_category_fund_add_total_left_preview,
                    MoneyFormat.format(totalLeft)));
          }
        };

    categoryDropdown.setOnItemClickListener((parent, view, position, id) -> refreshPreview.run());

    refreshPreview.run();

    AlertDialog dialog =
        new AlertDialog.Builder(context)
            .setTitle(R.string.plan_category_fund_add)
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
                      String name = categoryDropdown.getText().toString().trim();
                      Long categoryId = idByName.get(name);
                      if (categoryId == null) {
                        categoryLayout.setError(context.getString(R.string.category_name_required));
                        return;
                      }
                      categoryLayout.setError(null);
                      if (repository.getWalletBudgetsForCategory(categoryId).isEmpty()) {
                        Toast.makeText(
                                context,
                                R.string.plan_category_fund_no_wallet_budgets,
                                Toast.LENGTH_LONG)
                            .show();
                        return;
                      }
                      long id = repository.addPlanCategoryFund(categoryId, folderId);
                      if (id < 0) {
                        Toast.makeText(
                                context, R.string.plan_category_fund_duplicate, Toast.LENGTH_SHORT)
                            .show();
                        return;
                      }
                      repository.linkAllWalletBudgetsForPlanCategory(id, categoryId);
                      dialog.dismiss();
                      if (onSaved != null) {
                        onSaved.run();
                      }
                    }));
    DialogUi.guardModal(dialog);
    dialog.show();
  }

  public static void showRemove(
      @NonNull Context context, long fundId, @Nullable Runnable onSaved) {
    ExpenseRepository repository =
        ((XpnsaveApp) context.getApplicationContext()).getRepository();
    PlanCategoryFund fund = repository.getPlanCategoryFund(fundId);
    if (fund == null) {
      return;
    }
    String categoryName = "—";
    for (Category c : repository.getCategories()) {
      if (c.id == fund.categoryId) {
        categoryName = c.name;
        break;
      }
    }
    new AlertDialog.Builder(context)
        .setTitle(R.string.plan_category_fund_delete_title)
        .setMessage(
            context.getString(R.string.plan_category_fund_delete_message_named, categoryName))
        .setPositiveButton(
            R.string.delete,
            (d, w) -> {
              repository.deletePlanCategoryFund(fund);
              if (onSaved != null) {
                onSaved.run();
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }
}