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

public class EditProductActivity extends AppCompatActivity {

    private static final String TAG = "EditProductActivity";
    private static final int PICK_IMAGE_REQUEST = 1;

    private EditText editName, editPrice, editStock;
    private Button btnSave, btnCancel, btnSelectImage;
    private ImageView imageProductPreview;
    private Item product;
    private int position;
    private Uri imageUri;
    private SupabaseServiceJava supabaseService;
    private String productId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_product);

        // Initialize Supabase service
        supabaseService = SupabaseServiceJava.getInstance();

        editName = findViewById(R.id.editName);
        editPrice = findViewById(R.id.editPrice);
        editStock = findViewById(R.id.editStock);
        btnSave = findViewById(R.id.btnSave);
        btnCancel = findViewById(R.id.btnCancel);
        btnSelectImage = findViewById(R.id.btnSelectImage);
        imageProductPreview = findViewById(R.id.imageProductPreview);

        // Ambil data produk dari intent
        product = getIntent().getParcelableExtra(ProductManagementActivity.EXTRA_PRODUCT);
        position = getIntent().getIntExtra(ProductManagementActivity.EXTRA_POSITION, -1);
        productId = getIntent().getStringExtra("productId");

        Log.d(TAG, "Membuka halaman edit untuk produk di posisi: " + position);

        if (product != null) {
            Log.d(TAG, "Data produk diterima: " + product.getName() + ", harga: " + product.getPrice() +
                    ", stok: " + product.getStock() + ", gambar: " + product.getImageUri());

            editName.setText(product.getName());
            editPrice.setText(String.valueOf(product.getPrice()));
            editStock.setText(String.valueOf(product.getStock()));

            // Load gambar jika ada
            loadImage(product.getImageUri());
        } else {
            Log.e(TAG, "Data produk tidak diterima");
            Toast.makeText(this, "Gagal memuat data produk", Toast.LENGTH_SHORT).show();
            finish();
        }

        btnSelectImage.setOnClickListener(v -> openGallery());
        btnSave.setOnClickListener(v -> saveProduct());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void loadImage(String imageUriStr) {
        if (imageUriStr != null && !imageUriStr.isEmpty()) {
            try {
                Uri uri = Uri.parse(imageUriStr);
                Log.d(TAG, "Mencoba memuat gambar dari URI: " + uri);

                RequestOptions options = new RequestOptions()
                        .placeholder(R.drawable.ic_menu_gallery)
                        .error(R.drawable.ic_menu_gallery)
                        .diskCacheStrategy(DiskCacheStrategy.ALL);

                Glide.with(this)
                        .load(uri)
                        .apply(options)
                        .into(imageProductPreview);
            } catch (Exception e) {
                Log.e(TAG, "Error saat memuat gambar: " + e.getMessage());
                imageProductPreview.setImageResource(R.drawable.ic_menu_gallery);
                Toast.makeText(this, "Gagal memuat gambar", Toast.LENGTH_SHORT).show();
            }
        } else {
            Log.d(TAG, "Tidak ada URI gambar yang disimpan");
            imageProductPreview.setImageResource(R.drawable.ic_menu_gallery);
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            imageUri = data.getData();
            Log.d(TAG, "URI gambar yang dipilih: " + imageUri);

            if (imageUri != null) {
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

            Log.d(TAG, "Menyimpan perubahan produk: " + name + ", harga: " + price + ", stok: " + stock);

            if (productId != null) {
                // Disable save button
                btnSave.setEnabled(false);
                btnSave.setText("Menyimpan...");
                
                // Check if user selected a new image
                if (imageUri != null) {
                    Log.d(TAG, "New image selected, uploading: " + imageUri);
                    
                    // Delete old image if exists
                    String oldImageUrl = product.getImageUri();
                    if (oldImageUrl != null && !oldImageUrl.isEmpty() && oldImageUrl.startsWith("http")) {
                        supabaseService.deleteImage(oldImageUrl)
                            .thenCompose(deleted -> {
                                Log.d(TAG, "Old image deletion result: " + deleted);
                                // Upload new image
                                return supabaseService.uploadImage(this, imageUri, null);
                            })
                            .thenCompose(newImageUrl -> {
                                Log.d(TAG, "New image uploaded: " + newImageUrl);
                                // Update product with new image URL
                                Product updatedProduct = new Product(name, price, stock, newImageUrl);
                                updatedProduct.setId(productId);
                                return supabaseService.updateProduct(updatedProduct);
                            })
                            .thenAccept(savedProduct -> {
                                runOnUiThread(() -> {
                                    Toast.makeText(this, "Produk dan gambar berhasil diperbarui!", Toast.LENGTH_SHORT).show();
                                    finishWithResult(savedProduct);
                                });
                            })
                            .exceptionally(throwable -> {
                                runOnUiThread(() -> {
                                    Log.e(TAG, "Error updating product with new image: " + throwable.getMessage());
                                    Toast.makeText(this, "Gagal memperbarui: " + throwable.getMessage(), Toast.LENGTH_LONG).show();
                                    resetSaveButton();
                                });
                                return null;
                            });
                    } else {
                        // No old image to delete, just upload new one
                        supabaseService.uploadImage(this, imageUri, null)
                            .thenCompose(newImageUrl -> {
                                Log.d(TAG, "New image uploaded: " + newImageUrl);
                                Product updatedProduct = new Product(name, price, stock, newImageUrl);
                                updatedProduct.setId(productId);
                                return supabaseService.updateProduct(updatedProduct);
                            })
                            .thenAccept(savedProduct -> {
                                runOnUiThread(() -> {
                                    Toast.makeText(this, "Produk dan gambar berhasil diperbarui!", Toast.LENGTH_SHORT).show();
                                    finishWithResult(savedProduct);
                                });
                            })
                            .exceptionally(throwable -> {
                                runOnUiThread(() -> {
                                    Log.e(TAG, "Error updating product with new image: " + throwable.getMessage());
                                    Toast.makeText(this, "Gagal memperbarui: " + throwable.getMessage(), Toast.LENGTH_LONG).show();
                                    resetSaveButton();
                                });
                                return null;
                            });
                    }
                } else {
                    // No new image selected, keep existing image
                    Log.d(TAG, "No new image selected, keeping existing image");
                    Product updatedProduct = new Product(name, price, stock, product.getImageUri());
                    updatedProduct.setId(productId);
                    
                    supabaseService.updateProduct(updatedProduct)
                        .thenAccept(savedProduct -> {
                            runOnUiThread(() -> {
                                Toast.makeText(this, "Produk berhasil diperbarui di database!", Toast.LENGTH_SHORT).show();
                                finishWithResult(savedProduct);
                            });
                        })
                        .exceptionally(throwable -> {
                            runOnUiThread(() -> {
                                Log.e(TAG, "Error updating product in Supabase: " + throwable.getMessage());
                                Toast.makeText(this, "Gagal memperbarui di database: " + throwable.getMessage(), Toast.LENGTH_LONG).show();
                                resetSaveButton();
                            });
                            return null;
                        });
                }
            } else {
                // Fallback to local update (no productId)
                String imageUriStr = (imageUri != null) ? imageUri.toString() : product.getImageUri();
                Intent resultIntent = new Intent();
                resultIntent.putExtra("name", name);
                resultIntent.putExtra("price", price);
                resultIntent.putExtra("stock", stock);
                resultIntent.putExtra("imageUri", imageUriStr);
                resultIntent.putExtra(ProductManagementActivity.EXTRA_POSITION, position);
                setResult(RESULT_OK, resultIntent);
                finish();
            }
        } catch (NumberFormatException e) {
            Log.e(TAG, "Format angka tidak valid: " + e.getMessage());
            Toast.makeText(this, "Harga/stok harus angka!", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void finishWithResult(Product savedProduct) {
        Intent resultIntent = new Intent();
        resultIntent.putExtra("name", savedProduct.getName());
        resultIntent.putExtra("price", savedProduct.getPrice());
        resultIntent.putExtra("stock", savedProduct.getStock());
        resultIntent.putExtra("imageUri", savedProduct.getImageUrl() != null ? savedProduct.getImageUrl() : "");
        resultIntent.putExtra("productId", savedProduct.getId());
        resultIntent.putExtra(ProductManagementActivity.EXTRA_POSITION, position);
        setResult(RESULT_OK, resultIntent);
        finish();
    }
    
    private void resetSaveButton() {
        btnSave.setEnabled(true);
        btnSave.setText("Simpan");
    }
}