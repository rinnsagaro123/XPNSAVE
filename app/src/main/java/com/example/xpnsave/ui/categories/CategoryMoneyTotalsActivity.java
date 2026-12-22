package com.example.xpnsave.ui.categories;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.CategoryMoneySummary;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.ui.expenses.ExpenseListHelper;
import com.example.xpnsave.ui.expenses.LedgerListPeriod;
import com.example.xpnsave.ui.expenses.LedgerPeriodDialog;
import com.example.xpnsave.ui.expenses.LedgerPeriodPrefs;
import com.example.xpnsave.ui.home.DashboardPeriodHelper;
import com.example.xpnsave.util.MoneyFormat;
import com.example.xpnsave.util.RecyclerViewMeasureUtil;
import com.example.xpnsave.util.SystemBars;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.Calendar;
import java.util.List;

public class CategoryMoneyTotalsActivity extends AppCompatActivity
    implements CategoryMoneyTotalsAdapter.Listener {

  private ExpenseRepository repository;
  private CategoryMoneyTotalsAdapter adapter;
  private TextView totalPlanned;
  private TextView totalSpent;
  private TextView totalLeft;
  private TextView emptyView;
  private MaterialButton periodButton;
  private RecyclerView list;
  private LedgerListPeriod period;

  @Override
  protected void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_category_money_totals);

    SystemBars.enable(this);
    SystemBars.applyToolbarActivity(
        findViewById(R.id.categoryMoneyRoot),
        findViewById(R.id.categoryMoneyToolbar),
        null);

    repository = ((XpnsaveApp) getApplication()).getRepository();

    MaterialToolbar toolbar = findViewById(R.id.categoryMoneyToolbar);
    toolbar.setNavigationOnClickListener(v -> finish());

    period = LedgerPeriodPrefs.getExpensePeriod(this);
    periodButton = findViewById(R.id.categoryMoneyPeriodButton);
    periodButton.setOnClickListener(v -> showPeriodPicker());

    totalPlanned = findViewById(R.id.categoryMoneyTotalPlanned);
    totalSpent = findViewById(R.id.categoryMoneyTotalSpent);
    totalLeft = findViewById(R.id.categoryMoneyTotalLeft);
    emptyView = findViewById(R.id.categoryMoneyEmpty);
    list = findViewById(R.id.categoryMoneyList);
    RecyclerViewMeasureUtil.configureForNestedScroll(list);
    list.setLayoutManager(new LinearLayoutManager(this));
    list.setItemAnimator(null);
    adapter = new CategoryMoneyTotalsAdapter();
    adapter.setListener(this);
    list.setAdapter(adapter);
    adapter.registerAdapterDataObserver(
        new RecyclerView.AdapterDataObserver() {
          @Override
          public void onChanged() {
            list.post(() -> RecyclerViewMeasureUtil.expandToFitChildren(list));
          }
        });
  }

  @Override
  protected void onResume() {
    super.onResume();
    refresh();
  }

  private void showPeriodPicker() {
    LedgerPeriodDialog.show(
        this,
        period,
        chosen -> {
          period = chosen;
          LedgerPeriodPrefs.setExpensePeriod(this, period);
          refresh();
        });
  }

  private void refresh() {
    periodButton.setText(
        getString(R.string.category_money_period_label, ExpenseListHelper.periodLabel(this, period)));
    long start;
    long end;
    if (period.isAllTime()) {
      start = 0L;
      end = Long.MAX_VALUE / 4;
    } else {
      Calendar now = Calendar.getInstance();
      DashboardPeriodHelper.Range range =
          DashboardPeriodHelper.rangeFor(period.toDashboardPeriod(), now);
      start = range.startInclusive;
      end = range.endExclusive;
    }
    List<CategoryMoneySummary> rows = repository.getCategoryMoneySummaries(start, end);
    adapter.setItems(rows);

    double sumPlanned = 0;
    double sumSpent = 0;
    double sumLeft = 0;
    for (CategoryMoneySummary row : rows) {
      sumPlanned += row.plannedTotal();
      sumSpent += row.spent;
      if (row.plannedTotal() > 0.005) {
        sumLeft += row.left();
      }
    }
    totalPlanned.setText(
        getString(R.string.category_money_total_planned, MoneyFormat.format(sumPlanned)));
    totalSpent.setText(
        getString(R.string.category_money_total_spent, MoneyFormat.format(sumSpent)));
    totalLeft.setText(getString(R.string.category_money_total_left, MoneyFormat.format(sumLeft)));
    int green = ContextCompat.getColor(this, R.color.balance_green);
    int red = ContextCompat.getColor(this, R.color.expense_red);
    totalLeft.setTextColor(sumLeft >= -0.005 ? green : red);

    boolean empty = rows.isEmpty();
    emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
    list.setVisibility(empty ? View.GONE : View.VISIBLE);
    list.post(() -> RecyclerViewMeasureUtil.expandToFitChildren(list));
  }

  @Override
  public void onOpen(CategoryMoneySummary row) {
    if (period.isAllTime()) {
      CategorySpendingDialog.showAllTime(this, repository, row.category);
      return;
    }
    Calendar now = Calendar.getInstance();
    DashboardPeriodHelper.Range range =
        DashboardPeriodHelper.rangeFor(period.toDashboardPeriod(), now);
    String label = ExpenseListHelper.periodLabel(this, period);
    CategorySpendingDialog.showForCategoryPeriod(
        this,
        repository,
        row.category,
        label,
        range.startInclusive,
        range.endExclusive);
  }
}