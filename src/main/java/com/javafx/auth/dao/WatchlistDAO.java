package com.javafx.auth.dao;

import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.Item;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO pour la gestion des watchlists
 */
public class WatchlistDAO {
    private DatabaseConnection dbConnection;

    public WatchlistDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }
    
    /**
     * Checks if the watchlists table exists in the database
     */
    public boolean tableExists() {
        String sql = "SELECT EXISTS (" +
                     "SELECT FROM information_schema.tables " +
                     "WHERE table_schema = 'public' " +
                     "AND table_name = 'watchlists'" +
                     ")";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            if (rs.next()) {
                return rs.getBoolean(1);
            }
        } catch (SQLException e) {
            // If we can't check, assume table doesn't exist
            return false;
        }
        return false;
    }

    /**
     * Ajoute un item à la watchlist d'un utilisateur
     */
    public boolean addToWatchlist(Integer userId, Integer itemId) {
        String sql = "INSERT INTO watchlists (user_id, item_id) VALUES (?, ?) " +
                     "ON CONFLICT (user_id, item_id) DO NOTHING";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            stmt.setInt(2, itemId);
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            // Re-throw as RuntimeException so controller can handle it
            // Don't log "table doesn't exist" errors - controller will handle gracefully
            throw new RuntimeException("Erreur lors de l'ajout à la watchlist: " + e.getMessage(), e);
        }
    }

    /**
     * Retire un item de la watchlist
     */
    public boolean removeFromWatchlist(Integer userId, Integer itemId) {
        String sql = "DELETE FROM watchlists WHERE user_id = ? AND item_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            stmt.setInt(2, itemId);
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            // Re-throw as RuntimeException so controller can handle it
            // Don't log "table doesn't exist" errors - controller will handle gracefully
            throw new RuntimeException("Erreur lors de la suppression de la watchlist: " + e.getMessage(), e);
        }
    }

    /**
     * Vérifie si un item est dans la watchlist
     */
    public boolean isInWatchlist(Integer userId, Integer itemId) {
        String sql = "SELECT 1 FROM watchlists WHERE user_id = ? AND item_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            stmt.setInt(2, itemId);
            ResultSet rs = stmt.executeQuery();
            
            return rs.next();
        } catch (SQLException e) {
            // If table doesn't exist, return false silently (table will be created later)
            String errorMsg = e.getMessage();
            if (errorMsg != null && (errorMsg.contains("does not exist") || errorMsg.contains("relation"))) {
                return false; // Table doesn't exist, so item is not in watchlist
            }
            // For other errors, log and return false
            System.err.println("Erreur lors de la vérification de la watchlist: " + errorMsg);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Récupère tous les items de la watchlist d'un utilisateur
     */
    public List<Item> getWatchlistItems(Integer userId) {
        List<Item> items = new ArrayList<>();
        String sql = "SELECT i.id, i.title, i.description, i.image_url, i.price, i.category_id, " +
                     "i.seller_id, i.created_at, i.auction_status, i.start_price, i.current_bid, " +
                     "i.current_bidder_id, i.auction_start_time, i.auction_end_time, " +
                     "i.soft_close_extension, i.version " +
                     "FROM watchlists w " +
                     "JOIN items i ON w.item_id = i.id " +
                     "WHERE w.user_id = ? " +
                     "ORDER BY w.created_at DESC";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Item item = new Item();
                item.setId(rs.getInt("id"));
                item.setTitle(rs.getString("title"));
                item.setDescription(rs.getString("description"));
                item.setImageUrl(rs.getString("image_url"));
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
                
                String auctionStatus = rs.getString("auction_status");
                if (auctionStatus != null) {
                    item.setAuctionStatus(Item.AuctionStatus.valueOf(auctionStatus));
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
                
                items.add(item);
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération de la watchlist: " + e.getMessage());
            e.printStackTrace();
        }
        
        return items;
    }
}

