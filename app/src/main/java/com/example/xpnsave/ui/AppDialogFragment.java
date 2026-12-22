package com.example.xpnsave.ui;

import android.app.Dialog;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.example.xpnsave.util.DialogUi;

/** Dialog fragments that must not close when the user taps outside the sheet. */
public abstract class AppDialogFragment extends DialogFragment {

  @Override
  public void onStart() {
    super.onStart();
    Dialog dialog = getDialog();
    DialogUi.guardModal(dialog);
  }
}