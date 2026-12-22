package com.example.xpnsave.ui.help;

import android.content.Context;

import androidx.appcompat.app.AlertDialog;

import com.example.xpnsave.R;
import com.example.xpnsave.util.DialogUi;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class MoneyMovesHelpDialog {

  private MoneyMovesHelpDialog() {}

  public static void show(Context context) {
    AlertDialog dialog =
        new MaterialAlertDialogBuilder(context)
            .setTitle(R.string.money_moves_title)
            .setMessage(R.string.money_moves_body)
            .setPositiveButton(android.R.string.ok, null)
            .create();
    DialogUi.guardModal(dialog);
    dialog.show();
  }
}