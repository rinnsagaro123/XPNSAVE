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
}