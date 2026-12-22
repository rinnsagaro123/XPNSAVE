package com.example.xpnsave.ui.home;

import android.content.Context;

import androidx.appcompat.app.AlertDialog;

import com.example.xpnsave.R;
import com.example.xpnsave.util.DialogUi;

public final class DashboardPeriodDialog {

  public interface Listener {
    void onPeriodChosen(DashboardPeriod period);
  }

  private DashboardPeriodDialog() {}

  public static void show(Context context, DashboardPeriod current, Listener listener) {
    show(context, context.getString(R.string.dashboard_period_title), current, listener);
  }

  public static void show(
      Context context, String title, DashboardPeriod current, Listener listener) {
    DashboardPeriod[] options = DashboardPeriod.values();
    String[] labels = new String[options.length];
    int checked = 0;
    for (int i = 0; i < options.length; i++) {
      labels[i] = DashboardPeriodHelper.labelFor(context, options[i]);
      if (options[i] == current) {
        checked = i;
      }
    }
    DialogUi.show(
        new AlertDialog.Builder(context)
            .setTitle(title)
            .setSingleChoiceItems(
                labels,
                checked,
                (dialog, which) -> {
                  DashboardPeriod chosen = options[which];
                  if (listener != null) {
                    listener.onPeriodChosen(chosen);
                  }
                  dialog.dismiss();
                })
            .setNegativeButton(android.R.string.cancel, null));
  }
}