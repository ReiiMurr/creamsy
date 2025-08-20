package com.example.creamsy;

import androidx.activity.OnBackPressedDispatcher;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import com.example.creamsy.adapter.ProductAdapter;
import com.example.creamsy.model.Item;

import java.util.ArrayList;
import java.util.List;

public class ProductManagementActivity extends AppCompatActivity {

    private static final int REQUEST_ADD_PRODUCT = 1;
    private static final int REQUEST_EDIT_PRODUCT = 2;
    public static final String EXTRA_PRODUCT = "product";
    public static final String EXTRA_POSITION = "position";

    private RecyclerView recyclerView;
    private Button btnAddProduct;
    private ProductAdapter adapter;
    private List<Item> products;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_management);

        recyclerView = findViewById(R.id.recyclerViewProducts);
        btnAddProduct = findViewById(R.id.btnAddProduct);

        // Ambil data produk dari MainActivity
        products = getIntent().getParcelableArrayListExtra("products");
        if (products == null) {
            products = new ArrayList<>();
            // Tambahkan data awal jika tidak ada
            products.add(new Item("Vanilla", 15000, 50, ""));
            products.add(new Item("Chocolate", 17000, 40, ""));
            products.add(new Item("Strawberry", 16000, 30, ""));
        }

        setupRecyclerView();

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
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProductAdapter(products, new ProductAdapter.OnProductActionListener() {
            @Override
            public void onEdit(Item product, int position) {
                Intent intent = new Intent(ProductManagementActivity.this, EditProductActivity.class);
                intent.putExtra(EXTRA_PRODUCT, product);
                intent.putExtra(EXTRA_POSITION, position);
                startActivityForResult(intent, REQUEST_EDIT_PRODUCT);
            }

            @Override
            public void onDelete(Item product, int position) {
                new AlertDialog.Builder(ProductManagementActivity.this)
                        .setTitle("Hapus Produk")
                        .setMessage("Yakin ingin menghapus produk '" + product.getName() + "'?")
                        .setPositiveButton("Ya", (d, w) -> {
                            products.remove(position);
                            adapter.notifyItemRemoved(position);
                            Toast.makeText(ProductManagementActivity.this,
                                    "Produk '" + product.getName() + "' dihapus",
                                    Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Tidak", null)
                        .show();
            }
        });
        recyclerView.setAdapter(adapter);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_ADD_PRODUCT) {
                String name = data.getStringExtra("name");
                double price = data.getDoubleExtra("price", 0);
                int stock = data.getIntExtra("stock", 0);
                String imageUri = data.getStringExtra("imageUri");

                products.add(new Item(name, price, stock, imageUri));
                adapter.notifyItemInserted(products.size() - 1);
                Toast.makeText(this, "Produk '" + name + "' ditambahkan!", Toast.LENGTH_SHORT).show();

            } else if (requestCode == REQUEST_EDIT_PRODUCT) {
                String name = data.getStringExtra("name");
                double price = data.getDoubleExtra("price", 0);
                int stock = data.getIntExtra("stock", 0);
                String imageUri = data.getStringExtra("imageUri");
                int position = data.getIntExtra(EXTRA_POSITION, -1);

                if (position >= 0 && position < products.size()) {
                    products.get(position).setName(name);
                    products.get(position).setPrice(price);
                    products.get(position).setStock(stock);
                    products.get(position).setImageUri(imageUri);
                    adapter.notifyItemChanged(position);
                    Toast.makeText(this, "Produk '" + name + "' diperbarui!", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }
}