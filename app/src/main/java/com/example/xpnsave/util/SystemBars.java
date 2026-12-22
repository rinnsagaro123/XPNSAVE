package com.example.xpnsave.util;

import android.view.View;
import android.view.ViewGroup;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.annotation.IdRes;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public final class SystemBars {

  private SystemBars() {}

  public static void enable(AppCompatActivity activity) {
    EdgeToEdge.enable(activity);
  }

  /**
   * Main tab shell: keep the status bar clear of content, sit the bottom nav above the gesture /
   * navigation bar.
   */
  public static void applyMainShell(AppCompatActivity activity, @IdRes int rootId, @IdRes int bottomNavId) {
    View root = activity.findViewById(rootId);
    if (root != null) {
      ViewCompat.setOnApplyWindowInsetsListener(
          root,
          (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, 0);
            return insets;
          });
      ViewCompat.requestApplyInsets(root);
    }

    View bottomNav = activity.findViewById(bottomNavId);
    if (bottomNav != null) {
      ViewCompat.setOnApplyWindowInsetsListener(
          bottomNav,
          (v, insets) -> {
            Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), nav.bottom);
            return insets;
          });
      ViewCompat.requestApplyInsets(bottomNav);
    }
  }

  /** Scrollable full-screen flows (onboarding): pad all system bars on the root. */
  public static void applyFullScreenRoot(View root) {
    ViewCompat.setOnApplyWindowInsetsListener(
        root,
        (v, insets) -> {
          Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
          v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
          return insets;
        });
    ViewCompat.requestApplyInsets(root);
  }

  /**
   * Secondary screen with toolbar: status bar inset on toolbar, sides on root, navigation inset on
   * FAB or bottom edge.
   */
  public static void applyToolbarActivity(
      View root, View toolbar, @Nullable View fabForBottomInset) {
    ViewCompat.setOnApplyWindowInsetsListener(
        root,
        (v, insets) -> {
          Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
          v.setPadding(bars.left, 0, bars.right, 0);
          return insets;
        });
    ViewCompat.requestApplyInsets(root);

    ViewCompat.setOnApplyWindowInsetsListener(
        toolbar,
        (v, insets) -> {
          Insets status = insets.getInsets(WindowInsetsCompat.Type.statusBars());
          v.setPadding(v.getPaddingLeft(), status.top, v.getPaddingRight(), v.getPaddingBottom());
          return insets;
        });
    ViewCompat.requestApplyInsets(toolbar);

    if (fabForBottomInset != null) {
      applyFabSystemBarMargins(fabForBottomInset);
    }
  }

  /** Shift FAB above the navigation bar and inset from display cutouts on the side. */
  /** Pad scrollable content above the system navigation bar (toolbar activities). */
  public static void applyNavigationBarPadding(View contentWithBottomPadding) {
    final int extraPx =
        Math.round(
            16f * contentWithBottomPadding.getResources().getDisplayMetrics().density);
    final int baseBottom = contentWithBottomPadding.getPaddingBottom();
    ViewCompat.setOnApplyWindowInsetsListener(
        contentWithBottomPadding,
        (v, insets) -> {
          Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
          v.setPadding(
              v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), baseBottom + nav.bottom + extraPx);
          return insets;
        });
    ViewCompat.requestApplyInsets(contentWithBottomPadding);
  }

  /** Mini FAB at bottom-start above bottom navigation (e.g. global calculator). */
  public static void applyFabSystemBarMarginsStart(View fab) {
    final float density = fab.getResources().getDisplayMetrics().density;
    final int startPx = Math.round(16f * density);
    final int aboveBottomNavPx = Math.round(72f * density);
    ViewCompat.setOnApplyWindowInsetsListener(
        fab,
        (v, insets) -> {
          Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
          ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
          lp.bottomMargin = aboveBottomNavPx + bars.bottom;
          lp.leftMargin = startPx + bars.left;
          v.setLayoutParams(lp);
          return insets;
        });
    ViewCompat.requestApplyInsets(fab);
  }

  public static void applyFabSystemBarMargins(View fab) {
    final int basePx =
        Math.round(20f * fab.getResources().getDisplayMetrics().density);
    ViewCompat.setOnApplyWindowInsetsListener(
        fab,
        (v, insets) -> {
          Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
          ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
          lp.bottomMargin = basePx + bars.bottom;
          lp.rightMargin = basePx + bars.right;
          v.setLayoutParams(lp);
          return insets;
        });
    ViewCompat.requestApplyInsets(fab);
  }

  /** Home speed-dial column: pad for nav bar without shifting layout width/margins on toggle. */
  public static void applyFabStackInsets(View stack) {
    final int padEnd = stack.getPaddingEnd();
    final int padBottom = stack.getPaddingBottom();
    ViewCompat.setOnApplyWindowInsetsListener(
        stack,
        (v, insets) -> {
          Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
          v.setPaddingRelative(
              v.getPaddingStart(), v.getPaddingTop(), padEnd + bars.right, padBottom + bars.bottom);
          return insets;
        });
    ViewCompat.requestApplyInsets(stack);
  }
}