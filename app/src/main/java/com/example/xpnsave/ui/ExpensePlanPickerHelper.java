package com.example.xpnsave.ui;

import android.content.Context;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.fragment.app.Fragment;

import com.example.xpnsave.R;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.SpendPlanGroup;
import com.example.xpnsave.data.SpendPlanItem;
import com.example.xpnsave.util.MoneyFormat;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/** Optional spend plan link on expense dialogs — opens a readable bottom sheet list. */
public final class ExpensePlanPickerHelper {

  public static final long NONE_ID = -1L;

  public static final class Entry {
    public final long itemId;
    public final @Nullable String groupTitle;
    public final String itemTitle;
    public final @Nullable String leftLabel;

    Entry(long itemId, @Nullable String groupTitle, String itemTitle, @Nullable String leftLabel) {
      this.itemId = itemId;
      this.groupTitle = groupTitle;
      this.itemTitle = itemTitle;
      this.leftLabel = leftLabel;
    }

    boolean isNone() {
      return itemId == NONE_ID;
    }
  }

  public interface OnPlanSelectedListener {
    void onPlanSelected(long planItemId);
  }

  private long selectedId = NONE_ID;
  private TextInputEditText summaryField;
  private TextInputLayout layout;
  private Fragment host;
  @Nullable private OnPlanSelectedListener selectionListener;

  public static ExpensePlanPickerHelper attach(
      Fragment host,
      ExpenseRepository repository,
      TextInputEditText summaryField,
      TextInputLayout layout,
      long preselectPlanItemId,
      @Nullable OnPlanSelectedListener listener) {
    ExpensePlanPickerHelper helper = new ExpensePlanPickerHelper();
    helper.host = host;
    helper.summaryField = summaryField;
    helper.layout = layout;
    helper.selectionListener = listener;
    helper.selectedId = preselectPlanItemId > 0 ? preselectPlanItemId : NONE_ID;

    layout.setEndIconMode(TextInputLayout.END_ICON_CUSTOM);
    layout.setEndIconDrawable(
        AppCompatResources.getDrawable(host.requireContext(), R.drawable.ic_expense_plan_dropdown));
    layout.setEndIconContentDescription(R.string.expense_plan_pick_title);
    Runnable openPicker = () -> helper.openPicker(repository);
    summaryField.setFocusable(false);
    summaryField.setClickable(true);
    summaryField.setCursorVisible(false);
    summaryField.setOnClickListener(v -> openPicker.run());
    layout.setEndIconOnClickListener(v -> openPicker.run());

    helper.updateSummary(host.requireContext(), repository);
    return helper;
  }

  public long getSelectedPlanItemId() {
    return selectedId;
  }

  private void openPicker(ExpenseRepository repository) {
    if (host == null) {
      return;
    }
    ExpensePlanPickerBottomSheet.show(
        host,
        selectedId,
        planItemId -> {
          selectedId = planItemId;
          updateSummary(host.requireContext(), repository);
          if (selectionListener != null) {
            selectionListener.onPlanSelected(planItemId);
          }
        });
  }

  private void updateSummary(Context context, ExpenseRepository repository) {
    if (summaryField == null) {
      return;
    }
    if (selectedId <= 0) {
      summaryField.setText(R.string.expense_plan_none);
      if (layout != null) {
        layout.setHelperText(context.getString(R.string.expense_link_plan_hint));
      }
      return;
    }
    SpendPlanItem item = repository.getSpendPlanItem(selectedId);
    if (item == null) {
      summaryField.setText(R.string.expense_plan_none);
      selectedId = NONE_ID;
      return;
    }
    SpendPlanGroup group = repository.getSpendPlanGroup(item.groupId);
    String groupTitle = group != null ? group.title : "—";
    String left =
        item.hasPlannedAmount()
            ? context.getString(
                R.string.expense_plan_item_left, MoneyFormat.format(item.remainingAmount()))
            : null;
    summaryField.setText(item.title);
    if (layout != null) {
      if (left != null) {
        layout.setHelperText(context.getString(R.string.expense_plan_summary_helper, groupTitle, left));
      } else {
        layout.setHelperText(groupTitle);
      }
    }
  }

  public static List<Entry> buildEntries(
      Context context, ExpenseRepository repository, long ensureIncludesItemId) {
    List<Entry> entries = new ArrayList<>();
    entries.add(new Entry(NONE_ID, null, context.getString(R.string.expense_plan_none), null));

    for (SpendPlanGroup group : repository.getSpendPlanGroups()) {
      for (SpendPlanItem item : repository.getSpendPlanItemsForGroup(group.id)) {
        entries.add(entryFor(context, group.title, item));
      }
    }

    if (ensureIncludesItemId > 0) {
      boolean found = false;
      for (Entry e : entries) {
        if (e.itemId == ensureIncludesItemId) {
          found = true;
          break;
        }
      }
      if (!found) {
        SpendPlanItem linked = repository.getSpendPlanItem(ensureIncludesItemId);
        if (linked != null) {
          SpendPlanGroup group = repository.getSpendPlanGroup(linked.groupId);
          String groupTitle = group != null ? group.title : "—";
          entries.add(entryFor(context, groupTitle, linked));
        }
      }
    }
    return entries;
  }

  private static Entry entryFor(Context context, String groupTitle, SpendPlanItem item) {
    String left =
        item.hasPlannedAmount()
            ? context.getString(
                R.string.expense_plan_item_left, MoneyFormat.format(item.remainingAmount()))
            : null;
    return new Entry(item.id, groupTitle, item.title, left);
  }
}