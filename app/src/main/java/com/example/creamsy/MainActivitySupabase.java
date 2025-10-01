package com.example.creamsy;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.util.TypedValue;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.creamsy.adapter.ItemAdapter;
import com.example.creamsy.adapter.CartAdapter;
import com.example.creamsy.model.Item;
import com.example.creamsy.model.Product;
import com.example.creamsy.model.Transaction;
import com.example.creamsy.model.TransactionItem;
import com.example.creamsy.service.SupabaseServiceJava;
import com.example.creamsy.util.SessionManager;
// import com.example.creamsy.util.ModelConverter; // Temporarily commented out
import com.example.creamsy.util.ThemeManager; // Added ThemeManager import
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID; // Temporarily commented out

public class MainActivitySupabase extends AppCompatActivity {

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
    private SupabaseServiceJava supabaseService;
    private SessionManager sessionManager;
    private ThemeManager themeManager; // Added ThemeManager instance
    private List<Item> cartList;
    private CartAdapter cartAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Initialize theme before calling super.onCreate()
        themeManager = ThemeManager.getInstance(this);
        themeManager.initializeTheme();
        
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Supabase service
        supabaseService = SupabaseServiceJava.getInstance();
        
        // Initialize session manager
        sessionManager = new SessionManager(this);

        // Setup Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("");
        }

        recyclerView = findViewById(R.id.recyclerView);
        recyclerCart = findViewById(R.id.recyclerCart);
        textCartCount = findViewById(R.id.textCartCount);
        textSelectedNames = findViewById(R.id.textSelectedNames);
        textCartSummary = findViewById(R.id.textCartSummary);
        fabAdd = findViewById(R.id.fabAdd);

        itemList = new ArrayList<>();
        transactionList = new ArrayList<>();
        cartList = new ArrayList<>();

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(new ItemAdapter(itemList, this::updateTotal));

        // Setup Cart Recycler
        recyclerCart.setLayoutManager(new LinearLayoutManager(this));
        cartAdapter = new CartAdapter(cartList);
        recyclerCart.setAdapter(cartAdapter);

        // Load products from Supabase
        loadProductsFromSupabase();

        // Tombol checkout
        findViewById(R.id.btnCheckout).setOnClickListener(v -> showPaymentDialog());

        // Tombol tambah produk (FAB)
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddProductActivity.class);
            startActivityForResult(intent, REQUEST_ADD_PRODUCT);
        });

        // Initialize totals and checkout summary
        updateTotal();
    }

    private void loadProductsFromSupabase() {
        supabaseService.getAllProducts()
            .thenAccept(products -> {
                runOnUiThread(() -> {
                    itemList.clear();
                    if (products != null && !products.isEmpty()) {
                        for (Product product : products) {
                            itemList.add(productToItem(product));
                        }
                        Toast.makeText(this, "Dimuat " + products.size() + " produk dari database", Toast.LENGTH_SHORT).show();
                    } else {
                        // No products in database, show empty state
                        Toast.makeText(this, "Database kosong. Tambah produk via Product Management", Toast.LENGTH_LONG).show();
                        loadDefaultProducts();
                    }
                    
                    // Ensure adapter exists before notifying
                    if (recyclerView.getAdapter() != null) {
                        recyclerView.getAdapter().notifyDataSetChanged();
                    }
                });
            })
            .exceptionally(throwable -> {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Gagal memuat produk: " + throwable.toString(), Toast.LENGTH_SHORT).show();
                    // Show empty state if Supabase fails
                    itemList.clear();
                    if (recyclerView.getAdapter() != null) {
                        recyclerView.getAdapter().notifyDataSetChanged();
                    }
                });
                return null;
            });
    }

    private void loadDefaultProducts() {
        // No default products - empty list
        // Users should add products via Product Management
        
        // Ensure adapter exists before notifying
        if (recyclerView.getAdapter() != null) {
            recyclerView.getAdapter().notifyDataSetChanged();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_theme) {
            showThemeSelectionDialog();
            return true;
        } else if (id == R.id.action_manage_products) {
            Intent intent = new Intent(this, ProductManagementActivity.class);
            intent.putParcelableArrayListExtra("products", new ArrayList<>(itemList));
            startActivityForResult(intent, REQUEST_MANAGE_PRODUCTS);
            return true;
        } else if (id == R.id.action_history) {
            Intent intent = new Intent(this, HistoryActivity.class);
            intent.putExtra("transactions", new ArrayList<>(transactionList));
            startActivity(intent);
            return true;
        } else if (id == R.id.action_logout) {
            logout();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        // Force menu text color based on current theme
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            SpannableString spanString = new SpannableString(item.getTitle().toString());
            
            // Get text color based on theme
            TypedValue typedValue = new TypedValue();
            getTheme().resolveAttribute(android.R.attr.textColorPrimary, typedValue, true);
            int textColor = ContextCompat.getColor(this, typedValue.resourceId);
            
            spanString.setSpan(new ForegroundColorSpan(textColor), 0, spanString.length(), 0);
            item.setTitle(spanString);
        }
        return super.onPrepareOptionsMenu(menu);
    }

    private void showThemeSelectionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_theme_selector, null);
        builder.setView(dialogView);

        RadioGroup radioGroup = dialogView.findViewById(R.id.radioGroupTheme);
        
        // Set current theme selection
        int currentTheme = themeManager.getCurrentTheme();
        switch (currentTheme) {
            case ThemeManager.THEME_LIGHT:
                radioGroup.check(R.id.radioLight);
                break;
            case ThemeManager.THEME_DARK:
                radioGroup.check(R.id.radioDark);
                break;
            case ThemeManager.THEME_SYSTEM:
            default:
                radioGroup.check(R.id.radioSystem);
                break;
        }

        AlertDialog dialog = builder.create();
        
        // Handle button clicks
        dialogView.findViewById(R.id.btnCancel).setOnClickListener(v -> dialog.dismiss());
        
        dialogView.findViewById(R.id.btnApply).setOnClickListener(v -> {
            int selectedId = radioGroup.getCheckedRadioButtonId();
            int newTheme = ThemeManager.THEME_SYSTEM;
            
            if (selectedId == R.id.radioLight) {
                newTheme = ThemeManager.THEME_LIGHT;
            } else if (selectedId == R.id.radioDark) {
                newTheme = ThemeManager.THEME_DARK;
            }
            
            themeManager.setTheme(newTheme);
            dialog.dismiss();
            
            // Show confirmation message
            String themeName = themeManager.getThemeName(newTheme);
            Toast.makeText(this, "Tema berhasil diubah ke: " + themeName, Toast.LENGTH_SHORT).show();
        });

        dialog.show();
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
                String productId = data.getStringExtra("productId");

                // Do NOT insert again here to avoid duplicates. Just use returned data.
                Item newItem = new Item(name, price, stock, imageUri);
                if (productId != null && !productId.isEmpty()) {
                    newItem.setId(productId);
                }
                itemList.add(newItem);
                if (recyclerView.getAdapter() != null) {
                    recyclerView.getAdapter().notifyDataSetChanged();
                }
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

        EditText editPayment = view.findViewById(R.id.editPayment);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Pembayaran")
                .setView(view)
                .setPositiveButton("Bayar", null)
                .setNegativeButton("Batal", (d, w) -> d.dismiss())
                .show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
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
                processTransaction(total, payment, change);
                dialog.dismiss();
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Jumlah pembayaran harus angka!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void processTransaction(double total, double payment, double change) {
        // Create transaction
        Transaction transaction = new Transaction();
        transaction.setTotalAmount(total);
        transaction.setPaymentAmount(payment);
        transaction.setChangeAmount(change);

        // Save transaction to Supabase
        supabaseService.insertTransaction(transaction)
            .thenAccept(savedTransaction -> {
                // Save transaction items
                List<TransactionItem> transactionItems = new ArrayList<>();
                for (Item item : itemList) {
                    if (item.getQuantity() > 0) {
                        TransactionItem transactionItem = new TransactionItem(
                            savedTransaction.getId(),
                            item.getId() != null ? item.getId() : "",
                            item.getQuantity(),
                            item.getPrice()
                        );
                        transactionItems.add(transactionItem);
                    }
                }

                // Save all transaction items
                for (TransactionItem transactionItem : transactionItems) {
                    supabaseService.insertTransactionItem(transactionItem);
                }

                runOnUiThread(() -> {
                    // Update stock locally and in Supabase
                    for (Item item : itemList) {
                        int qty = item.getQuantity();
                        if (qty > 0) {
                            int newStock = item.getStock() - qty;
                            item.setStock(newStock);
                            item.setQuantity(0);
                            
                            // Update stock in Supabase
                            if (item.getId() != null && !item.getId().isEmpty()) {
                                Product product = itemToProduct(item);
                                Log.d("MainActivity", "Updating product: " + product.getName() + " (ID: " + product.getId() + ") stock to: " + product.getStock());
                                supabaseService.updateProduct(product)
                                    .thenAccept(updatedProduct -> {
                                        Log.d("MainActivity", "Stock update successful for: " + updatedProduct.getName());
                                    })
                                    .exceptionally(throwable -> {
                                        Log.e("MainActivity", "Failed to update stock: " + throwable.getMessage());
                                        return null;
                                    });
                            } else {
                                Log.w("MainActivity", "Item " + item.getName() + " has no Supabase ID, cannot update stock remotely");
                            }
                        }
                    }

                    // Show receipt
                    showReceipt(total, payment, change);

                    // Add to local transaction list
                    transactionList.add(new Transaction(createReceiptContent(total, payment, change), total, payment, change));

                    updateTotal();
                    recyclerView.getAdapter().notifyDataSetChanged();
                    Toast.makeText(this, "Transaksi berhasil disimpan ke database!", Toast.LENGTH_SHORT).show();
                });
            })
            .exceptionally(throwable -> {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Gagal menyimpan transaksi: " + throwable.getMessage(), Toast.LENGTH_SHORT).show();
                    // Process locally as fallback
                    processTransactionLocally(total, payment, change);
                });
                return null;
            });
    }

    private void processTransactionLocally(double total, double payment, double change) {
        // Kurangi stok dan update ke Supabase
        for (Item item : itemList) {
            int qty = item.getQuantity();
            if (qty > 0) {
                int newStock = item.getStock() - qty;
                item.setStock(newStock);
                item.setQuantity(0);
                
                // Update stock in Supabase
                if (item.getId() != null && !item.getId().isEmpty()) {
                    Product product = itemToProduct(item);
                    Log.d("MainActivity", "Fallback updating product: " + product.getName() + " (ID: " + product.getId() + ") stock to: " + product.getStock());
                    supabaseService.updateProduct(product)
                        .thenAccept(updatedProduct -> {
                            Log.d("MainActivity", "Fallback stock update successful for: " + updatedProduct.getName());
                        })
                        .exceptionally(throwable -> {
                            Log.e("MainActivity", "Fallback failed to update stock: " + throwable.getMessage());
                            return null;
                        });
                } else {
                    Log.w("MainActivity", "Fallback: Item " + item.getName() + " has no Supabase ID, cannot update stock remotely");
                }
            }
        }

        // Tampilkan struk
        showReceipt(total, payment, change);

        // Simpan transaksi
        transactionList.add(new Transaction(createReceiptContent(total, payment, change), total, payment, change));

        updateTotal();
        recyclerView.getAdapter().notifyDataSetChanged();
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
        for (Item item : itemList) {
            total += item.getTotalPrice();
            if (item.getQuantity() > 0) {
                cartList.add(item);
                totalUnits += item.getQuantity();
                if (names.length() > 0) names.append(", ");
                names.append(item.getName()).append(" ").append(item.getQuantity()).append("x");
            }
        }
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
    }

    public List<Transaction> getTransactionList() {
        return transactionList;
    }

    public List<Item> getItemList() {
        return itemList;
    }

    // Conversion methods (inline to avoid import issues)
    private Product itemToProduct(Item item) {
        Product product = new Product();
        product.setId(item.getId()); // Set the ID for Supabase update
        product.setName(item.getName());
        product.setPrice(item.getPrice());
        product.setStock(item.getStock());
        product.setImageUrl(item.getImageUri());
        return product;
    }
    
    private Item productToItem(Product product) {
        Item item = new Item(
            product.getName(),
            product.getPrice(),
            product.getStock(),
            product.getImageUrl() != null ? product.getImageUrl() : ""
        );
        // Preserve Supabase ID for later updates/transaction item mapping
        if (product.getId() != null) {
            item.setId(product.getId());
        }
        return item;
    }
    
    private void logout() {
        new AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Apakah Anda yakin ingin logout?")
            .setPositiveButton("Ya", (dialog, which) -> {
                sessionManager.logoutUser();
                Toast.makeText(this, "Logout berhasil", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            })
            .setNegativeButton("Batal", null)
            .show();
    }
}
