package com.example.xpnsave.onboarding;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;

import java.util.ArrayList;
import java.util.List;

public class OnboardingRowAdapter extends RecyclerView.Adapter<OnboardingRowAdapter.Holder> {

  public static class Row {
    public final String title;
    public final String subtitle;
    public final Runnable onDelete;

    public Row(String title, String subtitle, Runnable onDelete) {
      this.title = title;
      this.subtitle = subtitle;
      this.onDelete = onDelete;
    }
  }

  private final List<Row> items = new ArrayList<>();

  public void setItems(List<Row> items) {
    this.items.clear();
    if (items != null) {
      this.items.addAll(items);
    }
    notifyDataSetChanged();
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    View view =
        LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_onboarding_row, parent, false);
    return new Holder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    Row row = items.get(position);
    holder.title.setText(row.title);
    if (TextUtils.isEmpty(row.subtitle)) {
      holder.subtitle.setVisibility(View.GONE);
    } else {
      holder.subtitle.setVisibility(View.VISIBLE);
      holder.subtitle.setText(row.subtitle);
    }
    holder.delete.setOnClickListener(v -> {
      if (row.onDelete != null) {
        row.onDelete.run();
      }
    });
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  static class Holder extends RecyclerView.ViewHolder {
    final TextView title;
    final TextView subtitle;
    final ImageButton delete;

    Holder(@NonNull View itemView) {
      super(itemView);
      title = itemView.findViewById(R.id.onboardingRowTitle);
      subtitle = itemView.findViewById(R.id.onboardingRowSubtitle);
      delete = itemView.findViewById(R.id.onboardingRowDelete);
    }
  }
}
