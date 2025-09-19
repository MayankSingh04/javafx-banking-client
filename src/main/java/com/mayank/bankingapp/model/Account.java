package com.mayank.bankingapp.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// This annotation tells Jackson to ignore any extra fields in the JSON 
// that we don't have in this class. It makes parsing more robust.
@JsonIgnoreProperties(ignoreUnknown = true)
public class Account {
    private long id;
    private String accountHolderName;
    private double balance;

    // --- Getters and Setters are required for JavaFX TableView and JSON parsing ---

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getAccountHolderName() {
        return accountHolderName;
    }

    public void setAccountHolderName(String accountHolderName) {
        this.accountHolderName = accountHolderName;
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        this.balance = balance;
    }
}
