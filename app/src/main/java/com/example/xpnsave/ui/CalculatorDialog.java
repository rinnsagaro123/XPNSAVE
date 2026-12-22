package com.example.xpnsave.ui;

import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.example.xpnsave.R;
import com.example.xpnsave.util.CalculatorStatePrefs;
import com.example.xpnsave.util.DialogUi;
import com.example.xpnsave.util.SimpleCalculator;

public final class CalculatorDialog {

  private CalculatorDialog() {}

  public static void show(@NonNull Context context) {
    View view = LayoutInflater.from(context).inflate(R.layout.dialog_calculator, null);
    TextView expression = view.findViewById(R.id.calculatorExpression);
    TextView display = view.findViewById(R.id.calculatorDisplay);
    Context appContext = context.getApplicationContext();
    SimpleCalculator calc = new SimpleCalculator();
    SimpleCalculator.State saved = CalculatorStatePrefs.load(appContext);
    if (saved != null) {
      calc.restoreState(saved);
    }
    Runnable refresh =
        () -> {
          String expr = calc.getExpressionLine();
          if (expr == null || expr.isEmpty()) {
            expression.setVisibility(View.GONE);
            expression.setText("");
          } else {
            expression.setVisibility(View.VISIBLE);
            expression.setText(expr);
          }
          display.setText(calc.getDisplay());
          CalculatorStatePrefs.save(appContext, calc.captureState());
        };

    View.OnClickListener digit =
        v -> {
          String tag = (String) v.getTag();
          if (tag != null && !tag.isEmpty()) {
            calc.appendDigit(tag.charAt(0));
            refresh.run();
          }
        };
    int[] digitIds = {
      R.id.calcKey0, R.id.calcKey1, R.id.calcKey2, R.id.calcKey3, R.id.calcKey4,
      R.id.calcKey5, R.id.calcKey6, R.id.calcKey7, R.id.calcKey8, R.id.calcKey9,
      R.id.calcKeyDot
    };
    for (int id : digitIds) {
      View key = view.findViewById(id);
      if (key != null) {
        key.setOnClickListener(digit);
      }
    }

    view.findViewById(R.id.calcKeyClear).setOnClickListener(v -> {
      calc.clear();
      refresh.run();
    });
    view.findViewById(R.id.calcKeyClearEntry).setOnClickListener(v -> {
      calc.clearEntry();
      refresh.run();
    });
    view.findViewById(R.id.calcKeyBack).setOnClickListener(v -> {
      calc.backspace();
      refresh.run();
    });
    view.findViewById(R.id.calcKeyPercent).setOnClickListener(v -> {
      calc.percent();
      refresh.run();
    });
    view.findViewById(R.id.calcKeyNegate).setOnClickListener(v -> {
      calc.negate();
      refresh.run();
    });
    view.findViewById(R.id.calcKeyReciprocal).setOnClickListener(v -> {
      calc.reciprocal();
      refresh.run();
    });
    view.findViewById(R.id.calcKeySquare).setOnClickListener(v -> {
      calc.square();
      refresh.run();
    });
    view.findViewById(R.id.calcKeySqrt).setOnClickListener(v -> {
      calc.sqrt();
      refresh.run();
    });

    AlertDialog dialog =
        new AlertDialog.Builder(context, R.style.ThemeOverlay_Xpnsave_Calculator)
            .setView(view)
            .create();

    bindOp(view, R.id.calcKeyAdd, '+', calc, refresh);
    bindOp(view, R.id.calcKeySub, '−', calc, refresh);
    bindOp(view, R.id.calcKeyMul, '×', calc, refresh);
    bindOp(view, R.id.calcKeyDiv, '÷', calc, refresh);
    view.findViewById(R.id.calcKeyEq).setOnClickListener(v -> {
      calc.equals();
      refresh.run();
    });
    view.findViewById(R.id.calculatorClose).setOnClickListener(v -> dialog.dismiss());
    dialog.setOnDismissListener(
        d -> CalculatorStatePrefs.save(appContext, calc.captureState()));

    Window window = dialog.getWindow();
    if (window != null) {
      float density = context.getResources().getDisplayMetrics().density;
      int screenW = context.getResources().getDisplayMetrics().widthPixels;
      int sideMargin = (int) (28f * density);
      int maxWidth = (int) (360f * density);
      int width = Math.min(maxWidth, screenW - sideMargin * 2);
      window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
      window.setGravity(Gravity.CENTER);
      window.setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
    }

    DialogUi.guardModal(dialog);
    dialog.show();
    refresh.run();
  }

  private static void bindOp(
      View root, int id, char op, SimpleCalculator calc, Runnable refresh) {
    View key = root.findViewById(id);
    if (key != null) {
      key.setOnClickListener(
          v -> {
            calc.setOperator(op);
            refresh.run();
          });
    }
  }
}