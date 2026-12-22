package com.example.xpnsave.ui.plan;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.XpnsaveApp;
import com.example.xpnsave.data.ExpenseRepository;
import com.example.xpnsave.data.PlanCategoryFolder;
import com.example.xpnsave.data.PlanCategoryFundSummary;
import com.example.xpnsave.ui.home.DashboardPeriodHelper;
import com.example.xpnsave.util.MoneyFormat;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public final class PlanCategoryFolderDialog implements PlanCategoryFundRowAdapter.Listener {

  private PlanCategoryFolderDialog() {}

  public static void show(
      @NonNull Context context, long folderId, @Nullable Runnable onChanged) {
    ExpenseRepository repository =
        ((XpnsaveApp) context.getApplicationContext()).getRepository();
    PlanCategoryFolder folder = repository.getPlanCategoryFolder(folderId);
    if (folder == null) {
      return;
    }

    View view =
        LayoutInflater.from(context).inflate(R.layout.dialog_plan_category_folder, null, false);
    view.setLayoutParams(
        new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
    TextView title = view.findViewById(R.id.planCategoryFolderDialogTitle);
    TextView total = view.findViewById(R.id.planCategoryFolderDialogTotal);
    TextView empty = view.findViewById(R.id.planCategoryFolderDialogEmpty);
    RecyclerView list = view.findViewById(R.id.planCategoryFolderDialogList);
    MaterialButton addCategory = view.findViewById(R.id.planCategoryFolderDialogAddCategory);

    PlanCategoryFundRowAdapter adapter = new PlanCategoryFundRowAdapter();
    list.setLayoutManager(new LinearLayoutManager(context));
    list.setAdapter(adapter);

    Runnable refresh =
        () -> {
          PlanCategoryFolder f = repository.getPlanCategoryFolder(folderId);
          if (f == null) {
            return;
          }
          DashboardPeriodHelper.Range range = PlanCategoryPeriodHelper.range(context);
          title.setText(f.title);
          double folderTotal =
              repository.getCompiledTotalForFolder(
                  folderId, range.startInclusive, range.endExclusive);
          total.setText(MoneyFormat.format(folderTotal));
          List<PlanCategoryFundSummary> rows =
              repository.getPlanCategoryFundSummariesForFolder(
                  folderId, range.startInclusive, range.endExclusive);
          adapter.setItems(rows);
          boolean isEmpty = rows.isEmpty();
          empty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
          list.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
          if (onChanged != null) {
            onChanged.run();
          }
        };

    PlanCategoryFolderDialog host = new PlanCategoryFolderDialog();
    host.context = context;
    host.folderId = folderId;
    host.adapter = adapter;
    host.onRefresh = refresh;
    adapter.setListener(host);

    addCategory.setOnClickListener(
        v -> PlanCategoryFundFormDialog.showAdd(context, folderId, refresh));

    BottomSheetDialog sheet = new BottomSheetDialog(context);
    sheet.setContentView(view);
    view.findViewById(R.id.planCategoryFolderDialogClose).setOnClickListener(v -> sheet.dismiss());
    sheet.setOnShowListener(
        d -> {
          FrameLayout bottomSheet =
              sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
          if (bottomSheet != null) {
            bottomSheet.setBackgroundColor(ContextCompat.getColor(context, R.color.white));
            BottomSheetBehavior.from(bottomSheet).setState(BottomSheetBehavior.STATE_EXPANDED);
          }
          refresh.run();
        });
    sheet.show();
  }

  private Context context;
  private long folderId;
  private PlanCategoryFundRowAdapter adapter;
  private Runnable onRefresh;

  @Override
  public void onOpen(PlanCategoryFundSummary row) {
    if (row.fund != null) {
      PlanCategoryFundDetailDialog.show(
          context,
          row.fund.id,
          () -> {
            if (onRefresh != null) {
              onRefresh.run();
            }
          });
    }
  }

  @Override
  public void onEdit(PlanCategoryFundSummary row) {
    if (row.fund != null) {
      PlanCategoryFundFormDialog.showRemove(
          context,
          row.fund.id,
          () -> {
            if (onRefresh != null) {
              onRefresh.run();
            }
          });
    }
  }
}