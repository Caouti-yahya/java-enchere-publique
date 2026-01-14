package com.javafx.auth.service;

import com.javafx.auth.model.Bid;
import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

/**
 * Represents a bid request that will be processed through the queue system
 */
public class BidRequest {
    private final Integer itemId;
    private final Integer bidderId;
    private final BigDecimal amount;
    private final boolean isProxyBid;
    private final BigDecimal proxyMaxAmount;
    private final CompletableFuture<Bid> resultFuture;
    
    public BidRequest(Integer itemId, Integer bidderId, BigDecimal amount, 
                     boolean isProxyBid, BigDecimal proxyMaxAmount) {
        this.itemId = itemId;
        this.bidderId = bidderId;
        this.amount = amount;
        this.isProxyBid = isProxyBid;
        this.proxyMaxAmount = proxyMaxAmount;
        this.resultFuture = new CompletableFuture<>();
    }
    
    public Integer getItemId() {
        return itemId;
    }
    
    public Integer getBidderId() {
        return bidderId;
    }
    
    public BigDecimal getAmount() {
        return amount;
    }
    
    public boolean isProxyBid() {
        return isProxyBid;
    }
    
    public BigDecimal getProxyMaxAmount() {
        return proxyMaxAmount;
    }
    
    public CompletableFuture<Bid> getResultFuture() {
        return resultFuture;
    }
    
    public void complete(Bid bid) {
        resultFuture.complete(bid);
    }
    
    public void completeExceptionally(Throwable throwable) {
        resultFuture.completeExceptionally(throwable);
    }
}
