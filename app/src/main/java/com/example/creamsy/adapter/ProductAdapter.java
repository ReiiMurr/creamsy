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

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import com.example.creamsy.R;
import com.example.creamsy.model.Item;

import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {

    private static final String TAG = "ProductAdapter";
    private final List<Item> products;
    private final OnProductActionListener listener;

    public interface OnProductActionListener {
        void onEdit(Item product, int position);
        void onDelete(Item product, int position);
    }

    public ProductAdapter(List<Item> products, OnProductActionListener listener) {
        this.products = products;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.product_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Item product = products.get(position);

        Log.d(TAG, "=== BINDING PRODUCT ===");
        Log.d(TAG, "Position: " + position);
        Log.d(TAG, "Product name: " + product.getName());
        Log.d(TAG, "Product price: " + product.getPrice());
        Log.d(TAG, "Product stock: " + product.getStock());
        Log.d(TAG, "Product imageUri: " + product.getImageUri());

        // Set text ke TextView
        holder.textProductName.setText(product.getName());
        holder.textProductPrice.setText("Rp " + (int) product.getPrice());
        holder.textProductStock.setText("Stok: " + product.getStock());

        // Debug log for image URI
        Log.d(TAG, "Loading image for product: " + product.getName() + ", URI: " + product.getImageUri());

        // Load gambar dengan Glide
        loadImage(holder.itemView.getContext(), holder.imageProduct, product.getImageUri());

        // Set onClickListener
        holder.btnEdit.setOnClickListener(v -> {
            Log.d(TAG, "Tombol edit diklik untuk produk: " + product.getName() + " di posisi: " + position);
            listener.onEdit(product, position);
        });

        holder.btnDelete.setOnClickListener(v -> {
            Log.d(TAG, "Tombol hapus diklik untuk produk: " + product.getName() + " di posisi: " + position);
            listener.onDelete(product, position);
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
        Log.d(TAG, "getItemCount called - products size: " + products.size());
        return products.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageProduct;
        TextView textProductName, textProductPrice, textProductStock;
        ImageButton btnEdit, btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imageProduct = itemView.findViewById(R.id.imageProduct);
            textProductName = itemView.findViewById(R.id.textProductName);
            textProductPrice = itemView.findViewById(R.id.textProductPrice);
            textProductStock = itemView.findViewById(R.id.textProductStock);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}