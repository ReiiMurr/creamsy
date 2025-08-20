package com.example.creamsy;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.widget.Toast;

import com.example.creamsy.adapter.TransactionAdapter;
import com.example.creamsy.model.Transaction;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TransactionAdapter adapter;
    private List<Transaction> transactions;
    private FloatingActionButton fabClear;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        recyclerView = findViewById(R.id.recyclerViewHistory);
        fabClear = findViewById(R.id.fabClear);

        Object obj = getIntent().getSerializableExtra("transactions");
        if (obj instanceof ArrayList<?>) {
            try {
                transactions = (ArrayList<Transaction>) obj;
            } catch (Exception e) {
                transactions = new ArrayList<>();
            }
        } else {
            transactions = new ArrayList<>();
        }

        setupRecyclerView();

        fabClear.setOnClickListener(v -> {
            if (transactions.isEmpty()) {
                Toast.makeText(this, "Tidak ada riwayat", Toast.LENGTH_SHORT).show();
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle("Hapus Semua?")
                    .setMessage("Yakin ingin menghapus semua riwayat?")
                    .setPositiveButton("Ya", (d, w) -> {
                        transactions.clear();
                        adapter.notifyDataSetChanged();
                        Toast.makeText(this, "Semua riwayat dihapus", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Tidak", null)
                    .show();
        });
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter(transactions, transaction -> {
            transactions.remove(transaction);
            adapter.notifyDataSetChanged();
            Toast.makeText(this, "Transaksi dihapus", Toast.LENGTH_SHORT).show();
        });
        recyclerView.setAdapter(adapter);
    }
}