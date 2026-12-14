package com.example.xpnsave.ui.ledger;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.xpnsave.R;
import com.example.xpnsave.data.TransactionWithDetails;
import com.example.xpnsave.util.MoneyFormat;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/** Binds one money-flow row (expense, income, or transfer) to log line views. */
public final class MoneyFlowLogBinder {

  private MoneyFlowLogBinder() {}

  public static void bind(
      Context context,
      TextView line,
      TextView amount,
      TextView when,
      TransactionWithDetails row,
      Map<Long, String> walletNames,
      @Nullable Long perspectiveWalletId,
      DateFormat dateTimeFormat) {
    bind(
        context,
        line,
        amount,
        when,
        row,
        walletNames,
        perspectiveWalletId,
        dateTimeFormat,
        true);
  }

  public static void bind(
      Context context,
      TextView line,
      TextView amount,
      TextView when,
      TransactionWithDetails row,
      Map<Long, String> walletNames,
      @Nullable Long perspectiveWalletId,
      DateFormat dateTimeFormat,
      boolean amountsVisible) {
    String wallet = row.paymentSource != null ? row.paymentSource.name : "—";
    String whenText = dateTimeFormat.format(new Date(row.transaction.timestampMillis));
    String desc = row.transaction.description != null ? row.transaction.description : "—";
    String amountText = MoneyFormat.format(row.transaction.amount, amountsVisible);

    if (row.transaction.isTransfer()) {
      boolean incoming =
          perspectiveWalletId != null
              && row.transaction.transferToSourceId != null
              && row.transaction.transferToSourceId == perspectiveWalletId;
      String toName = "—";
      Long toId = row.transaction.transferToSourceId;
      if (toId != null && walletNames.containsKey(toId)) {
        toName = walletNames.get(toId);
      }
      String noteSuffix = "";
      if (desc != null && !desc.isEmpty() && !"Transfer".equals(desc) && !"—".equals(desc)) {
        noteSuffix = context.getString(R.string.log_transfer_note, desc);
      }
      if (incoming) {
        line.setText(
            context.getString(R.string.log_transfer_in_line, amountText, wallet, noteSuffix));
        setAmountColumn(amount, amountsVisible, amountText, true, context);
      } else {
        line.setText(
            context.getString(R.string.log_transfer_line, amountText, wallet, toName, noteSuffix));
        setAmountColumn(amount, amountsVisible, amountText, false, context);
      }
    } else if (row.transaction.isIncome()) {
      line.setText(context.getString(R.string.log_received_line, amountText, desc, wallet));
      setAmountColumn(amount, amountsVisible, amountText, true, context);
    } else {
      String category = row.category != null ? row.category.name : "—";
      line.setText(
          context.getString(R.string.log_spent_line, amountText, desc, category, wallet));
      setAmountColumn(amount, amountsVisible, amountText, false, context);
    }
    when.setText(whenText);
  }

  public static void bindBalanceLine(
      Context context,
      @Nullable TextView balanceLine,
      double balanceBefore,
      double balanceAfter,
      boolean walletScoped) {
    bindBalanceLine(context, balanceLine, balanceBefore, balanceAfter, walletScoped, true);
  }

  public static void bindBalanceLine(
      Context context,
      @Nullable TextView balanceLine,
      double balanceBefore,
      double balanceAfter,
      boolean walletScoped,
      boolean amountsVisible) {
    if (balanceLine == null) {
      return;
    }
    if (!amountsVisible) {
      balanceLine.setText(MoneyFormat.HIDDEN);
      balanceLine.setVisibility(View.VISIBLE);
      return;
    }
    String before = MoneyFormat.format(balanceBefore);
    String after = MoneyFormat.format(balanceAfter);
    int labelRes = walletScoped ? R.string.wallet_balance_timeline : R.string.total_money_timeline;
    balanceLine.setText(context.getString(labelRes, before, after));
    balanceLine.setVisibility(View.VISIBLE);
  }

  private static void setAmountColumn(
      TextView amount,
      boolean amountsVisible,
      String amountText,
      boolean positive,
      Context context) {
    if (!amountsVisible) {
      amount.setText(MoneyFormat.HIDDEN);
      amount.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
      return;
    }
    amount.setText(positive ? "+" + amountText : "−" + amountText);
    int color =
        positive
            ? ContextCompat.getColor(context, R.color.balance_green)
            : ContextCompat.getColor(context, R.color.expense_red);
    amount.setTextColor(color);
  }

  public static void hideBalanceLine(@Nullable TextView balanceLine) {
    if (balanceLine != null) {
      balanceLine.setVisibility(View.GONE);
    }
  }

  public static DateFormat dateTimeFormat() {
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault());
  }
}