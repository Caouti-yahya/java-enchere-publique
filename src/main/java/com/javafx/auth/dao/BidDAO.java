package com.javafx.auth.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.Bid;

/**
 * DAO pour la gestion des enchères (bids) avec utilisation de Streams
 */
public class BidDAO {
    private DatabaseConnection dbConnection;

    public BidDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }

    /**
     * Crée une enchère
     */
    public boolean create(Bid bid) {
        String sql = "INSERT INTO bids (item_id, bidder_id, amount, is_proxy_bid, proxy_max_amount, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?::VARCHAR)";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, bid.getItemId());
            stmt.setInt(2, bid.getBidderId());
            stmt.setBigDecimal(3, bid.getAmount());
            stmt.setBoolean(4, bid.isProxyBid());
            
            if (bid.getProxyMaxAmount() != null) {
                stmt.setBigDecimal(5, bid.getProxyMaxAmount());
            } else {
                stmt.setNull(5, Types.DECIMAL);
            }
            
            stmt.setString(6, bid.getStatus().name());
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    bid.setId(generatedKeys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la création de l'enchère: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Trouve une enchère par ID
     */
    public Optional<Bid> findById(Integer id) {
        String sql = "SELECT id, item_id, bidder_id, amount, is_proxy_bid, proxy_max_amount, status, created_at " +
                     "FROM bids WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return Optional.of(mapResultSetToBid(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche de l'enchère: " + e.getMessage());
            e.printStackTrace();
        }
        return Optional.empty();
    }

    /**
     * Récupère toutes les enchères d'un item
     */
    public List<Bid> findByItemId(Integer itemId) {
        List<Bid> bids = new ArrayList<>();
        String sql = "SELECT id, item_id, bidder_id, amount, is_proxy_bid, proxy_max_amount, status, created_at " +
                     "FROM bids WHERE item_id = ? ORDER BY amount DESC, created_at ASC";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, itemId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                bids.add(mapResultSetToBid(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des enchères: " + e.getMessage());
            e.printStackTrace();
        }
        return bids;
    }

    /**
     * Récupère les enchères d'un item en Stream
     */
    public Stream<Bid> findByItemIdStream(Integer itemId) {
        String sql = "SELECT id, item_id, bidder_id, amount, is_proxy_bid, proxy_max_amount, status, created_at " +
                     "FROM bids WHERE item_id = ? ORDER BY amount DESC, created_at ASC";
        List<Bid> bids = new ArrayList<>();
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, itemId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                bids.add(mapResultSetToBid(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des enchères: " + e.getMessage());
            e.printStackTrace();
        }
        return bids.stream();
    }

    /**
     * Récupère la meilleure enchère d'un item
     */
    public Optional<Bid> findHighestBidByItemId(Integer itemId) {
        return findByItemIdStream(itemId)
            .filter(b -> b.getStatus() == Bid.BidStatus.ACTIVE || b.getStatus() == Bid.BidStatus.WINNING)
            .max((b1, b2) -> b1.getAmount().compareTo(b2.getAmount()));
    }

    /**
     * Met à jour le statut d'une enchère
     */
    public boolean updateStatus(Integer bidId, Bid.BidStatus status) {
        String sql = "UPDATE bids SET status = ?::VARCHAR WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, status.name());
            stmt.setInt(2, bidId);
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors de la mise à jour du statut: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Marque toutes les enchères d'un item comme OUTBID sauf la gagnante
     */
    public boolean markOthersAsOutbid(Integer itemId, Integer winningBidId) {
        String sql = "UPDATE bids SET status = 'OUTBID'::VARCHAR " +
                     "WHERE item_id = ? AND id != ? AND status = 'ACTIVE'";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, itemId);
            stmt.setInt(2, winningBidId);
            
            return stmt.executeUpdate() >= 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors de la mise à jour des statuts: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Récupère toutes les enchères d'un utilisateur
     */
    public List<Bid> findByBidderId(Integer bidderId) {
        List<Bid> bids = new ArrayList<>();
        String sql = "SELECT id, item_id, bidder_id, amount, is_proxy_bid, proxy_max_amount, status, created_at " +
                     "FROM bids WHERE bidder_id = ? ORDER BY created_at DESC";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, bidderId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                bids.add(mapResultSetToBid(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des enchères: " + e.getMessage());
            e.printStackTrace();
        }
        return bids;
    }

    /**
     * Récupère les enchères proxy actives d'un utilisateur
     */
    public List<Bid> findActiveProxyBidsByBidderId(Integer bidderId) {
        List<Bid> bids = new ArrayList<>();
        String sql = "SELECT id, item_id, bidder_id, amount, is_proxy_bid, proxy_max_amount, status, created_at " +
                     "FROM bids WHERE bidder_id = ? AND is_proxy_bid = TRUE AND status = 'ACTIVE'";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, bidderId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                bids.add(mapResultSetToBid(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des enchères proxy: " + e.getMessage());
            e.printStackTrace();
        }
        return bids;
    }

    /**
     * Récupère toutes les enchères (pour admin)
     */
    public List<Bid> findAll() {
        List<Bid> bids = new ArrayList<>();
        String sql = "SELECT id, item_id, bidder_id, amount, is_proxy_bid, proxy_max_amount, status, created_at " +
                     "FROM bids ORDER BY created_at DESC";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                bids.add(mapResultSetToBid(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération de toutes les enchères: " + e.getMessage());
            e.printStackTrace();
        }
        return bids;
    }

    /**
     * Annule une enchère (change le statut à REFUNDED)
     */
    public boolean cancel(Integer bidId) {
        String sql = "UPDATE bids SET status = 'REFUNDED'::VARCHAR WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, bidId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors de l'annulation de l'enchère: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    private Bid mapResultSetToBid(ResultSet rs) {
        try {
            Bid bid = new Bid();
            bid.setId(rs.getInt("id"));
            bid.setItemId(rs.getInt("item_id"));
            bid.setBidderId(rs.getInt("bidder_id"));
            bid.setAmount(rs.getBigDecimal("amount"));
            bid.setProxyBid(rs.getBoolean("is_proxy_bid"));
            
            BigDecimal proxyMax = rs.getBigDecimal("proxy_max_amount");
            if (!rs.wasNull()) {
                bid.setProxyMaxAmount(proxyMax);
            }
            
            bid.setStatus(Bid.BidStatus.valueOf(rs.getString("status")));
            
            Timestamp createdAt = rs.getTimestamp("created_at");
            if (createdAt != null) {
                bid.setCreatedAt(createdAt.toLocalDateTime());
            }
            
            return bid;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du mapping de l'enchère", e);
        }
    }
}

