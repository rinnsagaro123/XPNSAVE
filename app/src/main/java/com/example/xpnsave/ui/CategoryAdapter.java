package com.example.xpnsave.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.Category;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

  public interface Listener {
    void onOpen(Category category);

    void onEdit(Category category);

    void onDelete(Category category);
  }

  private final List<Category> items = new ArrayList<>();
  private Listener listener;

  public void setItems(List<Category> items) {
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
  public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    View view =
        LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category, parent, false);
    return new ViewHolder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
    Category category = items.get(position);
    holder.name.setText(category.name);
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  class ViewHolder extends RecyclerView.ViewHolder {
    final TextView name;

    ViewHolder(@NonNull View itemView) {
      super(itemView);
      name = itemView.findViewById(R.id.categoryName);
      itemView.setOnClickListener(
          v -> {
            if (listener != null) {
              int pos = getBindingAdapterPosition();
              if (pos != RecyclerView.NO_POSITION) {
                listener.onOpen(items.get(pos));
              }
            }
          });
      itemView.findViewById(R.id.editCategory).setOnClickListener(v -> {
        if (listener != null) {
          int pos = getBindingAdapterPosition();
          if (pos != RecyclerView.NO_POSITION) {
            listener.onEdit(items.get(pos));
          }
        }
      });
      itemView.findViewById(R.id.deleteCategory).setOnClickListener(v -> {
        if (listener != null) {
          int pos = getBindingAdapterPosition();
          if (pos != RecyclerView.NO_POSITION) {
            listener.onDelete(items.get(pos));
          }
        }
      });
    }
  }
}
