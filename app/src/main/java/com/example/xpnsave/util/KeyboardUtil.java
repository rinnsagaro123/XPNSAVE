package com.example.xpnsave.util;

import android.content.Context;
import android.view.MotionEvent;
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
   * Paid via: tap field or ▾ opens list; tap again (field or ▾) while open closes it. No keyboard.
   */
  public static void dismissKeyboardWhenUsingDropdown(
      MaterialAutoCompleteTextView dropdown, View... clearFocusFrom) {
    if (dropdown == null) {
      return;
    }
    DropdownToggle toggle = new DropdownToggle(dropdown, clearFocusFrom);

    dropdown.setOnTouchListener(
        (v, event) -> {
          if (event.getAction() != MotionEvent.ACTION_UP) {
            return false;
          }
          toggle.onFieldTap();
          return true;
        });

    bindEndIconToggle(dropdown, toggle::onEndIconTap);

    dropdown.setOnFocusChangeListener(
        (v, hasFocus) -> {
          if (hasFocus) {
            clearFocusExcept(dropdown, clearFocusFrom);
            hideSoftKeyboard(v);
          }
        });
  }

  /**
   * Spent for: tap field → keyboard; ▾ open/close list; tap field while list is open → close list.
   */
  public static void setupEditableExposedDropdown(
      MaterialAutoCompleteTextView dropdown, View... clearFocusFrom) {
    if (dropdown == null) {
      return;
    }
    dropdown.setThreshold(0);
    dropdown.setShowSoftInputOnFocus(true);

    DropdownToggle toggle = new DropdownToggle(dropdown, clearFocusFrom);

    dropdown.setOnTouchListener(
        (v, event) -> {
          if (event.getAction() != MotionEvent.ACTION_UP) {
            return false;
          }
          if (toggle.isListOpen()) {
            toggle.closeList();
            return true;
          }
          clearFocusExcept(dropdown, clearFocusFrom);
          return false;
        });

    bindEndIconToggle(dropdown, toggle::onEndIconTap);
  }

  private static void bindEndIconToggle(MaterialAutoCompleteTextView dropdown, Runnable onEndIconTap) {
    TextInputLayout textInputLayout = findTextInputLayout(dropdown);
    if (textInputLayout != null) {
      textInputLayout.setEndIconOnClickListener(v -> onEndIconTap.run());
    }
  }

  private static void clearFocusExcept(View keepFocus, View... others) {
    for (View field : others) {
      if (field != null) {
        field.clearFocus();
      }
    }
  }

  private static TextInputLayout findTextInputLayout(MaterialAutoCompleteTextView dropdown) {
    for (ViewParent parent = dropdown.getParent(); parent != null; parent = parent.getParent()) {
      if (parent instanceof TextInputLayout) {
        return (TextInputLayout) parent;
      }
    }
    return null;
  }

  /**
   * Tracks list open state: Material may dismiss the popup before our ▾ click runs, so
   * {@link MaterialAutoCompleteTextView#isPopupShowing()} alone is not enough to toggle off.
   */
  private static final class DropdownToggle {
    private final MaterialAutoCompleteTextView dropdown;
    private final View[] clearFocusFrom;
    private boolean listOpen;

    DropdownToggle(MaterialAutoCompleteTextView dropdown, View[] clearFocusFrom) {
      this.dropdown = dropdown;
      this.clearFocusFrom = clearFocusFrom;
      dropdown.setOnDismissListener(() -> listOpen = false);
    }

    boolean isListOpen() {
      return listOpen || dropdown.isPopupShowing();
    }

    void onFieldTap() {
      if (isListOpen()) {
        closeList();
      } else {
        openList();
      }
    }

    void onEndIconTap() {
      // Post so any Material dismiss on the same icon tap finishes first.
      dropdown.post(
          () -> {
            if (isListOpen()) {
              closeList();
            } else {
              openList();
            }
          });
    }

    void closeList() {
      listOpen = false;
      dropdown.dismissDropDown();
    }

    void openList() {
      clearFocusExcept(dropdown, clearFocusFrom);
      hideSoftKeyboard(dropdown);
      dropdown.requestFocus();
      DropdownUi.limitDropDownHeight(
          dropdown,
          () -> {
            dropdown.showDropDown();
            listOpen = true;
          });
    }
  }
}