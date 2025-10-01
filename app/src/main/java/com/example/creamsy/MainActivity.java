package com.example.creamsy;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
// Tambahkan import berikut untuk EditText
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.creamsy.adapter.ItemAdapter;
import com.example.creamsy.adapter.CartAdapter;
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
    private RecyclerView recyclerCart;
    private TextView textCartCount;
    private TextView textSelectedNames;
    private TextView textCartSummary;
    private FloatingActionButton fabAdd;
    private List<Item> cartList;
    private CartAdapter cartAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Setup Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle(""); // Kosongkan judul karena sudah ada di Toolbar

        recyclerView = findViewById(R.id.recyclerView);
        recyclerCart = findViewById(R.id.recyclerCart);
        textCartCount = findViewById(R.id.textCartCount);
        textSelectedNames = findViewById(R.id.textSelectedNames);
        textCartSummary = findViewById(R.id.textCartSummary);
        fabAdd = findViewById(R.id.fabAdd);

        itemList = new ArrayList<>();
        cartList = new ArrayList<>();
        transactionList = new ArrayList<>();

        // Data awal
        itemList.add(new Item("Vanilla", 15000, 50, ""));
        itemList.add(new Item("Chocolate", 17000, 40, ""));
        itemList.add(new Item("Strawberry", 16000, 30, ""));

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(new ItemAdapter(itemList, this::updateTotal));

        // Setup Cart Recycler
        recyclerCart.setLayoutManager(new LinearLayoutManager(this));
        cartAdapter = new CartAdapter(cartList);
        recyclerCart.setAdapter(cartAdapter);

        // Tombol checkout
        findViewById(R.id.btnCheckout).setOnClickListener(v -> showPaymentDialog());

        // Tombol tambah produk (FAB)
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddProductActivity.class);
            startActivityForResult(intent, REQUEST_ADD_PRODUCT);
        });
        // Initialize totals and cart view
        updateTotal();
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

    private void showPaymentDialog() {
        double total = calculateTotal();

        if (total == 0) {
            Toast.makeText(this, "Belum ada pesanan!", Toast.LENGTH_SHORT).show();
            return;
        }

        View view = getLayoutInflater().inflate(R.layout.dialog_payment, null);
        TextView textTotal = view.findViewById(R.id.textTotal);
        textTotal.setText("Total: Rp " + (int) total);

        // Perbaikan di sini: Pastikan EditText diimpor dengan benar
        EditText editPayment = view.findViewById(R.id.editPayment);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Pembayaran")
                .setView(view)
                .setPositiveButton("Bayar", null)
                .setNegativeButton("Batal", (d, w) -> d.dismiss())
                .show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            // Perbaikan di sini: Pastikan getText() digunakan dengan benar
            String paymentStr = editPayment.getText().toString().trim();
            if (paymentStr.isEmpty()) {
                Toast.makeText(this, "Jumlah pembayaran harus diisi!", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                double payment = Double.parseDouble(paymentStr);
                if (payment < total) {
                    Toast.makeText(this, "Pembayaran tidak mencukupi!", Toast.LENGTH_SHORT).show();
                    return;
                }

                double change = payment - total;

                // Kurangi stok
                for (Item item : itemList) {
                    int qty = item.getQuantity();
                    if (qty > 0) {
                        item.setStock(item.getStock() - qty);
                        item.setQuantity(0);
                    }
                }

                // Tampilkan struk
                showReceipt(total, payment, change);

                // Simpan transaksi
                transactionList.add(new Transaction(createReceiptContent(total, payment, change), total, payment, change));

                dialog.dismiss();
                updateTotal();
                recyclerView.getAdapter().notifyDataSetChanged();
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Jumlah pembayaran harus angka!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private double calculateTotal() {
        double total = 0;
        for (Item item : itemList) {
            total += item.getTotalPrice();
        }
        return total;
    }

    private String createReceiptContent(double total, double payment, double change) {
        StringBuilder receipt = new StringBuilder();
        receipt.append("===== CREAMSY =====\n\n");

        for (Item item : itemList) {
            int qty = item.getQuantity();
            if (qty > 0) {
                receipt.append(item.getName())
                        .append(" x").append(qty)
                        .append(" = Rp ").append((int) item.getTotalPrice())
                        .append("\n");
            }
        }

        receipt.append("\nTOTAL: Rp ").append((int) total);
        receipt.append("\nDIBAYAR: Rp ").append((int) payment);
        receipt.append("\nKEMBALI: Rp ").append((int) change);
        receipt.append("\n\nTerima kasih!");

        return receipt.toString();
    }

    private void showReceipt(double total, double payment, double change) {
        String receipt = createReceiptContent(total, payment, change);

        new AlertDialog.Builder(this)
                .setTitle("Struk Transaksi")
                .setMessage(receipt)
                .setPositiveButton("OK", (d, w) -> d.dismiss())
                .show();
    }

    public void updateTotal() {
        double total = 0;
        int totalUnits = 0;
        cartList.clear();
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < itemList.size(); i++) {
            Item item = itemList.get(i);
            total += item.getTotalPrice();
            if (item.getQuantity() > 0) {
                cartList.add(item);
                totalUnits += item.getQuantity();
                if (names.length() > 0) names.append(", ");
                names.append(item.getName()).append(" ").append(item.getQuantity()).append("x");
            }
        }
        // Header total removed; total is displayed in textCartSummary
        if (textCartCount != null) {
            textCartCount.setText(totalUnits + " produk");
        }
        if (textSelectedNames != null) {
            textSelectedNames.setText(names.length() > 0 ? names.toString() : "(Belum ada pilihan)");
        }
        if (textCartSummary != null) {
            textCartSummary.setText("Total: Rp " + (int) total);
        }
        if (cartAdapter != null) {
            cartAdapter.notifyDataSetChanged();
        }
        if (recyclerCart != null) {
            recyclerCart.setVisibility(cartList.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }

    public List<Transaction> getTransactionList() {
        return transactionList;
    }

    public List<Item> getItemList() {
        return itemList;
    }
}