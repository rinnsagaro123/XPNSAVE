package com.example.xpnsave.ui.plan;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.CategoryWalletBudgetCompile;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.WalletBudgetCategoryLine;
import com.example.xpnsave.util.MoneyFormat;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.List;

public final class CategoryWalletBudgetCompileDialog {

  private CategoryWalletBudgetCompileDialog() {}

  public static void show(@NonNull Context context, long categoryId) {
    ExpenseRepository repository =
        ((XpnsaveApp) context.getApplicationContext()).getRepository();
    CategoryWalletBudgetCompile row = null;
    for (CategoryWalletBudgetCompile c : repository.getWalletBudgetCompiledByCategory()) {
      if (c.category != null && c.category.id == categoryId) {
        row = c;
        break;
      }
    }
    if (row == null) {
      return;
    }

    View view =
        LayoutInflater.from(context).inflate(R.layout.dialog_plan_category_compile, null, false);
    view.setLayoutParams(
        new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
    TextView title = view.findViewById(R.id.planCategoryCompileDialogTitle);
    TextView total = view.findViewById(R.id.planCategoryCompileDialogTotal);
    RecyclerView list = view.findViewById(R.id.planCategoryCompileDialogList);

    title.setText(row.category.name);
    total.setText(
        context.getString(
            R.string.plan_category_compile_total, MoneyFormat.format(row.totalAmount)));

    list.setLayoutManager(new LinearLayoutManager(context));
    list.setAdapter(
        new SimpleWalletLineAdapter(row.walletLines));

    BottomSheetDialog sheet = new BottomSheetDialog(context);
    sheet.setContentView(view);
    view.findViewById(R.id.planCategoryCompileDialogClose).setOnClickListener(v -> sheet.dismiss());
    sheet.setOnShowListener(
        d -> {
          FrameLayout bottomSheet =
              sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
          if (bottomSheet != null) {
            bottomSheet.setBackgroundColor(ContextCompat.getColor(context, R.color.white));
            BottomSheetBehavior.from(bottomSheet).setState(BottomSheetBehavior.STATE_EXPANDED);
          }
        });
    sheet.show();
  }

  private static final class SimpleWalletLineAdapter
      extends RecyclerView.Adapter<SimpleWalletLineAdapter.H> {

    private final List<WalletBudgetCategoryLine> lines;

    SimpleWalletLineAdapter(List<WalletBudgetCategoryLine> lines) {
      this.lines = lines;
    }

    @NonNull
    @Override
    public H onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
      View v =
          LayoutInflater.from(parent.getContext())
              .inflate(R.layout.item_plan_category_compile_wallet, parent, false);
      return new H(v);
    }

    @Override
    public void onBindViewHolder(@NonNull H holder, int position) {
      WalletBudgetCategoryLine line = lines.get(position);
      holder.name.setText(line.wallet != null ? line.wallet.name : "—");
      double amt = line.budget != null ? line.budget.monthlyLimit : 0;
      holder.amount.setText(MoneyFormat.format(amt));
    }

    @Override
    public int getItemCount() {
      return lines.size();
    }

    static class H extends RecyclerView.ViewHolder {
      final TextView name;
      final TextView amount;

      H(@NonNull View itemView) {
        super(itemView);
        name = itemView.findViewById(R.id.planCompileWalletName);
        amount = itemView.findViewById(R.id.planCompileWalletAmount);
      }
    }
  }
}