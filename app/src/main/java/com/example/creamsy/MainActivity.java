package com.example.creamsy;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.example.creamsy.adapter.ItemAdapter;
import com.example.creamsy.model.Item;
import com.example.creamsy.model.Transaction;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_MANAGE_PRODUCTS = 1;
    private static final int REQUEST_ADD_PRODUCT = 2;

    private List<Item> itemList;
    private List<Transaction> transactionList;
    private RecyclerView recyclerView;
    private TextView totalText;
    private FloatingActionButton fabAdd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Setup Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle(""); // Kosongkan judul karena sudah ada di Toolbar

        recyclerView = findViewById(R.id.recyclerView);
        totalText = findViewById(R.id.totalText);
        fabAdd = findViewById(R.id.fabAdd);

        itemList = new ArrayList<>();
        transactionList = new ArrayList<>();

        // Data awal dengan gambar kosong
        itemList.add(new Item("Vanilla", 15000, 50, ""));
        itemList.add(new Item("Chocolate", 17000, 40, ""));
        itemList.add(new Item("Strawberry", 16000, 30, ""));

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(new ItemAdapter(itemList, this::updateTotal));

        // Tombol checkout
        findViewById(R.id.btnCheckout).setOnClickListener(v -> checkout());

        // Tombol tambah produk (FAB)
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddProductActivity.class);
            startActivityForResult(intent, REQUEST_ADD_PRODUCT);
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_edit) {
            Intent intent = new Intent(this, ProductManagementActivity.class);
            intent.putParcelableArrayListExtra("products", new ArrayList<>(itemList));
            startActivityForResult(intent, REQUEST_MANAGE_PRODUCTS);
            return true;
        } else if (id == R.id.action_history) {
            Intent intent = new Intent(this, HistoryActivity.class);
            intent.putExtra("transactions", new ArrayList<>(transactionList));
            startActivity(intent);
            return true;
        }

        return super.onOptionsItemSelected(item);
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

                itemList.add(new Item(name, price, stock, imageUri));
                recyclerView.getAdapter().notifyDataSetChanged();
                Toast.makeText(this, "Produk '" + name + "' ditambahkan!", Toast.LENGTH_SHORT).show();

            } else if (requestCode == REQUEST_MANAGE_PRODUCTS) {
                ArrayList<Item> updatedProducts = data.getParcelableArrayListExtra("updatedProducts");
                if (updatedProducts != null) {
                    itemList.clear();
                    itemList.addAll(updatedProducts);
                    recyclerView.getAdapter().notifyDataSetChanged();
                    Toast.makeText(this, "Daftar produk diperbarui!", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private void checkout() {
        double total = 0.0;
        StringBuilder receipt = new StringBuilder();

        for (Item item : itemList) {
            int qty = item.getQuantity();
            if (qty > 0) {
                if (!item.hasStock(qty)) {
                    Toast.makeText(this, "Stok " + item.getName() + " tidak cukup!", Toast.LENGTH_SHORT).show();
                    return;
                }
                receipt.append(item.getName())
                        .append(" x").append(qty)
                        .append(" = Rp ").append((int) item.getTotalPrice())
                        .append("\n");
                total += item.getTotalPrice();
            }
        }

        if (total == 0) {
            Toast.makeText(this, "Belum ada pesanan!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Kurangi stok
        for (Item item : itemList) {
            int qty = item.getQuantity();
            if (qty > 0) {
                item.setStock(item.getStock() - qty);
                item.setQuantity(0);
            }
        }

        // Simpan transaksi
        transactionList.add(new Transaction(receipt.toString(), total));

        // Tampilkan struk
        receipt.insert(0, "===== CREAMSY =====\n\n");
        receipt.append("\nTOTAL: Rp ").append((int) total);
        receipt.append("\n\nTerima kasih!");

        new AlertDialog.Builder(this)
                .setTitle("Transaksi Berhasil")
                .setMessage(receipt.toString())
                .setPositiveButton("OK", (d, w) -> {
                    updateTotal();
                    recyclerView.getAdapter().notifyDataSetChanged();
                })
                .show();
    }

    public void updateTotal() {
        double total = 0;
        for (Item item : itemList) {
            total += item.getTotalPrice();
        }
        totalText.setText("Total: Rp " + (int) total);
    }

    public List<Transaction> getTransactionList() {
        return transactionList;
    }

    public List<Item> getItemList() {
        return itemList;
    }
}