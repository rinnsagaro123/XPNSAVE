package com.example.xpnsave.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.MainActivity;
import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.ui.EditExpenseDialogFragment;
import com.example.xpnsave.ui.AddReceiveDialogFragment;
import com.example.xpnsave.ui.AddTransferDialogFragment;
import com.example.xpnsave.ui.EditReceiveDialogFragment;
import com.example.xpnsave.ui.EditTransferDialogFragment;
import com.example.xpnsave.ui.expenses.ExpenseLedgerAdapter;
import com.example.xpnsave.ui.expenses.ExpenseListHelper;
import com.example.xpnsave.ui.expenses.LedgerListPeriod;
import com.example.xpnsave.ui.expenses.LedgerPeriodDialog;
import com.example.xpnsave.ui.expenses.LedgerPeriodPrefs;
import com.example.xpnsave.ui.expenses.ExpenseSort;
import com.example.xpnsave.ui.expenses.LedgerSection;
import com.example.xpnsave.ui.ledger.BalanceTimelineHelper;
import com.example.xpnsave.ui.ledger.FlowHistoryLine;
import com.example.xpnsave.ui.ledger.FlowListHelper;
import com.example.xpnsave.ui.ledger.MoneyFlowListAdapter;
import com.example.xpnsave.util.MoneyFormat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class ExpensesFragment extends Fragment {

  public static final String ARG_OPEN_SECTION = "open_section";
  public static final String SECTION_EXPENSE = "expense";
  public static final String SECTION_INCOME = "income";

  private static final long FILTER_ALL = -1;
  private static final int LEDGER_PAGE_SIZE = 25;

  private ExpenseRepository repository;
  private ExpenseLedgerAdapter ledgerAdapter;
  private MoneyFlowListAdapter flowAdapter;
  private RecyclerView transactionList;
  private View filterCategoryLabel;
  private View categoryFilterChips;
  private FloatingActionButton addExpenseFab;
  private LedgerSection ledgerSection = LedgerSection.EXPENSE;
  private TextView summaryLabel;
  private TextView summaryTotal;
  private TextView summaryCount;
  private TextView expensesEmptyText;
  private TextView ledgerListPageSummary;
  private MaterialButton ledgerListLoadMore;
  private MaterialButton sortButton;
  private MaterialButton toggleFiltersButton;
  private MaterialButton ledgerPeriodPickerButton;
  private View filtersPanel;
  private TextInputEditText searchInput;

  private boolean filtersExpanded;
  private LedgerListPeriod period = LedgerListPeriod.MONTH;
  private ExpenseSort sort = ExpenseSort.NEWEST;
  private long categoryFilterId = FILTER_ALL;
  private long sourceFilterId = FILTER_ALL;
  private String searchQuery = "";

  private ExecutorService ledgerLoader;
  private final Handler mainHandler = new Handler(Looper.getMainLooper());
  private final AtomicInteger listLoadGeneration = new AtomicInteger();
  private List<TransactionWithDetails> cachedFiltered = new ArrayList<>();
  private int listDisplayOffset;
  private int listTotalCount;
  private boolean listLoading;
  private Map<Long, FlowHistoryLine> cachedBalanceByTransactionId;
  private double cachedFlowBalanceAnchor;

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.fragment_expenses, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    repository = ((XpnsaveApp) requireActivity().getApplication()).getRepository();

    summaryLabel = view.findViewById(R.id.expenseSummaryLabel);
    summaryTotal = view.findViewById(R.id.expenseSummaryTotal);
    summaryCount = view.findViewById(R.id.expenseSummaryCount);
    expensesEmptyText = view.findViewById(R.id.expensesEmptyText);
    ledgerListPageSummary = view.findViewById(R.id.expenseListPageSummary);
    ledgerListLoadMore = view.findViewById(R.id.expenseListLoadMore);
    ledgerListLoadMore.setOnClickListener(v -> loadMoreLedgerPage());
    sortButton = view.findViewById(R.id.expenseSortButton);
    toggleFiltersButton = view.findViewById(R.id.toggleFiltersButton);
    filtersPanel = view.findViewById(R.id.expenseFiltersPanel);
    searchInput = view.findViewById(R.id.expenseSearchInput);

    transactionList = view.findViewById(R.id.allTransactionsList);
    transactionList.setLayoutManager(new LinearLayoutManager(requireContext()));
    ledgerAdapter = new ExpenseLedgerAdapter();
    ledgerAdapter.setListener(
        new ExpenseLedgerAdapter.Listener() {
          @Override
          public void onTransactionClick(TransactionWithDetails item) {
            EditExpenseDialogFragment.show(getParentFragmentManager(), item.transaction.id);
          }

          @Override
          public void onTransactionLongClick(TransactionWithDetails item) {
            confirmArchive(item);
          }

          @Override
          public void onTransactionArchive(TransactionWithDetails item) {
            confirmArchive(item);
          }
        });
    flowAdapter = new MoneyFlowListAdapter();
    flowAdapter.setCrudEnabled(true);
    flowAdapter.setListener(
        new MoneyFlowListAdapter.Listener() {
          @Override
          public void onItemClick(TransactionWithDetails row) {
            if (ledgerSection == LedgerSection.TRANSFER) {
              EditTransferDialogFragment.show(getParentFragmentManager(), row.transaction.id);
            } else if (ledgerSection == LedgerSection.INCOME) {
              EditReceiveDialogFragment.show(getParentFragmentManager(), row.transaction.id);
            }
          }

          @Override
          public void onArchive(TransactionWithDetails row) {
            confirmArchive(row);
          }
        });
    transactionList.setAdapter(ledgerAdapter);

    filterCategoryLabel = view.findViewById(R.id.filterCategoryLabel);
    categoryFilterChips = view.findViewById(R.id.categoryFilterChips);
    addExpenseFab = view.findViewById(R.id.addExpenseFabExpenses);

    ChipGroup ledgerSections = view.findViewById(R.id.ledgerSectionChipGroup);
    ledgerSections.setOnCheckedStateChangeListener(
        (group, checkedIds) -> {
          if (checkedIds.isEmpty()) {
            return;
          }
          int id = checkedIds.get(0);
          if (id == R.id.ledgerSectionReceived) {
            ledgerSection = LedgerSection.INCOME;
          } else if (id == R.id.ledgerSectionTransfers) {
            ledgerSection = LedgerSection.TRANSFER;
          } else {
            ledgerSection = LedgerSection.EXPENSE;
          }
          loadPeriodFromPrefs();
          updatePeriodPickerButton();
          applyLedgerSectionUi();
          refresh();
        });

    filtersPanel.setVisibility(filtersExpanded ? View.VISIBLE : View.GONE);
    toggleFiltersButton.setOnClickListener(
        v -> {
          filtersExpanded = !filtersExpanded;
          filtersPanel.setVisibility(filtersExpanded ? View.VISIBLE : View.GONE);
          updateToggleFiltersLabel();
        });

    ledgerPeriodPickerButton = view.findViewById(R.id.ledgerPeriodPickerButton);
    setupPeriodPicker();
    initFilterChipListeners(view);
    rebuildFilterChips(view);

    view.findViewById(R.id.expenseSearchButton).setOnClickListener(v -> applySearchFromInput());
    view.findViewById(R.id.clearFiltersButton).setOnClickListener(v -> clearFilters());
    sortButton.setOnClickListener(v -> showSortDialog());

    addExpenseFab.setOnClickListener(v -> openAddForCurrentSection());

    if (ledgerLoader == null || ledgerLoader.isShutdown()) {
      ledgerLoader = Executors.newSingleThreadExecutor();
    }

    applyOpenSectionFromArguments(view);
    loadPeriodFromPrefs();
    updatePeriodPickerButton();
    applyLedgerSectionUi();
  }

  @Override
  public void onDestroyView() {
    listLoadGeneration.incrementAndGet();
    super.onDestroyView();
  }

  @Override
  public void onDestroy() {
    if (ledgerLoader != null) {
      ledgerLoader.shutdownNow();
      ledgerLoader = null;
    }
    super.onDestroy();
  }

  private void applyOpenSectionFromArguments(View view) {
    Bundle args = getArguments();
    if (args == null) {
      return;
    }
    String section = args.getString(ARG_OPEN_SECTION);
    if (SECTION_INCOME.equals(section)) {
      selectLedgerSectionChip(view, LedgerSection.INCOME);
    } else if (SECTION_EXPENSE.equals(section)) {
      selectLedgerSectionChip(view, LedgerSection.EXPENSE);
    }
  }

  public void showLedgerSection(LedgerSection section) {
    if (!isAdded()) {
      return;
    }
    View root = getView();
    if (root == null) {
      return;
    }
    selectLedgerSectionChip(root, section);
    loadPeriodFromPrefs();
    updatePeriodPickerButton();
    applyLedgerSectionUi();
    refresh();
  }

  private void selectLedgerSectionChip(View root, LedgerSection section) {
    ledgerSection = section;
    int chipId =
        section == LedgerSection.INCOME
            ? R.id.ledgerSectionReceived
            : (section == LedgerSection.TRANSFER
                ? R.id.ledgerSectionTransfers
                : R.id.ledgerSectionExpenses);
    Chip chip = root.findViewById(chipId);
    if (chip != null) {
      chip.setChecked(true);
    }
  }

  @Override
  public void onResume() {
    super.onResume();
    loadPeriodFromPrefs();
    updatePeriodPickerButton();
    refresh();
  }

  private void loadPeriodFromPrefs() {
    if (ledgerSection == LedgerSection.INCOME) {
      period = LedgerPeriodPrefs.getIncomePeriod(requireContext());
    } else {
      period = LedgerPeriodPrefs.getExpensePeriod(requireContext());
    }
  }

  private void updatePeriodPickerButton() {
    if (ledgerPeriodPickerButton != null && isAdded()) {
      ledgerPeriodPickerButton.setText(ExpenseListHelper.periodLabel(requireContext(), period));
    }
  }

  private void persistPeriodAndRefreshHome() {
    if (ledgerSection == LedgerSection.INCOME) {
      LedgerPeriodPrefs.setIncomePeriod(requireContext(), period);
    } else {
      LedgerPeriodPrefs.setExpensePeriod(requireContext(), period);
    }
    updatePeriodPickerButton();
    refresh();
  }

  private void applyLedgerSectionUi() {
    boolean expenses = ledgerSection == LedgerSection.EXPENSE;
    if (filterCategoryLabel != null) {
      filterCategoryLabel.setVisibility(expenses ? View.VISIBLE : View.GONE);
    }
    if (categoryFilterChips != null) {
      categoryFilterChips.setVisibility(expenses ? View.VISIBLE : View.GONE);
    }
    if (addExpenseFab != null) {
      addExpenseFab.setVisibility(View.VISIBLE);
      if (ledgerSection == LedgerSection.INCOME) {
        addExpenseFab.setContentDescription(getString(R.string.add_receive));
      } else if (ledgerSection == LedgerSection.TRANSFER) {
        addExpenseFab.setContentDescription(getString(R.string.transfer_between_wallets));
      } else {
        addExpenseFab.setContentDescription(getString(R.string.add_expense));
      }
    }
    if (!expenses && categoryFilterId != FILTER_ALL) {
      categoryFilterId = FILTER_ALL;
      rebuildFilterChips(requireView());
    }
    transactionList.setAdapter(expenses ? ledgerAdapter : flowAdapter);
  }

  public void refresh() {
    if (repository == null) {
      return;
    }
    final int generation = listLoadGeneration.incrementAndGet();
    listLoading = true;
    updateListFooterUi();

    if (ledgerLoader == null || ledgerLoader.isShutdown()) {
      listLoading = false;
      return;
    }

    final LedgerSection section = ledgerSection;
    final LedgerListPeriod periodSnap = period;
    final ExpenseSort sortSnap = sort;
    final long categorySnap = categoryFilterId;
    final long sourceSnap = sourceFilterId;
    final String searchSnap = searchQuery != null ? searchQuery : "";

    ledgerLoader.execute(
        () -> {
          LedgerLoadPayload payload =
              buildLedgerPayload(
                  section, periodSnap, sortSnap, categorySnap, sourceSnap, searchSnap);
          mainHandler.post(
              () -> {
                if (!isAdded() || generation != listLoadGeneration.get()) {
                  return;
                }
                applyLedgerPayload(section, payload);
              });
        });
  }

  private static final class LedgerLoadPayload {
    Map<Long, String> walletNames;
    Map<Long, FlowHistoryLine> balanceByTransactionId;
    boolean walletScopedBalance;
    Long perspectiveWalletId;
    MoneyFlowListAdapter.BalanceMode balanceMode;
    double flowBalanceAnchor;
    List<TransactionWithDetails> filtered;
    List<TransactionWithDetails> summaryFiltered;
    int emptyTextRes;
  }

  private LedgerLoadPayload buildLedgerPayload(
      LedgerSection section,
      LedgerListPeriod periodSnap,
      ExpenseSort sortSnap,
      long categorySnap,
      long sourceSnap,
      String searchSnap) {
    LedgerLoadPayload payload = new LedgerLoadPayload();
    payload.walletNames = new HashMap<>();
    for (PaymentSource source : repository.getPaymentSources()) {
      payload.walletNames.put(source.id, source.name);
    }

    if (sourceSnap > FILTER_ALL) {
      PaymentSource filteredWallet = repository.getPaymentSource(sourceSnap);
      double anchor = filteredWallet != null ? filteredWallet.balance : 0;
      payload.flowBalanceAnchor = anchor;
      payload.balanceByTransactionId =
          BalanceTimelineHelper.indexByTransactionId(
              BalanceTimelineHelper.forWallet(
                  repository.getWalletHistory(sourceSnap), sourceSnap, anchor));
      payload.walletScopedBalance = true;
      payload.perspectiveWalletId = sourceSnap;
      payload.balanceMode = MoneyFlowListAdapter.BalanceMode.WALLET;
    } else {
      double total = repository.getTotalBalance();
      payload.flowBalanceAnchor = total;
      payload.balanceByTransactionId =
          BalanceTimelineHelper.indexByTransactionId(
              BalanceTimelineHelper.forTotalMoney(repository.getTransactions(), total));
      payload.walletScopedBalance = false;
      payload.perspectiveWalletId = null;
      payload.balanceMode = MoneyFlowListAdapter.BalanceMode.TOTAL_MONEY;
    }

    if (section == LedgerSection.INCOME) {
      List<TransactionWithDetails> all = repository.getIncomeTransactions();
      payload.filtered =
          FlowListHelper.filterIncome(all, periodSnap, sourceSnap, searchSnap, sortSnap);
      payload.summaryFiltered =
          FlowListHelper.filterIncome(
              all, periodSnap, FILTER_ALL, "", ExpenseSort.NEWEST);
      payload.emptyTextRes = R.string.no_income_match;
    } else if (section == LedgerSection.TRANSFER) {
      List<TransactionWithDetails> all = repository.getTransferTransactions();
      payload.filtered =
          FlowListHelper.filterTransfers(all, periodSnap, sourceSnap, searchSnap, sortSnap);
      payload.summaryFiltered =
          FlowListHelper.filterTransfers(
              all, periodSnap, FILTER_ALL, "", ExpenseSort.NEWEST);
      payload.emptyTextRes = R.string.no_transfers_match;
    } else {
      List<TransactionWithDetails> all = repository.getExpenseTransactions();
      payload.filtered =
          ExpenseListHelper.filterAndSort(
              all, periodSnap, categorySnap, sourceSnap, searchSnap, sortSnap);
      payload.summaryFiltered =
          ExpenseListHelper.filterAndSort(
              all, periodSnap, FILTER_ALL, FILTER_ALL, "", ExpenseSort.NEWEST);
      payload.emptyTextRes = R.string.no_expenses_match;
    }
    return payload;
  }

  private void applyLedgerPayload(LedgerSection section, LedgerLoadPayload payload) {
    flowAdapter.setWalletNames(payload.walletNames);
    cachedBalanceByTransactionId = payload.balanceByTransactionId;
    cachedFlowBalanceAnchor = payload.flowBalanceAnchor;

    flowAdapter.setPerspectiveWalletId(payload.perspectiveWalletId);
    flowAdapter.setBalanceTimeline(payload.balanceMode, payload.flowBalanceAnchor);
    flowAdapter.setBalanceByTransactionId(payload.balanceByTransactionId);
    ledgerAdapter.setWalletScopedBalance(payload.walletScopedBalance);

    cachedFiltered =
        payload.filtered != null ? new ArrayList<>(payload.filtered) : new ArrayList<>();
    listTotalCount = cachedFiltered.size();
    listDisplayOffset = 0;

    applySummaryUi(section, payload.summaryFiltered);
    expensesEmptyText.setText(payload.emptyTextRes);
    applyLedgerFirstPage(section);

    listLoading = false;
    updateListFooterUi();
    updateSortButtonLabel();
    updateToggleFiltersLabel();
  }

  private void applySummaryUi(LedgerSection section, List<TransactionWithDetails> summaryFiltered) {
    String periodSuffix = ExpenseListHelper.periodLabel(requireContext(), period);

    int count = summaryFiltered != null ? summaryFiltered.size() : 0;
    double sum = ExpenseListHelper.sum(summaryFiltered != null ? summaryFiltered : List.of());
    summaryTotal.setText(MoneyFormat.format(sum));

    if (section == LedgerSection.INCOME) {
      summaryCount.setText(getString(R.string.income_count, count));
      summaryLabel.setText(getString(R.string.summary_received, periodSuffix));
      summaryTotal.setTextColor(ContextCompat.getColor(requireContext(), R.color.balance_green));
    } else if (section == LedgerSection.TRANSFER) {
      summaryCount.setText(getString(R.string.transfer_count, count));
      summaryLabel.setText(getString(R.string.summary_transfers, periodSuffix));
      summaryTotal.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
    } else {
      summaryCount.setText(getString(R.string.transaction_count, count));
      summaryLabel.setText(periodSuffix);
      summaryTotal.setTextColor(ContextCompat.getColor(requireContext(), R.color.expense_red));
    }
  }

  private void applyLedgerFirstPage(LedgerSection section) {
    listDisplayOffset = 0;
    if (cachedFiltered.isEmpty()) {
      if (section == LedgerSection.EXPENSE) {
        ledgerAdapter.setItems(List.of());
      } else {
        flowAdapter.setItems(List.of());
      }
      return;
    }
    int end = Math.min(LEDGER_PAGE_SIZE, cachedFiltered.size());
    List<TransactionWithDetails> page = cachedFiltered.subList(0, end);
    if (section == LedgerSection.EXPENSE) {
      ledgerAdapter.setItems(
          ExpenseListHelper.withDateHeaders(page, cachedBalanceByTransactionId));
    } else {
      flowAdapter.setItemsGroupedByDay(page);
    }
    listDisplayOffset = end;
  }

  private void loadMoreLedgerPage() {
    if (listLoading || listDisplayOffset >= cachedFiltered.size()) {
      return;
    }
    int start = listDisplayOffset;
    int end = Math.min(start + LEDGER_PAGE_SIZE, cachedFiltered.size());
    List<TransactionWithDetails> chunk = new ArrayList<>(cachedFiltered.subList(start, end));

    if (ledgerSection == LedgerSection.EXPENSE) {
      ledgerAdapter.appendItems(
          ExpenseListHelper.withDateHeaders(chunk, cachedBalanceByTransactionId));
    } else {
      double balanceAfterNewestInPage;
      if (flowAdapter.getLoadedTransactionCount() == 0) {
        balanceAfterNewestInPage = cachedFlowBalanceAnchor;
      } else {
        balanceAfterNewestInPage = flowAdapter.getBalanceBeforeLastTransaction();
      }
      flowAdapter.appendPageGroupedByDay(chunk, balanceAfterNewestInPage);
    }
    listDisplayOffset = end;
    updateListFooterUi();
  }

  private void updateListFooterUi() {
    if (ledgerListPageSummary == null || ledgerListLoadMore == null) {
      return;
    }
    int loaded =
        ledgerSection == LedgerSection.EXPENSE
            ? ledgerAdapter.getLoadedTransactionCount()
            : flowAdapter.getLoadedTransactionCount();
    int total = listTotalCount;
    boolean empty = total == 0 && !listLoading;
    expensesEmptyText.setVisibility(empty ? View.VISIBLE : View.GONE);

    if (total > 0) {
      ledgerListPageSummary.setVisibility(View.VISIBLE);
      ledgerListPageSummary.setText(
          getString(R.string.home_flow_log_page_summary, loaded, total));
    } else {
      ledgerListPageSummary.setVisibility(View.GONE);
    }

    boolean showLoadMore = loaded < total || listLoading;
    ledgerListLoadMore.setVisibility(showLoadMore ? View.VISIBLE : View.GONE);
    if (listLoading) {
      ledgerListLoadMore.setEnabled(false);
      ledgerListLoadMore.setText(R.string.home_flow_log_loading);
    } else {
      ledgerListLoadMore.setEnabled(true);
      ledgerListLoadMore.setText(R.string.home_flow_log_load_more);
    }
  }

  private void updateToggleFiltersLabel() {
    if (toggleFiltersButton == null) {
      return;
    }
    if (filtersExpanded) {
      toggleFiltersButton.setText(R.string.hide_filters);
    } else if (hasActiveFilters()) {
      toggleFiltersButton.setText(R.string.show_filters_active);
    } else {
      toggleFiltersButton.setText(R.string.show_filters);
    }
  }

  private boolean hasActiveFilters() {
    boolean categoryActive =
        ledgerSection == LedgerSection.EXPENSE && categoryFilterId != FILTER_ALL;
    return period != LedgerListPeriod.MONTH
        || categoryActive
        || sourceFilterId != FILTER_ALL
        || (searchQuery != null && !searchQuery.isEmpty())
        || sort != ExpenseSort.NEWEST;
  }

  private void setupPeriodPicker() {
    if (ledgerPeriodPickerButton == null) {
      return;
    }
    ledgerPeriodPickerButton.setOnClickListener(
        v ->
            LedgerPeriodDialog.show(
                requireContext(),
                period,
                chosen -> {
                  period = chosen;
                  persistPeriodAndRefreshHome();
                  updatePeriodPickerButton();
                }));
  }

  private void initFilterChipListeners(View view) {
    ChipGroup categoryGroup = view.findViewById(R.id.categoryFilterChips);
    ChipGroup sourceGroup = view.findViewById(R.id.sourceFilterChips);
    categoryGroup.setOnCheckedStateChangeListener(
        (group, checkedIds) -> {
          categoryFilterId = filterIdFromChipGroup(group, checkedIds);
          refresh();
        });
    sourceGroup.setOnCheckedStateChangeListener(
        (group, checkedIds) -> {
          sourceFilterId = filterIdFromChipGroup(group, checkedIds);
          refresh();
        });
  }

  private void rebuildFilterChips(View view) {
    ChipGroup categoryGroup = view.findViewById(R.id.categoryFilterChips);
    ChipGroup sourceGroup = view.findViewById(R.id.sourceFilterChips);
    categoryGroup.removeAllViews();
    sourceGroup.removeAllViews();

    boolean categoryAll = categoryFilterId == FILTER_ALL;
    boolean sourceAll = sourceFilterId == FILTER_ALL;

    addFilterChip(categoryGroup, getString(R.string.filter_all), FILTER_ALL, categoryAll);
    for (Category category : repository.getCategories()) {
      addFilterChip(
          categoryGroup,
          category.name,
          category.id,
          !categoryAll && categoryFilterId == category.id);
    }

    addFilterChip(sourceGroup, getString(R.string.filter_all), FILTER_ALL, sourceAll);
    for (PaymentSource source : repository.getPaymentSources()) {
      addFilterChip(
          sourceGroup, source.name, source.id, !sourceAll && sourceFilterId == source.id);
    }
  }

  private static long filterIdFromChipGroup(ChipGroup group, List<Integer> checkedIds) {
    if (checkedIds.isEmpty()) {
      return FILTER_ALL;
    }
    Chip chip = group.findViewById(checkedIds.get(0));
    if (chip == null || chip.getTag() == null) {
      return FILTER_ALL;
    }
    return (Long) chip.getTag();
  }

  private void addFilterChip(ChipGroup group, String label, long id, boolean checked) {
    Chip chip = new Chip(requireContext());
    chip.setText(label);
    chip.setCheckable(true);
    chip.setChecked(checked);
    chip.setTag(id);
    group.addView(chip);
  }

  private void applySearchFromInput() {
    searchQuery = searchInput.getText() != null ? searchInput.getText().toString() : "";
    refresh();
  }

  private void clearFilters() {
    categoryFilterId = FILTER_ALL;
    sourceFilterId = FILTER_ALL;
    searchQuery = "";
    if (searchInput != null) {
      searchInput.setText("");
    }
    period = LedgerListPeriod.MONTH;
    updatePeriodPickerButton();
    rebuildFilterChips(requireView());
    updateToggleFiltersLabel();
    refresh();
  }

  private void showSortDialog() {
    String[] labels =
        new String[] {
          getString(R.string.sort_newest),
          getString(R.string.sort_oldest),
          getString(R.string.sort_amount_high),
          getString(R.string.sort_amount_low)
        };
    DialogUi.show(
        new AlertDialog.Builder(requireContext())
            .setTitle(R.string.sort_by)
            .setItems(
                labels,
                (d, which) -> {
                  switch (which) {
                    case 1:
                      sort = ExpenseSort.OLDEST;
                      break;
                    case 2:
                      sort = ExpenseSort.AMOUNT_HIGH;
                      break;
                    case 3:
                      sort = ExpenseSort.AMOUNT_LOW;
                      break;
                    default:
                      sort = ExpenseSort.NEWEST;
                      break;
                  }
                  refresh();
                }));
  }

  private void updateSortButtonLabel() {
    switch (sort) {
      case OLDEST:
        sortButton.setText(R.string.sort_oldest);
        break;
      case AMOUNT_HIGH:
        sortButton.setText(R.string.sort_amount_high);
        break;
      case AMOUNT_LOW:
        sortButton.setText(R.string.sort_amount_low);
        break;
      default:
        sortButton.setText(R.string.sort_newest);
        break;
    }
  }

  private void openAddForCurrentSection() {
    if (ledgerSection == LedgerSection.INCOME) {
      AddReceiveDialogFragment.show(getParentFragmentManager());
    } else if (ledgerSection == LedgerSection.TRANSFER) {
      AddTransferDialogFragment.show(getParentFragmentManager());
    } else {
      AddExpenseDialogFragment.show(getParentFragmentManager());
    }
  }

  private void confirmArchive(TransactionWithDetails item) {
    int titleRes = R.string.delete_transaction;
    int messageRes = R.string.delete_transaction_message;
    if (item.transaction.isIncome()) {
      titleRes = R.string.archive_receive_title;
      messageRes = R.string.archive_receive_message;
    } else if (item.transaction.isTransfer()) {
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
                  repository.archiveTransaction(item);
                  refresh();
                  if (requireActivity() instanceof MainActivity) {
                    MainActivity activity = (MainActivity) requireActivity();
                    activity.refreshCurrentTab();
                    activity.refreshHomeIfNeeded();
                    activity.refreshCreditIfNeeded();
                  }
                })
            .setNegativeButton(android.R.string.cancel, null));
  }
}
