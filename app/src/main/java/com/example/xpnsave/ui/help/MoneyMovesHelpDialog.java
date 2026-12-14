package com.example.xpnsave.ui.help;

import android.content.Context;

import com.example.xpnsave.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class MoneyMovesHelpDialog {

  private MoneyMovesHelpDialog() {}

  public static void show(Context context) {
    new MaterialAlertDialogBuilder(context)
        .setTitle(R.string.money_moves_title)
        .setMessage(R.string.money_moves_body)
        .setPositiveButton(android.R.string.ok, null)
        .show();
  }
}