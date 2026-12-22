package com.example.xpnsave;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.example.xpnsave.util.AppLockHelper;
import com.example.xpnsave.util.AppLockPrefs;
import com.example.xpnsave.util.SystemBars;
import androidx.fragment.app.Fragment;

import com.example.xpnsave.onboarding.OnboardingActivity;
import com.example.xpnsave.onboarding.OnboardingPrefs;
import com.example.xpnsave.ui.expenses.LedgerSection;
import com.example.xpnsave.ui.ExpensesFragment;
import com.example.xpnsave.ui.HomeFragment;
import com.example.xpnsave.ui.CalculatorDialog;
import com.example.xpnsave.ui.CreditFragment;
import com.example.xpnsave.ui.ProfileFragment;
import com.example.xpnsave.ui.SpendPlanFragment;
import com.example.xpnsave.ui.WalletFragment;
import com.example.xpnsave.util.DraggableFabHelper;
import com.example.xpnsave.util.SystemBars;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class MainActivity extends AppCompatActivity {

  private static final String KEY_SELECTED_NAV = "selected_nav";
  private int selectedNavId = R.id.nav_home;
  private String pendingExpensesSection;
  private View appLockOverlay;
  private FloatingActionButton globalCalculatorFab;
  private boolean appUnlocked = true;

  @Override
  protected void onCreate(Bundle savedInstanceState) {

    SplashScreen.installSplashScreen(this);

    super.onCreate(savedInstanceState);

    if (!OnboardingPrefs.isComplete(this)) {
      startActivity(new Intent(this, OnboardingActivity.class));
      finish();
      return;
    }

    setContentView(R.layout.activity_main);

    SystemBars.enable(this);
    SystemBars.applyMainShell(this, R.id.mainRoot, R.id.bottomNavigation);

    if (savedInstanceState != null) {
      selectedNavId = savedInstanceState.getInt(KEY_SELECTED_NAV, R.id.nav_home);
    }

    appLockOverlay = findViewById(R.id.appLockOverlay);
    View mainRoot = findViewById(R.id.mainRoot);
    globalCalculatorFab = findViewById(R.id.globalCalculatorFab);
    if (globalCalculatorFab != null && mainRoot != null) {
      DraggableFabHelper.attach(
          globalCalculatorFab, mainRoot, () -> CalculatorDialog.show(this));
      DraggableFabHelper.restorePosition(globalCalculatorFab, mainRoot);
    }
    findViewById(R.id.appLockUnlockButton).setOnClickListener(v -> promptUnlock());
    if (AppLockPrefs.isLockEnabled(this)) {
      appUnlocked = false;
      setLockOverlayVisible(true);
    } else {
      appUnlocked = true;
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
  protected void onStop() {
    super.onStop();
    if (AppLockPrefs.isLockEnabled(this)) {
      appUnlocked = false;
    }
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (AppLockPrefs.isLockEnabled(this) && !appUnlocked) {
      setLockOverlayVisible(true);
      promptUnlock();
    }
  }

  public void requireUnlockNow() {
    appUnlocked = false;
    setLockOverlayVisible(true);
    promptUnlock();
  }

  private void promptUnlock() {
    AppLockHelper.showUnlockPrompt(
        this,
        new AppLockHelper.Callback() {
          @Override
          public void onUnlocked() {
            appUnlocked = true;
            setLockOverlayVisible(false);
          }

          @Override
          public void onFailed() {
            // Keep overlay until authentication succeeds.
          }
        });
  }

  private void setLockOverlayVisible(boolean visible) {
    if (appLockOverlay != null) {
      appLockOverlay.setVisibility(visible ? View.VISIBLE : View.GONE);
    }
    if (globalCalculatorFab != null) {
      globalCalculatorFab.setVisibility(visible ? View.GONE : View.VISIBLE);
    }
  }

  @Override
  protected void onSaveInstanceState(@NonNull Bundle outState) {
    super.onSaveInstanceState(outState);
    outState.putInt(KEY_SELECTED_NAV, selectedNavId);
  }

  /** Rebuilds the visible tab after a full database replace (e.g. backup import). */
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
    } else if (fragment instanceof CreditFragment) {
      ((CreditFragment) fragment).refresh();
    } else if (fragment instanceof SpendPlanFragment) {
      ((SpendPlanFragment) fragment).refresh();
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

  public void refreshCreditIfNeeded() {
    Fragment credit = getSupportFragmentManager().findFragmentByTag("credit");
    if (credit instanceof CreditFragment) {
      ((CreditFragment) credit).refresh();
    }
  }

  public void refreshPlanIfNeeded() {
    Fragment plan = getSupportFragmentManager().findFragmentByTag("plan");
    if (plan instanceof SpendPlanFragment) {
      ((SpendPlanFragment) plan).refresh();
    }
  }

  /** Refreshes dashboard spent/received cards (log period range). */
  public void refreshHomeLedgerTotalsIfNeeded() {
    Fragment home = getSupportFragmentManager().findFragmentByTag("home");
    if (home instanceof HomeFragment) {
      ((HomeFragment) home).refreshLedgerCards();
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

  public void openExpensesSpentTab() {
    selectedNavId = R.id.nav_expenses;
    BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);
    bottomNavigation.setSelectedItemId(R.id.nav_expenses);
    Fragment existing = getSupportFragmentManager().findFragmentByTag("expenses");
    if (existing instanceof ExpensesFragment && existing.isAdded()) {
      ((ExpensesFragment) existing).showLedgerSection(LedgerSection.EXPENSE);
      return;
    }
    pendingExpensesSection = ExpensesFragment.SECTION_EXPENSE;
    showFragmentForNav(R.id.nav_expenses);
  }

  public void openExpensesIncomeTab() {
    selectedNavId = R.id.nav_expenses;
    BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);
    bottomNavigation.setSelectedItemId(R.id.nav_expenses);
    Fragment existing = getSupportFragmentManager().findFragmentByTag("expenses");
    if (existing instanceof ExpensesFragment && existing.isAdded()) {
      ((ExpensesFragment) existing).showLedgerSection(LedgerSection.INCOME);
      return;
    }
    pendingExpensesSection = ExpensesFragment.SECTION_INCOME;
    showFragmentForNav(R.id.nav_expenses);
  }

  public void openProfileTab() {
    selectedNavId = R.id.nav_profile;
    BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);
    bottomNavigation.setSelectedItemId(R.id.nav_profile);
    showFragmentForNav(R.id.nav_profile);
  }

  public void openCreditTab() {
    selectedNavId = R.id.nav_credit;
    BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);
    bottomNavigation.setSelectedItemId(R.id.nav_credit);
    showFragmentForNav(R.id.nav_credit);
  }

  private void showFragmentForNav(int itemId) {
    Fragment fragment;
    String tag;
    if (itemId == R.id.nav_expenses) {
      ExpensesFragment expensesFragment = new ExpensesFragment();
      if (pendingExpensesSection != null) {
        Bundle args = new Bundle();
        args.putString(ExpensesFragment.ARG_OPEN_SECTION, pendingExpensesSection);
        expensesFragment.setArguments(args);
        pendingExpensesSection = null;
      }
      fragment = expensesFragment;
      tag = "expenses";
    } else if (itemId == R.id.nav_wallet) {
      fragment = new WalletFragment();
      tag = "wallet";
    } else if (itemId == R.id.nav_credit) {
      fragment = new CreditFragment();
      tag = "credit";
    } else if (itemId == R.id.nav_plan) {
      fragment = new SpendPlanFragment();
      tag = "plan";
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
