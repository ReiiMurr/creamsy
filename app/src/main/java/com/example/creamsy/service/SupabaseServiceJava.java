package com.example.creamsy.service;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.example.creamsy.config.SupabaseConfig;
import com.example.creamsy.model.Product;
import com.example.creamsy.model.Transaction;
import com.example.creamsy.model.TransactionItem;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import okhttp3.*;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import android.content.Context;
import android.net.Uri;

public class SupabaseServiceJava {
    private static final String TAG = "SupabaseServiceJava";
    private static SupabaseServiceJava instance;
    private final OkHttpClient client;
    private final Gson gson;
    private final Handler mainHandler;

    private SupabaseServiceJava() {
        this.client = SupabaseConfig.getHttpClient();
        this.gson = new Gson();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    // Normalize storage image paths to a full public URL for the 'product_images' bucket
    private String normalizeImageUrl(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;
        // Already a URL
        if (s.startsWith("http://") || s.startsWith("https://")) return s;
        // Already a storage API path
        if (s.contains("/storage/v1/object/")) return SupabaseConfig.SUPABASE_URL + (s.startsWith("/") ? s : "/" + s);
        // If it includes bucket prefix explicitly
        if (s.startsWith("product_images/")) {
            String encoded = encodePathSegments(s);
            String url = SupabaseConfig.SUPABASE_URL + "/storage/v1/object/public/" + encoded;
            Log.d(TAG, "normalizeImageUrl bucket-prefix -> " + url);
            return url;
        }
        if (s.startsWith("/")) s = s.substring(1);
        // Default: treat as path inside product_images bucket
        String encoded = encodePathSegments(s);
        String url = SupabaseConfig.SUPABASE_URL + "/storage/v1/object/public/product_images/" + encoded;
        Log.d(TAG, "normalizeImageUrl default -> " + url);
        return url;
    }

    private String encodePathSegments(String path) {
        try {
            String[] parts = path.split("/");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) sb.append('/');
                sb.append(java.net.URLEncoder.encode(parts[i], "UTF-8").replace("+", "%20"));
            }
            return sb.toString();
        } catch (Exception e) {
            Log.w(TAG, "encodePathSegments failed, using raw: " + e.getMessage());
            return path;
        }
    }

    public static SupabaseServiceJava getInstance() {
        if (instance == null) {
            instance = new SupabaseServiceJava();
        }
        return instance;
    }

    // Product operations
    public CompletableFuture<List<Product>> getAllProducts() {
        CompletableFuture<List<Product>> future = new CompletableFuture<>();
        
        Request request = new Request.Builder()
                .url(SupabaseConfig.SUPABASE_URL + "/rest/v1/products?select=*")
                .get()
                .build();

        Log.d(TAG, "Fetching products from: " + request.url());

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "Network error getting products: " + e.getMessage());
                future.completeExceptionally(e);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try {
                    Log.d(TAG, "Response code: " + response.code());
                    if (response.isSuccessful()) {
                        String responseBody = response.body().string();
                        Log.d(TAG, "Response body: " + responseBody);
                        Type listType = new TypeToken<List<Product>>(){}.getType();
                        List<Product> products = gson.fromJson(responseBody, listType);
                        Log.d(TAG, "Parsed " + (products != null ? products.size() : 0) + " products");
                        future.complete(products != null ? products : new ArrayList<>());
                    } else {
                        String errorBody = response.body() != null ? response.body().string() : "No error body";
                        Log.e(TAG, "HTTP error " + response.code() + ": " + response.message() + ", body: " + errorBody);
                        future.completeExceptionally(new Exception("HTTP " + response.code() + ": " + response.message()));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parsing response: " + e.getMessage());
                    future.completeExceptionally(e);
                } finally {
                    response.close();
                }
            }
        });

        return future;
    }

    // Fetch transaction items for a transaction with joined product data; fallback to 2-step fetch on failure
    public CompletableFuture<List<TransactionItem>> getTransactionItemsForTransaction(String transactionId) {
        CompletableFuture<List<TransactionItem>> future = new CompletableFuture<>();

        // Attempt 1: with embedded products
        HttpUrl urlJoin = HttpUrl.parse(SupabaseConfig.SUPABASE_URL + "/rest/v1/transaction_items").newBuilder()
                .addQueryParameter("transaction_id", "eq." + transactionId)
                .addQueryParameter("select", "id,transaction_id,product_id,quantity,price_at_time,created_at,products(name,image_url)")
                .build();
        Request reqJoin = new Request.Builder().url(urlJoin).get().build();
        Log.d(TAG, "getTransactionItemsForTransaction JOIN URL: " + reqJoin.url());

        client.newCall(reqJoin).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                Log.e(TAG, "JOIN request failed, fallback to 2-step: " + e.getMessage());
                fetchItemsThenProducts(transactionId, future);
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    String body = response.body() != null ? response.body().string() : "";
                    Log.e(TAG, "JOIN HTTP " + response.code() + " body: " + body);
                    response.close();
                    fetchItemsThenProducts(transactionId, future);
                    return;
                }
                try {
                    String json = response.body() != null ? response.body().string() : "[]";
                    Log.d(TAG, "JOIN response: " + json);
                    JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
                    List<TransactionItem> items = new ArrayList<>();
                    for (int i = 0; i < arr.size(); i++) {
                        JsonObject obj = arr.get(i).getAsJsonObject();
                        TransactionItem item = new TransactionItem();
                        if (obj.has("id") && !obj.get("id").isJsonNull()) item.setId(obj.get("id").getAsString());
                        if (obj.has("transaction_id") && !obj.get("transaction_id").isJsonNull()) item.setTransactionId(obj.get("transaction_id").getAsString());
                        if (obj.has("product_id") && !obj.get("product_id").isJsonNull()) item.setProductId(obj.get("product_id").getAsString());
                        if (obj.has("quantity") && !obj.get("quantity").isJsonNull()) item.setQuantity(obj.get("quantity").getAsInt());
                        if (obj.has("price_at_time") && !obj.get("price_at_time").isJsonNull()) item.setPriceAtTime(obj.get("price_at_time").getAsDouble());
                        if (obj.has("created_at") && !obj.get("created_at").isJsonNull()) item.setCreatedAt(obj.get("created_at").getAsString());
                        if (obj.has("products") && obj.get("products").isJsonObject()) {
                            JsonObject prod = obj.getAsJsonObject("products");
                            if (prod.has("name") && !prod.get("name").isJsonNull()) item.setProductName(prod.get("name").getAsString());
                            if (prod.has("image_url") && !prod.get("image_url").isJsonNull()) item.setProductImageUrl(normalizeImageUrl(prod.get("image_url").getAsString()));
                        }
                        items.add(item);
                    }
                    future.complete(items);
                } catch (Exception e) {
                    Log.e(TAG, "JOIN parse error, fallback to 2-step: " + e.toString());
                    fetchItemsThenProducts(transactionId, future);
                } finally {
                    response.close();
                }
            }
        });

        return future;
    }

    private void fetchItemsThenProducts(String transactionId, CompletableFuture<List<TransactionItem>> future) {
        // Step 1: fetch items without join
        HttpUrl urlItems = HttpUrl.parse(SupabaseConfig.SUPABASE_URL + "/rest/v1/transaction_items").newBuilder()
                .addQueryParameter("transaction_id", "eq." + transactionId)
                .addQueryParameter("select", "id,transaction_id,product_id,quantity,price_at_time,created_at")
                .build();
        Request reqItems = new Request.Builder().url(urlItems).get().build();
        Log.d(TAG, "2-STEP items URL: " + reqItems.url());

        client.newCall(reqItems).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                Log.e(TAG, "2-STEP items failure: " + e.getMessage());
                future.completeExceptionally(e);
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    String body = response.body() != null ? response.body().string() : "";
                    Log.e(TAG, "2-STEP items HTTP " + response.code() + " body: " + body);
                    response.close();
                    future.completeExceptionally(new IOException("HTTP " + response.code()));
                    return;
                }
                try {
                    String json = response.body() != null ? response.body().string() : "[]";
                    Log.d(TAG, "2-STEP items response: " + json);
                    JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
                    List<TransactionItem> items = new ArrayList<>();
                    List<String> productIds = new ArrayList<>();
                    for (int i = 0; i < arr.size(); i++) {
                        JsonObject obj = arr.get(i).getAsJsonObject();
                        TransactionItem item = new TransactionItem();
                        if (obj.has("id") && !obj.get("id").isJsonNull()) item.setId(obj.get("id").getAsString());
                        if (obj.has("transaction_id") && !obj.get("transaction_id").isJsonNull()) item.setTransactionId(obj.get("transaction_id").getAsString());
                        if (obj.has("product_id") && !obj.get("product_id").isJsonNull()) {
                            String pid = obj.get("product_id").getAsString();
                            item.setProductId(pid);
                            if (!productIds.contains(pid)) productIds.add(pid);
                        }
                        if (obj.has("quantity") && !obj.get("quantity").isJsonNull()) item.setQuantity(obj.get("quantity").getAsInt());
                        if (obj.has("price_at_time") && !obj.get("price_at_time").isJsonNull()) item.setPriceAtTime(obj.get("price_at_time").getAsDouble());
                        if (obj.has("created_at") && !obj.get("created_at").isJsonNull()) item.setCreatedAt(obj.get("created_at").getAsString());
                        items.add(item);
                    }

                    if (productIds.isEmpty()) {
                        future.complete(items);
                        return;
                    }

                    // Step 2: fetch products for names and image urls in one query
                    // Quote UUIDs for PostgREST IN filter
                    java.util.List<String> quoted = new java.util.ArrayList<>();
                    for (String id : productIds) {
                        if (id == null) continue;
                        quoted.add("\"" + id + "\"");
                    }
                    String inClause = "in.(" + String.join(",", quoted) + ")";
                    HttpUrl urlProducts = HttpUrl.parse(SupabaseConfig.SUPABASE_URL + "/rest/v1/products").newBuilder()
                            .addQueryParameter("id", inClause)
                            .addQueryParameter("select", "id,name,image_url")
                            .build();
                    Request reqProducts = new Request.Builder().url(urlProducts).get().build();
                    Log.d(TAG, "2-STEP products URL: " + reqProducts.url());

                    client.newCall(reqProducts).enqueue(new Callback() {
                        @Override public void onFailure(Call call, IOException e) {
                            Log.e(TAG, "2-STEP products failure: " + e.getMessage());
                            // still return items without names/images
                            future.complete(items);
                        }

                        @Override public void onResponse(Call call, Response resp2) throws IOException {
                            try {
                                if (resp2.isSuccessful()) {
                                    String pjson = resp2.body() != null ? resp2.body().string() : "[]";
                                    Log.d(TAG, "2-STEP products response: " + pjson);
                                    JsonArray parr = JsonParser.parseString(pjson).getAsJsonArray();
                                    // Build map id->(name,image_url)
                                    java.util.HashMap<String, String[]> map = new java.util.HashMap<>();
                                    for (int i = 0; i < parr.size(); i++) {
                                        JsonObject po = parr.get(i).getAsJsonObject();
                                        String id = po.has("id") && !po.get("id").isJsonNull() ? po.get("id").getAsString() : null;
                                        if (id == null) continue;
                                        String name = po.has("name") && !po.get("name").isJsonNull() ? po.get("name").getAsString() : null;
                                        String img = po.has("image_url") && !po.get("image_url").isJsonNull() ? normalizeImageUrl(po.get("image_url").getAsString()) : null;
                                        map.put(id, new String[]{name, img});
                                    }
                                    // merge
                                    for (TransactionItem it : items) {
                                        if (it.getProductId() == null) continue;
                                        String[] v = map.get(it.getProductId());
                                        if (v != null) {
                                            if (v[0] != null) it.setProductName(v[0]);
                                            if (v[1] != null) it.setProductImageUrl(v[1]);
                                        }
                                    }
                                } else {
                                    String body = resp2.body() != null ? resp2.body().string() : "";
                                    Log.e(TAG, "2-STEP products HTTP " + resp2.code() + " body: " + body);
                                }
                            } catch (Exception ex) {
                                Log.e(TAG, "2-STEP products parse error: " + ex.toString());
                            } finally {
                                resp2.close();
                                future.complete(items);
                            }
                        }
                    });

                } catch (Exception e) {
                    Log.e(TAG, "2-STEP items parse error: " + e.toString());
                    future.completeExceptionally(e);
                } finally {
                    response.close();
                }
            }
        });
    }

    public CompletableFuture<Product> insertProduct(Product product) {
        CompletableFuture<Product> future = new CompletableFuture<>();
        
        String json = gson.toJson(product);
        RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
        
        Request request = new Request.Builder()
                .url(SupabaseConfig.SUPABASE_URL + "/rest/v1/products")
                .post(body)
                .build();

        Log.d(TAG, "insertProduct URL: " + request.url());
        Log.d(TAG, "insertProduct payload: " + json);

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "insertProduct network failure: " + e.toString());
                future.completeExceptionally(e);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try {
                    if (response.isSuccessful()) {
                        String responseBody = response.body().string();
                        Type listType = new TypeToken<List<Product>>(){}.getType();
                        List<Product> products = gson.fromJson(responseBody, listType);
                        if (!products.isEmpty()) {
                            future.complete(products.get(0));
                        } else {
                            future.completeExceptionally(new Exception("No product returned"));
                        }
                    } else {
                        String errorBody = response.body() != null ? response.body().string() : "No error body";
                        Log.e(TAG, "insertProduct HTTP " + response.code() + ": " + response.message() + ", body: " + errorBody);
                        future.completeExceptionally(new Exception("HTTP " + response.code() + ": " + response.message() + ": " + errorBody));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "insertProduct parse error: " + e.toString());
                    future.completeExceptionally(e);
                } finally {
                    response.close();
                }
            }
        });

        return future;
    }

    public CompletableFuture<Product> updateProduct(Product product) {
        CompletableFuture<Product> future = new CompletableFuture<>();
        
        String json = gson.toJson(product);
        RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
        
        Request request = new Request.Builder()
                .url(SupabaseConfig.SUPABASE_URL + "/rest/v1/products?id=eq." + product.getId())
                .patch(body)
                .build();

        Log.d(TAG, "updateProduct URL: " + request.url());
        Log.d(TAG, "updateProduct payload: " + json);

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "updateProduct network failure: " + e.toString());
                future.completeExceptionally(e);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try {
                    if (response.isSuccessful()) {
                        String responseBody = response.body().string();
                        Type listType = new TypeToken<List<Product>>(){}.getType();
                        List<Product> products = gson.fromJson(responseBody, listType);
                        if (!products.isEmpty()) {
                            future.complete(products.get(0));
                        } else {
                            future.complete(product); // Return original if no response
                        }
                    } else {
                        String errorBody = response.body() != null ? response.body().string() : "No error body";
                        Log.e(TAG, "updateProduct HTTP " + response.code() + ": " + response.message() + ", body: " + errorBody);
                        future.completeExceptionally(new Exception("HTTP " + response.code() + ": " + response.message() + ": " + errorBody));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "updateProduct parse error: " + e.toString());
                    future.completeExceptionally(e);
                } finally {
                    response.close();
                }
            }
        });

        return future;
    }

    public CompletableFuture<Void> deleteProduct(String productId) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        
        Request request = new Request.Builder()
                .url(SupabaseConfig.SUPABASE_URL + "/rest/v1/products?id=eq." + productId)
                .delete()
                .build();

        Log.d(TAG, "deleteProduct URL: " + request.url());

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "deleteProduct network failure: " + e.toString());
                future.completeExceptionally(e);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try {
                    if (response.isSuccessful()) {
                        future.complete(null);
                    } else {
                        String errorBody = response.body() != null ? response.body().string() : "No error body";
                        Log.e(TAG, "deleteProduct HTTP " + response.code() + ": " + response.message() + ", body: " + errorBody);
                        future.completeExceptionally(new Exception("HTTP " + response.code() + ": " + response.message() + ": " + errorBody));
                    }
                } finally {
                    response.close();
                }
            }
        });

        return future;
    }

    // Transaction operations
    public CompletableFuture<Transaction> insertTransaction(Transaction transaction) {
        CompletableFuture<Transaction> future = new CompletableFuture<>();
        
        String json = gson.toJson(transaction);
        RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
        
        Request request = new Request.Builder()
                .url(SupabaseConfig.SUPABASE_URL + "/rest/v1/transactions")
                .post(body)
                .build();

        Log.d(TAG, "insertTransaction URL: " + request.url());
        Log.d(TAG, "insertTransaction payload: " + json);

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "insertTransaction network failure: " + e.toString());
                future.completeExceptionally(e);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try {
                    if (response.isSuccessful()) {
                        String responseBody = response.body().string();
                        Type listType = new TypeToken<List<Transaction>>(){}.getType();
                        List<Transaction> transactions = gson.fromJson(responseBody, listType);
                        if (!transactions.isEmpty()) {
                            future.complete(transactions.get(0));
                        } else {
                            future.completeExceptionally(new Exception("No transaction returned"));
                        }
                    } else {
                        String errorBody = response.body() != null ? response.body().string() : "No error body";
                        Log.e(TAG, "insertTransaction HTTP " + response.code() + ": " + response.message() + ", body: " + errorBody);
                        future.completeExceptionally(new Exception("HTTP " + response.code() + ": " + response.message() + ": " + errorBody));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "insertTransaction parse error: " + e.toString());
                    future.completeExceptionally(e);
                } finally {
                    response.close();
                }
            }
        });

        return future;
    }

    public CompletableFuture<List<Transaction>> getAllTransactions() {
        CompletableFuture<List<Transaction>> future = new CompletableFuture<>();
        
        Request request = new Request.Builder()
                .url(SupabaseConfig.SUPABASE_URL + "/rest/v1/transactions?select=*&order=created_at.desc")
                .get()
                .build();

        Log.d(TAG, "getAllTransactions URL: " + request.url());

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "getAllTransactions network failure: " + e.toString());
                future.completeExceptionally(e);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try {
                    if (response.isSuccessful()) {
                        String responseBody = response.body().string();
                        Type listType = new TypeToken<List<Transaction>>(){}.getType();
                        List<Transaction> transactions = gson.fromJson(responseBody, listType);
                        future.complete(transactions);
                    } else {
                        String errorBody = response.body() != null ? response.body().string() : "No error body";
                        Log.e(TAG, "getAllTransactions HTTP " + response.code() + ": " + response.message() + ", body: " + errorBody);
                        future.completeExceptionally(new Exception("HTTP " + response.code() + ": " + response.message() + ": " + errorBody));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "getAllTransactions parse error: " + e.toString());
                    future.completeExceptionally(e);
                } finally {
                    response.close();
                }
            }
        });

        return future;
    }

    // Transaction Item operations
    public CompletableFuture<TransactionItem> insertTransactionItem(TransactionItem item) {
        CompletableFuture<TransactionItem> future = new CompletableFuture<>();
        
        String json = gson.toJson(item);
        RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
        
        Request request = new Request.Builder()
                .url(SupabaseConfig.SUPABASE_URL + "/rest/v1/transaction_items")
                .post(body)
                .build();

        Log.d(TAG, "insertTransactionItem URL: " + request.url());
        Log.d(TAG, "insertTransactionItem payload: " + json);

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "insertTransactionItem network failure: " + e.toString());
                future.completeExceptionally(e);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try {
                    if (response.isSuccessful()) {
                        String responseBody = response.body().string();
                        Type listType = new TypeToken<List<TransactionItem>>(){}.getType();
                        List<TransactionItem> items = gson.fromJson(responseBody, listType);
                        if (!items.isEmpty()) {
                            future.complete(items.get(0));
                        } else {
                            future.completeExceptionally(new Exception("No transaction item returned"));
                        }
                    } else {
                        String errorBody = response.body() != null ? response.body().string() : "No error body";
                        Log.e(TAG, "insertTransactionItem HTTP " + response.code() + ": " + response.message() + ", body: " + errorBody);
                        future.completeExceptionally(new Exception("HTTP " + response.code() + ": " + response.message() + ": " + errorBody));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "insertTransactionItem parse error: " + e.toString());
                    future.completeExceptionally(e);
                } finally {
                    response.close();
                }
            }
        });

        return future;
    }

    // Delete transaction
    public CompletableFuture<Boolean> deleteTransaction(String transactionId) {
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        
        Request request = new Request.Builder()
                .url(SupabaseConfig.SUPABASE_URL + "/rest/v1/transactions?id=eq." + transactionId)
                .delete()
                .build();

        Log.d(TAG, "deleteTransaction URL: " + request.url());

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "deleteTransaction network failure: " + e.toString());
                future.completeExceptionally(e);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try {
                    if (response.isSuccessful()) {
                        future.complete(true);
                    } else {
                        String errorBody = response.body() != null ? response.body().string() : "No error body";
                        Log.e(TAG, "deleteTransaction HTTP " + response.code() + ": " + response.message() + ", body: " + errorBody);
                        future.completeExceptionally(new Exception("HTTP " + response.code() + ": " + response.message() + ": " + errorBody));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "deleteTransaction parse error: " + e.toString());
                    future.completeExceptionally(e);
                } finally {
                    response.close();
                }
            }
        });

        return future;
    }

    // Storage operations for image upload
    public CompletableFuture<String> uploadImage(Context context, Uri imageUri, String fileName) {
        CompletableFuture<String> future = new CompletableFuture<>();
        
        try {
            // Generate unique filename if not provided
            if (fileName == null || fileName.isEmpty()) {
                fileName = "product_" + UUID.randomUUID().toString() + ".jpg";
            }
            
            // Ensure filename has proper extension
            if (!fileName.toLowerCase().endsWith(".jpg") && 
                !fileName.toLowerCase().endsWith(".jpeg") && 
                !fileName.toLowerCase().endsWith(".png") && 
                !fileName.toLowerCase().endsWith(".webp")) {
                fileName += ".jpg";
            }
            
            // Create final copy for use in inner class
            final String finalFileName = fileName;
            
            Log.d(TAG, "Uploading image: " + finalFileName + " from URI: " + imageUri);
            
            // Get input stream from URI
            InputStream inputStream = context.getContentResolver().openInputStream(imageUri);
            if (inputStream == null) {
                future.completeExceptionally(new Exception("Cannot open input stream for URI: " + imageUri));
                return future;
            }
            
            // Read all bytes from input stream
            byte[] imageBytes = readAllBytes(inputStream);
            inputStream.close();
            
            if (imageBytes.length == 0) {
                future.completeExceptionally(new Exception("Image file is empty"));
                return future;
            }
            
            Log.d(TAG, "Image size: " + imageBytes.length + " bytes");
            
            // Create request body
            RequestBody requestBody = RequestBody.create(imageBytes, MediaType.parse("image/*"));
            
            // Build upload URL
            String uploadUrl = SupabaseConfig.SUPABASE_URL + "/storage/v1/object/product_images/" + finalFileName;
            
            Request request = new Request.Builder()
                    .url(uploadUrl)
                    .post(requestBody)
                    .addHeader("Authorization", "Bearer " + SupabaseConfig.SUPABASE_ANON_KEY)
                    .build();
            
            Log.d(TAG, "Upload URL: " + uploadUrl);
            
            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Image upload failed: " + e.getMessage());
                    future.completeExceptionally(e);
                }
                
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    try {
                        String responseBody = response.body() != null ? response.body().string() : "";
                        Log.d(TAG, "Upload response code: " + response.code());
                        Log.d(TAG, "Upload response body: " + responseBody);
                        
                        if (response.isSuccessful()) {
                            // Return the public URL for the uploaded image
                            String publicUrl = SupabaseConfig.SUPABASE_URL + "/storage/v1/object/public/product_images/" + finalFileName;
                            Log.d(TAG, "Image uploaded successfully. Public URL: " + publicUrl);
                            future.complete(publicUrl);
                        } else {
                            Log.e(TAG, "Upload failed with HTTP " + response.code() + ": " + responseBody);
                            future.completeExceptionally(new Exception("Upload failed: HTTP " + response.code() + " - " + responseBody));
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing upload response: " + e.getMessage());
                        future.completeExceptionally(e);
                    } finally {
                        response.close();
                    }
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error preparing image upload: " + e.getMessage());
            future.completeExceptionally(e);
        }
        
        return future;
    }
    
    private byte[] readAllBytes(InputStream inputStream) throws IOException {
        java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
        byte[] data = new byte[1024];
        int nRead;
        while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }
        return buffer.toByteArray();
    }
    
    // Delete image from storage
    public CompletableFuture<Boolean> deleteImage(String imageUrl) {
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        
        try {
            // Extract filename from URL
            String fileName = extractFileNameFromUrl(imageUrl);
            if (fileName == null || fileName.isEmpty()) {
                Log.w(TAG, "Cannot extract filename from URL: " + imageUrl);
                future.complete(false);
                return future;
            }
            
            String deleteUrl = SupabaseConfig.SUPABASE_URL + "/storage/v1/object/product_images/" + fileName;
            
            Request request = new Request.Builder()
                    .url(deleteUrl)
                    .delete()
                    .addHeader("Authorization", "Bearer " + SupabaseConfig.SUPABASE_ANON_KEY)
                    .build();
            
            Log.d(TAG, "Deleting image: " + deleteUrl);
            
            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Image delete failed: " + e.getMessage());
                    future.complete(false);
                }
                
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    try {
                        Log.d(TAG, "Delete response code: " + response.code());
                        if (response.isSuccessful()) {
                            Log.d(TAG, "Image deleted successfully");
                            future.complete(true);
                        } else {
                            String responseBody = response.body() != null ? response.body().string() : "";
                            Log.e(TAG, "Delete failed with HTTP " + response.code() + ": " + responseBody);
                            future.complete(false);
                        }
                    } finally {
                        response.close();
                    }
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error preparing image delete: " + e.getMessage());
            future.complete(false);
        }
        
        return future;
    }
    
    private String extractFileNameFromUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty()) return null;
        
        try {
            // Handle different URL formats
            if (imageUrl.contains("/storage/v1/object/public/product_images/")) {
                return imageUrl.substring(imageUrl.lastIndexOf("/product_images/") + "/product_images/".length());
            } else if (imageUrl.contains("/product_images/")) {
                return imageUrl.substring(imageUrl.lastIndexOf("/product_images/") + "/product_images/".length());
            } else {
                // Fallback: get last part after final slash
                return imageUrl.substring(imageUrl.lastIndexOf("/") + 1);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error extracting filename from URL: " + e.getMessage());
            return null;
        }
    }
}
