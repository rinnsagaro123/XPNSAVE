package com.example.xpnsave.ui.ledger;

import static org.junit.Assert.assertEquals;

import com.example.xpnsave.data.Category;
import com.example.xpnsave.data.ExpenseTransaction;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.data.TransactionTypes;
import com.example.xpnsave.data.TransactionWithDetails;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

public class BalanceTimelineHelperTest {

  @Test
  public void forTotalMoney_expenseThenIncome() {
    ExpenseTransaction expense = new ExpenseTransaction("Lunch", 100, 1, 1, 2000);
    expense.id = 1;
    TransactionWithDetails expenseRow = wrap(expense);

    ExpenseTransaction income = new ExpenseTransaction("Pay", 500, null, 1, 1000);
    income.id = 2;
    income.transactionType = TransactionTypes.INCOME;
    income.categoryId = null;
    TransactionWithDetails incomeRow = wrap(income);

    List<FlowHistoryLine> lines =
        BalanceTimelineHelper.forTotalMoney(List.of(expenseRow, incomeRow), 400);

    assertEquals(2, lines.size());
    assertEquals(400, lines.get(0).balanceAfter, 0.001);
    assertEquals(500, lines.get(0).balanceBefore, 0.001);
    assertEquals(500, lines.get(1).balanceAfter, 0.001);
    assertEquals(0, lines.get(1).balanceBefore, 0.001);
  }

  @Test
  public void forTotalMoney_transferDoesNotChangeTotal() {
    ExpenseTransaction transfer = new ExpenseTransaction("Move", 200, null, 1, 3000);
    transfer.id = 10;
    transfer.transactionType = TransactionTypes.TRANSFER;
    transfer.categoryId = null;
    transfer.transferToSourceId = 2L;
    TransactionWithDetails row = wrap(transfer);

    List<FlowHistoryLine> lines =
        BalanceTimelineHelper.forTotalMoney(Collections.singletonList(row), 1000);

    assertEquals(1000, lines.get(0).balanceBefore, 0.001);
    assertEquals(1000, lines.get(0).balanceAfter, 0.001);
  }

  @Test
  public void forWallet_transferOut() {
    ExpenseTransaction transfer = new ExpenseTransaction("Move", 50, null, 1, 3000);
    transfer.id = 3;
    transfer.transactionType = TransactionTypes.TRANSFER;
    transfer.categoryId = null;
    transfer.transferToSourceId = 2L;
    TransactionWithDetails row = wrap(transfer);

    List<FlowHistoryLine> lines =
        BalanceTimelineHelper.forWallet(Collections.singletonList(row), 1, 150);

    assertEquals(150, lines.get(0).balanceAfter, 0.001);
    assertEquals(200, lines.get(0).balanceBefore, 0.001);
  }

  private static TransactionWithDetails wrap(ExpenseTransaction tx) {
    TransactionWithDetails row = new TransactionWithDetails();
    row.transaction = tx;
    row.paymentSource = new PaymentSource("Wallet", 0);
    row.paymentSource.id = tx.sourceId;
    row.category = new Category("Food", "#FF0000");
    return row;
  }
}