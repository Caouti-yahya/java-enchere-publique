package com.javafx.auth.dao;

import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.Dispute;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO pour la gestion des disputes
 */
public class DisputeDAO {
    private DatabaseConnection dbConnection;

    public DisputeDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }

    /**
     * Crée une dispute
     */
    public boolean create(Dispute dispute) {
        String sql = "INSERT INTO disputes (item_id, buyer_id, seller_id, reason, status) " +
                     "VALUES (?, ?, ?, ?, ?::VARCHAR)";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, dispute.getItemId());
            stmt.setInt(2, dispute.getBuyerId());
            stmt.setInt(3, dispute.getSellerId());
            stmt.setString(4, dispute.getReason());
            stmt.setString(5, dispute.getStatus().name());
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    dispute.setId(generatedKeys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la création de la dispute: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Récupère une dispute par ID
     */
    public Dispute findById(Integer id) {
        String sql = "SELECT id, item_id, buyer_id, seller_id, reason, status, resolution, " +
                     "created_at, resolved_at FROM disputes WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToDispute(rs);
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche de la dispute: " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Récupère toutes les disputes d'un utilisateur
     */
    public List<Dispute> findByUserId(Integer userId) {
        List<Dispute> disputes = new ArrayList<>();
        String sql = "SELECT id, item_id, buyer_id, seller_id, reason, status, resolution, " +
                     "created_at, resolved_at FROM disputes " +
                     "WHERE buyer_id = ? OR seller_id = ? " +
                     "ORDER BY created_at DESC";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            stmt.setInt(2, userId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                disputes.add(mapResultSetToDispute(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des disputes: " + e.getMessage());
            e.printStackTrace();
        }
        
        return disputes;
    }

    /**
     * Récupère toutes les disputes (pour admin)
     */
    public List<Dispute> findAll() {
        List<Dispute> disputes = new ArrayList<>();
        String sql = "SELECT id, item_id, buyer_id, seller_id, reason, status, resolution, " +
                     "created_at, resolved_at FROM disputes " +
                     "ORDER BY created_at DESC";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                disputes.add(mapResultSetToDispute(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des disputes: " + e.getMessage());
            e.printStackTrace();
        }
        
        return disputes;
    }

    /**
     * Met à jour le statut d'une dispute
     */
    public boolean updateStatus(Integer id, Dispute.DisputeStatus status, String resolution) {
        String sql = "UPDATE disputes SET status = ?::VARCHAR, resolution = ?, " +
                     "resolved_at = CASE WHEN ?::VARCHAR IN ('RESOLVED', 'REJECTED') THEN NOW() ELSE resolved_at END " +
                     "WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, status.name());
            stmt.setString(2, resolution);
            stmt.setString(3, status.name());
            stmt.setInt(4, id);
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors de la mise à jour de la dispute: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    private Dispute mapResultSetToDispute(ResultSet rs) throws SQLException {
        Dispute dispute = new Dispute();
        dispute.setId(rs.getInt("id"));
        dispute.setItemId(rs.getInt("item_id"));
        dispute.setBuyerId(rs.getInt("buyer_id"));
        dispute.setSellerId(rs.getInt("seller_id"));
        dispute.setReason(rs.getString("reason"));
        dispute.setStatus(Dispute.DisputeStatus.valueOf(rs.getString("status")));
        dispute.setResolution(rs.getString("resolution"));
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            dispute.setCreatedAt(createdAt.toLocalDateTime());
        }
        
        Timestamp resolvedAt = rs.getTimestamp("resolved_at");
        if (resolvedAt != null) {
            dispute.setResolvedAt(resolvedAt.toLocalDateTime());
        }
        
        return dispute;
    }
}

