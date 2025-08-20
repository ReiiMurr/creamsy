package com.example.creamsy.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.creamsy.R;
import com.example.creamsy.model.Transaction;

import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    private List<Transaction> transactions;
    private OnDeleteClickListener listener;

    public interface OnDeleteClickListener {
        void onDelete(Transaction transaction);
    }

    public TransactionAdapter(List<Transaction> transactions, OnDeleteClickListener listener) {
        this.transactions = transactions;
        this.listener = listener;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.transaction_row, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        Transaction t = transactions.get(position);
        holder.textDetails.setText(t.getDetails());
        holder.textTotal.setText("Total: Rp " + (int) t.getTotal());
        holder.btnDelete.setOnClickListener(v -> listener.onDelete(t));
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textDetails, textTotal;
        ImageButton btnDelete;

        public ViewHolder(View itemView) {
            super(itemView);
            textDetails = itemView.findViewById(R.id.textDetails);
            textTotal = itemView.findViewById(R.id.textTotal);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}