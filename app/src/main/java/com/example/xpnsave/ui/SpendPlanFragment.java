package com.example.xpnsave.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.example.xpnsave.R;
import com.example.xpnsave.ui.plan.PlanTabRefreshable;
import com.example.xpnsave.ui.plan.PlanTabsPagerAdapter;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

public class SpendPlanFragment extends Fragment {

  private ViewPager2 pager;
  private TextView screenTitle;
  private TextView screenSubtitle;

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.fragment_spend_plan, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    screenTitle = view.findViewById(R.id.planScreenTitle);
    screenSubtitle = view.findViewById(R.id.planScreenSubtitle);
    TabLayout tabs = view.findViewById(R.id.planTabLayout);
    pager = view.findViewById(R.id.planViewPager);
    pager.setAdapter(new PlanTabsPagerAdapter(this));
    new TabLayoutMediator(
            tabs,
            pager,
            (tab, position) ->
                tab.setText(
                    position == 0
                        ? getString(R.string.plan_tab_buckets)
                        : getString(R.string.plan_tab_category_funds)))
        .attach();
    pager.registerOnPageChangeCallback(
        new ViewPager2.OnPageChangeCallback() {
          @Override
          public void onPageSelected(int position) {
            updateHeaderForTab(position);
          }
        });
    updateHeaderForTab(pager.getCurrentItem());
  }

  private void updateHeaderForTab(int position) {
    if (screenTitle == null || screenSubtitle == null) {
      return;
    }
    if (position == 0) {
      screenTitle.setText(R.string.spend_plan_title);
      screenSubtitle.setText(R.string.spend_plan_subtitle);
    } else {
      screenTitle.setText(R.string.plan_tab_category_funds);
      screenSubtitle.setText(R.string.plan_category_funds_help);
    }
  }

  @Override
  public void onResume() {
    super.onResume();
    refresh();
  }

  public void refresh() {
    if (!isAdded()) {
      return;
    }
    for (Fragment child : getChildFragmentManager().getFragments()) {
      if (child instanceof PlanTabRefreshable) {
        ((PlanTabRefreshable) child).refresh();
      }
    }
  }
}