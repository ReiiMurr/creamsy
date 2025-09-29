package com.example.creamsy.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.creamsy.R;
import com.example.creamsy.model.TransactionItem;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class TransactionDetailItemAdapter extends RecyclerView.Adapter<TransactionDetailItemAdapter.VH> {
    private final List<TransactionItem> items;

    public TransactionDetailItemAdapter(List<TransactionItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction_detail_row, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        TransactionItem it = items.get(position);
        String name = it.getProductName() != null ? it.getProductName() : (it.getProductId() != null ? it.getProductId() : "Produk");
        h.tvName.setText(name);
        h.tvQuantity.setText("x" + it.getQuantity());
        h.tvPrice.setText("Rp " + toRupiahInt(it.getPriceAtTime()));
        h.tvSubtotal.setText("Rp " + toRupiahInt(it.getTotalPrice()));
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvQuantity, tvPrice, tvSubtotal;
        VH(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvName);
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvSubtotal = itemView.findViewById(R.id.tvSubtotal);
        }
    }

    private String toRupiahInt(double value) {
        NumberFormat nf = NumberFormat.getInstance(new Locale("in", "ID"));
        nf.setMaximumFractionDigits(0);
        nf.setMinimumFractionDigits(0);
        return nf.format(Math.round(value));
    }
}
