package com.example.creamsy;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import com.example.creamsy.R;
import com.example.creamsy.adapter.TransactionAdapter;
import com.example.creamsy.model.Transaction;
import com.example.creamsy.service.SupabaseServiceJava;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private static final String TAG = "HistoryActivity";
    private RecyclerView recyclerView;
    private TransactionAdapter adapter;
    private List<Transaction> transactions;
    private SupabaseServiceJava supabaseService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        // Initialize Supabase service
        supabaseService = SupabaseServiceJava.getInstance();
        
        recyclerView = findViewById(R.id.recyclerViewHistory);
        transactions = new ArrayList<>();

        // Wire Delete All button
        android.view.View btnDeleteAll = findViewById(R.id.btnDeleteAll);
        if (btnDeleteAll != null) {
            btnDeleteAll.setOnClickListener(v -> deleteAllTransactions());
        }
        
        // Load transactions from Supabase
        loadTransactionsFromSupabase();

        setupRecyclerView();
        
        // Setup back button handling with OnBackPressedDispatcher
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Intent resultIntent = new Intent();
                resultIntent.putParcelableArrayListExtra("updatedTransactions", new ArrayList<>(transactions));
                setResult(RESULT_OK, resultIntent);
                finish();
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_history, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_clear_all) {
            deleteAllTransactions();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }


    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter(
                transactions,
                transaction -> showTransactionDetail(transaction),
                (transaction, position) -> deleteTransaction(transaction, position)
        );
        recyclerView.setAdapter(adapter);
    }

    private AlertDialog currentLoadingDialog;

    @Override
    protected void onDestroy() {
        if (currentLoadingDialog != null && currentLoadingDialog.isShowing()) {
            currentLoadingDialog.dismiss();
        }
        super.onDestroy();
    }

    private void showTransactionDetail(Transaction transaction) {
        // If no ID, just show basic info
        if (transaction.getId() == null || transaction.getId().trim().isEmpty()) {
            String createdAt = transaction.getCreatedAt() != null ? transaction.getCreatedAt() : "-";
            String basic = "Total: Rp " + (int) transaction.getTotal() +
                    "\nBayar: Rp " + (int) transaction.getPayment() +
                    "\nKembali: Rp " + (int) transaction.getChange() +
                    "\nWaktu: " + createdAt;
            new AlertDialog.Builder(this)
                    .setTitle("Detail Transaksi")
                    .setMessage(basic)
                    .setPositiveButton("Tutup", null)
                    .show();
            return;
        }

        // Show loading dialog while fetching items
        AlertDialog loading = new AlertDialog.Builder(this)
                .setTitle("Memuat detail...")
                .setMessage("Harap tunggu")
                .setCancelable(false)
                .create();
        loading.show();
        currentLoadingDialog = loading;

        supabaseService.getTransactionItemsForTransaction(transaction.getId())
                .thenAccept(items -> runOnUiThread(() -> {
                    if (loading.isShowing()) loading.dismiss();
                    currentLoadingDialog = null;

                    if (isFinishing() || (android.os.Build.VERSION.SDK_INT >= 17 && isDestroyed())) {
                        return;
                    }

                    android.view.View dialogView = getLayoutInflater().inflate(R.layout.dialog_transaction_detail, null);
                    androidx.recyclerview.widget.RecyclerView rv = dialogView.findViewById(R.id.rvItems);
                    android.widget.TextView tvHeader = dialogView.findViewById(R.id.tvHeaderInfo);
                    android.widget.TextView tvTotals = dialogView.findViewById(R.id.tvTotals);

                    String createdAt = transaction.getCreatedAt() != null ? transaction.getCreatedAt() : "-";
                    tvHeader.setText("ID: " + transaction.getId() + "\nWaktu: " + createdAt);

                    rv.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));
                    rv.setAdapter(new com.example.creamsy.adapter.TransactionDetailItemAdapter(items));

                    String totals = "Total: Rp " + (int) transaction.getTotal() +
                            "\nBayar: Rp " + (int) transaction.getPayment() +
                            "\nKembali: Rp " + (int) transaction.getChange();
                    tvTotals.setText(totals);

                    new AlertDialog.Builder(this)
                            .setTitle("Detail Transaksi")
                            .setView(dialogView)
                            .setPositiveButton("Tutup", null)
                            .show();
                }))
                .exceptionally(throwable -> {
                    runOnUiThread(() -> {
                        if (loading.isShowing()) loading.dismiss();
                        currentLoadingDialog = null;

                        if (isFinishing() || (android.os.Build.VERSION.SDK_INT >= 17 && isDestroyed())) {
                            return;
                        }
                        String createdAt = transaction.getCreatedAt() != null ? transaction.getCreatedAt() : "-";
                        String fallback = "Total: Rp " + (int) transaction.getTotal() +
                                "\nBayar: Rp " + (int) transaction.getPayment() +
                                "\nKembali: Rp " + (int) transaction.getChange() +
                                "\nWaktu: " + createdAt +
                                "\n\n(Gagal memuat item: " + throwable.getMessage() + ")";
                        new AlertDialog.Builder(this)
                                .setTitle("Detail Transaksi")
                                .setMessage(fallback)
                                .setPositiveButton("Tutup", null)
                                .show();
                    });
                    return null;
                });
    }

    private void deleteTransaction(Transaction transaction, int position) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Transaksi?")
                .setMessage("Yakin ingin menghapus transaksi ini?")
                .setPositiveButton("Ya", (d, w) -> {
                    deleteTransactionFromSupabase(transaction, position);
                })
                .setNegativeButton("Tidak", null)
                .show();
    }

    private void deleteAllTransactions() {
        if (transactions.isEmpty()) {
            Toast.makeText(this, "Tidak ada riwayat", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Hapus Semua?")
                .setMessage("Yakin ingin menghapus semua riwayat transaksi?")
                .setPositiveButton("Ya", (d, w) -> {
                    deleteAllTransactionsFromSupabase();
                })
                .setNegativeButton("Tidak", null)
                .show();
    }

    private void loadTransactionsFromSupabase() {
        supabaseService.getAllTransactions()
            .thenAccept(supabaseTransactions -> {
                runOnUiThread(() -> {
                    transactions.clear();
                    transactions.addAll(supabaseTransactions);
                    
                    if (adapter != null) {
                        adapter.notifyDataSetChanged();
                    }
                    
                    Log.d(TAG, "Loaded " + transactions.size() + " transactions from Supabase");
                });
            })
            .exceptionally(throwable -> {
                runOnUiThread(() -> {
                    Log.e(TAG, "Error loading transactions from Supabase: " + throwable.toString());
                    Toast.makeText(this, "Gagal memuat riwayat dari database", Toast.LENGTH_SHORT).show();
                    
                    // Keep empty list on error
                    transactions.clear();
                    if (adapter != null) {
                        adapter.notifyDataSetChanged();
                    }
                });
                return null;
            });
    }

    private void deleteTransactionFromSupabase(Transaction transaction, int position) {
        if (transaction.getId() != null) {
            supabaseService.deleteTransaction(transaction.getId())
                .thenAccept(success -> {
                    runOnUiThread(() -> {
                        if (position >= 0 && position < transactions.size()) {
                            transactions.remove(position);
                            adapter.notifyItemRemoved(position);
                            adapter.notifyItemRangeChanged(position, transactions.size());
                            Toast.makeText(this, "Transaksi dihapus dari database!", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .exceptionally(throwable -> {
                    runOnUiThread(() -> {
                        Log.e(TAG, "Error deleting transaction from Supabase: " + throwable.toString());
                        Toast.makeText(this, "Gagal menghapus dari database: " + throwable.toString(), 
                                     Toast.LENGTH_LONG).show();
                        
                        // Fallback to local deletion
                        if (position >= 0 && position < transactions.size()) {
                            transactions.remove(position);
                            adapter.notifyItemRemoved(position);
                            adapter.notifyItemRangeChanged(position, transactions.size());
                            Toast.makeText(this, "Transaksi dihapus (lokal)", Toast.LENGTH_SHORT).show();
                        }
                    });
                    return null;
                });
        } else {
            // Local deletion for transactions without Supabase ID
            if (position >= 0 && position < transactions.size()) {
                transactions.remove(position);
                adapter.notifyItemRemoved(position);
                adapter.notifyItemRangeChanged(position, transactions.size());
                Toast.makeText(this, "Transaksi dihapus", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Gagal menghapus transaksi", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void deleteAllTransactionsFromSupabase() {
        // Delete all transactions from Supabase
        List<String> transactionIds = new ArrayList<>();
        for (Transaction transaction : transactions) {
            if (transaction.getId() != null) {
                transactionIds.add(transaction.getId());
            }
        }
        
        if (!transactionIds.isEmpty()) {
            // Delete each transaction from Supabase
            for (String transactionId : transactionIds) {
                supabaseService.deleteTransaction(transactionId)
                    .thenAccept(success -> {
                        Log.d(TAG, "Transaction deleted from Supabase: " + transactionId);
                    })
                    .exceptionally(throwable -> {
                        Log.e(TAG, "Error deleting transaction from Supabase: " + throwable.toString());
                        return null;
                    });
            }
        }
        
        // Clear local list regardless
        transactions.clear();
        adapter.notifyDataSetChanged();
        Toast.makeText(this, "Semua riwayat transaksi dihapus", Toast.LENGTH_SHORT).show();
    }
}