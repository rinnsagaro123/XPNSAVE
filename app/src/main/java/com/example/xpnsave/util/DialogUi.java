package com.example.xpnsave.util;

import android.app.Dialog;

import androidx.appcompat.app.AlertDialog;

/** Keeps modals from dismissing when the scrim/outside area is tapped. */
public final class DialogUi {

  private DialogUi() {}

  public static void guardModal(Dialog dialog) {
    if (dialog == null) {
      return;
    }
    dialog.setCanceledOnTouchOutside(false);
  }

  public static AlertDialog guardModal(AlertDialog dialog) {
    guardModal((Dialog) dialog);
    return dialog;
  }

  public static void show(AlertDialog.Builder builder) {
    AlertDialog dialog = builder.create();
    guardModal(dialog);
    dialog.show();
  }
}