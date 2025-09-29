package com.example.creamsy;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;
import com.example.creamsy.service.SupabaseServiceJava;

public class TestSupabaseConnection extends Activity {
    private static final String TAG = "TestSupabaseConnection";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        Log.d(TAG, "Starting Supabase connection test...");
        
        SupabaseServiceJava supabaseService = SupabaseServiceJava.getInstance();
        
        // Test connection by fetching products
        supabaseService.getAllProducts()
            .thenAccept(products -> {
                runOnUiThread(() -> {
                    Log.d(TAG, "✅ SUCCESS: Connected to Supabase! Found " + products.size() + " products");
                    Toast.makeText(this, "✅ Connected to Supabase! Found " + products.size() + " products", 
                                 Toast.LENGTH_LONG).show();
                    
                    // Print each product for debugging
                    for (int i = 0; i < products.size(); i++) {
                        Log.d(TAG, "Product " + i + ": " + products.get(i).getName() + " - Rp" + products.get(i).getPrice());
                    }
                    
                    finish();
                });
            })
            .exceptionally(throwable -> {
                runOnUiThread(() -> {
                    Log.e(TAG, "❌ FAILED: Cannot connect to Supabase: " + throwable.toString());
                    Toast.makeText(this, "❌ FAILED: Cannot connect to Supabase: " + throwable.getMessage(), 
                                 Toast.LENGTH_LONG).show();
                    
                    // Print detailed error for debugging
                    throwable.printStackTrace();
                    
                    finish();
                });
                return null;
            });
    }
}
