package com.example.creamsy;

import androidx.activity.OnBackPressedDispatcher;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import com.example.creamsy.adapter.ProductAdapter;
import com.example.creamsy.model.Item;
import com.example.creamsy.model.Product;
import com.example.creamsy.service.SupabaseServiceJava;

import java.util.ArrayList;
import java.util.List;

public class ProductManagementActivity extends AppCompatActivity {

    private static final String TAG = "ProductManagement";
    private static final int REQUEST_ADD_PRODUCT = 1;
    private static final int REQUEST_EDIT_PRODUCT = 2;
    public static final String EXTRA_PRODUCT = "product";
    public static final String EXTRA_POSITION = "position";

    private RecyclerView recyclerView;
    private Button btnAddProduct;
    private ProductAdapter adapter;
    private List<Item> products;
    private SupabaseServiceJava supabaseService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_management);

        // Initialize Supabase service
        supabaseService = SupabaseServiceJava.getInstance();
        
        recyclerView = findViewById(R.id.recyclerViewProducts);
        btnAddProduct = findViewById(R.id.btnAddProduct);

        // Initialize empty products list first
        products = new ArrayList<>();
        
        // Add test data to verify RecyclerView is working
        products.add(new Item("Test Product 1", 10000, 5, ""));
        products.add(new Item("Test Product 2", 15000, 10, ""));
        
        // Setup RecyclerView first
        setupRecyclerView();
        
        // Then load products from Supabase
        loadProductsFromSupabase();

        btnAddProduct.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddProductActivity.class);
            startActivityForResult(intent, REQUEST_ADD_PRODUCT);
        });

        // Setup back button handling dengan OnBackPressedDispatcher
        OnBackPressedDispatcher dispatcher = getOnBackPressedDispatcher();
        dispatcher.addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Intent resultIntent = new Intent();
                resultIntent.putParcelableArrayListExtra("updatedProducts", new ArrayList<>(products));
                setResult(RESULT_OK, resultIntent);
                finish();
            }
        });
    }

    private void setupRecyclerView() {
        Log.d(TAG, "Setting up RecyclerView");
        Log.d(TAG, "Products list size: " + (products != null ? products.size() : "null"));
        
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProductAdapter(products, new ProductAdapter.OnProductActionListener() {
            @Override
            public void onEdit(Item product, int position) {
                Log.d(TAG, "Membuka edit untuk produk: " + product.getName() + " di posisi: " + position);
                Intent intent = new Intent(ProductManagementActivity.this, EditProductActivity.class);
                intent.putExtra(EXTRA_PRODUCT, product);
                intent.putExtra(EXTRA_POSITION, position);
                // Pass product ID for Supabase update
                if (product instanceof Item && ((Item) product).getId() != null) {
                    intent.putExtra("productId", ((Item) product).getId());
                }
                startActivityForResult(intent, REQUEST_EDIT_PRODUCT);
            }

            @Override
            public void onDelete(Item product, int position) {
                Log.d(TAG, "Menghapus produk: " + product.getName() + " dari posisi: " + position);
                new AlertDialog.Builder(ProductManagementActivity.this)
                        .setTitle("Hapus Produk")
                        .setMessage("Yakin ingin menghapus produk '" + product.getName() + "'?")
                        .setPositiveButton("Ya", (d, w) -> {
                            deleteProductFromSupabase(product, position);
                        })
                        .setNegativeButton("Tidak", null)
                        .show();
            }
        });
        recyclerView.setAdapter(adapter);
    }

    private void loadProductsFromSupabase() {
        supabaseService.getAllProducts()
            .thenAccept(supabaseProducts -> {
                runOnUiThread(() -> {
                    products.clear();
                    // Convert Product to Item for compatibility
                    for (Product product : supabaseProducts) {
                        String imageUrl = product.getImageUrl() != null ? product.getImageUrl() : "";
                        Item item = new Item(product.getName(), product.getPrice(), product.getStock(), imageUrl);
                        item.setId(product.getId()); // Store Supabase ID
                        products.add(item);
                        
                        // Debug log for each product's image URL
                        Log.d(TAG, "Loaded product: " + product.getName() + ", imageUrl: " + imageUrl);
                    }
                    
                    if (adapter != null) {
                        adapter.notifyDataSetChanged();
                    }
                    
                    Log.d(TAG, "Loaded " + products.size() + " products from Supabase");
                    Log.d(TAG, "Adapter is null: " + (adapter == null));
                    if (adapter != null) {
                        Log.d(TAG, "Calling notifyDataSetChanged on adapter");
                    }
                });
            })
            .exceptionally(throwable -> {
                runOnUiThread(() -> {
                    Log.e(TAG, "Error loading products from Supabase: " + throwable.getMessage());
                    Toast.makeText(this, "Gagal memuat produk dari database", Toast.LENGTH_SHORT).show();
                    // No default products; keep list empty and prompt user to add products manually
                    products.clear();
                    
                    if (adapter != null) {
                        adapter.notifyDataSetChanged();
                    }
                });
                return null;
            });
    }

    private void deleteProductFromSupabase(Item product, int position) {
        if (product.getId() != null) {
            // First delete the image if it exists
            String imageUrl = product.getImageUri();
            if (imageUrl != null && !imageUrl.isEmpty() && imageUrl.startsWith("http")) {
                supabaseService.deleteImage(imageUrl)
                    .thenCompose(imageDeleted -> {
                        Log.d(TAG, "Image deletion result: " + imageDeleted);
                        // Then delete the product from database
                        return supabaseService.deleteProduct(product.getId());
                    })
                    .thenAccept(success -> {
                        runOnUiThread(() -> {
                            if (position >= 0 && position < products.size()) {
                                products.remove(position);
                                adapter.notifyItemRemoved(position);
                                adapter.notifyItemRangeChanged(position, products.size());
                                Toast.makeText(this, "Produk '" + product.getName() + "' dihapus dari database!", 
                                             Toast.LENGTH_SHORT).show();
                            }
                        });
                    })
                    .exceptionally(throwable -> {
                        runOnUiThread(() -> {
                            Log.e(TAG, "Error deleting product from Supabase: " + throwable.getMessage());
                            Toast.makeText(this, "Gagal menghapus dari database: " + throwable.getMessage(), 
                                         Toast.LENGTH_LONG).show();
                            
                            // Fallback to local deletion
                            if (position >= 0 && position < products.size()) {
                                products.remove(position);
                                adapter.notifyItemRemoved(position);
                                adapter.notifyItemRangeChanged(position, products.size());
                                Toast.makeText(this, "Produk '" + product.getName() + "' dihapus (lokal)", 
                                             Toast.LENGTH_SHORT).show();
                            }
                        });
                        return null;
                    });
            } else {
                // No image to delete, just delete the product
                supabaseService.deleteProduct(product.getId())
                    .thenAccept(success -> {
                        runOnUiThread(() -> {
                            if (position >= 0 && position < products.size()) {
                                products.remove(position);
                                adapter.notifyItemRemoved(position);
                                adapter.notifyItemRangeChanged(position, products.size());
                                Toast.makeText(this, "Produk '" + product.getName() + "' dihapus dari database!", 
                                             Toast.LENGTH_SHORT).show();
                            }
                        });
                    })
                    .exceptionally(throwable -> {
                        runOnUiThread(() -> {
                            Log.e(TAG, "Error deleting product from Supabase: " + throwable.getMessage());
                            Toast.makeText(this, "Gagal menghapus dari database: " + throwable.getMessage(), 
                                         Toast.LENGTH_LONG).show();
                            
                            // Fallback to local deletion
                            if (position >= 0 && position < products.size()) {
                                products.remove(position);
                                adapter.notifyItemRemoved(position);
                                adapter.notifyItemRangeChanged(position, products.size());
                                Toast.makeText(this, "Produk '" + product.getName() + "' dihapus (lokal)", 
                                             Toast.LENGTH_SHORT).show();
                            }
                        });
                        return null;
                    });
            }
        } else {
            // Local deletion for products without Supabase ID
            if (position >= 0 && position < products.size()) {
                products.remove(position);
                adapter.notifyItemRemoved(position);
                adapter.notifyItemRangeChanged(position, products.size());
                Toast.makeText(this, "Produk '" + product.getName() + "' dihapus", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Log.d(TAG, "onActivityResult dipanggil - requestCode: " + requestCode + ", resultCode: " + resultCode);

        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_ADD_PRODUCT) {
                try {
                    String name = data.getStringExtra("name");
                    double price = data.getDoubleExtra("price", 0);
                    int stock = data.getIntExtra("stock", 0);
                    String imageUri = data.getStringExtra("imageUri");
                    String productId = data.getStringExtra("productId");

                    Log.d(TAG, "Menambahkan produk baru: " + name + ", harga: " + price + ", stok: " + stock);

                    if (name != null && !name.isEmpty()) {
                        Item newItem = new Item(name, price, stock, imageUri);
                        if (productId != null) {
                            newItem.setId(productId);
                        }
                        products.add(newItem);
                        adapter.notifyItemInserted(products.size() - 1);
                        Toast.makeText(this, "Produk '" + name + "' ditambahkan!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Nama produk tidak boleh kosong", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error saat menambahkan produk: " + e.getMessage());
                    Toast.makeText(this, "Gagal menambahkan produk", Toast.LENGTH_SHORT).show();
                }

            } else if (requestCode == REQUEST_EDIT_PRODUCT) {
                try {
                    String name = data.getStringExtra("name");
                    double price = data.getDoubleExtra("price", 0);
                    int stock = data.getIntExtra("stock", 0);
                    String imageUri = data.getStringExtra("imageUri");
                    int position = data.getIntExtra(EXTRA_POSITION, -1);

                    Log.d(TAG, "Memperbarui produk: " + name + " di posisi: " + position);

                    if (position >= 0 && position < products.size()) {
                        Item updatedProduct = products.get(position);
                        updatedProduct.setName(name);
                        updatedProduct.setPrice(price);
                        updatedProduct.setStock(stock);
                        updatedProduct.setImageUri(imageUri);

                        adapter.notifyItemChanged(position);
                        Toast.makeText(this, "Produk '" + name + "' diperbarui!", Toast.LENGTH_SHORT).show();
                    } else {
                        Log.e(TAG, "Posisi tidak valid untuk update: " + position);
                        Toast.makeText(this, "Gagal memperbarui produk", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error saat memperbarui produk: " + e.getMessage());
                    Toast.makeText(this, "Gagal memperbarui produk", Toast.LENGTH_SHORT).show();
                }
            }
        } else {
            Log.d(TAG, "resultCode bukan RESULT_OK");
        }
    }
}