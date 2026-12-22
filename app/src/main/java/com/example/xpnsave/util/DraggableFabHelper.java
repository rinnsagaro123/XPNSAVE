package com.example.xpnsave.util;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import androidx.annotation.NonNull;

/**
 * Drag a floating view inside its parent (AssistiveTouch-style). Short tap without drag runs
 * {@code onTap}.
 */
public final class DraggableFabHelper {

  private DraggableFabHelper() {}

  public static void attach(@NonNull View fab, @NonNull View dragBounds, @NonNull Runnable onTap) {
    final int touchSlop = ViewConfiguration.get(fab.getContext()).getScaledTouchSlop();
    final float[] lastRaw = {0f, 0f};
    final float[] downRaw = {0f, 0f};
    final boolean[] dragged = {false};

    fab.setOnTouchListener(
        (v, event) -> {
          switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
              dragged[0] = false;
              lastRaw[0] = event.getRawX();
              lastRaw[1] = event.getRawY();
              downRaw[0] = lastRaw[0];
              downRaw[1] = lastRaw[1];
              return true;
            case MotionEvent.ACTION_MOVE:
              float dx = event.getRawX() - lastRaw[0];
              float dy = event.getRawY() - lastRaw[1];
              if (!dragged[0]) {
                float distX = event.getRawX() - downRaw[0];
                float distY = event.getRawY() - downRaw[1];
                if (distX * distX + distY * distY > touchSlop * touchSlop) {
                  dragged[0] = true;
                  v.getParent().requestDisallowInterceptTouchEvent(true);
                }
              }
              if (dragged[0]) {
                float newX = clamp(v.getX() + dx, 0, maxX(v, dragBounds));
                float newY = clamp(v.getY() + dy, 0, maxY(v, dragBounds));
                v.setX(newX);
                v.setY(newY);
              }
              lastRaw[0] = event.getRawX();
              lastRaw[1] = event.getRawY();
              return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
              if (dragged[0]) {
                CalculatorFabPrefs.savePosition(v.getContext(), v.getX(), v.getY());
                return true;
              }
              onTap.run();
              return true;
            default:
              return false;
          }
        });
  }

  public static void restorePosition(@NonNull View fab, @NonNull View bounds) {
    bounds
        .getViewTreeObserver()
        .addOnGlobalLayoutListener(
            new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
              @Override
              public void onGlobalLayout() {
                bounds.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                float savedX = CalculatorFabPrefs.getX(fab.getContext());
                float savedY = CalculatorFabPrefs.getY(fab.getContext());
                if (savedX >= 0 && savedY >= 0) {
                  fab.setX(clamp(savedX, 0, maxX(fab, bounds)));
                  fab.setY(clamp(savedY, 0, maxY(fab, bounds)));
                } else {
                  placeDefaultBesideDashboard(fab, bounds);
                }
              }
            });
  }

  /** Right side, vertically ~Dashboard title row (between top and center). */
  private static void placeDefaultBesideDashboard(View fab, View bounds) {
    float density = fab.getResources().getDisplayMetrics().density;
    float marginEnd = 16f * density;
    float x = bounds.getWidth() - fab.getWidth() - marginEnd;
    // ~Home screen title area: below status inset, not flush to top.
    float y = 72f * density;
    float maxYBound = maxY(fab, bounds);
    if (maxYBound > 0) {
      y = Math.min(y, maxYBound * 0.2f);
    }
    y = clamp(y, 40f * density, maxYBound);
    x = clamp(x, marginEnd, maxX(fab, bounds));
    fab.setX(x);
    fab.setY(y);
  }

  private static float maxX(View child, View parent) {
    return Math.max(0, parent.getWidth() - child.getWidth());
  }

  private static float maxY(View child, View parent) {
    return Math.max(0, parent.getHeight() - child.getHeight());
  }

  private static float clamp(float value, float min, float max) {
    return Math.max(min, Math.min(max, value));
  }
}