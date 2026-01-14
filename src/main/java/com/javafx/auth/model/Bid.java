package com.javafx.auth.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Modèle représentant une enchère (bid)
 */
public class Bid {
    public enum BidStatus {
        ACTIVE, OUTBID, WINNING, REFUNDED
    }

    private Integer id;
    private Integer itemId;
    private Integer bidderId;
    private BigDecimal amount;
    private boolean isProxyBid;
    private BigDecimal proxyMaxAmount;
    private BidStatus status;
    private LocalDateTime createdAt;

    public Bid() {
    }

    public Bid(Integer itemId, Integer bidderId, BigDecimal amount) {
        this.itemId = itemId;
        this.bidderId = bidderId;
        this.amount = amount;
        this.status = BidStatus.ACTIVE;
        this.isProxyBid = false;
    }

    // Getters et Setters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public Integer getBidderId() {
        return bidderId;
    }

    public void setBidderId(Integer bidderId) {
        this.bidderId = bidderId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public boolean isProxyBid() {
        return isProxyBid;
    }

    public void setProxyBid(boolean proxyBid) {
        isProxyBid = proxyBid;
    }

    public BigDecimal getProxyMaxAmount() {
        return proxyMaxAmount;
    }

    public void setProxyMaxAmount(BigDecimal proxyMaxAmount) {
        this.proxyMaxAmount = proxyMaxAmount;
    }

    public BidStatus getStatus() {
        return status;
    }

    public void setStatus(BidStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

