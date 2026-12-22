package com.example.xpnsave.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.MainActivity;
import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.ui.home.DashboardPeriod;
import com.example.xpnsave.ui.home.DashboardPeriodDialog;
import com.example.xpnsave.ui.home.DashboardPeriodHelper;
import com.example.xpnsave.ui.home.HomeLogPeriodPrefs;
import com.example.xpnsave.ui.home.MoneyFlowLogAdapter;
import com.example.xpnsave.util.SystemBars;
import com.example.xpnsave.util.BalanceVisibilityPrefs;
import com.example.xpnsave.util.MoneyFormat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class HomeFragment extends Fragment {

  private static final long FAB_ANIM_MS = 180L;
  private static final int FLOW_LOG_PAGE_SIZE = 10;

  private ExpenseRepository repository;
  private TextView totalBalance;
  private TextView dashboardTotalCredit;
  private ImageButton dashboardTotalBalanceVisibilityToggle;
  private TextView totalExpenses;
  private TextView totalIncome;
  private TextView periodExpensesLabel;
  private TextView periodReceivedLabel;
  private TextView homeLogPeriodLabel;
  private TextView flowLogEmpty;
  private TextView flowLogPageSummary;
  private MaterialButton flowLogLoadMore;
  private MoneyFlowLogAdapter flowLogAdapter;
  private DashboardPeriod logPeriod;
  private long logRangeStart;
  private long logRangeEnd;

  private FloatingActionButton homeAddFab;
  private MaterialButton homeFabLogExpense;
  private MaterialButton homeFabLogIncome;
  private MaterialButton homeFabLogTransfer;
  private boolean fabMenuOpen;

  private ExecutorService logLoader;
  private final Handler mainHandler = new Handler(Looper.getMainLooper());
  private final AtomicInteger logLoadGeneration = new AtomicInteger();
  private int flowLogNextOffset;
  private boolean flowLogLoading;
  private int flowLogTotalCount;
  private double cachedTotalBalance;

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.fragment_home, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    repository = ((XpnsaveApp) requireActivity().getApplication()).getRepository();

    totalBalance = view.findViewById(R.id.dashboardTotalBalance);
    dashboardTotalCredit = view.findViewById(R.id.dashboardTotalCredit);
    dashboardTotalBalanceVisibilityToggle =
        view.findViewById(R.id.dashboardTotalBalanceVisibilityToggle);
    dashboardTotalBalanceVisibilityToggle.setOnClickListener(v -> toggleDashboardBalanceVisibility());
    totalExpenses = view.findViewById(R.id.dashboardTotalExpenses);
    totalIncome = view.findViewById(R.id.dashboardTotalIncome);
    periodExpensesLabel = view.findViewById(R.id.dashboardPeriodExpenses);
    periodReceivedLabel = view.findViewById(R.id.dashboardPeriodReceived);
    homeLogPeriodLabel = view.findViewById(R.id.homeLogPeriodLabel);
    flowLogEmpty = view.findViewById(R.id.homeFlowLogEmpty);
    flowLogPageSummary = view.findViewById(R.id.homeFlowLogPageSummary);
    flowLogLoadMore = view.findViewById(R.id.homeFlowLogLoadMore);

    RecyclerView logList = view.findViewById(R.id.homeMoneyFlowLog);
    logList.setLayoutManager(new LinearLayoutManager(requireContext()));
    flowLogAdapter = new MoneyFlowLogAdapter();
    logList.setAdapter(flowLogAdapter);

    flowLogLoadMore.setOnClickListener(v -> loadMoreFlowLog());

    if (logLoader == null || logLoader.isShutdown()) {
      logLoader = Executors.newSingleThreadExecutor();
    }

    view.findViewById(R.id.homeLogPeriodSettings).setOnClickListener(v -> showLogPeriodPicker());

    view.findViewById(R.id.totalExpensesCard)
        .setOnClickListener(
            v -> {
              if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).openExpensesSpentTab();
              }
            });
    view.findViewById(R.id.totalReceivedCard)
        .setOnClickListener(
            v -> {
              if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).openExpensesIncomeTab();
              }
            });
    view.findViewById(R.id.totalCreditCard)
        .setOnClickListener(
            v -> {
              if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).openCreditTab();
              }
            });

    SystemBars.applyFabStackInsets(view.findViewById(R.id.homeFabStack));

    homeAddFab = view.findViewById(R.id.homeAddFab);
    homeFabLogExpense = view.findViewById(R.id.homeFabLogExpense);
    homeFabLogIncome = view.findViewById(R.id.homeFabLogIncome);
    homeFabLogTransfer = view.findViewById(R.id.homeFabLogTransfer);

    homeAddFab.setOnClickListener(v -> toggleFabMenu());
    homeFabLogExpense.setOnClickListener(
        v -> {
          closeFabMenu();
          AddExpenseDialogFragment.show(getParentFragmentManager());
        });
    homeFabLogIncome.setOnClickListener(
        v -> {
          closeFabMenu();
          AddReceiveDialogFragment.show(getParentFragmentManager());
        });
    homeFabLogTransfer.setOnClickListener(
        v -> {
          closeFabMenu();
          AddTransferDialogFragment.show(getParentFragmentManager());
        });
  }

  @Override
  public void onDestroyView() {
    logLoadGeneration.incrementAndGet();
    super.onDestroyView();
  }

  @Override
  public void onDestroy() {
    if (logLoader != null) {
      logLoader.shutdownNow();
      logLoader = null;
    }
    super.onDestroy();
  }

  @Override
  public void onResume() {
    super.onResume();
    logPeriod = HomeLogPeriodPrefs.getPeriod(requireContext());
    refresh();
  }

  public void refresh() {
    if (repository == null) {
      return;
    }
    refreshBalanceHeader();
    refreshLedgerCards();
    refreshLogHistory(null);
  }

  /** Expense / received card totals — same range as log history period. */
  public void refreshLedgerCards() {
    if (repository == null || !isAdded()) {
      return;
    }
    DashboardPeriod period = HomeLogPeriodPrefs.getPeriod(requireContext());
    Calendar now = Calendar.getInstance();
    DashboardPeriodHelper.Range range = DashboardPeriodHelper.rangeFor(period, now);
    String periodLabel = DashboardPeriodHelper.labelFor(requireContext(), period, now);

    periodExpensesLabel.setText(
        getString(R.string.dashboard_spending_in_period, periodLabel));
    periodReceivedLabel.setText(
        getString(R.string.dashboard_received_in_period, periodLabel));

    boolean amountsVisible = !BalanceVisibilityPrefs.isAmountsHidden(requireContext());
    totalExpenses.setText(
        MoneyFormat.format(
            repository.sumExpensesInRange(range.startInclusive, range.endExclusive),
            amountsVisible));
    totalIncome.setText(
        MoneyFormat.format(
            repository.sumIncomeInRange(range.startInclusive, range.endExclusive),
            amountsVisible));
  }

  private void refreshBalanceHeader() {
    boolean amountsVisible = !BalanceVisibilityPrefs.isAmountsHidden(requireContext());
    cachedTotalBalance = repository.getTotalBalance();
    totalBalance.setText(MoneyFormat.format(cachedTotalBalance, amountsVisible));
    if (dashboardTotalCredit != null) {
      dashboardTotalCredit.setText(
          MoneyFormat.format(repository.getTotalCreditOwed(), amountsVisible));
    }
    updateDashboardVisibilityToggleUi(amountsVisible);
  }

  private void refreshLogHistory(@Nullable DashboardPeriod logPeriodOverride) {
    if (repository == null || !isAdded()) {
      return;
    }
    logPeriod =
        logPeriodOverride != null
            ? logPeriodOverride
            : HomeLogPeriodPrefs.getPeriod(requireContext());

    Calendar now = Calendar.getInstance();
    DashboardPeriodHelper.Range logRange = DashboardPeriodHelper.rangeFor(logPeriod, now);
    logRangeStart = logRange.startInclusive;
    logRangeEnd = logRange.endExclusive;
    if (homeLogPeriodLabel != null) {
      homeLogPeriodLabel.setText(
          getString(
              R.string.home_log_period_caption,
              DashboardPeriodHelper.labelFor(requireContext(), logPeriod, now)));
    }

    Map<Long, String> walletNames = new HashMap<>();
    for (PaymentSource source : repository.getPaymentSources()) {
      walletNames.put(source.id, source.name);
    }
    flowLogAdapter.setWalletNames(walletNames);

    flowLogNextOffset = 0;
    reloadFlowLogFirstPage();
  }

  private void reloadFlowLogFirstPage() {
    int generation = logLoadGeneration.incrementAndGet();
    flowLogLoading = true;
    updateFlowLogFooterUi();

    if (logLoader == null || logLoader.isShutdown()) {
      return;
    }
    final long rangeStart = logRangeStart;
    final long rangeEnd = logRangeEnd;
    logLoader.execute(
        () -> {
          int total = repository.countActiveTransactionsInRange(rangeStart, rangeEnd);
          List<TransactionWithDetails> page =
              repository.getFlowLogInRange(FLOW_LOG_PAGE_SIZE, 0, rangeStart, rangeEnd);
          mainHandler.post(
              () -> {
                if (!isAdded() || generation != logLoadGeneration.get()) {
                  return;
                }
                flowLogTotalCount = total;
                flowLogNextOffset = page.size();
                flowLogLoading = false;
                flowLogAdapter.setFirstPage(page, cachedTotalBalance, total);
                updateFlowLogFooterUi();
              });
        });
  }

  private void loadMoreFlowLog() {
    if (flowLogLoading || !flowLogAdapter.hasMoreToLoad()) {
      return;
    }
    final int offset = flowLogNextOffset;
    final long rangeStart = logRangeStart;
    final long rangeEnd = logRangeEnd;
    final double balanceAfterNewestInPage;
    if (flowLogAdapter.getLoadedCount() == 0) {
      balanceAfterNewestInPage = cachedTotalBalance;
    } else {
      balanceAfterNewestInPage =
          flowLogAdapter.getBalanceBeforeAt(flowLogAdapter.getLoadedCount() - 1);
    }

    int generation = logLoadGeneration.get();
    flowLogLoading = true;
    updateFlowLogFooterUi();

    if (logLoader == null || logLoader.isShutdown()) {
      return;
    }
    logLoader.execute(
        () -> {
          List<TransactionWithDetails> page =
              repository.getFlowLogInRange(FLOW_LOG_PAGE_SIZE, offset, rangeStart, rangeEnd);
          mainHandler.post(
              () -> {
                if (!isAdded() || generation != logLoadGeneration.get()) {
                  return;
                }
                flowLogNextOffset = offset + page.size();
                flowLogLoading = false;
                flowLogAdapter.appendPage(page, balanceAfterNewestInPage);
                updateFlowLogFooterUi();
              });
        });
  }

  private void updateFlowLogFooterUi() {
    int loaded = flowLogAdapter.getLoadedCount();
    int total = flowLogTotalCount;
    boolean empty = total == 0 && !flowLogLoading;
    flowLogEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);

    if (total > 0) {
      flowLogPageSummary.setVisibility(View.VISIBLE);
      flowLogPageSummary.setText(getString(R.string.home_flow_log_page_summary, loaded, total));
    } else {
      flowLogPageSummary.setVisibility(View.GONE);
    }

    boolean showLoadMore = flowLogAdapter.hasMoreToLoad() || flowLogLoading;
    flowLogLoadMore.setVisibility(showLoadMore ? View.VISIBLE : View.GONE);
    if (flowLogLoading) {
      flowLogLoadMore.setEnabled(false);
      flowLogLoadMore.setText(R.string.home_flow_log_loading);
    } else {
      flowLogLoadMore.setEnabled(true);
      flowLogLoadMore.setText(R.string.home_flow_log_load_more);
    }
  }

  private void toggleDashboardBalanceVisibility() {
    boolean hidden = BalanceVisibilityPrefs.isAmountsHidden(requireContext());
    BalanceVisibilityPrefs.setAmountsHidden(requireContext(), !hidden);
    refresh();
  }

  private void updateDashboardVisibilityToggleUi(boolean amountsVisible) {
    if (dashboardTotalBalanceVisibilityToggle == null) {
      return;
    }
    if (amountsVisible) {
      dashboardTotalBalanceVisibilityToggle.setImageResource(R.drawable.ic_visibility_24);
      dashboardTotalBalanceVisibilityToggle.setContentDescription(
          getString(R.string.hide_balance_amounts));
    } else {
      dashboardTotalBalanceVisibilityToggle.setImageResource(R.drawable.ic_visibility_off_24);
      dashboardTotalBalanceVisibilityToggle.setContentDescription(
          getString(R.string.show_balance_amounts));
    }
  }

  private void showLogPeriodPicker() {
    DashboardPeriodDialog.show(
        requireContext(),
        getString(R.string.home_log_period_title),
        logPeriod,
        chosen -> {
          HomeLogPeriodPrefs.setPeriod(requireContext(), chosen);
          refreshLogHistory(chosen);
          refreshLedgerCards();
        });
  }

  private void toggleFabMenu() {
    if (fabMenuOpen) {
      closeFabMenu();
    } else {
      openFabMenu();
    }
  }

  private void openFabMenu() {
    fabMenuOpen = true;
    homeAddFab.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
    homeAddFab.setContentDescription(getString(R.string.home_fab_close));
    revealFabOption(homeFabLogIncome);
    revealFabOption(homeFabLogTransfer);
    revealFabOption(homeFabLogExpense);
  }

  private void closeFabMenu() {
    if (!fabMenuOpen) {
      return;
    }
    fabMenuOpen = false;
    homeAddFab.setImageResource(android.R.drawable.ic_input_add);
    homeAddFab.setContentDescription(getString(R.string.home_add_fab));
    hideFabOption(homeFabLogIncome);
    hideFabOption(homeFabLogTransfer);
    hideFabOption(homeFabLogExpense);
  }

  private void revealFabOption(MaterialButton button) {
    button.animate().cancel();
    button.setAlpha(0f);
    button.setTranslationY(16f);
    button.setVisibility(View.VISIBLE);
    button
        .animate()
        .alpha(1f)
        .translationY(0f)
        .setDuration(FAB_ANIM_MS)
        .start();
  }

  private void hideFabOption(MaterialButton button) {
    button.animate().cancel();
    button
        .animate()
        .alpha(0f)
        .translationY(12f)
        .setDuration(FAB_ANIM_MS)
        .withEndAction(
            () -> {
              if (!fabMenuOpen) {
                button.setVisibility(View.GONE);
                button.setAlpha(1f);
                button.setTranslationY(0f);
              }
            })
        .start();
  }
}