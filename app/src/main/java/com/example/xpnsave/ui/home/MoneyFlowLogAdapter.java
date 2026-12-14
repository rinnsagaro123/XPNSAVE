package com.example.xpnsave.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.ui.expenses.ExpenseListHelper;
import com.example.xpnsave.ui.ledger.BalanceTimelineHelper;
import com.example.xpnsave.ui.ledger.FlowHistoryLine;
import com.example.xpnsave.ui.ledger.MoneyFlowLogBinder;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MoneyFlowLogAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

  private static final int TYPE_HEADER = 0;
  private static final int TYPE_LINE = 1;

  private final List<FlowHistoryLine> lines = new ArrayList<>();
  private final List<DisplayRow> displayRows = new ArrayList<>();
  private final Map<Long, String> walletNames = new HashMap<>();
  private final DateFormat dateTimeFormat = MoneyFlowLogBinder.dateTimeFormat();
  private int totalCount;

  public void setWalletNames(Map<Long, String> names) {
    walletNames.clear();
    if (names != null) {
      walletNames.putAll(names);
    }
  }

  public void setFirstPage(
      List<TransactionWithDetails> page,
      double currentTotalBalance,
      int totalTransactionCount) {
    lines.clear();
    totalCount = totalTransactionCount;
    if (page != null && !page.isEmpty()) {
      lines.addAll(BalanceTimelineHelper.forTotalMoney(page, currentTotalBalance));
    }
    rebuildDisplayRows();
    notifyDataSetChanged();
  }

  public void appendPage(List<TransactionWithDetails> page, double balanceAfterNewestInPage) {
    if (page == null || page.isEmpty()) {
      return;
    }
    int displayStart = displayRows.size();
    lines.addAll(BalanceTimelineHelper.forTotalMoney(page, balanceAfterNewestInPage));
    rebuildDisplayRows();
    int inserted = displayRows.size() - displayStart;
    if (inserted > 0) {
      notifyItemRangeInserted(displayStart, inserted);
    }
  }

  public int getLoadedCount() {
    return lines.size();
  }

  public int getTotalCount() {
    return totalCount;
  }

  public boolean hasMoreToLoad() {
    return lines.size() < totalCount;
  }

  public double getBalanceBeforeAt(int lineIndex) {
    return lines.get(lineIndex).balanceBefore;
  }

  private void rebuildDisplayRows() {
    displayRows.clear();
    String lastHeader = null;
    for (FlowHistoryLine entry : lines) {
      long when = entry.row.transaction.timestampMillis;
      String header = ExpenseListHelper.dayHeaderForTimestamp(when);
      if (!header.equals(lastHeader)) {
        displayRows.add(DisplayRow.header(header));
        lastHeader = header;
      }
      displayRows.add(DisplayRow.line(entry));
    }
  }

  @Override
  public int getItemViewType(int position) {
    return displayRows.get(position).type;
  }

  @NonNull
  @Override
  public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    LayoutInflater inflater = LayoutInflater.from(parent.getContext());
    if (viewType == TYPE_HEADER) {
      return new HeaderHolder(inflater.inflate(R.layout.item_expense_date_header, parent, false));
    }
    return new LineHolder(inflater.inflate(R.layout.item_money_flow_log, parent, false));
  }

  @Override
  public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
    DisplayRow row = displayRows.get(position);
    if (holder instanceof HeaderHolder) {
      ((HeaderHolder) holder).title.setText(row.headerLabel);
      return;
    }
    LineHolder lineHolder = (LineHolder) holder;
    FlowHistoryLine entry = row.line;
    MoneyFlowLogBinder.bind(
        holder.itemView.getContext(),
        lineHolder.line,
        lineHolder.amount,
        lineHolder.when,
        entry.row,
        walletNames,
        null,
        dateTimeFormat);
    MoneyFlowLogBinder.bindBalanceLine(
        holder.itemView.getContext(),
        lineHolder.balance,
        entry.balanceBefore,
        entry.balanceAfter,
        false);
  }

  @Override
  public int getItemCount() {
    return displayRows.size();
  }

  private static final class DisplayRow {
    final int type;
    final String headerLabel;
    final FlowHistoryLine line;

    private DisplayRow(int type, String headerLabel, FlowHistoryLine line) {
      this.type = type;
      this.headerLabel = headerLabel;
      this.line = line;
    }

    static DisplayRow header(String label) {
      return new DisplayRow(TYPE_HEADER, label, null);
    }

    static DisplayRow line(FlowHistoryLine line) {
      return new DisplayRow(TYPE_LINE, null, line);
    }
  }

  static class HeaderHolder extends RecyclerView.ViewHolder {
    final TextView title;

    HeaderHolder(@NonNull View itemView) {
      super(itemView);
      title = itemView.findViewById(R.id.dateHeaderTitle);
    }
  }

  static class LineHolder extends RecyclerView.ViewHolder {
    final TextView line;
    final TextView when;
    final TextView amount;
    final TextView balance;

    LineHolder(@NonNull View itemView) {
      super(itemView);
      line = itemView.findViewById(R.id.flowLogLine);
      when = itemView.findViewById(R.id.flowLogWhen);
      amount = itemView.findViewById(R.id.flowLogAmount);
      balance = itemView.findViewById(R.id.flowLogBalance);
      itemView.findViewById(R.id.flowLogArchive).setVisibility(View.GONE);
      itemView.setClickable(false);
      itemView.setFocusable(false);
    }
  }
}