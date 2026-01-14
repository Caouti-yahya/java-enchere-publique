package com.javafx.auth.service;

import com.javafx.auth.dao.BidDAO;
import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.Bid;
import com.javafx.auth.model.Item;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Service pour gérer la state machine des enchères (Pending → Active → Expired)
 * Utilise un background worker avec threads
 */
public class AuctionStateMachineService {
    private BidDAO bidDAO;
    private WalletService walletService;
    private ScheduledExecutorService scheduler;
    private boolean isRunning = false;

    public AuctionStateMachineService() {
        this.bidDAO = new BidDAO();
        this.walletService = new WalletService();
        this.scheduler = Executors.newScheduledThreadPool(2);
    }

    /**
     * Démarre le background worker
     */
    public void start() {
        if (isRunning) {
            return;
        }
        
        isRunning = true;
        
        // Tâche qui s'exécute toutes les 10 secondes pour vérifier les changements d'état
        scheduler.scheduleAtFixedRate(() -> {
            try {
                processPendingToActive();
                processActiveToExpired();
            } catch (Exception e) {
                System.err.println("Erreur dans le state machine worker: " + e.getMessage());
                e.printStackTrace();
            }
        }, 0, 10, TimeUnit.SECONDS);
        
        System.out.println("Auction State Machine Service démarré");
    }

    /**
     * Arrête le background worker
     */
    public void stop() {
        if (!isRunning) {
            return;
        }
        
        isRunning = false;
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        System.out.println("Auction State Machine Service arrêté");
    }

    /**
     * Traite les items PENDING → ACTIVE
     */
    private void processPendingToActive() {
        String sql = "SELECT id, title, description, price, category_id, seller_id, created_at, " +
                     "auction_status, start_price, current_bid, current_bidder_id, " +
                     "auction_start_time, auction_end_time, soft_close_extension, version " +
                     "FROM items WHERE auction_status = 'PENDING' AND auction_start_time <= CURRENT_TIMESTAMP";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                Item item = mapResultSetToItem(rs);
                
                // Changer le statut à ACTIVE
                updateAuctionStatus(item.getId(), Item.AuctionStatus.ACTIVE);
                
                System.out.println("Item #" + item.getId() + " est maintenant ACTIVE");
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors du traitement PENDING → ACTIVE: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Traite les items ACTIVE → EXPIRED
     */
    private void processActiveToExpired() {
        String sql = "SELECT id, title, description, price, category_id, seller_id, created_at, " +
                     "auction_status, start_price, current_bid, current_bidder_id, " +
                     "auction_start_time, auction_end_time, soft_close_extension, version " +
                     "FROM items WHERE auction_status = 'ACTIVE' " +
                     "AND (soft_close_extension IS NULL AND auction_end_time <= CURRENT_TIMESTAMP " +
                     "OR soft_close_extension IS NOT NULL AND soft_close_extension <= CURRENT_TIMESTAMP)";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                Item item = mapResultSetToItem(rs);
                
                // Vérifier s'il y a un gagnant
                Optional<Bid> winningBid = bidDAO.findHighestBidByItemId(item.getId());
                
                if (winningBid.isPresent()) {
                    // Il y a un gagnant
                    Bid bid = winningBid.get();
                    
                    // Changer le statut à SOLD
                    updateAuctionStatus(item.getId(), Item.AuctionStatus.SOLD);
                    
                    // Marquer l'enchère comme WINNING
                    bidDAO.updateStatus(bid.getId(), Bid.BidStatus.WINNING);
                    
                    // Libérer l'escrow et transférer au vendeur
                    walletService.releaseEscrowToSeller(
                        bid.getBidderId(),
                        item.getSellerId(),
                        bid.getAmount(),
                        item.getId()
                    );
                    
                    System.out.println("Item #" + item.getId() + " vendu à l'utilisateur #" + bid.getBidderId());
                } else {
                    // Pas de gagnant, l'enchère expire
                    updateAuctionStatus(item.getId(), Item.AuctionStatus.EXPIRED);
                    System.out.println("Item #" + item.getId() + " a expiré sans enchère");
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors du traitement ACTIVE → EXPIRED: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Met à jour le statut d'une enchère
     */
    private void updateAuctionStatus(Integer itemId, Item.AuctionStatus status) {
        String sql = "UPDATE items SET auction_status = ?::VARCHAR WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, status.name());
            stmt.setInt(2, itemId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Erreur lors de la mise à jour du statut: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Crée un item avec statut PENDING et planifie l'activation
     */
    public void createAuctionItem(Item item, LocalDateTime startTime, LocalDateTime endTime) {
        // Cette méthode devrait être dans ItemService, mais on l'ajoute ici pour la démo
        String sql = "UPDATE items SET auction_status = 'PENDING'::VARCHAR, " +
                     "start_price = ?, current_bid = ?, " +
                     "auction_start_time = ?, auction_end_time = ?, version = 0 " +
                     "WHERE id = ?";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setBigDecimal(1, item.getStartPrice());
            stmt.setBigDecimal(2, item.getStartPrice());
            stmt.setTimestamp(3, Timestamp.valueOf(startTime));
            stmt.setTimestamp(4, Timestamp.valueOf(endTime));
            stmt.setInt(5, item.getId());
            
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Erreur lors de la création de l'enchère: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Item mapResultSetToItem(ResultSet rs) throws SQLException {
        Item item = new Item();
        item.setId(rs.getInt("id"));
        item.setTitle(rs.getString("title"));
        item.setDescription(rs.getString("description"));
        item.setPrice(rs.getBigDecimal("price"));
        
        int categoryId = rs.getInt("category_id");
        if (!rs.wasNull()) {
            item.setCategoryId(categoryId);
        }
        
        item.setSellerId(rs.getInt("seller_id"));
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            item.setCreatedAt(createdAt.toLocalDateTime());
        }
        
        String status = rs.getString("auction_status");
        if (status != null) {
            item.setAuctionStatus(Item.AuctionStatus.valueOf(status));
        }
        
        item.setStartPrice(rs.getBigDecimal("start_price"));
        item.setCurrentBid(rs.getBigDecimal("current_bid"));
        
        int bidderId = rs.getInt("current_bidder_id");
        if (!rs.wasNull()) {
            item.setCurrentBidderId(bidderId);
        }
        
        Timestamp startTime = rs.getTimestamp("auction_start_time");
        if (startTime != null) {
            item.setAuctionStartTime(startTime.toLocalDateTime());
        }
        
        Timestamp endTime = rs.getTimestamp("auction_end_time");
        if (endTime != null) {
            item.setAuctionEndTime(endTime.toLocalDateTime());
        }
        
        Timestamp softClose = rs.getTimestamp("soft_close_extension");
        if (softClose != null) {
            item.setSoftCloseExtension(softClose.toLocalDateTime());
        }
        
        item.setVersion(rs.getInt("version"));
        
        return item;
    }
}

