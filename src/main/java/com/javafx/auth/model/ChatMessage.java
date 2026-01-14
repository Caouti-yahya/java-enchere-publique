package com.javafx.auth.model;

import java.time.LocalDateTime;

/**
 * Modèle représentant un message de chat
 */
public class ChatMessage {
    private Integer id;
    private Integer itemId;
    private Integer senderId;
    private String message;
    private LocalDateTime createdAt;
    
    // Relations
    private User sender;
    private Item item;

    public ChatMessage() {
    }

    public ChatMessage(Integer itemId, Integer senderId, String message) {
        this.itemId = itemId;
        this.senderId = senderId;
        this.message = message;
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

    public Integer getSenderId() {
        return senderId;
    }

    public void setSenderId(Integer senderId) {
        this.senderId = senderId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public User getSender() {
        return sender;
    }

    public void setSender(User sender) {
        this.sender = sender;
    }

    public Item getItem() {
        return item;
    }

    public void setItem(Item item) {
        this.item = item;
    }
}

