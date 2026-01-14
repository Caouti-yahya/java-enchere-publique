package com.javafx.auth.model;

import java.time.LocalDateTime;

/**
 * Modèle représentant une notification
 */
public class Notification {
    public enum NotificationType {
        OUTBID, AUCTION_ENDING, AUCTION_WON, AUCTION_LOST, PAYMENT_RECEIVED, BID_CANCELLED, OFFER_CANCELLED
    }

    private Integer id;
    private Integer userId;
    private NotificationType type;
    private String title;
    private String message;
    private Integer relatedItemId;
    private boolean isRead;
    private LocalDateTime createdAt;

    public Notification() {
    }

    public Notification(Integer userId, NotificationType type, String title, String message) {
        this.userId = userId;
        this.type = type;
        this.title = title;
        this.message = message;
        this.isRead = false;
    }

    // Getters et Setters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public NotificationType getType() {
        return type;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Integer getRelatedItemId() {
        return relatedItemId;
    }

    public void setRelatedItemId(Integer relatedItemId) {
        this.relatedItemId = relatedItemId;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

