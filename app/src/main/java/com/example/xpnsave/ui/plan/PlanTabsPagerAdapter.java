package com.example.xpnsave.ui.plan;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.xpnsave.ui.SpendPlanBucketsFragment;
import com.example.xpnsave.ui.PlanCategoryFundsFragment;

public class PlanTabsPagerAdapter extends FragmentStateAdapter {

  public PlanTabsPagerAdapter(@NonNull Fragment fragment) {
    super(fragment);
  }

  @NonNull
  @Override
  public Fragment createFragment(int position) {
    if (position == 0) {
      return new SpendPlanBucketsFragment();
    }
    return new PlanCategoryFundsFragment();
  }

  @Override
  public int getItemCount() {
    return 2;
  }
}