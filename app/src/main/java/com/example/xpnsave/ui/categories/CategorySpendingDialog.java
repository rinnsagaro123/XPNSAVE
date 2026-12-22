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
import com.example.xpnsave.ui.home.DashboardPeriodHelper;
import com.example.xpnsave.ui.home.WalletBudgetPeriodPrefs;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.MoneyFormat;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CategorySpendingDialog {

  private CategorySpendingDialog() {}

  public static void showAllTime(
      FragmentActivity host, ExpenseRepository repository, Category category) {
    show(host, repository, category, null, null, null, null, null);
  }

  /** Uses the same dashboard period prefs as Home / wallet period picker. */
  public static void showForWalletDashboardPeriod(
      FragmentActivity host,
      ExpenseRepository repository,
      Category category,
      long sourceId,
      String walletName) {
    showForWalletDashboardPeriod(host, repository, category, sourceId, walletName, null);
  }

  public static void showForWalletDashboardPeriod(
      FragmentActivity host,
      ExpenseRepository repository,
      Category category,
      long sourceId,
      String walletName,
      @Nullable com.example.xpnsave.ui.home.DashboardPeriod periodOverride) {
    Calendar now = Calendar.getInstance();
    com.example.xpnsave.ui.home.DashboardPeriod period =
        periodOverride != null ? periodOverride : WalletBudgetPeriodPrefs.getPeriod(host);
    DashboardPeriodHelper.Range range = DashboardPeriodHelper.rangeFor(period, now);
    String periodLabel = DashboardPeriodHelper.labelFor(host, period, now);
    showForWalletPeriod(
        host,
        repository,
        category,
        sourceId,
        walletName,
        periodLabel,
        range.startInclusive,
        range.endExclusive);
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

  public static void showForCategoryPeriod(
      FragmentActivity host,
      ExpenseRepository repository,
      Category category,
      String periodLabel,
      long periodStartInclusive,
      long periodEndExclusive) {
    show(
        host,
        repository,
        category,
        null,
        null,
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
    boolean hasRange = periodStartInclusive != null && periodEndExclusive != null;
    if (sourceId != null && hasRange) {
      rows =
          repository.getExpensesForCategoryWalletInRange(
              category.id, sourceId, periodStartInclusive, periodEndExclusive);
    } else if (hasRange) {
      rows =
          repository.getExpensesForCategoryInRange(
              category.id, periodStartInclusive, periodEndExclusive);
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
    } else if (!TextUtils.isEmpty(periodLabel)) {
      subtitle.setText(
          host.getString(R.string.category_spending_subtitle_period, periodLabel));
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

    DialogUi.show(
        new AlertDialog.Builder(host)
            .setTitle(host.getString(R.string.category_spending_title, category.name))
            .setView(view)
            .setPositiveButton(android.R.string.ok, null));
  }
}