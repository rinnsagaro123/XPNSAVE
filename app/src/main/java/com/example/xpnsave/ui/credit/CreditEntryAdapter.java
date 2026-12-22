package com.example.xpnsave.ui.credit;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.xpnsave.R;
import com.example.xpnsave.data.CreditEntry;
import com.example.xpnsave.data.CreditPaymentHelper;
import com.example.xpnsave.util.MoneyFormat;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CreditEntryAdapter extends RecyclerView.Adapter<CreditEntryAdapter.Holder> {

  public interface Listener {
    void onEdit(CreditEntry entry);

    void onDelete(CreditEntry entry);

    void onLogPayment(CreditEntry entry);
  }

  private final List<CreditEntry> items = new ArrayList<>();
  private Listener listener;

  public void setItems(List<CreditEntry> items) {
    this.items.clear();
    if (items != null) {
      this.items.addAll(items);
    }
    notifyDataSetChanged();
  }

  public void appendItems(List<CreditEntry> more) {
    if (more == null || more.isEmpty()) {
      return;
    }
    int start = items.size();
    items.addAll(more);
    notifyItemRangeInserted(start, more.size());
  }

  public int getLoadedCount() {
    return items.size();
  }

  public void setListener(Listener listener) {
    this.listener = listener;
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    View view =
        LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_credit_entry, parent, false);
    return new Holder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    CreditEntry entry = items.get(position);
    boolean fullyPaid = CreditPaymentHelper.isPaid(entry);
    double original = CreditPaymentHelper.originalAmount(entry);
    double remaining = Math.max(entry.amountOwed, 0);
    double paidAmount = CreditPaymentHelper.paidSoFar(entry);

    DateFormat dateFmt = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault());
    holder.creditor.setText(entry.creditorName);
    holder.creditor.setAlpha(fullyPaid ? 0.55f : 1f);

    holder.amounts.setText(
        holder.itemView
            .getContext()
            .getString(
                R.string.credit_row_stats,
                MoneyFormat.format(original),
                MoneyFormat.format(paidAmount),
                MoneyFormat.format(remaining)));
    holder.amounts.setAlpha(fullyPaid ? 0.55f : 1f);

    String note = entry.note != null ? entry.note.trim() : "";
    if (!TextUtils.isEmpty(note)) {
      holder.note.setVisibility(View.VISIBLE);
      holder.note.setText(note);
      holder.note.setAlpha(fullyPaid ? 0.55f : 1f);
    } else {
      holder.note.setVisibility(View.GONE);
    }

    int statusRes = fullyPaid ? R.string.credit_status_paid : R.string.credit_status_open;
    holder.entryDate.setText(
        holder.itemView
            .getContext()
            .getString(
                R.string.credit_entry_date_status,
                dateFmt.format(new Date(CreditListHelper.entryDateMillis(entry))),
                holder.itemView.getContext().getString(statusRes)));
    holder.entryDate.setAlpha(fullyPaid ? 0.55f : 1f);

    holder.pay.setVisibility(fullyPaid ? View.GONE : View.VISIBLE);
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  class Holder extends RecyclerView.ViewHolder {
    final TextView creditor;
    final TextView amounts;
    final TextView entryDate;
    final TextView note;
    final ImageButton pay;
    final ImageButton edit;
    final ImageButton delete;

    Holder(@NonNull View itemView) {
      super(itemView);
      creditor = itemView.findViewById(R.id.creditCreditorName);
      amounts = itemView.findViewById(R.id.creditAmounts);
      entryDate = itemView.findViewById(R.id.creditEntryDate);
      note = itemView.findViewById(R.id.creditNote);
      pay = itemView.findViewById(R.id.payCreditEntry);
      edit = itemView.findViewById(R.id.editCreditEntry);
      delete = itemView.findViewById(R.id.deleteCreditEntry);
      itemView.setOnClickListener(v -> dispatchEdit());
      edit.setOnClickListener(v -> dispatchEdit());
      pay.setOnClickListener(
          v -> {
            if (listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
              listener.onLogPayment(items.get(pos));
            }
          });
      delete.setOnClickListener(
          v -> {
            if (listener == null) {
              return;
            }
            int pos = getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
              listener.onDelete(items.get(pos));
            }
          });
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