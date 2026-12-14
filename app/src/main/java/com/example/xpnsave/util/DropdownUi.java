package com.example.xpnsave.util;

import android.content.res.Resources;

import androidx.annotation.Nullable;

import com.example.xpnsave.R;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

public final class DropdownUi {

  private DropdownUi() {}

  public static void limitDropDownHeight(MaterialAutoCompleteTextView dropdown) {
    limitDropDownHeight(dropdown, null);
  }

  /**
   * Caps popup height so items scroll inside the list. Optional {@code after} runs once height is
   * applied (e.g. {@link MaterialAutoCompleteTextView#showDropDown()}).
   */
  public static void limitDropDownHeight(
      MaterialAutoCompleteTextView dropdown, @Nullable Runnable after) {
    if (dropdown == null) {
      return;
    }
    dropdown.post(
        () -> {
          applyLimit(dropdown);
          if (after != null) {
            after.run();
          }
        });
  }

  private static void applyLimit(MaterialAutoCompleteTextView dropdown) {
    Resources res = dropdown.getResources();
    int maxFromDimen = res.getDimensionPixelSize(R.dimen.dropdown_max_height);
    float density = res.getDisplayMetrics().density;
    int screenHeight = res.getDisplayMetrics().heightPixels;
    int[] location = new int[2];
    dropdown.getLocationOnScreen(location);
    int anchorBottom = location[1] + dropdown.getHeight();
    int marginBottom = (int) (72 * density);
    int spaceBelow = screenHeight - anchorBottom - marginBottom;
    int screenFractionCap = (int) (screenHeight * 0.32f);
    int height = Math.min(maxFromDimen, Math.min(Math.max(spaceBelow, 0), screenFractionCap));
    int minUsable = (int) (120 * density);
    if (height < minUsable) {
      height = Math.min(minUsable, maxFromDimen);
    }
    dropdown.setDropDownHeight(height);
  }
}