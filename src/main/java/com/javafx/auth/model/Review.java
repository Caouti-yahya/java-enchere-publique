package com.javafx.auth.model;

import java.time.LocalDateTime;

/**
 * Modèle représentant un avis (review)
 */
public class Review {
    private Integer id;
    private Integer reviewerId;
    private Integer reviewedUserId;
    private Integer itemId;
    private Integer rating; // 1-5
    private String comment;
    private LocalDateTime createdAt;

    public Review() {
    }

    public Review(Integer reviewerId, Integer reviewedUserId, Integer itemId, Integer rating, String comment) {
        this.reviewerId = reviewerId;
        this.reviewedUserId = reviewedUserId;
        this.itemId = itemId;
        this.rating = rating;
        this.comment = comment;
    }

    // Getters et Setters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(Integer reviewerId) {
        this.reviewerId = reviewerId;
    }

    public Integer getReviewedUserId() {
        return reviewedUserId;
    }

    public void setReviewedUserId(Integer reviewedUserId) {
        this.reviewedUserId = reviewedUserId;
    }

    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

