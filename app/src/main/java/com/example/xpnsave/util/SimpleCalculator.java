package com.example.xpnsave.util;

/**
 * In-app calculator (standard layout): + − × ÷, %, sqrt, square, 1/x, memory.
 */
public final class SimpleCalculator {

  public static final class State {
    public String display;
    public String expressionLine;
    public Double storedOperand;
    public Character pendingOp;
    public boolean freshEntry;
    public Double memory;
  }

  private String display = "0";
  private String expressionLine = "";
  private Double storedOperand;
  private Character pendingOp;
  private boolean freshEntry = true;
  private Double memory;

  public String getDisplay() {
    return display;
  }

  /** Running history until Clear (C); includes the number currently being typed. */
  public String getExpressionLine() {
    if (!freshEntry) {
      if (pendingOp != null || expressionLine.endsWith("=")) {
        return expressionLine + " " + display;
      }
    }
    return expressionLine;
  }

  public boolean hasMemory() {
    return memory != null && Math.abs(memory) > 1e-12;
  }

  public State captureState() {
    State state = new State();
    state.display = display;
    state.expressionLine = expressionLine;
    state.storedOperand = storedOperand;
    state.pendingOp = pendingOp;
    state.freshEntry = freshEntry;
    state.memory = memory;
    return state;
  }

  public void restoreState(State state) {
    if (state == null) {
      return;
    }
    display = state.display != null && !state.display.isEmpty() ? state.display : "0";
    expressionLine = state.expressionLine != null ? state.expressionLine : "";
    storedOperand = state.storedOperand;
    pendingOp = state.pendingOp;
    freshEntry = state.freshEntry;
    memory = state.memory;
  }

  public void clear() {
    display = "0";
    expressionLine = "";
    storedOperand = null;
    pendingOp = null;
    freshEntry = true;
  }

  public void clearEntry() {
    display = "0";
    freshEntry = true;
  }

  public void appendDigit(char d) {
    if (freshEntry) {
      display = d == '.' ? "0." : String.valueOf(d);
      freshEntry = false;
      return;
    }
    if (d == '.' && display.contains(".")) {
      return;
    }
    if (display.equals("0") && d != '.') {
      display = String.valueOf(d);
    } else {
      display = display + d;
    }
  }

  public void backspace() {
    if (freshEntry) {
      return;
    }
    if (display.length() <= 1 || (display.length() == 2 && display.startsWith("-"))) {
      display = "0";
      freshEntry = true;
    } else {
      display = display.substring(0, display.length() - 1);
    }
  }

  public void negate() {
    double v = parseDisplay();
    if (v == 0) {
      return;
    }
    display = formatResult(-v);
    freshEntry = true;
  }

  public void percent() {
    double v = parseDisplay();
    display = formatResult(v / 100.0);
    freshEntry = true;
  }

  public void reciprocal() {
    double v = parseDisplay();
    if (Math.abs(v) < 1e-12) {
      display = "0";
    } else {
      display = formatResult(1.0 / v);
    }
    freshEntry = true;
  }

  public void square() {
    double v = parseDisplay();
    display = formatResult(v * v);
    freshEntry = true;
  }

  public void sqrt() {
    double v = parseDisplay();
    if (v < 0) {
      display = "0";
    } else {
      display = formatResult(Math.sqrt(v));
    }
    freshEntry = true;
  }

  public void memoryClear() {
    memory = null;
  }

  public void memoryStore() {
    memory = parseDisplay();
  }

  public void memoryRecall() {
    if (memory == null) {
      return;
    }
    display = formatResult(memory);
    freshEntry = true;
  }

  public void memoryAdd() {
    double v = parseDisplay();
    memory = (memory == null ? 0 : memory) + v;
  }

  public void memorySubtract() {
    double v = parseDisplay();
    memory = (memory == null ? 0 : memory) - v;
  }

  public void setOperator(char op) {
    double current = parseDisplay();
    if (storedOperand != null && pendingOp != null && !freshEntry) {
      storedOperand = apply(storedOperand, current, pendingOp);
    } else if (storedOperand == null) {
      storedOperand = current;
    } else if (freshEntry && pendingOp == null) {
      storedOperand = current;
    }

    if (expressionLine.isEmpty()) {
      expressionLine = formatResult(current);
    } else if (expressionLine.endsWith("=") || !freshEntry) {
      expressionLine = expressionLine + " " + formatResult(current);
    } else if (pendingOp != null) {
      String trailing = " " + opSymbol(pendingOp);
      if (expressionLine.endsWith(trailing)) {
        expressionLine = expressionLine.substring(0, expressionLine.length() - trailing.length());
      }
    }
    expressionLine = expressionLine + " " + opSymbol(op);

    pendingOp = op;
    display = "0";
    freshEntry = true;
  }

  public void equals() {
    if (storedOperand == null || pendingOp == null) {
      return;
    }
    double current = parseDisplay();
    expressionLine = expressionLine + " " + formatResult(current) + " =";
    double result = apply(storedOperand, current, pendingOp);
    display = formatResult(result);
    storedOperand = null;
    pendingOp = null;
    freshEntry = true;
  }

  private double parseDisplay() {
    try {
      return Double.parseDouble(display);
    } catch (NumberFormatException e) {
      return 0;
    }
  }

  private static double apply(double a, double b, char op) {
    if (op == '+') {
      return a + b;
    }
    if (op == '−' || op == '-') {
      return a - b;
    }
    if (op == '×' || op == '*') {
      return a * b;
    }
    if (op == '÷' || op == '/') {
      return b == 0 ? 0 : a / b;
    }
    return b;
  }

  private static String opSymbol(char op) {
    if (op == '−' || op == '-') {
      return "−";
    }
    if (op == '×' || op == '*') {
      return "×";
    }
    if (op == '÷' || op == '/') {
      return "÷";
    }
    return String.valueOf(op);
  }

  static String formatResult(double value) {
    if (Double.isNaN(value) || Double.isInfinite(value)) {
      return "0";
    }
    if (Math.abs(value - Math.rint(value)) < 1e-9) {
      return String.valueOf((long) Math.rint(value));
    }
    String s = String.valueOf(value);
    if (s.length() > 14) {
      return String.format(java.util.Locale.US, "%.8g", value);
    }
    return s;
  }
}