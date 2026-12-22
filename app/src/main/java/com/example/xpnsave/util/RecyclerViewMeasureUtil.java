package com.example.xpnsave.util;



import android.view.View;

import android.view.ViewGroup;



import androidx.recyclerview.widget.LinearLayoutManager;

import androidx.recyclerview.widget.RecyclerView;



/** Lets a {@link RecyclerView} inside a {@link android.widget.ScrollView} show all rows. */

public final class RecyclerViewMeasureUtil {



  private RecyclerViewMeasureUtil() {}



  public static void configureForNestedScroll(RecyclerView recyclerView) {

    recyclerView.setNestedScrollingEnabled(false);

    recyclerView.setHasFixedSize(false);

    recyclerView.setClipToPadding(false);

    RecyclerView.LayoutManager lm = recyclerView.getLayoutManager();

    if (lm instanceof LinearLayoutManager) {

      ((LinearLayoutManager) lm).setInitialPrefetchItemCount(0);

    }

  }



  @SuppressWarnings("unchecked")

  public static void expandToFitChildren(RecyclerView recyclerView) {

    RecyclerView.Adapter<RecyclerView.ViewHolder> adapter =

        (RecyclerView.Adapter<RecyclerView.ViewHolder>) recyclerView.getAdapter();

    if (adapter == null || adapter.getItemCount() == 0) {

      ViewGroup.LayoutParams params = recyclerView.getLayoutParams();

      params.height = ViewGroup.LayoutParams.WRAP_CONTENT;

      recyclerView.setLayoutParams(params);

      return;

    }

    int width = recyclerView.getWidth();

    if (width <= 0) {

      recyclerView.post(() -> expandToFitChildren(recyclerView));

      return;

    }

    int widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY);

    int height = recyclerView.getPaddingTop() + recyclerView.getPaddingBottom();

    for (int i = 0; i < adapter.getItemCount(); i++) {

      int type = adapter.getItemViewType(i);

      RecyclerView.ViewHolder holder = adapter.createViewHolder(recyclerView, type);
      RecyclerView.LayoutParams itemLp =
          new RecyclerView.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      holder.itemView.setLayoutParams(itemLp);
      adapter.onBindViewHolder(holder, i);
      holder.itemView.measure(
          widthSpec, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));

      height += itemHeightWithMargins(holder.itemView);

    }

    ViewGroup.LayoutParams params = recyclerView.getLayoutParams();

    params.height = height;

    recyclerView.setLayoutParams(params);

    recyclerView.requestLayout();

  }



  private static int itemHeightWithMargins(View itemView) {

    int h = itemView.getMeasuredHeight();

    ViewGroup.LayoutParams lp = itemView.getLayoutParams();

    if (lp instanceof ViewGroup.MarginLayoutParams) {

      ViewGroup.MarginLayoutParams margin = (ViewGroup.MarginLayoutParams) lp;

      h += margin.topMargin + margin.bottomMargin;

    }

    return h;

  }

}
