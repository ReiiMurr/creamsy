package com.example.creamsy.model;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.Date;
import java.util.UUID;
import com.google.gson.annotations.SerializedName;

public class Transaction implements Parcelable {
    @SerializedName("id")
    private String id;
    @SerializedName("total_amount")
    private double totalAmount;
    @SerializedName("payment_amount")
    private double paymentAmount;
    @SerializedName("change_amount")
    private double changeAmount;
    @SerializedName("created_at")
    private String createdAt;
    
    // For local compatibility
    private transient String details;
    private transient Date date;

    public Transaction() {
        this.id = UUID.randomUUID().toString();
    }

    public Transaction(String details, double total, double payment, double change) {
        this();
        this.details = details;
        this.totalAmount = total;
        this.paymentAmount = payment;
        this.changeAmount = change;
        this.date = new Date();
    }

    protected Transaction(Parcel in) {
        details = in.readString();
        totalAmount = in.readDouble();
        paymentAmount = in.readDouble();
        changeAmount = in.readDouble();
        long tmpDate = in.readLong();
        date = tmpDate != -1 ? new Date(tmpDate) : null;
    }

    public static final Creator<Transaction> CREATOR = new Creator<Transaction>() {
        @Override
        public Transaction createFromParcel(Parcel in) {
            return new Transaction(in);
        }

        @Override
        public Transaction[] newArray(int size) {
            return new Transaction[size];
        }
    };

    // Supabase getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
    
    public double getPaymentAmount() { return paymentAmount; }
    public void setPaymentAmount(double paymentAmount) { this.paymentAmount = paymentAmount; }
    
    public double getChangeAmount() { return changeAmount; }
    public void setChangeAmount(double changeAmount) { this.changeAmount = changeAmount; }
    
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    // Legacy compatibility getters
    public String getDetails() { return details; }
    public double getTotal() { return totalAmount; }
    public double getPayment() { return paymentAmount; }
    public double getChange() { return changeAmount; }
    public Date getDate() { return date; }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(details);
        dest.writeDouble(totalAmount);
        dest.writeDouble(paymentAmount);
        dest.writeDouble(changeAmount);
        dest.writeLong(date != null ? date.getTime() : -1);
    }
}