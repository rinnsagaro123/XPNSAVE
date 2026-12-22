package com.example.xpnsave.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.MainActivity;
import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.CreditEntry;
import com.example.xpnsave.data.CreditPaymentHelper;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.ui.credit.CreditEntryAdapter;
import com.example.xpnsave.ui.credit.CreditListHelper;
import com.example.xpnsave.ui.credit.CreditPeriodPrefs;
import com.example.xpnsave.ui.expenses.ExpenseListHelper;
import com.example.xpnsave.ui.expenses.LedgerListPeriod;
import com.example.xpnsave.ui.expenses.LedgerPeriodDialog;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.MoneyFormat;
import com.example.xpnsave.util.SystemBars;
import com.example.xpnsave.util.TransactionTimestampPicker;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class CreditFragment extends Fragment implements CreditEntryAdapter.Listener {

  private static final int CREDIT_PAGE_SIZE = 25;

  private ExpenseRepository repository;
  private View creditListDivider;
  private RecyclerView creditEntriesList;
  private TextView creditListSummary;
  private TextView creditTotalOriginal;
  private TextView creditTotalPaid;
  private TextView creditTotalRemaining;
  private TextView creditEmptyText;
  private TextView creditListPageSummary;
  private MaterialButton creditPeriodPickerButton;
  private MaterialButton creditListLoadMore;
  private CreditEntryAdapter adapter;
  private FloatingActionButton addCreditFab;

  private LedgerListPeriod period = LedgerListPeriod.MONTH;
  private ExecutorService listLoader;
  private final Handler mainHandler = new Handler(Looper.getMainLooper());
  private final AtomicInteger loadGeneration = new AtomicInteger();
  private List<CreditEntry> cachedFiltered = new ArrayList<>();
  private int listDisplayOffset;
  private int listTotalCount;
  private boolean listLoading;

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.fragment_credit, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    repository = ((XpnsaveApp) requireActivity().getApplication()).getRepository();
    period = CreditPeriodPrefs.getPeriod(requireContext());
    listLoader = Executors.newSingleThreadExecutor();

    creditListDivider = view.findViewById(R.id.creditListDivider);
    creditListSummary = view.findViewById(R.id.creditListSummary);
    creditTotalOriginal = view.findViewById(R.id.creditTotalOriginal);
    creditTotalPaid = view.findViewById(R.id.creditTotalPaid);
    creditTotalRemaining = view.findViewById(R.id.creditTotalRemaining);
    creditEmptyText = view.findViewById(R.id.creditEmptyText);
    creditListPageSummary = view.findViewById(R.id.creditListPageSummary);
    creditPeriodPickerButton = view.findViewById(R.id.creditPeriodPickerButton);
    creditListLoadMore = view.findViewById(R.id.creditListLoadMore);
    creditListLoadMore.setOnClickListener(v -> loadMorePage());

    creditEntriesList = view.findViewById(R.id.creditEntriesList);
    creditEntriesList.setLayoutManager(new LinearLayoutManager(requireContext()));
    adapter = new CreditEntryAdapter();
    adapter.setListener(this);
    creditEntriesList.setAdapter(adapter);

    addCreditFab = view.findViewById(R.id.addCreditFab);
    addCreditFab.setOnClickListener(v -> showEntryDialog(null));
    MaterialButton addDebtBtn = view.findViewById(R.id.creditAddDebtBtn);
    addDebtBtn.setOnClickListener(v -> showEntryDialog(null));
    SystemBars.applyFabSystemBarMargins(addCreditFab);

    setupPeriodPicker();
    updatePeriodPickerButton();
  }

  @Override
  public void onDestroyView() {
    if (listLoader != null) {
      listLoader.shutdownNow();
      listLoader = null;
    }
    super.onDestroyView();
  }

  @Override
  public void onResume() {
    super.onResume();
    refresh();
  }

  public void refresh() {
    if (repository == null) {
      return;
    }
    final int generation = loadGeneration.incrementAndGet();
    listLoading = true;
    updateListFooterUi();

    if (listLoader == null || listLoader.isShutdown()) {
      listLoading = false;
      return;
    }

    final LedgerListPeriod periodSnap = period;
    listLoader.execute(
        () -> {
          List<CreditEntry> all = repository.getCreditEntries();
          List<CreditEntry> filtered = CreditListHelper.filterByPeriod(all, periodSnap);
          double sumOriginal = CreditListHelper.sumOriginalInPeriod(filtered);
          double sumPaid = CreditListHelper.sumPaidInPeriod(filtered);
          double remainingSum = CreditListHelper.sumRemainingInPeriod(filtered);
          int openCount = 0;
          int paidCount = 0;
          for (CreditEntry entry : filtered) {
            if (CreditPaymentHelper.isPaid(entry)) {
              paidCount++;
            } else {
              openCount++;
            }
          }
          LoadPayload payload = new LoadPayload();
          payload.filtered = filtered;
          payload.sumOriginal = sumOriginal;
          payload.sumPaid = sumPaid;
          payload.remainingSum = remainingSum;
          payload.openCount = openCount;
          payload.paidCount = paidCount;

          mainHandler.post(
              () -> {
                if (!isAdded() || generation != loadGeneration.get()) {
                  return;
                }
                applyPayload(payload);
              });
        });
  }

  private static final class LoadPayload {
    List<CreditEntry> filtered;
    double sumOriginal;
    double sumPaid;
    double remainingSum;
    int openCount;
    int paidCount;
  }

  private void applyPayload(LoadPayload payload) {
    boolean empty = payload.filtered == null || payload.filtered.isEmpty();
    if (creditTotalOriginal != null) {
      creditTotalOriginal.setText(MoneyFormat.format(payload.sumOriginal));
    }
    if (creditTotalPaid != null) {
      creditTotalPaid.setText(MoneyFormat.format(payload.sumPaid));
    }
    if (creditTotalRemaining != null) {
      creditTotalRemaining.setText(MoneyFormat.format(payload.remainingSum));
    }
    if (creditListSummary != null) {
      creditListSummary.setText(
          getString(R.string.credit_list_summary, payload.openCount, payload.paidCount));
      creditListSummary.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
    if (creditListDivider != null) {
      creditListDivider.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
    if (creditEntriesList != null) {
      creditEntriesList.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    cachedFiltered =
        payload.filtered != null ? new ArrayList<>(payload.filtered) : new ArrayList<>();
    listTotalCount = cachedFiltered.size();
    listDisplayOffset = 0;
    applyFirstPage();

    listLoading = false;
    updateListFooterUi();
  }

  private void applyFirstPage() {
    listDisplayOffset = 0;
    if (cachedFiltered.isEmpty()) {
      adapter.setItems(List.of());
      return;
    }
    int end = Math.min(CREDIT_PAGE_SIZE, cachedFiltered.size());
    adapter.setItems(new ArrayList<>(cachedFiltered.subList(0, end)));
    listDisplayOffset = end;
  }

  private void loadMorePage() {
    if (listLoading || listDisplayOffset >= cachedFiltered.size()) {
      return;
    }
    int start = listDisplayOffset;
    int end = Math.min(start + CREDIT_PAGE_SIZE, cachedFiltered.size());
    adapter.appendItems(new ArrayList<>(cachedFiltered.subList(start, end)));
    listDisplayOffset = end;
    updateListFooterUi();
  }

  private void updateListFooterUi() {
    if (creditListPageSummary == null || creditListLoadMore == null) {
      return;
    }
    int loaded = adapter.getLoadedCount();
    int total = listTotalCount;
    boolean empty = total == 0 && !listLoading;
    if (creditEmptyText != null) {
      creditEmptyText.setText(
          period == LedgerListPeriod.ALL_TIME
              ? R.string.credit_empty
              : R.string.credit_empty_period);
      creditEmptyText.setVisibility(empty && !listLoading ? View.VISIBLE : View.GONE);
    }

    if (total > 0) {
      creditListPageSummary.setVisibility(View.VISIBLE);
      creditListPageSummary.setText(getString(R.string.home_flow_log_page_summary, loaded, total));
    } else {
      creditListPageSummary.setVisibility(View.GONE);
    }

    boolean showLoadMore = loaded < total || listLoading;
    creditListLoadMore.setVisibility(showLoadMore ? View.VISIBLE : View.GONE);
    if (listLoading) {
      creditListLoadMore.setEnabled(false);
      creditListLoadMore.setText(R.string.home_flow_log_loading);
    } else {
      creditListLoadMore.setEnabled(true);
      creditListLoadMore.setText(R.string.home_flow_log_load_more);
    }
  }

  private void setupPeriodPicker() {
    if (creditPeriodPickerButton == null) {
      return;
    }
    creditPeriodPickerButton.setOnClickListener(
        v ->
            LedgerPeriodDialog.show(
                requireContext(),
                period,
                chosen -> {
                  period = chosen;
                  CreditPeriodPrefs.setPeriod(requireContext(), chosen);
                  updatePeriodPickerButton();
                  refresh();
                }));
  }

  private void updatePeriodPickerButton() {
    if (creditPeriodPickerButton != null && isAdded()) {
      creditPeriodPickerButton.setText(ExpenseListHelper.periodLabel(requireContext(), period));
    }
  }

  @Override
  public void onEdit(CreditEntry entry) {
    showEntryDialog(entry);
  }

  @Override
  public void onLogPayment(CreditEntry entry) {
    AddExpenseDialogFragment.showForCredit(getParentFragmentManager(), entry.id);
  }

  @Override
  public void onDelete(CreditEntry entry) {
    DialogUi.show(
        new AlertDialog.Builder(requireContext())
            .setTitle(R.string.delete_credit_title)
            .setMessage(getString(R.string.delete_credit_message, entry.creditorName))
            .setPositiveButton(
                R.string.delete,
                (d, w) -> {
                  repository.deleteCreditEntry(entry);
                  refresh();
                  notifyHome();
                })
            .setNegativeButton(android.R.string.cancel, null));
  }

  private void showEntryDialog(@Nullable CreditEntry existing) {
    View dialogView = getLayoutInflater().inflate(R.layout.dialog_credit_entry, null);
    TextInputEditText creditorField = dialogView.findViewById(R.id.creditCreditorInput);
    TextInputLayout amountLayout = dialogView.findViewById(R.id.creditAmountLayout);
    TextInputEditText amountField = dialogView.findViewById(R.id.creditAmountInput);
    TextInputEditText noteField = dialogView.findViewById(R.id.creditNoteInput);
    MaterialButton pickDate = dialogView.findViewById(R.id.pickTransactionDateButton);
    TextView dateSummary = dialogView.findViewById(R.id.transactionDateSummary);
    TransactionTimestampPicker timestampPicker =
        TransactionTimestampPicker.attach(requireContext(), pickDate, dateSummary);

    if (existing != null) {
      amountLayout.setHint(R.string.credit_amount_remaining_hint);
      creditorField.setText(existing.creditorName);
      amountField.setText(String.valueOf(existing.amountOwed));
      if (!TextUtils.isEmpty(existing.note)) {
        noteField.setText(existing.note);
      }
      timestampPicker.setInitialMillis(CreditListHelper.entryDateMillis(existing));
    }

    int title = existing == null ? R.string.add_credit_entry : R.string.edit_credit_entry;
    AlertDialog dialog =
        new AlertDialog.Builder(requireContext())
            .setTitle(title)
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
                      String creditor =
                          creditorField.getText() != null
                              ? creditorField.getText().toString().trim()
                              : "";
                      String amountStr =
                          amountField.getText() != null
                              ? amountField.getText().toString().trim()
                              : "";
                      String note =
                          noteField.getText() != null
                              ? noteField.getText().toString().trim()
                              : "";
                      if (TextUtils.isEmpty(creditor)) {
                        creditorField.setError(getString(R.string.credit_creditor_required));
                        return;
                      }
                      double amount;
                      try {
                        amount = Double.parseDouble(amountStr);
                      } catch (NumberFormatException e) {
                        amountField.setError(getString(R.string.credit_amount_invalid));
                        return;
                      }
                      if (amount < 0) {
                        amountField.setError(getString(R.string.credit_amount_invalid));
                        return;
                      }
                      long when = TransactionTimestampPicker.resolveOrNow(timestampPicker);
                      if (existing == null) {
                        repository.addCreditEntry(creditor, amount, note, when);
                      } else {
                        existing.creditorName = creditor;
                        existing.amountOwed = amount;
                        existing.note = note;
                        existing.dateMillis = when;
                        repository.updateCreditEntry(existing);
                      }
                      dialog.dismiss();
                      refresh();
                      notifyHome();
                    }));
    DialogUi.guardModal(dialog);
    dialog.show();
  }

  private void notifyHome() {
    if (requireActivity() instanceof MainActivity) {
      ((MainActivity) requireActivity()).refreshHomeIfNeeded();
    }
  }
}