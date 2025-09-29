package com.example.creamsy;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;
import com.example.creamsy.model.Product;
import com.example.creamsy.service.SupabaseServiceJava;

public class AddSampleProducts extends Activity {
    private static final String TAG = "AddSampleProducts";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        Log.d(TAG, "Adding sample products to Supabase...");
        
        SupabaseServiceJava supabaseService = SupabaseServiceJava.getInstance();
        
        // Create sample products
        Product[] sampleProducts = {
            new Product("Vanilla Ice Cream", 15000, 50, ""),
            new Product("Chocolate Ice Cream", 17000, 40, ""),
            new Product("Strawberry Ice Cream", 16000, 30, ""),
            new Product("Cookies & Cream", 18000, 25, ""),
            new Product("Mint Chocolate Chip", 17500, 35, "")
        };
        
        int totalProducts = sampleProducts.length;
        final int[] completedCount = {0};
        
        for (Product product : sampleProducts) {
            supabaseService.insertProduct(product)
                .thenAccept(savedProduct -> {
                    runOnUiThread(() -> {
                        completedCount[0]++;
                        Log.d(TAG, "✅ Added product: " + savedProduct.getName());
                        
                        if (completedCount[0] == totalProducts) {
                            Toast.makeText(this, "✅ Successfully added " + totalProducts + " sample products!", 
                                         Toast.LENGTH_LONG).show();
                            Log.d(TAG, "✅ All sample products added successfully!");
                            finish();
                        }
                    });
                })
                .exceptionally(throwable -> {
                    runOnUiThread(() -> {
                        completedCount[0]++;
                        Log.e(TAG, "❌ Failed to add product: " + product.getName() + " - " + throwable.toString());
                        
                        if (completedCount[0] == totalProducts) {
                            Toast.makeText(this, "⚠️ Some products may have failed to add. Check logs.", 
                                         Toast.LENGTH_LONG).show();
                            finish();
                        }
                    });
                    return null;
                });
        }
    }
}
