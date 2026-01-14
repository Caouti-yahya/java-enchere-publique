package com.javafx.auth.dao;

import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.Transaction;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * DAO pour la gestion des transactions (Ledger) avec utilisation de Streams
 */
public class TransactionDAO {
    private DatabaseConnection dbConnection;

    public TransactionDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }

    /**
     * Crée une transaction (non-destructible ledger entry)
     */
    public boolean create(Transaction transaction) {
        String sql = "INSERT INTO transactions (wallet_id, transaction_type, amount, balance_before, " +
                     "balance_after, related_item_id, related_bid_id, description) " +
                     "VALUES (?, ?::VARCHAR, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, transaction.getWalletId());
            stmt.setString(2, transaction.getTransactionType().name());
            stmt.setBigDecimal(3, transaction.getAmount());
            stmt.setBigDecimal(4, transaction.getBalanceBefore());
            stmt.setBigDecimal(5, transaction.getBalanceAfter());
            
            if (transaction.getRelatedItemId() != null) {
                stmt.setInt(6, transaction.getRelatedItemId());
            } else {
                stmt.setNull(6, Types.INTEGER);
            }
            
            if (transaction.getRelatedBidId() != null) {
                stmt.setInt(7, transaction.getRelatedBidId());
            } else {
                stmt.setNull(7, Types.INTEGER);
            }
            
            stmt.setString(8, transaction.getDescription());
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    transaction.setId(generatedKeys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la création de la transaction: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Récupère toutes les transactions d'un wallet
     */
    public List<Transaction> findByWalletId(Integer walletId) {
        List<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT id, wallet_id, transaction_type, amount, balance_before, balance_after, " +
                     "related_item_id, related_bid_id, description, created_at " +
                     "FROM transactions WHERE wallet_id = ? ORDER BY created_at DESC";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, walletId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                transactions.add(mapResultSetToTransaction(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des transactions: " + e.getMessage());
            e.printStackTrace();
        }
        return transactions;
    }

    /**
     * Récupère les transactions d'un wallet en Stream
     */
    public Stream<Transaction> findByWalletIdStream(Integer walletId) {
        String sql = "SELECT id, wallet_id, transaction_type, amount, balance_before, balance_after, " +
                     "related_item_id, related_bid_id, description, created_at " +
                     "FROM transactions WHERE wallet_id = ? ORDER BY created_at DESC";
        List<Transaction> transactions = new ArrayList<>();
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, walletId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                transactions.add(mapResultSetToTransaction(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des transactions: " + e.getMessage());
            e.printStackTrace();
        }
        return transactions.stream();
    }

    /**
     * Récupère les transactions par type
     */
    public List<Transaction> findByType(Transaction.TransactionType type) {
        List<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT id, wallet_id, transaction_type, amount, balance_before, balance_after, " +
                     "related_item_id, related_bid_id, description, created_at " +
                     "FROM transactions WHERE transaction_type = ? ORDER BY created_at DESC";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, type.name());
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                transactions.add(mapResultSetToTransaction(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des transactions: " + e.getMessage());
            e.printStackTrace();
        }
        return transactions;
    }

    /**
     * Calcule le total des transactions d'un type pour un wallet (utilise Stream)
     */
    public BigDecimal calculateTotalByType(Integer walletId, Transaction.TransactionType type) {
        return findByWalletIdStream(walletId)
            .filter(t -> t.getTransactionType() == type)
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Transaction mapResultSetToTransaction(ResultSet rs) {
        try {
            Transaction transaction = new Transaction();
            transaction.setId(rs.getInt("id"));
            transaction.setWalletId(rs.getInt("wallet_id"));
            transaction.setTransactionType(
                Transaction.TransactionType.valueOf(rs.getString("transaction_type"))
            );
            transaction.setAmount(rs.getBigDecimal("amount"));
            transaction.setBalanceBefore(rs.getBigDecimal("balance_before"));
            transaction.setBalanceAfter(rs.getBigDecimal("balance_after"));
            
            int itemId = rs.getInt("related_item_id");
            if (!rs.wasNull()) {
                transaction.setRelatedItemId(itemId);
            }
            
            int bidId = rs.getInt("related_bid_id");
            if (!rs.wasNull()) {
                transaction.setRelatedBidId(bidId);
            }
            
            transaction.setDescription(rs.getString("description"));
            
            Timestamp createdAt = rs.getTimestamp("created_at");
            if (createdAt != null) {
                transaction.setCreatedAt(createdAt.toLocalDateTime());
            }
            
            return transaction;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du mapping de la transaction", e);
        }
    }
}

