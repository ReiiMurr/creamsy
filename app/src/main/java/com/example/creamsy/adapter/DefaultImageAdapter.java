package com.example.creamsy.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.creamsy.R;

import java.util.List;

public class DefaultImageAdapter extends RecyclerView.Adapter<DefaultImageAdapter.ViewHolder> {

    private final Context context;
    private final List<String> imageNames;
    private final OnImageSelectedListener listener;

    public interface OnImageSelectedListener {
        void onImageSelected(String imageName);
    }

    public DefaultImageAdapter(Context context, List<String> imageNames, OnImageSelectedListener listener) {
        this.context = context;
        this.imageNames = imageNames;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_default_image, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String imageName = imageNames.get(position);
        int imageResId = context.getResources().getIdentifier(
                imageName, "drawable", context.getPackageName());

        if (imageResId != 0) {
            holder.imageView.setImageResource(imageResId);
        } else {
            holder.imageView.setImageResource(R.drawable.ic_menu_gallery);
        }

        holder.itemView.setOnClickListener(v -> listener.onImageSelected(imageName));
    }

    @Override
    public int getItemCount() {
        return imageNames.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.imageView);
        }
    }
}