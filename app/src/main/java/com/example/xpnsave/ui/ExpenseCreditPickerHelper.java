package com.example.xpnsave.ui;

import android.content.Context;
import android.widget.ArrayAdapter;

import com.example.xpnsave.R;
import com.example.xpnsave.data.CreditEntry;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.util.MoneyFormat;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.List;

/** Optional "pay credit" dropdown on expense dialogs. */
public final class ExpenseCreditPickerHelper {

  public static final long NONE_ID = -1L;

  private final List<Long> creditIds = new ArrayList<>();
  private final List<String> labels = new ArrayList<>();

  public static ExpenseCreditPickerHelper bind(
      Context context,
      ExpenseRepository repository,
      MaterialAutoCompleteTextView dropdown,
      long preselectCreditId) {
    ExpenseCreditPickerHelper helper = new ExpenseCreditPickerHelper();
    helper.labels.add(context.getString(R.string.expense_credit_none));
    helper.creditIds.add(NONE_ID);
    for (CreditEntry entry : repository.getOpenCreditEntries()) {
      helper.labels.add(
          context.getString(
              R.string.expense_credit_option,
              entry.creditorName,
              MoneyFormat.format(entry.amountOwed)));
      helper.creditIds.add(entry.id);
    }
    dropdown.setAdapter(
        new ArrayAdapter<>(context, android.R.layout.simple_list_item_1, helper.labels));
    long selectId = preselectCreditId;
    if (selectId > 0 && !helper.creditIds.contains(selectId)) {
      CreditEntry linked = repository.getCreditEntry(selectId);
      if (linked != null) {
        helper.labels.add(
            context.getString(
                R.string.expense_credit_option,
                linked.creditorName,
                MoneyFormat.format(linked.amountOwed)));
        helper.creditIds.add(linked.id);
      }
    }
    int index = helper.creditIds.indexOf(selectId);
    if (index < 0) {
      index = 0;
    }
    dropdown.setText(helper.labels.get(index), false);
    return helper;
  }

  public long creditIdForLabel(String label) {
    int index = labels.indexOf(label);
    if (index < 0) {
      return NONE_ID;
    }
    return creditIds.get(index);
  }

  public String labelForCreditId(long creditId) {
    int index = creditIds.indexOf(creditId);
    if (index < 0) {
      return labels.get(0);
    }
    return labels.get(index);
  }
}