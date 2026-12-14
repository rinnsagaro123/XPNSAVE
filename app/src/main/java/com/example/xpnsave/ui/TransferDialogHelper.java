package com.example.xpnsave.ui;

import android.content.Context;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import com.example.xpnsave.R;
import com.example.xpnsave.data.PaymentSource;
import com.example.xpnsave.util.DropdownUi;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.List;

final class TransferDialogHelper {

  private TransferDialogHelper() {}

  static void bindWalletDropdowns(
      Context context,
      MaterialAutoCompleteTextView fromDropdown,
      MaterialAutoCompleteTextView toDropdown,
      List<PaymentSource> sources) {
    List<String> names = new ArrayList<>();
    for (PaymentSource s : sources) {
      names.add(s.name);
    }
    ArrayAdapter<String> adapter =
        new ArrayAdapter<>(context, android.R.layout.simple_list_item_1, names);
    fromDropdown.setAdapter(adapter);
    toDropdown.setAdapter(adapter);
    DropdownUi.limitDropDownHeight(fromDropdown);
    DropdownUi.limitDropDownHeight(toDropdown);
  }

  static long resolveSourceId(List<PaymentSource> sources, String name) {
    for (PaymentSource s : sources) {
      if (s.name.equals(name)) {
        return s.id;
      }
    }
    return -1;
  }

  static boolean validateDistinctWallets(
      Context context, long fromId, long toId, MaterialAutoCompleteTextView toDropdown) {
    if (fromId == toId) {
      Toast.makeText(context, R.string.transfer_same_wallet, Toast.LENGTH_SHORT).show();
      toDropdown.requestFocus();
      return false;
    }
    return true;
  }

  static void presetFrom(
      List<PaymentSource> sources, MaterialAutoCompleteTextView fromDropdown, long fromSourceId) {
    if (fromSourceId > 0) {
      for (PaymentSource s : sources) {
        if (s.id == fromSourceId) {
          fromDropdown.setText(s.name, false);
          return;
        }
      }
    }
    if (!sources.isEmpty()) {
      fromDropdown.setText(sources.get(0).name, false);
    }
  }

  static void presetToSecondWallet(
      List<PaymentSource> sources, MaterialAutoCompleteTextView toDropdown, long fromSourceId) {
    for (PaymentSource s : sources) {
      if (s.id != fromSourceId) {
        toDropdown.setText(s.name, false);
        return;
      }
    }
    if (sources.size() > 1) {
      toDropdown.setText(sources.get(1).name, false);
    }
  }

  static String optionalDescription(String raw) {
    return TextUtils.isEmpty(raw) ? "" : raw;
  }
}