package com.example.xpnsave.ui.wallet;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.SalarySettings;
import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.data.WalletBudgetWithProgress;
import com.example.xpnsave.ui.EditExpenseDialogFragment;
import com.example.xpnsave.ui.EditReceiveDialogFragment;
import com.example.xpnsave.ui.EditTransferDialogFragment;
import com.example.xpnsave.ui.ExpenseDialogs;
import com.example.xpnsave.ui.categories.CategorySpendingDialog;
import com.example.xpnsave.ui.ledger.MoneyFlowListAdapter;
import com.example.xpnsave.ui.home.DashboardPeriod;
import com.example.xpnsave.ui.home.DashboardPeriodDialog;
import com.example.xpnsave.ui.home.DashboardPeriodHelper;
import com.example.xpnsave.ui.home.DashboardPeriodPrefs;
import com.example.xpnsave.util.MoneyFormat;
import com.example.xpnsave.util.RecyclerViewMeasureUtil;
import com.example.xpnsave.util.SystemBars;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class WalletDetailActivity extends AppCompatActivity {

  private static final String EXTRA_SOURCE_ID = "source_id";
  private static final int WALLET_HISTORY_PAGE_SIZE = 10;

  private ExpenseRepository repository;
  private long sourceId;
  private DashboardPeriod period;
  private WalletBudgetCompareAdapter adapter;
  private TextView balanceView;
  private TextView periodLabel;
  private TextView emptyView;
  private MoneyFlowListAdapter historyAdapter;
  private TextView historyEmptyView;
  private TextView historyPageSummary;
  private MaterialButton historyLoadMore;
  private View budgetFooter;
  private TextView budgetTotalPlan;
  private TextView budgetTotalActual;
  private TextView budgetTotalRemaining;
  private View budgetOverviewSection;
  private TextView overviewInitial;
  private TextView overviewSpent;
  private TextView overviewRemaining;
  private TextView balanceCompareHint;
  private TextView openingBalanceView;
  private RecyclerView budgetList;
  private RecyclerView historyList;
  private long budgetPeriodStart;
  private long budgetPeriodEnd;
  private String walletDisplayName;
  private ExecutorService historyLoader;
  private final Handler mainHandler = new Handler(Looper.getMainLooper());
  private final AtomicInteger historyLoadGeneration = new AtomicInteger();
  private int historyNextOffset;
  private int historyTotalCount;
  private boolean historyLoading;
  private double cachedWalletBalanceForHistory;

  public static Intent createIntent(Context context, long sourceId) {
    Intent intent = new Intent(context, WalletDetailActivity.class);
    intent.putExtra(EXTRA_SOURCE_ID, sourceId);
    return intent;
  }

  @Override
  protected void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_wallet_detail);

    SystemBars.enable(this);
    MaterialToolbar toolbar = findViewById(R.id.walletDetailToolbar);
    SystemBars.applyToolbarActivity(
        findViewById(R.id.walletDetailRoot),
        toolbar,
        findViewById(R.id.walletDetailAddBudget));

    sourceId = getIntent().getLongExtra(EXTRA_SOURCE_ID, -1);
    if (sourceId < 0) {
      finish();
      return;
    }

    repository = ((XpnsaveApp) getApplication()).getRepository();
    PaymentSource source = repository.getPaymentSource(sourceId);
    if (source == null) {
      finish();
      return;
    }

    walletDisplayName = source.name;
    toolbar.setTitle(source.name);
    toolbar.setNavigationOnClickListener(v -> finish());

    balanceView = findViewById(R.id.walletDetailBalance);
    openingBalanceView = findViewById(R.id.walletDetailOpeningBalance);
    periodLabel = findViewById(R.id.walletDetailPeriodLabel);
    emptyView = findViewById(R.id.walletBudgetEmpty);
    historyEmptyView = findViewById(R.id.walletHistoryEmpty);
    historyPageSummary = findViewById(R.id.walletHistoryPageSummary);
    historyLoadMore = findViewById(R.id.walletHistoryLoadMore);
    budgetFooter = findViewById(R.id.walletBudgetFooter);
    budgetTotalPlan = findViewById(R.id.walletBudgetTotalPlan);
    budgetTotalActual = findViewById(R.id.walletBudgetTotalActual);
    budgetTotalRemaining = findViewById(R.id.walletBudgetTotalRemaining);
    budgetOverviewSection = findViewById(R.id.walletBudgetOverviewSection);
    overviewInitial = findViewById(R.id.walletOverviewInitialBudget);
    overviewSpent = findViewById(R.id.walletOverviewSpent);
    overviewRemaining = findViewById(R.id.walletOverviewRemaining);
    balanceCompareHint = findViewById(R.id.walletBalanceCompareHint);

    budgetList = findViewById(R.id.walletBudgetCompareList);
    RecyclerViewMeasureUtil.configureForNestedScroll(budgetList);
    budgetList.setLayoutManager(new LinearLayoutManager(this));
    adapter = new WalletBudgetCompareAdapter();
    adapter.setListener(
        new WalletBudgetCompareAdapter.Listener() {
          @Override
          public void onOpen(WalletBudgetWithProgress row) {
            if (row.category == null) {
              return;
            }
            String period = periodLabel != null ? periodLabel.getText().toString() : "";
            CategorySpendingDialog.showForWalletPeriod(
                WalletDetailActivity.this,
                repository,
                row.category,
                sourceId,
                walletDisplayName,
                period,
                budgetPeriodStart,
                budgetPeriodEnd);
          }

          @Override
          public void onEdit(WalletBudgetWithProgress row) {
            if (row.category != null) {
              ExpenseDialogs.showWalletBudgetDialog(
                  WalletDetailActivity.this, repository, sourceId, row.category, () -> refresh());
            }
          }

          @Override
          public void onDelete(WalletBudgetWithProgress row) {
            if (row.category == null) {
              return;
            }
            PaymentSource wallet = repository.getPaymentSource(sourceId);
            String walletName = wallet != null ? wallet.name : "—";
            new AlertDialog.Builder(WalletDetailActivity.this)
                .setTitle(R.string.delete_wallet_budget_title)
                .setMessage(
                    getString(
                        R.string.delete_wallet_budget_message, row.category.name, walletName))
                .setPositiveButton(
                    R.string.delete,
                    (d, w) -> {
                      repository.deleteWalletCategoryBudget(sourceId, row.category.id);
                      refresh();
                    })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
          }
        });
    budgetList.setAdapter(adapter);
    adapter.registerAdapterDataObserver(
        new RecyclerView.AdapterDataObserver() {
          @Override
          public void onChanged() {
            RecyclerViewMeasureUtil.expandToFitChildren(budgetList);
          }
        });

    historyList = findViewById(R.id.walletHistoryList);
    RecyclerViewMeasureUtil.configureForNestedScroll(historyList);
    historyList.setLayoutManager(new LinearLayoutManager(this));
    historyAdapter = new MoneyFlowListAdapter();
    historyAdapter.setCrudEnabled(true);
    historyAdapter.setPerspectiveWalletId(sourceId);
    historyAdapter.setListener(
        new MoneyFlowListAdapter.Listener() {
          @Override
          public void onItemClick(TransactionWithDetails row) {
            if (row.transaction.isTransfer()) {
              EditTransferDialogFragment.show(getSupportFragmentManager(), row.transaction.id);
            } else if (row.transaction.isIncome()) {
              EditReceiveDialogFragment.show(getSupportFragmentManager(), row.transaction.id);
            } else {
              EditExpenseDialogFragment.show(getSupportFragmentManager(), row.transaction.id);
            }
          }

          @Override
          public void onArchive(TransactionWithDetails row) {
            confirmArchiveHistory(row);
          }
        });
    historyList.setAdapter(historyAdapter);
    if (historyLoader == null || historyLoader.isShutdown()) {
      historyLoader = Executors.newSingleThreadExecutor();
    }
    historyLoadMore.setOnClickListener(v -> loadMoreWalletHistory());
    historyAdapter.registerAdapterDataObserver(
        new RecyclerView.AdapterDataObserver() {
          @Override
          public void onChanged() {
            RecyclerViewMeasureUtil.expandToFitChildren(historyList);
          }

          @Override
          public void onItemRangeInserted(int positionStart, int itemCount) {
            RecyclerViewMeasureUtil.expandToFitChildren(historyList);
          }
        });

    ImageButton periodSettings = findViewById(R.id.walletDetailPeriodSettings);
    periodSettings.setOnClickListener(v -> showPeriodPicker());

    FloatingActionButton addBudget = findViewById(R.id.walletDetailAddBudget);
    addBudget.setOnClickListener(
        v -> {
          if (repository.getCategories().isEmpty()) {
            Toast.makeText(this, R.string.setup_needed_categories, Toast.LENGTH_SHORT).show();
            return;
          }
          ExpenseDialogs.showWalletBudgetDialog(this, repository, sourceId, null, this::refresh);
        });

    openingBalanceView.setOnClickListener(
        v -> {
          PaymentSource current = repository.getPaymentSource(sourceId);
          if (current != null) {
            maybeRecordOpeningBalance(current);
          }
        });

    ViewCompat.setOnApplyWindowInsetsListener(
        budgetList,
        (v, insets) -> {
          Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
          v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), nav.bottom);
          return insets;
        });
  }

  @Override
  protected void onDestroy() {
    historyLoadGeneration.incrementAndGet();
    if (historyLoader != null) {
      historyLoader.shutdownNow();
      historyLoader = null;
    }
    super.onDestroy();
  }

  @Override
  protected void onResume() {
    super.onResume();
    period = DashboardPeriodPrefs.getPeriod(this);
    refresh();
  }

  private void refresh() {
    PaymentSource source = repository.getPaymentSource(sourceId);
    if (source == null) {
      finish();
      return;
    }
    balanceView.setText(MoneyFormat.format(source.balance));
    repository.ensureOpeningBalanceInHistory(sourceId);
    source = repository.getPaymentSource(sourceId);
    if (source == null) {
      finish();
      return;
    }
    if (source.openingBalance > 0) {
      openingBalanceView.setText(MoneyFormat.format(source.openingBalance));
    } else {
      openingBalanceView.setText(R.string.starting_balance_not_set);
    }

    if (period == null) {
      period = DashboardPeriodPrefs.getPeriod(this);
    }
    SalarySettings salary = repository.getSalarySettings();
    DashboardPeriodHelper.Range range =
        DashboardPeriodHelper.rangeFor(period, salary, Calendar.getInstance());
    periodLabel.setText(DashboardPeriodHelper.labelFor(this, period));
    budgetPeriodStart = range.startInclusive;
    budgetPeriodEnd = range.endExclusive;
    walletDisplayName = source.name;

    List<WalletBudgetWithProgress> rows =
        repository.getWalletBudgetsWithProgress(
            sourceId, range.startInclusive, range.endExclusive);
    adapter.setItems(rows);
    emptyView.setVisibility(rows.isEmpty() ? TextView.VISIBLE : TextView.GONE);

    double sumPlan = 0;
    double sumActual = 0;
    for (WalletBudgetWithProgress row : rows) {
      if (row.budget != null) {
        sumPlan += row.budget.monthlyLimit;
      }
      sumActual += row.spentInPeriod;
    }
    if (budgetFooter != null) {
      budgetFooter.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
    }
    double budgetLeft = sumPlan - sumActual;
    if (budgetTotalPlan != null && budgetTotalActual != null) {
      budgetTotalPlan.setText(MoneyFormat.format(sumPlan));
      budgetTotalActual.setText(MoneyFormat.format(sumActual));
      if (budgetTotalRemaining != null) {
        budgetTotalRemaining.setText(MoneyFormat.format(budgetLeft));
      }
      applyBudgetTotalColors(sumPlan, sumActual, budgetLeft);
    }
    bindBudgetOverview(source, sumPlan, sumActual, budgetLeft, rows.isEmpty());

    Map<Long, String> walletNames = new HashMap<>();
    for (PaymentSource w : repository.getPaymentSources()) {
      walletNames.put(w.id, w.name);
    }
    historyAdapter.setWalletNames(walletNames);
    historyAdapter.setPerspectiveWalletId(sourceId);
    cachedWalletBalanceForHistory = source.balance;
    historyNextOffset = 0;
    reloadWalletHistoryFirstPage();
    budgetList.post(
        () -> {
          RecyclerViewMeasureUtil.expandToFitChildren(budgetList);
          budgetList.post(() -> RecyclerViewMeasureUtil.expandToFitChildren(budgetList));
        });
  }

  private void reloadWalletHistoryFirstPage() {
    int generation = historyLoadGeneration.incrementAndGet();
    historyLoading = true;
    updateWalletHistoryFooterUi();
    if (historyLoader == null || historyLoader.isShutdown()) {
      return;
    }
    historyLoader.execute(
        () -> {
          int total = repository.countWalletHistory(sourceId);
          List<TransactionWithDetails> page =
              repository.getWalletHistory(sourceId, WALLET_HISTORY_PAGE_SIZE, 0);
          mainHandler.post(
              () -> {
                if (isFinishing() || generation != historyLoadGeneration.get()) {
                  return;
                }
                historyTotalCount = total;
                historyNextOffset = page.size();
                historyLoading = false;
                historyAdapter.setBalanceTimeline(
                    MoneyFlowListAdapter.BalanceMode.WALLET, cachedWalletBalanceForHistory);
                historyAdapter.setFirstPage(page);
                updateWalletHistoryFooterUi();
                expandHistoryListHeight();
              });
        });
  }

  private void loadMoreWalletHistory() {
    if (historyLoading || !historyAdapter.hasMoreToShow(historyTotalCount)) {
      return;
    }
    final int offset = historyNextOffset;
    final double balanceAfterNewestInPage;
    if (historyAdapter.getLoadedCount() == 0) {
      balanceAfterNewestInPage = cachedWalletBalanceForHistory;
    } else {
      balanceAfterNewestInPage =
          historyAdapter.getBalanceBeforeAt(historyAdapter.getLoadedCount() - 1);
    }
    int generation = historyLoadGeneration.get();
    historyLoading = true;
    updateWalletHistoryFooterUi();
    if (historyLoader == null || historyLoader.isShutdown()) {
      return;
    }
    historyLoader.execute(
        () -> {
          List<TransactionWithDetails> page =
              repository.getWalletHistory(sourceId, WALLET_HISTORY_PAGE_SIZE, offset);
          mainHandler.post(
              () -> {
                if (isFinishing() || generation != historyLoadGeneration.get()) {
                  return;
                }
                historyNextOffset = offset + page.size();
                historyLoading = false;
                historyAdapter.appendPage(page, balanceAfterNewestInPage);
                updateWalletHistoryFooterUi();
                expandHistoryListHeight();
              });
        });
  }

  private void updateWalletHistoryFooterUi() {
    int loaded = historyAdapter.getLoadedCount();
    boolean empty = historyTotalCount == 0 && !historyLoading;
    historyEmptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
    if (historyTotalCount > 0) {
      historyPageSummary.setVisibility(View.VISIBLE);
      historyPageSummary.setText(
          getString(R.string.home_flow_log_page_summary, loaded, historyTotalCount));
    } else {
      historyPageSummary.setVisibility(View.GONE);
    }
    boolean showLoadMore = historyAdapter.hasMoreToShow(historyTotalCount) || historyLoading;
    historyLoadMore.setVisibility(showLoadMore ? View.VISIBLE : View.GONE);
    if (historyLoading) {
      historyLoadMore.setEnabled(false);
      historyLoadMore.setText(R.string.home_flow_log_loading);
    } else {
      historyLoadMore.setEnabled(true);
      historyLoadMore.setText(R.string.home_flow_log_load_more);
    }
  }

  private void expandHistoryListHeight() {
    historyList.post(
        () -> {
          RecyclerViewMeasureUtil.expandToFitChildren(historyList);
          historyList.post(() -> RecyclerViewMeasureUtil.expandToFitChildren(historyList));
        });
  }

  private void applyBudgetTotalColors(double sumPlan, double sumActual, double budgetLeft) {
    boolean met =
        sumPlan > 0 && sumActual >= sumPlan - 0.005 && sumActual <= sumPlan + 0.005;
    boolean over = sumPlan > 0 && sumActual > sumPlan + 0.005;
    int red = ContextCompat.getColor(this, R.color.expense_red);
    int green = ContextCompat.getColor(this, R.color.balance_green);
    int primary = ContextCompat.getColor(this, R.color.text_primary);
    if (met) {
      budgetTotalPlan.setTextColor(red);
      budgetTotalActual.setTextColor(red);
      if (budgetTotalRemaining != null) {
        budgetTotalRemaining.setTextColor(red);
      }
    } else if (over) {
      budgetTotalPlan.setTextColor(primary);
      budgetTotalActual.setTextColor(red);
      if (budgetTotalRemaining != null) {
        budgetTotalRemaining.setTextColor(red);
      }
    } else {
      budgetTotalPlan.setTextColor(primary);
      budgetTotalActual.setTextColor(primary);
      if (budgetTotalRemaining != null) {
        budgetTotalRemaining.setTextColor(budgetLeft >= 0 ? green : red);
      }
    }
  }

  private void bindBudgetOverview(
      PaymentSource source,
      double sumPlan,
      double sumActual,
      double budgetLeft,
      boolean noBudgetRows) {
    if (budgetOverviewSection == null) {
      return;
    }
    if (noBudgetRows) {
      budgetOverviewSection.setVisibility(View.GONE);
      return;
    }
    budgetOverviewSection.setVisibility(View.VISIBLE);
    overviewInitial.setText(MoneyFormat.format(sumPlan));
    overviewSpent.setText(MoneyFormat.format(sumActual));
    overviewRemaining.setText(MoneyFormat.format(budgetLeft));
    int red = ContextCompat.getColor(this, R.color.expense_red);
    int green = ContextCompat.getColor(this, R.color.balance_green);
    overviewRemaining.setTextColor(budgetLeft >= 0 && sumActual <= sumPlan + 0.005 ? green : red);

    double walletBalance = source.balance;
    String balanceText = MoneyFormat.format(walletBalance);
    String leftText = MoneyFormat.format(budgetLeft);
    boolean overBudget = sumPlan > 0 && sumActual > sumPlan + 0.005;
    if (overBudget) {
      double overBy = sumActual - sumPlan;
      balanceCompareHint.setText(
          getString(
              R.string.wallet_balance_vs_budget_over,
              MoneyFormat.format(overBy),
              balanceText));
    } else if (budgetLeft > 0.005 && walletBalance + 0.005 < budgetLeft) {
      double shortBy = budgetLeft - walletBalance;
      balanceCompareHint.setText(
          getString(
              R.string.wallet_balance_vs_budget_short,
              balanceText,
              leftText,
              MoneyFormat.format(shortBy)));
    } else {
      balanceCompareHint.setText(
          getString(R.string.wallet_balance_vs_budget_ok, balanceText, leftText));
    }
  }

  private void maybeRecordOpeningBalance(PaymentSource source) {
    if (source.openingBalance > 0) {
      return;
    }
    android.widget.EditText input = new android.widget.EditText(this);
    input.setInputType(
        android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
    new AlertDialog.Builder(this)
        .setTitle(R.string.starting_balance)
        .setMessage(R.string.record_starting_balance_message)
        .setView(input)
        .setPositiveButton(
            R.string.save,
            (d, w) -> {
              String text = input.getText() != null ? input.getText().toString().trim() : "";
              if (text.isEmpty()) {
                return;
              }
              try {
                double amount = Double.parseDouble(text);
                repository.recordOpeningBalance(sourceId, amount);
                refresh();
              } catch (NumberFormatException ignored) {
                // no-op
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  private void confirmArchiveHistory(TransactionWithDetails row) {
    int titleRes = R.string.delete_transaction;
    int messageRes = R.string.delete_transaction_message;
    if (row.transaction.isIncome()) {
      titleRes = R.string.archive_receive_title;
      messageRes = R.string.archive_receive_message;
    } else if (row.transaction.isTransfer()) {
      titleRes = R.string.delete_transfer_title;
      messageRes = R.string.delete_transfer_message;
    }
    new AlertDialog.Builder(this)
        .setTitle(titleRes)
        .setMessage(messageRes)
        .setPositiveButton(
            R.string.archive_action,
            (d, w) -> {
              repository.archiveTransaction(row);
              refresh();
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  private void showPeriodPicker() {
    DashboardPeriodDialog.show(
        this,
        period,
        chosen -> {
          period = chosen;
          refresh();
        });
  }
}