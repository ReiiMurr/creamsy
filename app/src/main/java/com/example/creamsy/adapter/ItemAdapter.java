package com.example.creamsy.adapter;

import android.content.Context;
import androidx.appcompat.app.AlertDialog;
import android.net.Uri;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.EditText;
import android.widget.TextView;
import com.google.android.material.textfield.TextInputEditText;
import android.widget.Button;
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

        // Add null checks for button click listeners
        if (holder.btnPlus != null) {
            holder.btnPlus.setOnClickListener(v -> {
                if (item.getQuantity() < item.getStock()) {
                    item.setQuantity(item.getQuantity() + 1);
                    holder.textQuantity.setText(String.valueOf(item.getQuantity()));
                    onUpdateTotal.run();
                } else {
                    Toast.makeText(v.getContext(), "Stok tidak cukup!", Toast.LENGTH_SHORT).show();
                }
            });
        }

        if (holder.btnMinus != null) {
            holder.btnMinus.setOnClickListener(v -> {
                int qty = item.getQuantity();
                if (qty > 0) {
                    item.setQuantity(qty - 1);
                    holder.textQuantity.setText(String.valueOf(item.getQuantity()));
                    onUpdateTotal.run();
                }
            });
        }

        // React to manual input in quantity EditText (validate 0..stock)
        if (holder.textQuantity instanceof EditText) {
            EditText qtyEdit = (EditText) holder.textQuantity;
            // Prevent multiple watchers: remove previous if stored in tag
            Object tag = qtyEdit.getTag(R.id.textQuantity);
            if (tag instanceof android.text.TextWatcher) {
                qtyEdit.removeTextChangedListener((android.text.TextWatcher) tag);
            }
            android.text.TextWatcher watcher = new android.text.TextWatcher() {
                boolean internalChange = false;
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(android.text.Editable s) {
                    if (internalChange) return;
                    int adapterPos = holder.getAdapterPosition();
                    if (adapterPos == RecyclerView.NO_POSITION) return;
                    String val = s.toString().trim();
                    int q = 0;
                    if (!val.isEmpty()) {
                        try { q = Integer.parseInt(val); } catch (NumberFormatException ignored) { q = 0; }
                    }
                    if (q < 0) q = 0;
                    if (q > item.getStock()) {
                        q = item.getStock();
                        Toast.makeText(qtyEdit.getContext(), "Stok tidak cukup!", Toast.LENGTH_SHORT).show();
                    }
                    if (q != item.getQuantity()) {
                        item.setQuantity(q);
                        onUpdateTotal.run();
                    }
                    // Normalize text if needed
                    String normalized = String.valueOf(q);
                    if (!normalized.equals(val)) {
                        internalChange = true;
                        qtyEdit.setText(normalized);
                        qtyEdit.setSelection(normalized.length());
                        internalChange = false;
                    }
                }
            };
            qtyEdit.addTextChangedListener(watcher);
            qtyEdit.setTag(R.id.textQuantity, watcher);
        }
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
        View btnPlus, btnMinus; // Changed to View for compatibility

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imageProduct = itemView.findViewById(R.id.imageProduct);
            textName = itemView.findViewById(R.id.textName);
            textPrice = itemView.findViewById(R.id.textPrice);
            textStock = itemView.findViewById(R.id.textStock);
            // Handle both TextView and TextInputEditText for quantity
            View quantityView = itemView.findViewById(R.id.textQuantity);
            if (quantityView instanceof TextInputEditText) {
                textQuantity = (TextInputEditText) quantityView;
            } else {
                textQuantity = (TextView) quantityView;
            }
            // Use View instead of MaterialButton for compatibility
            btnPlus = itemView.findViewById(R.id.btnPlus);
            btnMinus = itemView.findViewById(R.id.btnMinus);
            
            // Debug logging
            Log.d("ItemAdapter", "btnPlus found: " + (btnPlus != null));
            Log.d("ItemAdapter", "btnMinus found: " + (btnMinus != null));
        }
    }
}