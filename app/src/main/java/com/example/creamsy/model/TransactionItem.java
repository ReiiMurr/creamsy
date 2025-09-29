package com.example.creamsy.model;

import java.util.UUID;
import com.google.gson.annotations.SerializedName;

public class TransactionItem {
    @SerializedName("id")
    private String id;
    @SerializedName("transaction_id")
    private String transactionId;
    @SerializedName("product_id")
    private String productId;
    @SerializedName("quantity")
    private int quantity;
    @SerializedName("price_at_time")
    private double priceAtTime;
    @SerializedName("created_at")
    private String createdAt;

    // For UI joined display only
    private transient String productName;
    private transient String productImageUrl;

    public TransactionItem() {
        this.id = UUID.randomUUID().toString();
    }

    public TransactionItem(String transactionId, String productId, int quantity, double priceAtTime) {
        this();
        this.transactionId = transactionId;
        this.productId = productId;
        this.quantity = quantity;
        this.priceAtTime = priceAtTime;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public double getPriceAtTime() { return priceAtTime; }
    public void setPriceAtTime(double priceAtTime) { this.priceAtTime = priceAtTime; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public double getTotalPrice() {
        return priceAtTime * quantity;
    }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getProductImageUrl() { return productImageUrl; }
    public void setProductImageUrl(String productImageUrl) { this.productImageUrl = productImageUrl; }
}
