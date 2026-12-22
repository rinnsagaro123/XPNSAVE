package com.example.xpnsave.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

public final class CalculatorStatePrefs {

  private static final String PREFS = "calculator_state_prefs";
  private static final String KEY_DISPLAY = "display";
  private static final String KEY_EXPRESSION = "expression";
  private static final String KEY_STORED_OPERAND = "stored_operand";
  private static final String KEY_PENDING_OP = "pending_op";
  private static final String KEY_FRESH_ENTRY = "fresh_entry";
  private static final String KEY_MEMORY = "memory";

  private CalculatorStatePrefs() {}

  private static SharedPreferences prefs(Context context) {
    return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  public static void save(Context context, SimpleCalculator.State state) {
    if (state == null) {
      return;
    }
    SharedPreferences.Editor editor = prefs(context).edit();
    editor.putString(KEY_DISPLAY, state.display != null ? state.display : "0");
    editor.putString(KEY_EXPRESSION, state.expressionLine != null ? state.expressionLine : "");
    if (state.storedOperand != null) {
      editor.putString(KEY_STORED_OPERAND, String.valueOf(state.storedOperand));
    } else {
      editor.remove(KEY_STORED_OPERAND);
    }
    if (state.pendingOp != null) {
      editor.putString(KEY_PENDING_OP, String.valueOf(state.pendingOp));
    } else {
      editor.remove(KEY_PENDING_OP);
    }
    editor.putBoolean(KEY_FRESH_ENTRY, state.freshEntry);
    if (state.memory != null) {
      editor.putString(KEY_MEMORY, String.valueOf(state.memory));
    } else {
      editor.remove(KEY_MEMORY);
    }
    editor.apply();
  }

  @Nullable
  public static SimpleCalculator.State load(Context context) {
    SharedPreferences p = prefs(context);
    if (!p.contains(KEY_DISPLAY)) {
      return null;
    }
    SimpleCalculator.State state = new SimpleCalculator.State();
    state.display = p.getString(KEY_DISPLAY, "0");
    state.expressionLine = p.getString(KEY_EXPRESSION, "");
    if (p.contains(KEY_STORED_OPERAND)) {
      state.storedOperand = parseDouble(p.getString(KEY_STORED_OPERAND, null));
    }
    if (p.contains(KEY_PENDING_OP)) {
      String op = p.getString(KEY_PENDING_OP, "");
      if (op != null && !op.isEmpty()) {
        state.pendingOp = op.charAt(0);
      }
    }
    state.freshEntry = p.getBoolean(KEY_FRESH_ENTRY, true);
    if (p.contains(KEY_MEMORY)) {
      state.memory = parseDouble(p.getString(KEY_MEMORY, null));
    }
    return state;
  }

  @Nullable
  private static Double parseDouble(@Nullable String raw) {
    if (raw == null || raw.isEmpty()) {
      return null;
    }
    try {
      return Double.parseDouble(raw);
    } catch (NumberFormatException e) {
      return null;
    }
  }
}