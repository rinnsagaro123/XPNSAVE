package com.example.xpnsave.util;

import android.content.Context;
import android.view.View;
import android.view.ViewParent;
import android.view.inputmethod.InputMethodManager;

import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

public final class KeyboardUtil {

  private KeyboardUtil() {}

  public static void hideSoftKeyboard(View view) {
    if (view == null) {
      return;
    }
    InputMethodManager imm =
        (InputMethodManager) view.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
    if (imm != null) {
      imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }
  }

  /**
   * Hides the keyboard when opening an exposed dropdown, then opens the list explicitly.
   */
  public static void dismissKeyboardWhenUsingDropdown(
      MaterialAutoCompleteTextView dropdown, View... clearFocusFrom) {
    if (dropdown == null) {
      return;
    }
    Runnable openDropdown =
        () -> {
          for (View field : clearFocusFrom) {
            if (field != null) {
              field.clearFocus();
            }
          }
          hideSoftKeyboard(dropdown);
          dropdown.requestFocus();
          DropdownUi.limitDropDownHeight(dropdown, () -> dropdown.showDropDown());
        };

    dropdown.setOnClickListener(v -> openDropdown.run());

    TextInputLayout textInputLayout = findTextInputLayout(dropdown);
    if (textInputLayout != null) {
      textInputLayout.setEndIconOnClickListener(v -> openDropdown.run());
    }

    dropdown.setOnFocusChangeListener(
        (v, hasFocus) -> {
          if (hasFocus) {
            for (View field : clearFocusFrom) {
              if (field != null) {
                field.clearFocus();
              }
            }
            hideSoftKeyboard(v);
          }
        });
  }

  private static TextInputLayout findTextInputLayout(MaterialAutoCompleteTextView dropdown) {
    ViewParent parent = dropdown.getParent();
    if (parent instanceof View) {
      ViewParent grand = ((View) parent).getParent();
      if (grand instanceof TextInputLayout) {
        return (TextInputLayout) grand;
      }
    }
    return null;
  }
}