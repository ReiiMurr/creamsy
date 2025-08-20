package com.example.creamsy.model;

import java.io.Serializable;
import java.util.Date;

public class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;

    private String details;
    private double total;
    private Date date;

    public Transaction(String details, double total) {
        this.details = details;
        this.total = total;
        this.date = new Date();
    }

    public String getDetails() { return details; }
    public double getTotal() { return total; }
    public Date getDate() { return date; }

    @Override
    public String toString() {
        return String.format("Rp %.0f - %s", total, date.toString());
    }
}