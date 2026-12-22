package com.example.xpnsave.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.List;

/** Full-width list so group, item, and left amount are readable. */
public class ExpensePlanPickerBottomSheet extends BottomSheetDialogFragment {

  private static final String ARG_SELECT_ID = "select_id";

  public interface Callback {
    void onPicked(long planItemId);
  }

  @Nullable private Callback callback;

  public void setCallback(@Nullable Callback callback) {
    this.callback = callback;
  }

  public static void show(
      Fragment host, long preselectPlanItemId, @NonNull Callback callback) {
    ExpensePlanPickerBottomSheet sheet = new ExpensePlanPickerBottomSheet();
    Bundle args = new Bundle();
    args.putLong(ARG_SELECT_ID, preselectPlanItemId);
    sheet.setArguments(args);
    sheet.setCallback(callback);
    sheet.show(host.getParentFragmentManager(), "expense_plan_pick");
  }

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.bottom_sheet_expense_plan_picker, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    long preselect =
        getArguments() != null ? getArguments().getLong(ARG_SELECT_ID, ExpensePlanPickerHelper.NONE_ID) : ExpensePlanPickerHelper.NONE_ID;
    ExpenseRepository repository =
        ((XpnsaveApp) requireActivity().getApplication()).getRepository();
    List<ExpensePlanPickerHelper.Entry> entries =
        ExpensePlanPickerHelper.buildEntries(requireContext(), repository, preselect);

    RecyclerView list = view.findViewById(R.id.expensePlanPickList);
    list.setLayoutManager(new LinearLayoutManager(requireContext()));
    list.setAdapter(
        new PlanPickAdapter(
            entries,
            preselect,
            itemId -> {
              if (callback != null) {
                callback.onPicked(itemId);
              }
              dismiss();
            }));
  }

  @Override
  public void onStart() {
    super.onStart();
    if (!(getDialog() instanceof BottomSheetDialog)) {
      return;
    }
    BottomSheetDialog dialog = (BottomSheetDialog) getDialog();
    View sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
    if (sheet != null) {
      BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(sheet);
      behavior.setSkipCollapsed(true);
      behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }
  }

  private static final class PlanPickAdapter extends RecyclerView.Adapter<PlanPickAdapter.Holder> {

    private final List<ExpensePlanPickerHelper.Entry> entries;
    private final long selectedId;
    private final java.util.function.LongConsumer onPick;

    PlanPickAdapter(
        List<ExpensePlanPickerHelper.Entry> entries,
        long selectedId,
        java.util.function.LongConsumer onPick) {
      this.entries = entries;
      this.selectedId = selectedId;
      this.onPick = onPick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
      View row =
          LayoutInflater.from(parent.getContext())
              .inflate(R.layout.item_expense_plan_pick, parent, false);
      return new Holder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
      ExpensePlanPickerHelper.Entry entry = entries.get(position);
      boolean selected = entry.itemId == selectedId;
      if (entry.isNone()) {
        holder.group.setVisibility(View.GONE);
        holder.left.setVisibility(View.GONE);
        holder.item.setText(R.string.expense_plan_none);
        holder.item.setTextSize(16);
      } else {
        holder.group.setVisibility(View.VISIBLE);
        holder.group.setText(entry.groupTitle);
        holder.item.setText(entry.itemTitle);
        holder.item.setTextSize(16);
        if (entry.leftLabel != null) {
          holder.left.setVisibility(View.VISIBLE);
          holder.left.setText(entry.leftLabel);
        } else {
          holder.left.setVisibility(View.GONE);
        }
      }
      holder.mark.setVisibility(selected ? View.VISIBLE : View.GONE);
      holder.itemView.setOnClickListener(v -> onPick.accept(entry.itemId));
    }

    @Override
    public int getItemCount() {
      return entries.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
      final TextView group;
      final TextView item;
      final TextView left;
      final TextView mark;

      Holder(@NonNull View itemView) {
        super(itemView);
        group = itemView.findViewById(R.id.planPickGroup);
        item = itemView.findViewById(R.id.planPickItem);
        left = itemView.findViewById(R.id.planPickLeft);
        mark = itemView.findViewById(R.id.planPickSelectedMark);
      }
    }
  }
}