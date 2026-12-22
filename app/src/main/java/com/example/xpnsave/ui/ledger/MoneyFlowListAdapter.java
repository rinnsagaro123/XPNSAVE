package com.example.xpnsave.ui.ledger;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.ui.expenses.ExpenseListHelper;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MoneyFlowListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

  private static final int VIEW_HEADER = 0;
  private static final int VIEW_ENTRY = 1;

  public interface Listener {
    void onItemClick(TransactionWithDetails row);

    void onArchive(TransactionWithDetails row);
  }

  public enum BalanceMode {
    NONE,
    WALLET,
    TOTAL_MONEY
  }

  private static final class AdapterRow {
    @Nullable final String headerLabel;
    @Nullable final FlowHistoryLine entry;

    static AdapterRow header(String label) {
      return new AdapterRow(label, null);
    }

    static AdapterRow line(FlowHistoryLine line) {
      return new AdapterRow(null, line);
    }

    private AdapterRow(@Nullable String headerLabel, @Nullable FlowHistoryLine entry) {
      this.headerLabel = headerLabel;
      this.entry = entry;
    }

    boolean isHeader() {
      return headerLabel != null;
    }
  }

  private final List<AdapterRow> rows = new ArrayList<>();
  private final Map<Long, String> walletNames = new HashMap<>();
  private final DateFormat dateTimeFormat = MoneyFlowLogBinder.dateTimeFormat();
  private Long perspectiveWalletId;
  private Listener listener;
  private boolean crudEnabled;
  private BalanceMode balanceMode = BalanceMode.NONE;
  private double balanceAnchor;
  private Map<Long, FlowHistoryLine> balanceByTransactionId;

  public void setCrudEnabled(boolean crudEnabled) {
    this.crudEnabled = crudEnabled;
    notifyDataSetChanged();
  }

  public void setListener(Listener listener) {
    this.listener = listener;
  }

  public void setPerspectiveWalletId(Long walletId) {
    this.perspectiveWalletId = walletId;
  }

  public void setWalletNames(Map<Long, String> names) {
    walletNames.clear();
    if (names != null) {
      walletNames.putAll(names);
    }
  }

  public void setBalanceTimeline(BalanceMode mode, double currentBalance) {
    this.balanceMode = mode;
    this.balanceAnchor = currentBalance;
  }

  public void setBalanceByTransactionId(Map<Long, FlowHistoryLine> lookup) {
    this.balanceByTransactionId = lookup;
  }

  public int getLoadedCount() {
    return getLoadedTransactionCount();
  }

  public int getLoadedTransactionCount() {
    int count = 0;
    for (AdapterRow row : rows) {
      if (!row.isHeader()) {
        count++;
      }
    }
    return count;
  }

  public double getBalanceBeforeAt(int transactionIndex) {
    int seen = 0;
    for (AdapterRow row : rows) {
      if (row.isHeader()) {
        continue;
      }
      if (seen == transactionIndex && row.entry != null) {
        return row.entry.balanceBefore;
      }
      seen++;
    }
    return balanceAnchor;
  }

  public double getBalanceBeforeLastTransaction() {
    for (int i = rows.size() - 1; i >= 0; i--) {
      AdapterRow row = rows.get(i);
      if (!row.isHeader() && row.entry != null) {
        return row.entry.balanceBefore;
      }
    }
    return balanceAnchor;
  }

  public boolean hasMoreToShow(int totalCount) {
    return getLoadedTransactionCount() < totalCount;
  }

  public void setFirstPage(List<TransactionWithDetails> page) {
    balanceByTransactionId = null;
    setItems(page);
  }

  public void setItems(@Nullable List<TransactionWithDetails> transactions) {
    rows.clear();
    if (transactions == null || transactions.isEmpty()) {
      notifyDataSetChanged();
      return;
    }
    List<FlowHistoryLine> lines = buildLinesForTransactions(transactions, balanceAnchor);
    for (FlowHistoryLine line : lines) {
      rows.add(AdapterRow.line(line));
    }
    notifyDataSetChanged();
  }

  public void setItemsGroupedByDay(@Nullable List<TransactionWithDetails> transactions) {
    rows.clear();
    appendTransactionsGroupedByDay(transactions, balanceAnchor);
    notifyDataSetChanged();
  }

  public void appendPage(List<TransactionWithDetails> page, double balanceAfterNewestInPage) {
    if (page == null || page.isEmpty()) {
      return;
    }
    int start = rows.size();
    List<FlowHistoryLine> lines = buildLinesForTransactions(page, balanceAfterNewestInPage);
    for (FlowHistoryLine line : lines) {
      rows.add(AdapterRow.line(line));
    }
    notifyItemRangeInserted(start, lines.size());
  }

  public void appendPageGroupedByDay(
      List<TransactionWithDetails> page, double balanceAfterNewestInPage) {
    if (page == null || page.isEmpty()) {
      return;
    }
    int start = rows.size();
    int added = appendTransactionsGroupedByDay(page, balanceAfterNewestInPage);
    if (added > 0) {
      notifyItemRangeInserted(start, added);
    }
  }

  /** Returns number of adapter rows inserted (headers + entries). */
  private int appendTransactionsGroupedByDay(
      List<TransactionWithDetails> transactions, double newestBalanceAnchor) {
    if (transactions == null || transactions.isEmpty()) {
      return 0;
    }
    String lastHeader = lastHeaderLabel();
    List<FlowHistoryLine> lines = buildLinesForTransactions(transactions, newestBalanceAnchor);
    int added = 0;
    for (int i = 0; i < transactions.size(); i++) {
      TransactionWithDetails row = transactions.get(i);
      String header = ExpenseListHelper.dayHeaderForTimestamp(row.transaction.timestampMillis);
      if (lastHeader == null || !header.equals(lastHeader)) {
        rows.add(AdapterRow.header(header));
        lastHeader = header;
        added++;
      }
      rows.add(AdapterRow.line(lines.get(i)));
      added++;
    }
    return added;
  }

  @Nullable
  private String lastHeaderLabel() {
    for (int i = rows.size() - 1; i >= 0; i--) {
      if (rows.get(i).isHeader()) {
        return rows.get(i).headerLabel;
      }
    }
    return null;
  }

  private List<FlowHistoryLine> buildLinesForTransactions(
      List<TransactionWithDetails> transactions, double anchorForPage) {
    if (balanceByTransactionId != null && balanceMode != BalanceMode.NONE) {
      List<FlowHistoryLine> out = new ArrayList<>();
      for (TransactionWithDetails row : transactions) {
        FlowHistoryLine found = balanceByTransactionId.get(row.transaction.id);
        out.add(
            found != null ? found : new FlowHistoryLine(row, Double.NaN, Double.NaN));
      }
      return out;
    }
    if (balanceMode == BalanceMode.WALLET && perspectiveWalletId != null) {
      return BalanceTimelineHelper.forWallet(transactions, perspectiveWalletId, anchorForPage);
    }
    if (balanceMode == BalanceMode.TOTAL_MONEY) {
      return BalanceTimelineHelper.forTotalMoney(transactions, anchorForPage);
    }
    List<FlowHistoryLine> out = new ArrayList<>();
    for (TransactionWithDetails row : transactions) {
      out.add(new FlowHistoryLine(row, 0, 0));
    }
    return out;
  }

  @Override
  public int getItemViewType(int position) {
    return rows.get(position).isHeader() ? VIEW_HEADER : VIEW_ENTRY;
  }

  @NonNull
  @Override
  public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    LayoutInflater inflater = LayoutInflater.from(parent.getContext());
    if (viewType == VIEW_HEADER) {
      return new HeaderHolder(inflater.inflate(R.layout.item_expense_date_header, parent, false));
    }
    return new EntryHolder(inflater.inflate(R.layout.item_money_flow_log, parent, false));
  }

  @Override
  public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
    AdapterRow row = rows.get(position);
    if (holder instanceof HeaderHolder) {
      ((HeaderHolder) holder).title.setText(row.headerLabel);
      return;
    }
    EntryHolder entryHolder = (EntryHolder) holder;
    FlowHistoryLine entry = row.entry;
    if (entry == null) {
      return;
    }
    TransactionWithDetails tx = entry.row;
    MoneyFlowLogBinder.bind(
        entryHolder.itemView.getContext(),
        entryHolder.line,
        entryHolder.amount,
        entryHolder.when,
        tx,
        walletNames,
        perspectiveWalletId,
        dateTimeFormat);
    if (balanceMode == BalanceMode.WALLET
        && !Double.isNaN(entry.balanceBefore)
        && !Double.isNaN(entry.balanceAfter)) {
      MoneyFlowLogBinder.bindBalanceLine(
          entryHolder.itemView.getContext(),
          entryHolder.balance,
          entry.balanceBefore,
          entry.balanceAfter,
          true);
    } else if (balanceMode == BalanceMode.TOTAL_MONEY
        && !Double.isNaN(entry.balanceBefore)
        && !Double.isNaN(entry.balanceAfter)) {
      MoneyFlowLogBinder.bindBalanceLine(
          entryHolder.itemView.getContext(),
          entryHolder.balance,
          entry.balanceBefore,
          entry.balanceAfter,
          false);
    } else {
      MoneyFlowLogBinder.hideBalanceLine(entryHolder.balance);
    }
    entryHolder.archive.setVisibility(crudEnabled ? View.VISIBLE : View.GONE);
    entryHolder.itemView.setClickable(crudEnabled);
    entryHolder.itemView.setFocusable(crudEnabled);
  }

  @Override
  public int getItemCount() {
    return rows.size();
  }

  static final class HeaderHolder extends RecyclerView.ViewHolder {
    final TextView title;

    HeaderHolder(@NonNull View itemView) {
      super(itemView);
      title = itemView.findViewById(R.id.dateHeaderTitle);
    }
  }

  final class EntryHolder extends RecyclerView.ViewHolder {
    final TextView line;
    final TextView when;
    final TextView amount;
    final TextView balance;
    final ImageButton archive;

    EntryHolder(@NonNull View itemView) {
      super(itemView);
      line = itemView.findViewById(R.id.flowLogLine);
      when = itemView.findViewById(R.id.flowLogWhen);
      amount = itemView.findViewById(R.id.flowLogAmount);
      balance = itemView.findViewById(R.id.flowLogBalance);
      archive = itemView.findViewById(R.id.flowLogArchive);
      itemView.setOnClickListener(
          v -> {
            if (!crudEnabled || listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) {
              return;
            }
            FlowHistoryLine txLine = rows.get(pos).entry;
            if (txLine != null) {
              listener.onItemClick(txLine.row);
            }
          });
      archive.setOnClickListener(
          v -> {
            if (!crudEnabled || listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) {
              return;
            }
            FlowHistoryLine txLine = rows.get(pos).entry;
            if (txLine != null) {
              listener.onArchive(txLine.row);
            }
          });
    }
  }
}