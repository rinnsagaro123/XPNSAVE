package com.example.xpnsave.ui.categories;

import android.text.TextUtils;
import android.view.LayoutInflater;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.util.MoneyFormat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CategorySpendingDialog {

  private CategorySpendingDialog() {}

  public static void showAllTime(
      FragmentActivity host, ExpenseRepository repository, Category category) {
    show(host, repository, category, null, null, null, null, null);
  }

  public static void showForWalletPeriod(
      FragmentActivity host,
      ExpenseRepository repository,
      Category category,
      long sourceId,
      String walletName,
      String periodLabel,
      long periodStartInclusive,
      long periodEndExclusive) {
    show(
        host,
        repository,
        category,
        sourceId,
        walletName,
        periodLabel,
        periodStartInclusive,
        periodEndExclusive);
  }

  private static void show(
      FragmentActivity host,
      ExpenseRepository repository,
      Category category,
      @Nullable Long sourceId,
      @Nullable String walletName,
      @Nullable String periodLabel,
      @Nullable Long periodStartInclusive,
      @Nullable Long periodEndExclusive) {
    if (category == null) {
      return;
    }

    List<TransactionWithDetails> rows;
    if (sourceId != null && periodStartInclusive != null && periodEndExclusive != null) {
      rows =
          repository.getExpensesForCategoryWalletInRange(
              category.id, sourceId, periodStartInclusive, periodEndExclusive);
    } else {
      rows = repository.getExpensesForCategory(category.id);
    }

    double total = 0;
    for (TransactionWithDetails row : rows) {
      total += row.transaction.amount;
    }

    android.view.View view =
        LayoutInflater.from(host).inflate(R.layout.dialog_category_spending, null);
    android.widget.TextView subtitle = view.findViewById(R.id.categorySpendingSubtitle);
    android.widget.TextView totalView = view.findViewById(R.id.categorySpendingTotal);
    android.widget.TextView countView = view.findViewById(R.id.categorySpendingCount);
    android.widget.TextView empty = view.findViewById(R.id.categorySpendingEmpty);
    RecyclerView list = view.findViewById(R.id.categorySpendingList);

    if (sourceId != null && !TextUtils.isEmpty(walletName) && !TextUtils.isEmpty(periodLabel)) {
      subtitle.setText(
          host.getString(R.string.category_spending_subtitle_wallet_period, walletName, periodLabel));
    } else {
      subtitle.setText(R.string.category_spending_subtitle_all);
    }
    totalView.setText(MoneyFormat.format(total));
    countView.setText(host.getString(R.string.category_spending_count, rows.size()));

    Map<Long, String> walletNames = new HashMap<>();
    for (PaymentSource s : repository.getPaymentSources()) {
      walletNames.put(s.id, s.name);
    }

    CategorySpendingAdapter adapter = new CategorySpendingAdapter();
    adapter.setWalletNames(walletNames);
    adapter.setItems(rows);
    list.setLayoutManager(new LinearLayoutManager(host));
    list.setAdapter(adapter);

    boolean isEmpty = rows.isEmpty();
    empty.setVisibility(isEmpty ? android.view.View.VISIBLE : android.view.View.GONE);
    list.setVisibility(isEmpty ? android.view.View.GONE : android.view.View.VISIBLE);

    new AlertDialog.Builder(host)
        .setTitle(host.getString(R.string.category_spending_title, category.name))
        .setView(view)
        .setPositiveButton(android.R.string.ok, null)
        .show();
  }
}