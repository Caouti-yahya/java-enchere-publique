package com.javafx.auth.service;

import com.javafx.auth.dao.BidDAO;
import com.javafx.auth.dao.ItemDAO;
import com.javafx.auth.model.Bid;
import com.javafx.auth.model.Item;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Stream;

/**
 * Service pour la gestion des enchères avec concurrency control et proxy bidding
 */
public class BiddingService {
    private BidDAO bidDAO;
    private ItemDAO itemDAO;
    private WalletService walletService;
    private BidQueueManager bidQueueManager;
    
    // Lock par item pour éviter les conditions de course lors des enchères
    private final java.util.Map<Integer, ReentrantLock> itemLocks = new java.util.concurrent.ConcurrentHashMap<>();
    
    private ReentrantLock getItemLock(Integer itemId) {
        return itemLocks.computeIfAbsent(itemId, k -> new ReentrantLock());
    }

    public BiddingService() {
        this.bidDAO = new BidDAO();
        this.itemDAO = new ItemDAO();
        this.walletService = new WalletService();
    }
    
    /**
     * Sets the bid queue manager for async bid processing
     */
    public void setBidQueueManager(BidQueueManager bidQueueManager) {
        this.bidQueueManager = bidQueueManager;
        if (bidQueueManager != null) {
            bidQueueManager.setBiddingService(this);
        }
    }

    /**
     * Place une enchère (soumet à la queue pour traitement ordonné)
     * @return CompletableFuture qui se complétera avec le résultat
     */
    public CompletableFuture<Bid> placeBid(Integer itemId, Integer bidderId, BigDecimal amount, boolean isProxyBid, BigDecimal proxyMaxAmount) {
        if (bidQueueManager == null) {
            throw new IllegalStateException("BidQueueManager not initialized. Call setBidQueueManager() first.");
        }
        
        BidRequest request = new BidRequest(itemId, bidderId, amount, isProxyBid, proxyMaxAmount);
        return bidQueueManager.submitBid(request);
    }
    
    /**
     * Place une enchère de manière synchrone (pour compatibilité ou usage interne)
     * Utilisé par le système de queue pour le traitement réel
     */
    public Bid placeBidSync(Integer itemId, Integer bidderId, BigDecimal amount, boolean isProxyBid, BigDecimal proxyMaxAmount) {
        return processBidInternal(itemId, bidderId, amount, isProxyBid, proxyMaxAmount, null);
    }
    
    /**
     * Traite une enchère de manière interne (appelé par BidQueueManager)
     * @param item L'item original pour la validation de version (peut être null)
     */
    public Bid processBidInternal(Integer itemId, Integer bidderId, BigDecimal amount, boolean isProxyBid, BigDecimal proxyMaxAmount, Item item) {
        Item currentItem = itemDAO.findById(itemId);
        if (currentItem == null) {
            throw new IllegalArgumentException("Item introuvable");
        }
        
        if (currentItem.getAuctionStatus() != Item.AuctionStatus.ACTIVE) {
            throw new IllegalStateException("L'enchère n'est pas active");
        }
        
        if (currentItem.getSellerId().equals(bidderId)) {
            throw new IllegalArgumentException("Vous ne pouvez pas enchérir sur votre propre item");
        }
        
        if (LocalDateTime.now().isAfter(currentItem.getAuctionEndTime())) {
            throw new IllegalStateException("L'enchère est terminée");
        }
        
        ReentrantLock lock = getItemLock(itemId);
        lock.lock();
        
        try {
            // Re-fetch item to ensure we have latest version (optimistic locking)
            currentItem = itemDAO.findById(itemId);
            if (item != null && currentItem.getVersion() != item.getVersion()) {
                throw new IllegalStateException("L'item a été modifié. Veuillez réessayer.");
            }
            
            BigDecimal currentBid = currentItem.getCurrentBid() != null ? currentItem.getCurrentBid() : currentItem.getStartPrice();
            BigDecimal minBid = currentBid.add(new BigDecimal("0.01"));
            
            if (amount.compareTo(minBid) < 0) {
                throw new IllegalArgumentException("L'enchère doit être supérieure à " + minBid);
            }
            
            // Vérifier si l'utilisateur a assez d'argent
            if (!walletService.getWallet(bidderId).map(w -> 
                w.getAvailableBalance().compareTo(amount) >= 0).orElse(false)) {
                throw new IllegalArgumentException("Solde insuffisant");
            }
            
            // Si c'est une enchère proxy, utiliser le montant minimum pour l'instant
            BigDecimal bidAmount = isProxyBid && proxyMaxAmount != null ? minBid : amount;
            
            // Créer l'enchère
            Bid bid = new Bid(itemId, bidderId, bidAmount);
            bid.setProxyBid(isProxyBid);
            if (isProxyBid && proxyMaxAmount != null) {
                bid.setProxyMaxAmount(proxyMaxAmount);
            }
            
            if (!bidDAO.create(bid)) {
                throw new RuntimeException("Impossible de créer l'enchère");
            }
            
            // Verrouiller l'argent
            if (!walletService.lockBalanceForBid(bidderId, amount, itemId, bid.getId())) {
                throw new RuntimeException("Impossible de verrouiller le solde");
            }
            
            // Rembourser l'ancien enchérisseur s'il existe
            if (currentItem.getCurrentBidderId() != null && !currentItem.getCurrentBidderId().equals(bidderId)) {
                BigDecimal refundAmount = currentItem.getCurrentBid();
                Integer previousBidderId = currentItem.getCurrentBidderId(); // Store in final variable for lambda
                walletService.unlockAndRefundBid(
                    previousBidderId,
                    refundAmount,
                    itemId,
                    null // On ne connaît pas l'ID de l'ancienne enchère
                );
                
                // Marquer l'ancienne enchère comme OUTBID
                bidDAO.findByItemIdStream(itemId)
                    .filter(b -> b.getBidderId().equals(previousBidderId))
                    .filter(b -> b.getStatus() == Bid.BidStatus.ACTIVE)
                    .forEach(b -> bidDAO.updateStatus(b.getId(), Bid.BidStatus.OUTBID));
            }
            
            // Mettre à jour l'item avec optimistic locking
            currentItem.setCurrentBid(bidAmount);
            currentItem.setCurrentBidderId(bidderId);
            currentItem.setVersion(currentItem.getVersion() + 1);
            
            // Mettre à jour dans la base (nécessite une méthode update avec version)
            updateItemWithVersion(currentItem);
            
            // Anti-sniping: étendre l'heure de fin si nécessaire
            if (LocalDateTime.now().plusSeconds(60).isAfter(currentItem.getAuctionEndTime())) {
                currentItem.setSoftCloseExtension(LocalDateTime.now().plusSeconds(60));
                // Mettre à jour l'heure de fin dans la base
                updateAuctionEndTime(itemId, currentItem.getSoftCloseExtension());
            }
            
            // Si c'est une enchère proxy, vérifier s'il faut auto-bidder
            if (isProxyBid && proxyMaxAmount != null) {
                processProxyBidding(itemId, bid);
            }
            
            return bid;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Traite le proxy bidding (auto-bid jusqu'au plafond)
     */
    private void processProxyBidding(Integer itemId, Bid proxyBid) {
        Item item = itemDAO.findById(itemId);
        if (item == null) return;
        
        BigDecimal currentHighest = item.getCurrentBid();
        BigDecimal proxyMax = proxyBid.getProxyMaxAmount();
        
        // Trouver toutes les enchères proxy actives pour cet item
        List<Bid> activeProxyBids = bidDAO.findByItemIdStream(itemId)
            .filter(b -> b.isProxyBid() && b.getStatus() == Bid.BidStatus.ACTIVE)
            .sorted((b1, b2) -> b2.getProxyMaxAmount().compareTo(b1.getProxyMaxAmount()))
            .toList();
        
        // Si notre proxy bid n'est plus le plus haut, on doit auto-bidder
        Optional<Bid> highestProxy = activeProxyBids.stream()
            .max((b1, b2) -> b1.getProxyMaxAmount().compareTo(b2.getProxyMaxAmount()));
        
        if (highestProxy.isPresent() && highestProxy.get().getId().equals(proxyBid.getId())) {
            // Notre proxy est le plus haut, on peut auto-bidder si nécessaire
            BigDecimal nextBid = currentHighest.add(new BigDecimal("0.01"));
            
            if (nextBid.compareTo(proxyMax) <= 0) {
                // Auto-bidder - utiliser placeBidSync pour éviter la récursion de queue
                try {
                    placeBidSync(itemId, proxyBid.getBidderId(), nextBid, true, proxyMax);
                } catch (Exception e) {
                    // Ignorer les erreurs d'auto-bid
                    System.err.println("Erreur lors du proxy bidding: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Met à jour un item avec version (optimistic locking)
     */
    private void updateItemWithVersion(Item item) {
        itemDAO.updateWithVersion(item);
    }

    /**
     * Met à jour l'heure de fin de l'enchère (anti-sniping)
     */
    private void updateAuctionEndTime(Integer itemId, LocalDateTime newEndTime) {
        itemDAO.updateAuctionEndTime(itemId, newEndTime);
    }

    /**
     * Récupère toutes les enchères d'un item
     */
    public List<Bid> getBidsForItem(Integer itemId) {
        return bidDAO.findByItemId(itemId);
    }

    /**
     * Récupère les enchères d'un utilisateur
     */
    public List<Bid> getBidsByUser(Integer userId) {
        return bidDAO.findByBidderId(userId);
    }
    
    /**
     * Récupère les enchères actives d'un utilisateur
     */
    public List<Bid> getActiveBidsByUser(Integer userId) {
        return bidDAO.findByBidderId(userId).stream()
            .filter(b -> b.getStatus() == Bid.BidStatus.ACTIVE || b.getStatus() == Bid.BidStatus.WINNING)
            .toList();
    }
    
    /**
     * Récupère les enchères gagnées d'un utilisateur
     */
    public List<Bid> getWonBidsByUser(Integer userId) {
        return bidDAO.findByBidderId(userId).stream()
            .filter(b -> b.getStatus() == Bid.BidStatus.WINNING)
            .toList();
    }
}

