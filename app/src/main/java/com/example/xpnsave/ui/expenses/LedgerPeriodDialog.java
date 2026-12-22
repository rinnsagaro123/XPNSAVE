package com.example.xpnsave.ui.expenses;

import android.content.Context;

import androidx.appcompat.app.AlertDialog;

import com.example.xpnsave.R;
import com.example.xpnsave.ui.home.DashboardPeriod;
import com.example.xpnsave.util.DialogUi;

import java.util.ArrayList;
import java.util.List;

public final class LedgerPeriodDialog {

  public interface Listener {
    void onPeriodChosen(LedgerListPeriod period);
  }

  private LedgerPeriodDialog() {}

  public static void show(Context context, LedgerListPeriod current, Listener listener) {
    List<LedgerListPeriod> options = new ArrayList<>();
    options.add(LedgerListPeriod.ALL_TIME);
    for (DashboardPeriod dashboardPeriod : DashboardPeriod.values()) {
      options.add(LedgerListPeriod.fromDashboard(dashboardPeriod));
    }

    String[] labels = new String[options.size()];
    int checked = 0;
    for (int i = 0; i < options.size(); i++) {
      labels[i] = ExpenseListHelper.periodLabel(context, options.get(i));
      if (options.get(i) == current) {
        checked = i;
      }
    }

    DialogUi.show(
        new AlertDialog.Builder(context)
            .setTitle(R.string.ledger_period_picker_title)
            .setSingleChoiceItems(
                labels,
                checked,
                (dialog, which) -> {
                  if (listener != null) {
                    listener.onPeriodChosen(options.get(which));
                  }
                  dialog.dismiss();
                })
            .setNegativeButton(android.R.string.cancel, null));
  }
}