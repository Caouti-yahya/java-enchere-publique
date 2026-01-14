package com.javafx.auth.dao;

import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.Wallet;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * DAO pour la gestion des wallets avec utilisation de Streams
 */
public class WalletDAO {
    private DatabaseConnection dbConnection;

    public WalletDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }

    /**
     * Crée un wallet pour un utilisateur
     */
    public boolean create(Wallet wallet) {
        String sql = "INSERT INTO wallets (user_id, balance, locked_balance) VALUES (?, ?, ?)";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, wallet.getUserId());
            stmt.setBigDecimal(2, wallet.getBalance());
            stmt.setBigDecimal(3, wallet.getLockedBalance());
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    wallet.setId(generatedKeys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la création du wallet: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Trouve un wallet par user_id
     */
    public Optional<Wallet> findByUserId(Integer userId) {
        String sql = "SELECT id, user_id, balance, locked_balance, created_at, updated_at FROM wallets WHERE user_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return Optional.of(mapResultSetToWallet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche du wallet: " + e.getMessage());
            e.printStackTrace();
        }
        return Optional.empty();
    }

    /**
     * Met à jour le balance et locked_balance d'un wallet (avec version pour optimistic locking)
     */
    public boolean updateBalance(Integer walletId, BigDecimal balance, BigDecimal lockedBalance) {
        String sql = "UPDATE wallets SET balance = ?, locked_balance = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setBigDecimal(1, balance);
            stmt.setBigDecimal(2, lockedBalance);
            stmt.setInt(3, walletId);
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors de la mise à jour du wallet: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Verrouille une partie du balance (lock mechanism)
     */
    public boolean lockBalance(Integer walletId, BigDecimal amount) {
        String sql = "UPDATE wallets SET locked_balance = locked_balance + ?, updated_at = CURRENT_TIMESTAMP " +
                     "WHERE id = ? AND (balance - locked_balance) >= ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setBigDecimal(1, amount);
            stmt.setInt(2, walletId);
            stmt.setBigDecimal(3, amount);
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors du verrouillage du balance: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Déverrouille une partie du balance
     */
    public boolean unlockBalance(Integer walletId, BigDecimal amount) {
        String sql = "UPDATE wallets SET locked_balance = GREATEST(0, locked_balance - ?), updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setBigDecimal(1, amount);
            stmt.setInt(2, walletId);
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors du déverrouillage du balance: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Récupère tous les wallets (utilise Stream)
     */
    public Stream<Wallet> findAllStream() {
        String sql = "SELECT id, user_id, balance, locked_balance, created_at, updated_at FROM wallets";
        List<Wallet> wallets = new ArrayList<>();
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                wallets.add(mapResultSetToWallet(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des wallets: " + e.getMessage());
            e.printStackTrace();
        }
        return wallets.stream();
    }

    private Wallet mapResultSetToWallet(ResultSet rs) {
        try {
            Wallet wallet = new Wallet();
            wallet.setId(rs.getInt("id"));
            wallet.setUserId(rs.getInt("user_id"));
            wallet.setBalance(rs.getBigDecimal("balance"));
            wallet.setLockedBalance(rs.getBigDecimal("locked_balance"));
            
            Timestamp createdAt = rs.getTimestamp("created_at");
            if (createdAt != null) {
                wallet.setCreatedAt(createdAt.toLocalDateTime());
            }
            
            Timestamp updatedAt = rs.getTimestamp("updated_at");
            if (updatedAt != null) {
                wallet.setUpdatedAt(updatedAt.toLocalDateTime());
            }
            
            return wallet;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du mapping du wallet", e);
        }
    }
}

