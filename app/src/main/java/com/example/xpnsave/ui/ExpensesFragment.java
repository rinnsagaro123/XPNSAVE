package com.example.xpnsave.ui;

import android.os.Bundle;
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
import com.example.xpnsave.ui.AddReceiveDialogFragment;
import com.example.xpnsave.ui.AddTransferDialogFragment;
import com.example.xpnsave.ui.EditReceiveDialogFragment;
import com.example.xpnsave.ui.EditTransferDialogFragment;
import com.example.xpnsave.ui.expenses.ExpenseLedgerAdapter;
import com.example.xpnsave.ui.expenses.ExpenseListHelper;
import com.example.xpnsave.ui.expenses.ExpensePeriod;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExpensesFragment extends Fragment {

  private static final long FILTER_ALL = -1;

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
  private MaterialButton sortButton;
  private MaterialButton toggleFiltersButton;
  private View filtersPanel;
  private TextInputEditText searchInput;

  private boolean filtersExpanded;
  private ExpensePeriod period = ExpensePeriod.MONTH;
  private ExpenseSort sort = ExpenseSort.NEWEST;
  private long categoryFilterId = FILTER_ALL;
  private long sourceFilterId = FILTER_ALL;
  private String searchQuery = "";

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
          applyLedgerSectionUi();
          refresh();
        });

    filtersPanel.setVisibility(View.GONE);
    toggleFiltersButton.setVisibility(View.GONE);
    if (sortButton != null) {
      sortButton.setVisibility(View.GONE);
    }
    toggleFiltersButton.setOnClickListener(
        v -> {
          filtersExpanded = !filtersExpanded;
          filtersPanel.setVisibility(filtersExpanded ? View.VISIBLE : View.GONE);
          updateToggleFiltersLabel();
        });

    setupPeriodChips(view);
    initFilterChipListeners(view);
    rebuildFilterChips(view);

    view.findViewById(R.id.expenseSearchButton).setOnClickListener(v -> applySearchFromInput());
    view.findViewById(R.id.clearFiltersButton).setOnClickListener(v -> clearFilters());
    sortButton.setOnClickListener(v -> showSortDialog());

    addExpenseFab.setOnClickListener(v -> openAddForCurrentSection());
    applyLedgerSectionUi();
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

  @Override
  public void onResume() {
    super.onResume();
    repository.processAutomaticPayCycle();
    refresh();
  }

  public void refresh() {
    if (repository == null) {
      return;
    }
    updateSummary();

    Map<Long, String> walletNames = new HashMap<>();
    for (PaymentSource source : repository.getPaymentSources()) {
      walletNames.put(source.id, source.name);
    }
    flowAdapter.setWalletNames(walletNames);

    Map<Long, FlowHistoryLine> balanceByTransactionId;
    boolean walletScopedBalance;
    if (sourceFilterId > FILTER_ALL) {
      PaymentSource filteredWallet = repository.getPaymentSource(sourceFilterId);
      double anchor = filteredWallet != null ? filteredWallet.balance : 0;
      balanceByTransactionId =
          BalanceTimelineHelper.indexByTransactionId(
              BalanceTimelineHelper.forWallet(
                  repository.getWalletHistory(sourceFilterId), sourceFilterId, anchor));
      walletScopedBalance = true;
      flowAdapter.setPerspectiveWalletId(sourceFilterId);
      flowAdapter.setBalanceTimeline(MoneyFlowListAdapter.BalanceMode.WALLET, anchor);
    } else {
      double total = repository.getTotalBalance();
      balanceByTransactionId =
          BalanceTimelineHelper.indexByTransactionId(
              BalanceTimelineHelper.forTotalMoney(repository.getTransactions(), total));
      walletScopedBalance = false;
      flowAdapter.setPerspectiveWalletId(null);
      flowAdapter.setBalanceTimeline(MoneyFlowListAdapter.BalanceMode.TOTAL_MONEY, total);
    }
    flowAdapter.setBalanceByTransactionId(balanceByTransactionId);
    ledgerAdapter.setWalletScopedBalance(walletScopedBalance);

    List<TransactionWithDetails> filtered;
    if (ledgerSection == LedgerSection.INCOME) {
      filtered =
          FlowListHelper.filterIncome(
              repository.getIncomeTransactions(),
              period,
              sourceFilterId,
              searchQuery,
              sort);
      flowAdapter.setItems(filtered);
      expensesEmptyText.setText(R.string.no_income_match);
    } else if (ledgerSection == LedgerSection.TRANSFER) {
      filtered =
          FlowListHelper.filterTransfers(
              repository.getTransferTransactions(),
              period,
              sourceFilterId,
              searchQuery,
              sort);
      flowAdapter.setItems(filtered);
      expensesEmptyText.setText(R.string.no_transfers_match);
    } else {
      filtered =
          ExpenseListHelper.filterAndSort(
              repository.getExpenseTransactions(),
              period,
              categoryFilterId,
              sourceFilterId,
              searchQuery,
              sort);
      ledgerAdapter.setItems(
          ExpenseListHelper.withDateHeaders(filtered, balanceByTransactionId));
      expensesEmptyText.setText(R.string.no_expenses_match);
    }
    expensesEmptyText.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);

    updateSortButtonLabel();
    updateToggleFiltersLabel();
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
    return period != ExpensePeriod.MONTH
        || categoryActive
        || sourceFilterId != FILTER_ALL
        || (searchQuery != null && !searchQuery.isEmpty())
        || sort != ExpenseSort.NEWEST;
  }

  private void updateSummary() {
    List<TransactionWithDetails> filtered;
    String periodSuffix;
    switch (period) {
      case TODAY:
        periodSuffix = getString(R.string.summary_today);
        break;
      case ALL:
        periodSuffix = getString(R.string.summary_all_time);
        break;
      case MONTH:
      default:
        periodSuffix = getString(R.string.summary_this_month);
        break;
    }

    if (ledgerSection == LedgerSection.INCOME) {
      filtered =
          FlowListHelper.filterIncome(
              repository.getIncomeTransactions(),
              period,
              FILTER_ALL,
              "",
              ExpenseSort.NEWEST);
      summaryTotal.setText(MoneyFormat.format(ExpenseListHelper.sum(filtered)));
      summaryCount.setText(getString(R.string.income_count, filtered.size()));
      summaryLabel.setText(getString(R.string.summary_received, periodSuffix));
      summaryTotal.setTextColor(ContextCompat.getColor(requireContext(), R.color.balance_green));
    } else if (ledgerSection == LedgerSection.TRANSFER) {
      filtered =
          FlowListHelper.filterTransfers(
              repository.getTransferTransactions(),
              period,
              FILTER_ALL,
              "",
              ExpenseSort.NEWEST);
      summaryTotal.setText(MoneyFormat.format(ExpenseListHelper.sum(filtered)));
      summaryCount.setText(getString(R.string.transfer_count, filtered.size()));
      summaryLabel.setText(getString(R.string.summary_transfers, periodSuffix));
      summaryTotal.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
    } else {
      filtered =
          ExpenseListHelper.filterAndSort(
              repository.getExpenseTransactions(),
              period,
              FILTER_ALL,
              FILTER_ALL,
              "",
              ExpenseSort.NEWEST);
      summaryTotal.setText(MoneyFormat.format(ExpenseListHelper.sum(filtered)));
      summaryCount.setText(getString(R.string.transaction_count, filtered.size()));
      summaryLabel.setText(periodSuffix);
      summaryTotal.setTextColor(ContextCompat.getColor(requireContext(), R.color.expense_red));
    }
  }

  private void setupPeriodChips(View view) {
    ChipGroup group = view.findViewById(R.id.periodChipGroup);
    ((Chip) view.findViewById(R.id.periodMonth)).setChecked(true);
    group.setOnCheckedStateChangeListener(
        (chipGroup, checkedIds) -> {
          if (checkedIds.isEmpty()) {
            return;
          }
          int id = checkedIds.get(0);
          if (id == R.id.periodToday) {
            period = ExpensePeriod.TODAY;
          } else if (id == R.id.periodAll) {
            period = ExpensePeriod.ALL;
          } else {
            period = ExpensePeriod.MONTH;
          }
          refresh();
        });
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
    period = ExpensePeriod.MONTH;
    ((Chip) requireView().findViewById(R.id.periodMonth)).setChecked(true);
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
            })
        .show();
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
    new AlertDialog.Builder(requireContext())
        .setTitle(titleRes)
        .setMessage(messageRes)
        .setPositiveButton(
            R.string.archive_action,
            (d, w) -> {
              repository.deleteTransaction(item);
              refresh();
              if (requireActivity() instanceof MainActivity) {
                MainActivity activity = (MainActivity) requireActivity();
                activity.refreshCurrentTab();
                activity.refreshHomeIfNeeded();
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }
}
