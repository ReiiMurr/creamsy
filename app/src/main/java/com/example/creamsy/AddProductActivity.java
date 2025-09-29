package com.example.creamsy;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import com.example.creamsy.R;
import com.example.creamsy.model.Item;
import com.example.creamsy.model.Product;
import com.example.creamsy.service.SupabaseServiceJava;

public class AddProductActivity extends AppCompatActivity {

    private static final String TAG = "AddProductActivity";
    private static final int PICK_IMAGE_REQUEST = 1;

    private EditText editName, editPrice, editStock;
    private Button btnSave, btnSelectImage;
    private ImageView imageProductPreview;
    private Uri imageUri;
    private SupabaseServiceJava supabaseService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_product);

        // Initialize Supabase service
        supabaseService = SupabaseServiceJava.getInstance();

        editName = findViewById(R.id.editName);
        editPrice = findViewById(R.id.editPrice);
        editStock = findViewById(R.id.editStock);
        btnSave = findViewById(R.id.btnSave);
        btnSelectImage = findViewById(R.id.btnSelectImage);
        imageProductPreview = findViewById(R.id.imageProductPreview);

        btnSelectImage.setOnClickListener(v -> openGallery());
        btnSave.setOnClickListener(v -> saveProduct());
        
        // Test Supabase connection on startup
        testSupabaseConnection();
    }

    private void openGallery() {
        // Use ACTION_OPEN_DOCUMENT to obtain a persistable URI permission
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        // Grant temporary read permission to the returned URI and allow persisting it
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            imageUri = data.getData();
            Log.d(TAG, "URI gambar yang dipilih: " + imageUri);

            if (imageUri != null) {
                // Persist read permission so other Activities (and app restarts) can still access the image
                try {
                    final int takeFlags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
                    getContentResolver().takePersistableUriPermission(imageUri, takeFlags);
                } catch (Exception e) {
                    Log.w(TAG, "Gagal mengambil persistable URI permission: " + e.getMessage());
                }

                try {
                    RequestOptions options = new RequestOptions()
                            .placeholder(R.drawable.ic_menu_gallery)
                            .error(R.drawable.ic_menu_gallery)
                            .diskCacheStrategy(DiskCacheStrategy.ALL);

                    Glide.with(this)
                            .load(imageUri)
                            .apply(options)
                            .into(imageProductPreview);
                } catch (Exception e) {
                    Log.e(TAG, "Error saat menampilkan preview: " + e.getMessage());
                    imageProductPreview.setImageResource(R.drawable.ic_menu_gallery);
                    Toast.makeText(this, "Gagal menampilkan preview gambar", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private void saveProduct() {
        String name = editName.getText().toString().trim();
        String priceStr = editPrice.getText().toString().trim();
        String stockStr = editStock.getText().toString().trim();

        if (name.isEmpty() || priceStr.isEmpty() || stockStr.isEmpty()) {
            Toast.makeText(this, "Semua field harus diisi!", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double price = Double.parseDouble(priceStr);
            int stock = Integer.parseInt(stockStr);

            Log.d(TAG, "Menyimpan produk baru: " + name + ", harga: " + price + ", stok: " + stock);

            // Disable save button to prevent multiple clicks
            btnSave.setEnabled(false);
            btnSave.setText("Menyimpan...");
            
            // If there's an image, upload it first, then save the product
            if (imageUri != null) {
                Log.d(TAG, "Uploading image first: " + imageUri);
                Toast.makeText(this, "Mengupload gambar...", Toast.LENGTH_SHORT).show();
                
                supabaseService.uploadImage(this, imageUri, null)
                    .thenCompose(imageUrl -> {
                        Log.d(TAG, "Image uploaded successfully: " + imageUrl);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Gambar berhasil diupload, menyimpan produk...", Toast.LENGTH_SHORT).show();
                        });
                        // Now save product with the uploaded image URL
                        Product product = new Product(name, price, stock, imageUrl);
                        return supabaseService.insertProduct(product);
                    })
                    .thenAccept(savedProduct -> {
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Produk dan gambar berhasil disimpan!", Toast.LENGTH_SHORT).show();
                            
                            // Send result back with product data
                            Intent resultIntent = new Intent();
                            resultIntent.putExtra("name", savedProduct.getName());
                            resultIntent.putExtra("price", savedProduct.getPrice());
                            resultIntent.putExtra("stock", savedProduct.getStock());
                            resultIntent.putExtra("imageUri", savedProduct.getImageUrl());
                            resultIntent.putExtra("productId", savedProduct.getId());
                            setResult(RESULT_OK, resultIntent);
                            finish();
                        });
                    })
                    .exceptionally(throwable -> {
                        runOnUiThread(() -> {
                            Log.e(TAG, "=== ERROR DETAILS ===");
                            Log.e(TAG, "Error type: " + throwable.getClass().getSimpleName());
                            Log.e(TAG, "Error message: " + throwable.getMessage());
                            Log.e(TAG, "Error cause: " + (throwable.getCause() != null ? throwable.getCause().getMessage() : "No cause"));
                            throwable.printStackTrace();
                            
                            String errorMsg = "Gagal menyimpan produk";
                            if (throwable.getMessage() != null) {
                                if (throwable.getMessage().contains("HTTP 4")) {
                                    errorMsg = "Error koneksi ke server (HTTP 4xx). Periksa konfigurasi Supabase.";
                                } else if (throwable.getMessage().contains("HTTP 5")) {
                                    errorMsg = "Server error (HTTP 5xx). Coba lagi nanti.";
                                } else if (throwable.getMessage().contains("storage")) {
                                    errorMsg = "Gagal upload gambar: " + throwable.getMessage();
                                } else if (throwable.getMessage().contains("network") || throwable.getMessage().contains("timeout")) {
                                    errorMsg = "Koneksi internet bermasalah. Periksa koneksi Anda.";
                                } else {
                                    errorMsg = "Error: " + throwable.getMessage();
                                }
                            }
                            
                            Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                            
                            // Re-enable button
                            btnSave.setEnabled(true);
                            btnSave.setText("Simpan");
                        });
                        return null;
                    });
            } else {
                // No image, save product directly
                Log.d(TAG, "No image selected, saving product without image");
                Product product = new Product(name, price, stock, "");
                
                supabaseService.insertProduct(product)
                    .thenAccept(savedProduct -> {
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Produk berhasil disimpan ke database!", Toast.LENGTH_SHORT).show();
                            
                            // Send result back with product data
                            Intent resultIntent = new Intent();
                            resultIntent.putExtra("name", savedProduct.getName());
                            resultIntent.putExtra("price", savedProduct.getPrice());
                            resultIntent.putExtra("stock", savedProduct.getStock());
                            resultIntent.putExtra("imageUri", savedProduct.getImageUrl() != null ? savedProduct.getImageUrl() : "");
                            resultIntent.putExtra("productId", savedProduct.getId());
                            setResult(RESULT_OK, resultIntent);
                            finish();
                        });
                    })
                    .exceptionally(throwable -> {
                        runOnUiThread(() -> {
                            Log.e(TAG, "=== ERROR DETAILS (No Image) ===");
                            Log.e(TAG, "Error type: " + throwable.getClass().getSimpleName());
                            Log.e(TAG, "Error message: " + throwable.getMessage());
                            Log.e(TAG, "Error cause: " + (throwable.getCause() != null ? throwable.getCause().getMessage() : "No cause"));
                            throwable.printStackTrace();
                            
                            String errorMsg = "Gagal menyimpan produk ke database";
                            if (throwable.getMessage() != null) {
                                if (throwable.getMessage().contains("HTTP 4")) {
                                    errorMsg = "Error koneksi ke server (HTTP 4xx). Periksa konfigurasi Supabase.";
                                } else if (throwable.getMessage().contains("HTTP 5")) {
                                    errorMsg = "Server error (HTTP 5xx). Coba lagi nanti.";
                                } else if (throwable.getMessage().contains("network") || throwable.getMessage().contains("timeout")) {
                                    errorMsg = "Koneksi internet bermasalah. Periksa koneksi Anda.";
                                } else {
                                    errorMsg = "Error database: " + throwable.getMessage();
                                }
                            }
                            
                            Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                            
                            // Re-enable button
                            btnSave.setEnabled(true);
                            btnSave.setText("Simpan");
                        });
                        return null;
                    });
            }
        } catch (NumberFormatException e) {
            Log.e(TAG, "Format angka tidak valid: " + e.getMessage());
            Toast.makeText(this, "Harga/stok harus angka!", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void testSupabaseConnection() {
        Log.d(TAG, "Testing Supabase connection...");
        supabaseService.getAllProducts()
            .thenAccept(products -> {
                Log.d(TAG, "✅ Supabase connection successful! Found " + products.size() + " products");
            })
            .exceptionally(throwable -> {
                Log.e(TAG, "❌ Supabase connection failed: " + throwable.getMessage());
                Log.e(TAG, "Error type: " + throwable.getClass().getSimpleName());
                if (throwable.getCause() != null) {
                    Log.e(TAG, "Cause: " + throwable.getCause().getMessage());
                }
                throwable.printStackTrace();
                
                runOnUiThread(() -> {
                    String errorMsg = "Koneksi ke Supabase bermasalah: " + throwable.getMessage();
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                });
                return null;
            });
    }
}