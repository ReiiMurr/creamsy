package com.example.creamsy.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.creamsy.R;
import com.example.creamsy.model.Item;

import java.util.List;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {
    private final List<Item> cartItems;

    public CartAdapter(List<Item> cartItems) {
        this.cartItems = cartItems;
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.cart_item, parent, false);
        return new CartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CartViewHolder holder, int position) {
        Item item = cartItems.get(position);
        holder.textCartName.setText(item.getName());
        holder.textCartQtyPrice.setText("x" + item.getQuantity() + " @ Rp " + (int) item.getPrice());
        holder.textCartSubtotal.setText("Rp " + (int) item.getTotalPrice());
    }

    @Override
    public int getItemCount() {
        return cartItems.size();
    }

    static class CartViewHolder extends RecyclerView.ViewHolder {
        TextView textCartName, textCartQtyPrice, textCartSubtotal;
        public CartViewHolder(@NonNull View itemView) {
            super(itemView);
            textCartName = itemView.findViewById(R.id.textCartName);
            textCartQtyPrice = itemView.findViewById(R.id.textCartQtyPrice);
            textCartSubtotal = itemView.findViewById(R.id.textCartSubtotal);
        }
    }
}
