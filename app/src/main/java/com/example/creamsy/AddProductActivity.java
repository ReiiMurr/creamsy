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

public class AddProductActivity extends AppCompatActivity {

    private static final String TAG = "AddProductActivity";
    private static final int PICK_IMAGE_REQUEST = 1;

    private EditText editName, editPrice, editStock;
    private Button btnSave, btnSelectImage;
    private ImageView imageProductPreview;
    private Uri imageUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_product);

        editName = findViewById(R.id.editName);
        editPrice = findViewById(R.id.editPrice);
        editStock = findViewById(R.id.editStock);
        btnSave = findViewById(R.id.btnSave);
        btnSelectImage = findViewById(R.id.btnSelectImage);
        imageProductPreview = findViewById(R.id.imageProductPreview);

        btnSelectImage.setOnClickListener(v -> openGallery());
        btnSave.setOnClickListener(v -> saveProduct());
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
            String imageUriStr = (imageUri != null) ? imageUri.toString() : "";

            Log.d(TAG, "Menyimpan produk baru: " + name + ", harga: " + price +
                    ", stok: " + stock + ", gambar: " + imageUriStr);

            // Kirim data kembali ke ProductManagementActivity
            Intent resultIntent = new Intent();
            resultIntent.putExtra("name", name);
            resultIntent.putExtra("price", price);
            resultIntent.putExtra("stock", stock);
            resultIntent.putExtra("imageUri", imageUriStr);
            setResult(RESULT_OK, resultIntent);
            finish();
        } catch (NumberFormatException e) {
            Log.e(TAG, "Format angka tidak valid: " + e.getMessage());
            Toast.makeText(this, "Harga/stok harus angka!", Toast.LENGTH_SHORT).show();
        }
    }
}