package com.example.xpnsave.ui.plan;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.PlanCategoryFolderSummary;
import com.example.xpnsave.util.MoneyFormat;

import java.util.ArrayList;
import java.util.List;

public class PlanCategoryFolderRowAdapter
    extends RecyclerView.Adapter<PlanCategoryFolderRowAdapter.Holder> {

  public interface Listener {
    void onOpen(PlanCategoryFolderSummary row);

    void onEdit(PlanCategoryFolderSummary row);
  }

  private final List<PlanCategoryFolderSummary> items = new ArrayList<>();
  private Listener listener;

  public void setItems(List<PlanCategoryFolderSummary> items) {
    this.items.clear();
    if (items != null) {
      this.items.addAll(items);
    }
    notifyDataSetChanged();
  }

  public void setListener(Listener listener) {
    this.listener = listener;
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    View view =
        LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_plan_category_folder, parent, false);
    return new Holder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    holder.bind(items.get(position));
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  class Holder extends RecyclerView.ViewHolder {
    final TextView title;
    final TextView stats;
    final TextView meta;

    Holder(@NonNull View itemView) {
      super(itemView);
      title = itemView.findViewById(R.id.planCategoryFolderTitle);
      stats = itemView.findViewById(R.id.planCategoryFolderStats);
      meta = itemView.findViewById(R.id.planCategoryFolderMeta);
      ImageButton edit = itemView.findViewById(R.id.planCategoryFolderEdit);
      itemView.setOnClickListener(v -> dispatchOpen());
      edit.setOnClickListener(v -> dispatchEdit());
    }

    void bind(PlanCategoryFolderSummary row) {
      if (row.folder == null) {
        return;
      }
      title.setText(row.folder.title);
      stats.setText(MoneyFormat.format(row.compiledTotal));
      meta.setText(
          itemView
              .getContext()
              .getString(R.string.plan_category_folder_row_meta, row.categoryCount));
    }

    private void dispatchOpen() {
      if (listener == null) {
        return;
      }
      int pos = getBindingAdapterPosition();
      if (pos != RecyclerView.NO_POSITION) {
        listener.onOpen(items.get(pos));
      }
    }

    private void dispatchEdit() {
      if (listener == null) {
        return;
      }
      int pos = getBindingAdapterPosition();
      if (pos != RecyclerView.NO_POSITION) {
        listener.onEdit(items.get(pos));
      }
    }
  }
}