package com.example.xpnsave.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;

import com.example.xpnsave.R;
import com.example.xpnsave.util.DialogUi;
import com.google.android.material.button.MaterialButton;

public final class CategoryColorPicker {

  private static final int DEFAULT_COLOR = Color.parseColor("#6C5CE7");
  private static final int GRID_COLUMNS = 6;

  private final FragmentActivity activity;
  private final View preview;
  private final GridLayout grid;
  private int selectedColor = DEFAULT_COLOR;

  public CategoryColorPicker(@NonNull FragmentActivity activity, @NonNull View dialogRoot) {
    this.activity = activity;
    this.preview = dialogRoot.findViewById(R.id.categoryColorPreview);
    this.grid = dialogRoot.findViewById(R.id.categoryColorGrid);
    MaterialButton custom = dialogRoot.findViewById(R.id.categoryColorCustomButton);
    if (custom != null) {
      custom.setOnClickListener(v -> showCustomColorDialog());
    }
    buildSwatchGrid();
    applyPreviewColor();
  }

  public void setColorHex(@NonNull String hex) {
    try {
      selectedColor = Color.parseColor(hex);
    } catch (IllegalArgumentException e) {
      selectedColor = DEFAULT_COLOR;
    }
    refreshSelectionRing();
    applyPreviewColor();
  }

  @NonNull
  public String getColorHex() {
    return String.format("#%06X", (0xFFFFFF & selectedColor));
  }

  private void buildSwatchGrid() {
    grid.removeAllViews();
    String[] palette = activity.getResources().getStringArray(R.array.category_color_palette);
    float density = activity.getResources().getDisplayMetrics().density;
    int cell = (int) (44 * density);
    int dot = (int) (32 * density);
    int margin = (int) (4 * density);

    for (String hex : palette) {
      int color;
      try {
        color = Color.parseColor(hex);
      } catch (IllegalArgumentException e) {
        continue;
      }
      int swatchColor = color;

      FrameLayout cellLayout = new FrameLayout(activity);
      GridLayout.LayoutParams cellParams =
          new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED));
      cellParams.width = cell;
      cellParams.height = cell;
      cellParams.setMargins(margin, margin, margin, margin);
      cellLayout.setLayoutParams(cellParams);
      cellLayout.setTag(swatchColor);

      View dotView = new View(activity);
      GradientDrawable shape = new GradientDrawable();
      shape.setShape(GradientDrawable.OVAL);
      shape.setColor(swatchColor);
      dotView.setBackground(shape);
      FrameLayout.LayoutParams dotParams =
          new FrameLayout.LayoutParams(dot, dot, Gravity.CENTER);
      cellLayout.addView(dotView, dotParams);

      cellLayout.setOnClickListener(v -> selectColor(swatchColor));
      grid.addView(cellLayout);
    }
    refreshSelectionRing();
  }

  private void selectColor(int color) {
    selectedColor = color;
    refreshSelectionRing();
    applyPreviewColor();
  }

  private void refreshSelectionRing() {
    float density = activity.getResources().getDisplayMetrics().density;
    int stroke = Math.max(2, (int) (2.5f * density));
    int childCount = grid.getChildCount();
    for (int i = 0; i < childCount; i++) {
      View child = grid.getChildAt(i);
      Object tag = child.getTag();
      if (!(tag instanceof Integer)) {
        continue;
      }
      int swatchColor = (Integer) tag;
      boolean selected = colorsMatch(swatchColor, selectedColor);
      if (selected) {
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setStroke(stroke, Color.parseColor("#424242"));
        ring.setColor(Color.TRANSPARENT);
        child.setBackground(ring);
      } else {
        child.setBackground(null);
      }
    }
  }

  private static boolean colorsMatch(int a, int b) {
    return (0xFFFFFF & a) == (0xFFFFFF & b);
  }

  private void applyPreviewColor() {
    GradientDrawable shape = new GradientDrawable();
    shape.setShape(GradientDrawable.OVAL);
    shape.setColor(selectedColor);
    preview.setBackground(shape);
  }

  private void showCustomColorDialog() {
    View content =
        LayoutInflater.from(activity).inflate(R.layout.dialog_custom_color, null);
    View customPreview = content.findViewById(R.id.customColorPreview);
    SeekBar hueBar = content.findViewById(R.id.customColorHue);
    SeekBar satBar = content.findViewById(R.id.customColorSaturation);
    SeekBar valBar = content.findViewById(R.id.customColorValue);

    float[] hsv = new float[3];
    Color.colorToHSV(selectedColor, hsv);
    hueBar.setProgress((int) hsv[0]);
    satBar.setProgress((int) (hsv[1] * 100f));
    valBar.setProgress((int) (hsv[2] * 100f));

    Runnable updateCustomPreview =
        () -> {
          float[] out = new float[3];
          out[0] = hueBar.getProgress();
          out[1] = satBar.getProgress() / 100f;
          out[2] = valBar.getProgress() / 100f;
          int c = Color.HSVToColor(out);
          customPreview.setBackgroundColor(c);
        };
    updateCustomPreview.run();

    SeekBar.OnSeekBarChangeListener listener =
        new SeekBar.OnSeekBarChangeListener() {
          @Override
          public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            updateCustomPreview.run();
          }

          @Override
          public void onStartTrackingTouch(SeekBar seekBar) {}

          @Override
          public void onStopTrackingTouch(SeekBar seekBar) {}
        };
    hueBar.setOnSeekBarChangeListener(listener);
    satBar.setOnSeekBarChangeListener(listener);
    valBar.setOnSeekBarChangeListener(listener);

    DialogUi.show(
        new AlertDialog.Builder(activity)
            .setTitle(R.string.category_color_custom)
            .setView(content)
            .setPositiveButton(
                R.string.save,
                (d, w) -> {
                  float[] out = new float[3];
                  out[0] = hueBar.getProgress();
                  out[1] = satBar.getProgress() / 100f;
                  out[2] = valBar.getProgress() / 100f;
                  selectColor(Color.HSVToColor(out));
                })
            .setNegativeButton(android.R.string.cancel, null));
  }
}
