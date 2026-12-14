package com.example.xpnsave;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;
import androidx.fragment.app.Fragment;

import com.example.xpnsave.ui.ExpensesFragment;
import com.example.xpnsave.ui.HomeFragment;
import com.example.xpnsave.ui.ProfileFragment;
import com.example.xpnsave.ui.WalletFragment;
import com.example.xpnsave.util.SystemBars;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

  private static final String KEY_SELECTED_NAV = "selected_nav";
  private int selectedNavId = R.id.nav_home;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    SplashScreen.installSplashScreen(this);
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_main);

    SystemBars.enable(this);
    SystemBars.applyMainShell(this, R.id.mainRoot, R.id.bottomNavigation);

    if (savedInstanceState != null) {
      selectedNavId = savedInstanceState.getInt(KEY_SELECTED_NAV, R.id.nav_home);
    }

    BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);
    bottomNavigation.setOnItemSelectedListener(
        item -> {
          selectedNavId = item.getItemId();
          showFragmentForNav(item.getItemId());
          return true;
        });

    if (getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) == null) {
      showFragmentForNav(selectedNavId);
    }
    bottomNavigation.setSelectedItemId(selectedNavId);
  }

  @Override
  protected void onSaveInstanceState(@NonNull Bundle outState) {
    super.onSaveInstanceState(outState);
    outState.putInt(KEY_SELECTED_NAV, selectedNavId);
  }

  public void reloadCurrentTab() {
    showFragmentForNav(selectedNavId);
  }

  public void refreshCurrentTab() {
    Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
    if (fragment instanceof HomeFragment) {
      ((HomeFragment) fragment).refresh();
    } else if (fragment instanceof ExpensesFragment) {
      ((ExpensesFragment) fragment).refresh();
    } else if (fragment instanceof WalletFragment) {
      ((WalletFragment) fragment).refresh();
    } else if (fragment instanceof ProfileFragment) {
      ((ProfileFragment) fragment).refresh();
    }
    refreshHomeIfNeeded();
  }

  public void refreshHomeIfNeeded() {
    Fragment home = getSupportFragmentManager().findFragmentByTag("home");
    if (home instanceof HomeFragment) {
      ((HomeFragment) home).refresh();
    }
  }

  public void openWalletTab() {
    selectedNavId = R.id.nav_wallet;
    BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);
    bottomNavigation.setSelectedItemId(R.id.nav_wallet);
    showFragmentForNav(R.id.nav_wallet);
  }

  public void openExpensesTab() {
    selectedNavId = R.id.nav_expenses;
    BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);
    bottomNavigation.setSelectedItemId(R.id.nav_expenses);
    showFragmentForNav(R.id.nav_expenses);
  }

  public void openProfileTab() {
    selectedNavId = R.id.nav_profile;
    BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);
    bottomNavigation.setSelectedItemId(R.id.nav_profile);
    showFragmentForNav(R.id.nav_profile);
  }

  private void showFragmentForNav(int itemId) {
    Fragment fragment;
    String tag;
    if (itemId == R.id.nav_expenses) {
      fragment = new ExpensesFragment();
      tag = "expenses";
    } else if (itemId == R.id.nav_wallet) {
      fragment = new WalletFragment();
      tag = "wallet";
    } else if (itemId == R.id.nav_profile) {
      fragment = new ProfileFragment();
      tag = "profile";
    } else {
      fragment = new HomeFragment();
      tag = "home";
    }

    getSupportFragmentManager()
        .beginTransaction()
        .replace(R.id.fragmentContainer, fragment, tag)
        .commit();
  }
}