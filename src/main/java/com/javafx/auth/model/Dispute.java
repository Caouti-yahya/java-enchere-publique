package com.javafx.auth.model;

import java.time.LocalDateTime;

/**
 * Modèle représentant un litige (dispute)
 */
public class Dispute {
    public enum DisputeStatus {
        PENDING, IN_REVIEW, RESOLVED, REJECTED
    }

    private Integer id;
    private Integer itemId;
    private Integer buyerId;
    private Integer sellerId;
    private String reason;
    private DisputeStatus status;
    private String resolution;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;

    public Dispute() {
    }

    public Dispute(Integer itemId, Integer buyerId, Integer sellerId, String reason) {
        this.itemId = itemId;
        this.buyerId = buyerId;
        this.sellerId = sellerId;
        this.reason = reason;
        this.status = DisputeStatus.PENDING;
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

    public Integer getBuyerId() {
        return buyerId;
    }

    public void setBuyerId(Integer buyerId) {
        this.buyerId = buyerId;
    }

    public Integer getSellerId() {
        return sellerId;
    }

    public void setSellerId(Integer sellerId) {
        this.sellerId = sellerId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public DisputeStatus getStatus() {
        return status;
    }

    public void setStatus(DisputeStatus status) {
        this.status = status;
    }

    public String getResolution() {
        return resolution;
    }

    public void setResolution(String resolution) {
        this.resolution = resolution;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }
}

