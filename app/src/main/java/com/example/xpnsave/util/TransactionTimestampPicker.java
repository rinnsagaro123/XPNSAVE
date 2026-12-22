package com.example.xpnsave.util;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.widget.TextView;

import com.example.xpnsave.R;
import com.google.android.material.button.MaterialButton;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Optional date/time for manual entries. When unset, callers use {@link System#currentTimeMillis()}
 * at save time.
 */
public final class TransactionTimestampPicker {

  private final Context context;
  private final TextView summaryView;
  private long chosenMillis;

  private TransactionTimestampPicker(Context context, TextView summaryView) {
    this.context = context;
    this.summaryView = summaryView;
    this.chosenMillis = 0;
    refreshSummary();
  }

  public static TransactionTimestampPicker attach(
      Context context, MaterialButton pickButton, TextView summaryView) {
    TransactionTimestampPicker picker = new TransactionTimestampPicker(context, summaryView);
    pickButton.setOnClickListener(v -> picker.showPicker());
    return picker;
  }

  public static long resolveOrNow(TransactionTimestampPicker picker) {
    if (picker != null && picker.chosenMillis > 0) {
      return picker.chosenMillis;
    }
    return System.currentTimeMillis();
  }

  public void setInitialMillis(long millis) {
    if (millis > 0) {
      chosenMillis = millis;
      refreshSummary();
    }
  }

  public void clear() {
    chosenMillis = 0;
    refreshSummary();
  }

  private void refreshSummary() {
    if (chosenMillis <= 0) {
      summaryView.setText(R.string.transaction_date_default_hint);
      return;
    }
    DateFormat format =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault());
    summaryView.setText(format.format(new Date(chosenMillis)));
  }

  private void showPicker() {
    Calendar cal = Calendar.getInstance();
    if (chosenMillis > 0) {
      cal.setTimeInMillis(chosenMillis);
    }
    DatePickerDialog datePicker =
        new DatePickerDialog(
            context,
            (view, year, month, day) -> {
              Calendar next = (Calendar) cal.clone();
              next.set(Calendar.YEAR, year);
              next.set(Calendar.MONTH, month);
              next.set(Calendar.DAY_OF_MONTH, day);
              TimePickerDialog timePicker =
                  new TimePickerDialog(
                      context,
                      (tView, hour, minute) -> {
                        next.set(Calendar.HOUR_OF_DAY, hour);
                        next.set(Calendar.MINUTE, minute);
                        next.set(Calendar.SECOND, 0);
                        next.set(Calendar.MILLISECOND, 0);
                        chosenMillis = next.getTimeInMillis();
                        refreshSummary();
                      },
                      cal.get(Calendar.HOUR_OF_DAY),
                      cal.get(Calendar.MINUTE),
                      false);
              DialogUi.guardModal(timePicker);
              timePicker.show();
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH));
    DialogUi.guardModal(datePicker);
    datePicker.show();
  }
}