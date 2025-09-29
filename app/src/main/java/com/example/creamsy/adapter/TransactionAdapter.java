package com.example.creamsy.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import com.google.android.material.button.MaterialButton;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.creamsy.R;
import com.example.creamsy.model.Transaction;
import com.example.creamsy.service.SupabaseServiceJava;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    private List<Transaction> transactions;
    private OnTransactionClickListener listener;
    private OnTransactionDeleteListener deleteListener;
    private SupabaseServiceJava supabaseService;

    public interface OnTransactionClickListener {
        void onTransactionClick(Transaction transaction);
    }

    public interface OnTransactionDeleteListener {
        void onDeleteClick(Transaction transaction, int position);
    }

    public TransactionAdapter(List<Transaction> transactions,
                              OnTransactionClickListener listener,
                              OnTransactionDeleteListener deleteListener) {
        this.transactions = transactions;
        this.listener = listener;
        this.deleteListener = deleteListener;
        this.supabaseService = SupabaseServiceJava.getInstance();
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.transaction_row, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        Transaction t = transactions.get(position);
        
        // Set tanggal
        String dateStr;
        if (t.getDate() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());
            dateStr = sdf.format(t.getDate());
        } else if (t.getCreatedAt() != null) {
            dateStr = t.getCreatedAt();
        } else {
            dateStr = "-";
        }
        holder.textDate.setText(dateStr);
        holder.textTotal.setText("Rp " + (int) t.getTotal());

        // Load product details from Supabase if transaction has ID
        if (t.getId() != null && !t.getId().trim().isEmpty()) {
            holder.textDetails.setText("Memuat produk...");
            supabaseService.getTransactionItemsForTransaction(t.getId())
                .thenAccept(items -> {
                    // Build product details string
                    StringBuilder details = new StringBuilder();
                    for (int i = 0; i < items.size(); i++) {
                        if (i > 0) details.append(", ");
                        String productName = items.get(i).getProductName();
                        if (productName == null || productName.trim().isEmpty()) {
                            productName = "Produk";
                        }
                        details.append(productName).append(" x").append(items.get(i).getQuantity());
                    }
                    
                    // Update UI on main thread
                    holder.itemView.post(() -> {
                        if (holder.getAdapterPosition() == position) {
                            holder.textDetails.setText(details.toString());
                        }
                    });
                })
                .exceptionally(throwable -> {
                    holder.itemView.post(() -> {
                        if (holder.getAdapterPosition() == position) {
                            holder.textDetails.setText("Gagal memuat produk");
                        }
                    });
                    return null;
                });
        } else {
            // Fallback for local transactions
            String details = t.getDetails() != null ? t.getDetails() : "Tidak ada detail produk";
            holder.textDetails.setText(details);
        }

        // Set onClickListener untuk seluruh item (null-safe)
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onTransactionClick(t);
        });

        // Set onClickListener untuk tombol hapus (null-safe)
        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) deleteListener.onDeleteClick(t, position);
        });
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textDetails, textTotal, textDate;
        MaterialButton btnDelete;

        public ViewHolder(View itemView) {
            super(itemView);
            textDetails = itemView.findViewById(R.id.textDetails);
            textTotal = itemView.findViewById(R.id.textTotal);
            textDate = itemView.findViewById(R.id.textDate);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}