package com.javafx.auth.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Modèle représentant un item (produit/article) dans l'application
 */
public class Item {
    public enum AuctionStatus {
        PENDING, ACTIVE, EXPIRED, SOLD, CANCELLED
    }

    private Integer id;
    private String title;
    private String description;
    private String imageUrl;
    private BigDecimal price;
    private Integer categoryId;
    private Category category;
    private Integer sellerId;
    private User seller;
    private LocalDateTime createdAt;
    
    // Phase 3: Auction fields
    private AuctionStatus auctionStatus;
    private BigDecimal startPrice;
    private BigDecimal currentBid;
    private Integer currentBidderId;
    private LocalDateTime auctionStartTime;
    private LocalDateTime auctionEndTime;
    private LocalDateTime softCloseExtension;
    private Integer version; // For optimistic locking

    // Constructeur par défaut
    public Item() {
    }

    // Constructeur avec paramètres essentiels
    public Item(String title, String description, BigDecimal price, Integer categoryId, Integer sellerId) {
        this.title = title;
        this.description = description;
        this.price = price;
        this.categoryId = categoryId;
        this.sellerId = sellerId;
    }

    // Constructeur complet
    public Item(Integer id, String title, String description, BigDecimal price, Integer categoryId, Integer sellerId, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.price = price;
        this.categoryId = categoryId;
        this.sellerId = sellerId;
        this.createdAt = createdAt;
    }

    // Getters et Setters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
        if (category != null) {
            this.categoryId = category.getId();
        }
    }

    public Integer getSellerId() {
        return sellerId;
    }

    public void setSellerId(Integer sellerId) {
        this.sellerId = sellerId;
    }

    public User getSeller() {
        return seller;
    }

    public void setSeller(User seller) {
        this.seller = seller;
        if (seller != null) {
            this.sellerId = seller.getId();
        }
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // Phase 3: Auction getters and setters
    public AuctionStatus getAuctionStatus() {
        return auctionStatus;
    }

    public void setAuctionStatus(AuctionStatus auctionStatus) {
        this.auctionStatus = auctionStatus;
    }

    public BigDecimal getStartPrice() {
        return startPrice;
    }

    public void setStartPrice(BigDecimal startPrice) {
        this.startPrice = startPrice;
    }

    public BigDecimal getCurrentBid() {
        return currentBid;
    }

    public void setCurrentBid(BigDecimal currentBid) {
        this.currentBid = currentBid;
    }

    public Integer getCurrentBidderId() {
        return currentBidderId;
    }

    public void setCurrentBidderId(Integer currentBidderId) {
        this.currentBidderId = currentBidderId;
    }

    public LocalDateTime getAuctionStartTime() {
        return auctionStartTime;
    }

    public void setAuctionStartTime(LocalDateTime auctionStartTime) {
        this.auctionStartTime = auctionStartTime;
    }

    public LocalDateTime getAuctionEndTime() {
        return auctionEndTime;
    }

    public void setAuctionEndTime(LocalDateTime auctionEndTime) {
        this.auctionEndTime = auctionEndTime;
    }

    public LocalDateTime getSoftCloseExtension() {
        return softCloseExtension;
    }

    public void setSoftCloseExtension(LocalDateTime softCloseExtension) {
        this.softCloseExtension = softCloseExtension;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    @Override
    public String toString() {
        return "Item{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", price=" + price +
                ", categoryId=" + categoryId +
                ", sellerId=" + sellerId +
                ", auctionStatus=" + auctionStatus +
                '}';
    }
}
