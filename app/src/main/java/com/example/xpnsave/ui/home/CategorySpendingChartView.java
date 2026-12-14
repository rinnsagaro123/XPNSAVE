package com.example.xpnsave.ui.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class CategorySpendingChartView extends View {

  public static class Slice {
    public final int color;
    public final float amount;

    public Slice(int color, float amount) {
      this.color = color;
      this.amount = amount;
    }
  }

  private final List<Slice> slices = new ArrayList<>();
  private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint holePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF oval = new RectF();

  public CategorySpendingChartView(Context context) {
    super(context);
    init();
  }

  public CategorySpendingChartView(Context context, @Nullable AttributeSet attrs) {
    super(context, attrs);
    init();
  }

  private void init() {
    arcPaint.setStyle(Paint.Style.FILL);
    holePaint.setStyle(Paint.Style.FILL);
    holePaint.setColor(0xFFFFFFFF);
  }

  public void setSlices(List<Slice> data) {
    slices.clear();
    if (data != null) {
      slices.addAll(data);
    }
    invalidate();
  }

  @Override
  protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    float total = 0;
    for (Slice slice : slices) {
      total += slice.amount;
    }
    if (total <= 0 || slices.isEmpty()) {
      return;
    }

    float padding = 8f;
    float size = Math.min(getWidth(), getHeight()) - padding * 2;
    float left = (getWidth() - size) / 2f;
    float top = (getHeight() - size) / 2f;
    oval.set(left, top, left + size, top + size);

    float startAngle = -90f;
    for (Slice slice : slices) {
      float sweep = 360f * (slice.amount / total);
      if (sweep <= 0) {
        continue;
      }
      arcPaint.setColor(slice.color);
      canvas.drawArc(oval, startAngle, sweep, true, arcPaint);
      startAngle += sweep;
    }

    float holeRadius = size * 0.28f;
    canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, holeRadius, holePaint);
  }
}
