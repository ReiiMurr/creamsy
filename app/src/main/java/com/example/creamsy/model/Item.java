package com.example.creamsy.model;

import android.os.Parcel;
import android.os.Parcelable;

public class Item implements Parcelable {
    private String id; // Supabase UUID
    private String name;
    private double price;
    private int stock;
    private int quantity;
    private String imageUri; // URI gambar produk

    public Item(String name, double price, int stock) {
        this(name, price, stock, "");
    }

    public Item(String name, double price, int stock, String imageUri) {
        this.name = name;
        this.price = price;
        this.stock = stock;
        this.quantity = 0;
        this.imageUri = imageUri;
    }

    protected Item(Parcel in) {
        id = in.readString();
        name = in.readString();
        price = in.readDouble();
        stock = in.readInt();
        quantity = in.readInt();
        imageUri = in.readString();
    }

    public static final Creator<Item> CREATOR = new Creator<Item>() {
        @Override
        public Item createFromParcel(Parcel in) {
            return new Item(in);
        }

        @Override
        public Item[] newArray(int size) {
            return new Item[size];
        }
    };

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public String getImageUri() { return imageUri; }
    public void setImageUri(String imageUri) { this.imageUri = imageUri; }
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public double getTotalPrice() {
        return price * quantity;
    }

    public boolean hasStock(int qty) {
        return stock >= qty;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(name);
        dest.writeDouble(price);
        dest.writeInt(stock);
        dest.writeInt(quantity);
        dest.writeString(imageUri);
    }
}