package com.example.xpnsave.ui.ledger;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.TransactionWithDetails;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MoneyFlowListAdapter extends RecyclerView.Adapter<MoneyFlowListAdapter.Holder> {

  public interface Listener {
    void onItemClick(TransactionWithDetails row);

    void onArchive(TransactionWithDetails row);
  }

  public enum BalanceMode {
    NONE,
    WALLET,
    TOTAL_MONEY
  }

  private final List<FlowHistoryLine> lines = new ArrayList<>();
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
    return lines.size();
  }

  public double getBalanceBeforeAt(int index) {
    return lines.get(index).balanceBefore;
  }

  public boolean hasMoreToShow(int totalCount) {
    return lines.size() < totalCount;
  }

  public void setFirstPage(List<TransactionWithDetails> rows) {
    balanceByTransactionId = null;
    setItems(rows);
  }

  public void appendPage(List<TransactionWithDetails> rows, double balanceAfterNewestInPage) {
    if (rows == null || rows.isEmpty()) {
      return;
    }
    int start = lines.size();
    if (balanceMode == BalanceMode.WALLET && perspectiveWalletId != null) {
      lines.addAll(
          BalanceTimelineHelper.forWallet(rows, perspectiveWalletId, balanceAfterNewestInPage));
    } else if (balanceMode == BalanceMode.TOTAL_MONEY) {
      lines.addAll(BalanceTimelineHelper.forTotalMoney(rows, balanceAfterNewestInPage));
    } else {
      for (TransactionWithDetails row : rows) {
        lines.add(new FlowHistoryLine(row, 0, 0));
      }
    }
    notifyItemRangeInserted(start, rows.size());
  }

  public void setItems(List<TransactionWithDetails> rows) {
    lines.clear();
    if (rows == null || rows.isEmpty()) {
      notifyDataSetChanged();
      return;
    }
    if (balanceByTransactionId != null && balanceMode != BalanceMode.NONE) {
      for (TransactionWithDetails row : rows) {
        FlowHistoryLine found = balanceByTransactionId.get(row.transaction.id);
        lines.add(
            found != null ? found : new FlowHistoryLine(row, Double.NaN, Double.NaN));
      }
    } else if (balanceMode == BalanceMode.WALLET && perspectiveWalletId != null) {
      lines.addAll(
          BalanceTimelineHelper.forWallet(rows, perspectiveWalletId, balanceAnchor));
    } else if (balanceMode == BalanceMode.TOTAL_MONEY) {
      lines.addAll(BalanceTimelineHelper.forTotalMoney(rows, balanceAnchor));
    } else {
      for (TransactionWithDetails row : rows) {
        lines.add(new FlowHistoryLine(row, 0, 0));
      }
    }
    notifyDataSetChanged();
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    View view =
        LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_money_flow_log, parent, false);
    return new Holder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    FlowHistoryLine entry = lines.get(position);
    TransactionWithDetails row = entry.row;
    MoneyFlowLogBinder.bind(
        holder.itemView.getContext(),
        holder.line,
        holder.amount,
        holder.when,
        row,
        walletNames,
        perspectiveWalletId,
        dateTimeFormat);
    if (balanceMode == BalanceMode.WALLET
        && !Double.isNaN(entry.balanceBefore)
        && !Double.isNaN(entry.balanceAfter)) {
      MoneyFlowLogBinder.bindBalanceLine(
          holder.itemView.getContext(),
          holder.balance,
          entry.balanceBefore,
          entry.balanceAfter,
          true);
    } else if (balanceMode == BalanceMode.TOTAL_MONEY
        && !Double.isNaN(entry.balanceBefore)
        && !Double.isNaN(entry.balanceAfter)) {
      MoneyFlowLogBinder.bindBalanceLine(
          holder.itemView.getContext(),
          holder.balance,
          entry.balanceBefore,
          entry.balanceAfter,
          false);
    } else {
      MoneyFlowLogBinder.hideBalanceLine(holder.balance);
    }
    holder.archive.setVisibility(crudEnabled ? View.VISIBLE : View.GONE);
    holder.itemView.setClickable(crudEnabled);
    holder.itemView.setFocusable(crudEnabled);
  }

  @Override
  public int getItemCount() {
    return lines.size();
  }

  class Holder extends RecyclerView.ViewHolder {
    final TextView line;
    final TextView when;
    final TextView amount;
    final TextView balance;
    final ImageButton archive;

    Holder(@NonNull View itemView) {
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
            if (pos != RecyclerView.NO_POSITION) {
              listener.onItemClick(lines.get(pos).row);
            }
          });
      archive.setOnClickListener(
          v -> {
            if (!crudEnabled || listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
              listener.onArchive(lines.get(pos).row);
            }
          });
    }
  }
}