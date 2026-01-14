package com.javafx.auth.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Modèle représentant une transaction dans le ledger
 */
public class Transaction {
    public enum TransactionType {
        DEPOSIT, WITHDRAWAL, BID_LOCK, BID_REFUND, PAYMENT, ESCROW_RELEASE
    }

    private Integer id;
    private Integer walletId;
    private TransactionType transactionType;
    private BigDecimal amount;
    private BigDecimal balanceBefore;
    private BigDecimal balanceAfter;
    private Integer relatedItemId;
    private Integer relatedBidId;
    private String description;
    private LocalDateTime createdAt;

    public Transaction() {
    }

    public Transaction(Integer walletId, TransactionType transactionType, BigDecimal amount,
                     BigDecimal balanceBefore, BigDecimal balanceAfter) {
        this.walletId = walletId;
        this.transactionType = transactionType;
        this.amount = amount;
        this.balanceBefore = balanceBefore;
        this.balanceAfter = balanceAfter;
    }

    // Getters et Setters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getWalletId() {
        return walletId;
    }

    public void setWalletId(Integer walletId) {
        this.walletId = walletId;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getBalanceBefore() {
        return balanceBefore;
    }

    public void setBalanceBefore(BigDecimal balanceBefore) {
        this.balanceBefore = balanceBefore;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public void setBalanceAfter(BigDecimal balanceAfter) {
        this.balanceAfter = balanceAfter;
    }

    public Integer getRelatedItemId() {
        return relatedItemId;
    }

    public void setRelatedItemId(Integer relatedItemId) {
        this.relatedItemId = relatedItemId;
    }

    public Integer getRelatedBidId() {
        return relatedBidId;
    }

    public void setRelatedBidId(Integer relatedBidId) {
        this.relatedBidId = relatedBidId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

