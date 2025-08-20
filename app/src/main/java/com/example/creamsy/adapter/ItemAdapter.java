package com.example.creamsy.adapter;

import android.content.Context;
import android.net.Uri;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import com.example.creamsy.R;
import com.example.creamsy.model.Item;

import java.util.List;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ViewHolder> {

    private static final String TAG = "ItemAdapter";
    private final List<Item> items;
    private final Runnable onUpdateTotal;

    public ItemAdapter(List<Item> items, Runnable onUpdateTotal) {
        this.items = items;
        this.onUpdateTotal = onUpdateTotal;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_row, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Item item = items.get(position);

        // Set text ke TextView
        holder.textName.setText(item.getName());
        holder.textPrice.setText("Rp " + (int) item.getPrice());
        holder.textStock.setText("Stok: " + item.getStock());
        holder.textQuantity.setText(String.valueOf(item.getQuantity()));

        // Load gambar dengan Glide
        loadImage(holder.itemView.getContext(), holder.imageProduct, item.getImageUri());

        holder.btnPlus.setOnClickListener(v -> {
            if (item.getQuantity() < item.getStock()) {
                item.setQuantity(item.getQuantity() + 1);
                holder.textQuantity.setText(String.valueOf(item.getQuantity()));
                onUpdateTotal.run();
            } else {
                Toast.makeText(v.getContext(), "Stok tidak cukup!", Toast.LENGTH_SHORT).show();
            }
        });

        holder.btnMinus.setOnClickListener(v -> {
            int qty = item.getQuantity();
            if (qty > 0) {
                item.setQuantity(qty - 1);
                holder.textQuantity.setText(String.valueOf(item.getQuantity()));
                onUpdateTotal.run();
            }
        });
    }

    private void loadImage(Context context, ImageView imageView, String imageUriStr) {
        if (imageUriStr != null && !imageUriStr.isEmpty()) {
            try {
                Uri uri = Uri.parse(imageUriStr);
                RequestOptions options = new RequestOptions()
                        .placeholder(R.drawable.ic_menu_gallery)
                        .error(R.drawable.ic_menu_gallery)
                        .diskCacheStrategy(DiskCacheStrategy.ALL);

                Glide.with(context)
                        .load(uri)
                        .apply(options)
                        .into(imageView);
            } catch (Exception e) {
                Log.e(TAG, "Error saat memuat gambar: " + e.getMessage());
                imageView.setImageResource(R.drawable.ic_menu_gallery);
            }
        } else {
            imageView.setImageResource(R.drawable.ic_menu_gallery);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageProduct;
        TextView textName, textPrice, textQuantity, textStock;
        ImageButton btnPlus, btnMinus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imageProduct = itemView.findViewById(R.id.imageProduct);
            textName = itemView.findViewById(R.id.textName);
            textPrice = itemView.findViewById(R.id.textPrice);
            textStock = itemView.findViewById(R.id.textStock);
            textQuantity = itemView.findViewById(R.id.textQuantity);
            btnPlus = itemView.findViewById(R.id.btnPlus);
            btnMinus = itemView.findViewById(R.id.btnMinus);
        }
    }
}