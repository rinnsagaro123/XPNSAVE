package com.example.xpnsave.ui.wallet;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.data.WalletBudgetGroup;
import com.example.xpnsave.ui.EditExpenseDialogFragment;
import com.example.xpnsave.ui.EditReceiveDialogFragment;
import com.example.xpnsave.ui.EditTransferDialogFragment;
import com.example.xpnsave.ui.categories.CategorySpendingDialog;
import com.example.xpnsave.ui.ledger.MoneyFlowListAdapter;
import com.example.xpnsave.ui.home.DashboardPeriod;
import com.example.xpnsave.ui.home.DashboardPeriodDialog;
import com.example.xpnsave.ui.home.DashboardPeriodHelper;
import com.example.xpnsave.ui.home.WalletBudgetPeriodPrefs;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.MoneyFormat;
import com.example.xpnsave.util.RecyclerViewMeasureUtil;
import com.example.xpnsave.util.SystemBars;
import com.example.xpnsave.util.WalletBudgetTotals;

import com.google.android.material.textfield.TextInputEditText;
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

public class WalletDetailFragment extends Fragment {

  private static final String ARG_SOURCE_ID = "source_id";
  private static final int WALLET_HISTORY_PAGE_SIZE = 10;

  private ExpenseRepository repository;
  private long sourceId;
  private DashboardPeriod period;
  private WalletBudgetGroupRowAdapter budgetGroupAdapter;
  private TextView balanceView;
  private TextView periodLabel;
  private TextView emptyView;
  private MoneyFlowListAdapter historyAdapter;
  private TextView historyEmptyView;
  private TextView historyPageSummary;
  private MaterialButton historyLoadMore;
  private View budgetFooter;
  private View budgetFooterInclude;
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

  public static WalletDetailFragment newInstance(long sourceId) {
    WalletDetailFragment fragment = new WalletDetailFragment();
    Bundle args = new Bundle();
    args.putLong(ARG_SOURCE_ID, sourceId);
    fragment.setArguments(args);
    return fragment;
  }

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.activity_wallet_detail, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);

    Bundle args = getArguments();
    sourceId = args != null ? args.getLong(ARG_SOURCE_ID, -1L) : -1L;
    if (sourceId < 0) {
      closeDetail();
      return;
    }

    repository = ((XpnsaveApp) requireActivity().getApplication()).getRepository();
    PaymentSource source = repository.getPaymentSource(sourceId);
    if (source == null) {
      closeDetail();
      return;
    }

    walletDisplayName = source.name;
    MaterialToolbar toolbar = view.findViewById(R.id.walletDetailToolbar);
    toolbar.setTitle(source.name);
    toolbar.setNavigationOnClickListener(v -> closeDetail());

    balanceView = view.findViewById(R.id.walletDetailBalance);
    openingBalanceView = view.findViewById(R.id.walletDetailOpeningBalance);
    periodLabel = view.findViewById(R.id.walletDetailPeriodLabel);
    emptyView = view.findViewById(R.id.walletBudgetEmpty);
    historyEmptyView = view.findViewById(R.id.walletHistoryEmpty);
    historyPageSummary = view.findViewById(R.id.walletHistoryPageSummary);
    historyLoadMore = view.findViewById(R.id.walletHistoryLoadMore);
    budgetFooter = view.findViewById(R.id.walletBudgetFooter);
    budgetFooterInclude = view.findViewById(R.id.walletBudgetFooterInclude);
    budgetTotalPlan = view.findViewById(R.id.walletBudgetTotalPlan);
    budgetTotalActual = view.findViewById(R.id.walletBudgetTotalActual);
    budgetTotalRemaining = view.findViewById(R.id.walletBudgetTotalRemaining);
    budgetOverviewSection = view.findViewById(R.id.walletBudgetOverviewSection);
    overviewInitial = view.findViewById(R.id.walletOverviewInitialBudget);
    overviewSpent = view.findViewById(R.id.walletOverviewSpent);
    overviewRemaining = view.findViewById(R.id.walletOverviewRemaining);
    balanceCompareHint = view.findViewById(R.id.walletBalanceCompareHint);

    budgetList = view.findViewById(R.id.walletBudgetCompareList);
    RecyclerViewMeasureUtil.configureForNestedScroll(budgetList);
    budgetList.setLayoutManager(new LinearLayoutManager(requireContext()));
    budgetList.setItemAnimator(null);
    budgetGroupAdapter = new WalletBudgetGroupRowAdapter();
    budgetGroupAdapter.setListener(
        new WalletBudgetGroupRowAdapter.Listener() {
          @Override
          public void onOpen(WalletBudgetGroup group) {
            WalletBudgetGroupDialog.show(
                requireActivity(),
                group.id,
                sourceId,
                budgetPeriodStart,
                budgetPeriodEnd,
                walletDisplayName,
                () -> refresh());
          }

          @Override
          public void onEdit(WalletBudgetGroup group) {
            showWalletBudgetGroupDialog(group);
          }
        });
    budgetList.setAdapter(budgetGroupAdapter);
    budgetGroupAdapter.registerAdapterDataObserver(
        new RecyclerView.AdapterDataObserver() {
          private void remeasure() {
            budgetList.post(() -> RecyclerViewMeasureUtil.expandToFitChildren(budgetList));
          }

          @Override
          public void onChanged() {
            remeasure();
          }

          @Override
          public void onItemRangeInserted(int positionStart, int itemCount) {
            remeasure();
          }

          @Override
          public void onItemRangeRemoved(int positionStart, int itemCount) {
            remeasure();
          }
        });

    historyList = view.findViewById(R.id.walletHistoryList);
    RecyclerViewMeasureUtil.configureForNestedScroll(historyList);
    historyList.setLayoutManager(new LinearLayoutManager(requireContext()));
    historyAdapter = new MoneyFlowListAdapter();
    historyAdapter.setCrudEnabled(true);
    historyAdapter.setPerspectiveWalletId(sourceId);
    historyAdapter.setListener(
        new MoneyFlowListAdapter.Listener() {
          @Override
          public void onItemClick(TransactionWithDetails row) {
            if (row.transaction.isTransfer()) {
              EditTransferDialogFragment.show(getParentFragmentManager(), row.transaction.id);
            } else if (row.transaction.isIncome()) {
              EditReceiveDialogFragment.show(getParentFragmentManager(), row.transaction.id);
            } else {
              EditExpenseDialogFragment.show(getParentFragmentManager(), row.transaction.id);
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

    ImageButton periodSettings = view.findViewById(R.id.walletDetailPeriodSettings);
    periodSettings.setOnClickListener(v -> showPeriodPicker());

    FloatingActionButton addBudget = view.findViewById(R.id.walletDetailAddBudget);
    addBudget.setOnClickListener(v -> showWalletBudgetGroupDialog(null));
    SystemBars.applyFabSystemBarMargins(addBudget);

    openingBalanceView.setOnClickListener(
        v -> {
          PaymentSource current = repository.getPaymentSource(sourceId);
          if (current != null) {
            maybeRecordOpeningBalance(current);
          }
        });
  }

  @Override
  public void onDestroyView() {
    historyLoadGeneration.incrementAndGet();
    if (historyLoader != null) {
      historyLoader.shutdownNow();
      historyLoader = null;
    }
    super.onDestroyView();
  }

  @Override
  public void onResume() {
    super.onResume();
    period = WalletBudgetPeriodPrefs.getPeriod(requireContext());
    refresh();
  }

  private void closeDetail() {
    if (!isAdded()) {
      return;
    }
    if (getParentFragment() != null
        && getParentFragment().getChildFragmentManager().getBackStackEntryCount() > 0) {
      getParentFragment().getChildFragmentManager().popBackStack();
    }
  }

  private boolean isStillActive() {
    return isAdded() && getActivity() != null && !requireActivity().isFinishing();
  }

  private void refresh() {
    refresh(null);
  }

  private void refresh(@Nullable DashboardPeriod periodOverride) {
    PaymentSource source = repository.getPaymentSource(sourceId);
    if (source == null) {
      closeDetail();
      return;
    }
    balanceView.setText(MoneyFormat.format(source.balance));
    repository.ensureOpeningBalanceInHistory(sourceId);
    source = repository.getPaymentSource(sourceId);
    if (source == null) {
      closeDetail();
      return;
    }
    if (source.openingBalance > 0) {
      openingBalanceView.setText(MoneyFormat.format(source.openingBalance));
    } else {
      openingBalanceView.setText(R.string.starting_balance_not_set);
    }

    Calendar now = Calendar.getInstance();
    period =
        periodOverride != null ? periodOverride : WalletBudgetPeriodPrefs.getPeriod(requireContext());
    DashboardPeriodHelper.Range range = DashboardPeriodHelper.rangeFor(period, now);
    periodLabel.setText(DashboardPeriodHelper.labelFor(requireContext(), period, now));
    budgetPeriodStart = range.startInclusive;
    budgetPeriodEnd = range.endExclusive;
    walletDisplayName = source.name;

    List<WalletBudgetGroup> groups = repository.getWalletBudgetGroups(sourceId);
    Map<Long, WalletBudgetTotals> totalsByGroup = new HashMap<>();
    WalletBudgetTotals allTotals = WalletBudgetTotals.empty();
    for (WalletBudgetGroup group : groups) {
      WalletBudgetTotals t =
          WalletBudgetTotals.from(
              repository.getWalletBudgetsWithProgressForGroup(
                  sourceId, group.id, range.startInclusive, range.endExclusive));
      totalsByGroup.put(group.id, t);
      allTotals.add(t);
    }
    budgetGroupAdapter.setGroups(groups, totalsByGroup);
    boolean noGroups = groups.isEmpty();
    emptyView.setVisibility(noGroups ? TextView.VISIBLE : TextView.GONE);

    double sumPlan = allTotals.planned;
    double sumActual = allTotals.spent;
    if (budgetFooter != null) {
      int vis = noGroups ? View.GONE : View.VISIBLE;
      budgetFooter.setVisibility(vis);
      if (budgetFooterInclude != null) {
        budgetFooterInclude.setVisibility(vis);
      }
    }
    double budgetLeft = allTotals.remaining;
    if (budgetTotalPlan != null && budgetTotalActual != null) {
      budgetTotalPlan.setText(MoneyFormat.format(sumPlan));
      budgetTotalActual.setText(MoneyFormat.format(sumActual));
      if (budgetTotalRemaining != null) {
        budgetTotalRemaining.setText(MoneyFormat.format(budgetLeft));
      }
      applyBudgetTotalColors(sumPlan, sumActual, budgetLeft);
    }
    bindBudgetOverview(source, sumPlan, sumActual, budgetLeft, noGroups);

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
    final long rangeStart = budgetPeriodStart;
    final long rangeEnd = budgetPeriodEnd;
    historyLoader.execute(
        () -> {
          int total = repository.countWalletHistoryInRange(sourceId, rangeStart, rangeEnd);
          List<TransactionWithDetails> page =
              repository.getWalletHistoryInRange(
                  sourceId, WALLET_HISTORY_PAGE_SIZE, 0, rangeStart, rangeEnd);
          mainHandler.post(
              () -> {
                if (!isStillActive() || generation != historyLoadGeneration.get()) {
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
    final long rangeStart = budgetPeriodStart;
    final long rangeEnd = budgetPeriodEnd;
    historyLoader.execute(
        () -> {
          List<TransactionWithDetails> page =
              repository.getWalletHistoryInRange(
                  sourceId, WALLET_HISTORY_PAGE_SIZE, offset, rangeStart, rangeEnd);
          mainHandler.post(
              () -> {
                if (!isStillActive() || generation != historyLoadGeneration.get()) {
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
    int red = ContextCompat.getColor(requireContext(), R.color.expense_red);
    int green = ContextCompat.getColor(requireContext(), R.color.balance_green);
    int primary = ContextCompat.getColor(requireContext(), R.color.text_primary);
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
    int red = ContextCompat.getColor(requireContext(), R.color.expense_red);
    int green = ContextCompat.getColor(requireContext(), R.color.balance_green);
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
    android.widget.EditText input = new android.widget.EditText(requireContext());
    input.setInputType(
        android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
    DialogUi.show(
        new AlertDialog.Builder(requireContext())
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
            .setNegativeButton(android.R.string.cancel, null));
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
    DialogUi.show(
        new AlertDialog.Builder(requireContext())
            .setTitle(titleRes)
            .setMessage(messageRes)
            .setPositiveButton(
                R.string.archive_action,
                (d, w) -> {
                  repository.archiveTransaction(row);
                  refresh();
                })
            .setNegativeButton(android.R.string.cancel, null));
  }

  private void showPeriodPicker() {
    DashboardPeriodDialog.show(
        requireContext(),
        getString(R.string.wallet_budget_period_title),
        period,
        chosen -> {
          WalletBudgetPeriodPrefs.setPeriod(requireContext(), chosen);
          refresh(chosen);
        });
  }

  public void refreshIfVisible() {
    if (isAdded()) {
      refresh();
    }
  }

  private void showWalletBudgetGroupDialog(@Nullable WalletBudgetGroup existing) {
    View dialogView =
        getLayoutInflater().inflate(R.layout.dialog_wallet_budget_group_form, null);
    TextInputEditText titleField = dialogView.findViewById(R.id.walletBudgetGroupTitleInput);
    TextInputEditText capField = dialogView.findViewById(R.id.walletBudgetGroupCapInput);

    if (existing != null) {
      titleField.setText(existing.title);
      if (existing.budgetAmount > 0) {
        capField.setText(String.valueOf(existing.budgetAmount));
      }
    }

    int titleRes =
        existing == null ? R.string.wallet_budget_group_add : R.string.wallet_budget_group_edit;
    AlertDialog.Builder builder =
        new AlertDialog.Builder(requireContext())
            .setTitle(titleRes)
            .setView(dialogView)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(android.R.string.cancel, null);
    if (existing != null) {
      builder.setNeutralButton(R.string.delete, null);
    }
    AlertDialog dialog = builder.create();
    dialog.setOnShowListener(
        d -> {
          if (existing != null) {
            dialog
                .getButton(AlertDialog.BUTTON_NEUTRAL)
                .setOnClickListener(
                    v ->
                        DialogUi.show(
                            new AlertDialog.Builder(requireContext())
                                .setTitle(R.string.wallet_budget_group_delete_title)
                                .setMessage(
                                    getString(
                                        R.string.wallet_budget_group_delete_message,
                                        existing.title))
                                .setPositiveButton(
                                    R.string.delete,
                                    (dd, w) -> {
                                      repository.deleteWalletBudgetGroup(existing);
                                      dialog.dismiss();
                                      refresh();
                                    })
                                .setNegativeButton(android.R.string.cancel, null)));
          }
          dialog
              .getButton(AlertDialog.BUTTON_POSITIVE)
              .setOnClickListener(
                  v -> {
                    String title =
                        titleField.getText() != null
                            ? titleField.getText().toString().trim()
                            : "";
                    String capStr =
                        capField.getText() != null ? capField.getText().toString().trim() : "";
                    if (TextUtils.isEmpty(title)) {
                      titleField.setError(getString(R.string.wallet_budget_group_title_required));
                      return;
                    }
                    double cap = 0;
                    if (!TextUtils.isEmpty(capStr)) {
                      try {
                        cap = Double.parseDouble(capStr);
                      } catch (NumberFormatException e) {
                        capField.setError(getString(R.string.credit_amount_invalid));
                        return;
                      }
                      if (cap < 0) {
                        capField.setError(getString(R.string.credit_amount_invalid));
                        return;
                      }
                    }
                    if (existing == null) {
                      repository.addWalletBudgetGroup(sourceId, title, cap);
                    } else {
                      existing.title = title;
                      existing.budgetAmount = cap;
                      repository.updateWalletBudgetGroup(existing);
                    }
                    dialog.dismiss();
                    refresh();
                  });
        });
    DialogUi.guardModal(dialog);
    dialog.show();
  }
}