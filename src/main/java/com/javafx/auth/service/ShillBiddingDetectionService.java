package com.javafx.auth.service;

import com.javafx.auth.database.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Service pour détecter le shill bidding (patterns suspects)
 * Utilise un background worker avec threads
 */
public class ShillBiddingDetectionService {
    private ScheduledExecutorService scheduler;
    private boolean isRunning = false;

    public ShillBiddingDetectionService() {
        this.scheduler = Executors.newScheduledThreadPool(1);
    }

    /**
     * Démarre le background worker pour la détection
     */
    public void start() {
        if (isRunning) {
            return;
        }
        
        isRunning = true;
        
        // Analyse toutes les 5 minutes
        scheduler.scheduleAtFixedRate(() -> {
            try {
                analyzeBiddingPatterns();
            } catch (Exception e) {
                System.err.println("Erreur dans le shill bidding detection: " + e.getMessage());
                e.printStackTrace();
            }
        }, 0, 5, TimeUnit.MINUTES);
        
        System.out.println("Shill Bidding Detection Service démarré");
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
    }

    /**
     * Analyse les patterns d'enchères suspects
     */
    private void analyzeBiddingPatterns() {
        // Détecter les patterns suspects
        // 1. Self-bidding (vendeur qui enchère sur ses propres items)
        detectSelfBidding();
        
        // 2. Rapid bidding (trop d'enchères en peu de temps)
        detectRapidBidding();
        
        // 3. No-win pattern (enchère mais ne gagne jamais)
        detectNoWinPattern();
    }

    /**
     * Détecte le self-bidding
     */
    private void detectSelfBidding() {
        String sql = "SELECT b.id, b.item_id, b.bidder_id, i.seller_id " +
                     "FROM bids b " +
                     "JOIN items i ON b.item_id = i.id " +
                     "WHERE b.bidder_id = i.seller_id";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                int bidderId = rs.getInt("bidder_id");
                int itemId = rs.getInt("item_id");
                
                // Enregistrer le pattern suspect
                recordSuspiciousPattern(bidderId, itemId, 50.0, "SELF_BID");
                
                System.out.println("⚠️ Self-bidding détecté: User #" + bidderId + " sur Item #" + itemId);
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la détection du self-bidding: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Détecte le rapid bidding
     */
    private void detectRapidBidding() {
        // Enchères multiples dans un court laps de temps (ex: 10 enchères en 1 minute)
        String sql = "SELECT bidder_id, COUNT(*) as bid_count " +
                     "FROM bids " +
                     "WHERE created_at >= CURRENT_TIMESTAMP - INTERVAL '1 minute' " +
                     "GROUP BY bidder_id " +
                     "HAVING COUNT(*) > 10";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                int bidderId = rs.getInt("bidder_id");
                int bidCount = rs.getInt("bid_count");
                
                // Enregistrer le pattern suspect
                recordSuspiciousPattern(bidderId, null, 30.0, "RAPID_BIDDING");
                
                System.out.println("⚠️ Rapid bidding détecté: User #" + bidderId + " (" + bidCount + " enchères en 1 min)");
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la détection du rapid bidding: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Détecte le pattern "no-win" (enchère mais ne gagne jamais)
     */
    private void detectNoWinPattern() {
        // Utilisateurs avec beaucoup d'enchères mais aucune victoire
        String sql = "SELECT b.bidder_id, COUNT(*) as total_bids, " +
                     "COUNT(CASE WHEN b.status = 'WINNING' THEN 1 END) as wins " +
                     "FROM bids b " +
                     "GROUP BY b.bidder_id " +
                     "HAVING COUNT(*) > 20 AND COUNT(CASE WHEN b.status = 'WINNING' THEN 1 END) = 0";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                int bidderId = rs.getInt("bidder_id");
                int totalBids = rs.getInt("total_bids");
                
                // Enregistrer le pattern suspect
                recordSuspiciousPattern(bidderId, null, 25.0, "NO_WIN");
                
                System.out.println("⚠️ No-win pattern détecté: User #" + bidderId + " (" + totalBids + " enchères, 0 victoire)");
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la détection du no-win pattern: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Enregistre un pattern suspect dans la base de données
     */
    private void recordSuspiciousPattern(Integer userId, Integer itemId, Double score, String flag) {
        String sql = "INSERT INTO bidding_patterns (user_id, item_id, suspicious_score, flags) " +
                     "VALUES (?, ?, ?, ARRAY[?]) " +
                     "ON CONFLICT DO NOTHING";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            if (itemId != null) {
                stmt.setInt(2, itemId);
            } else {
                stmt.setNull(2, Types.INTEGER);
            }
            stmt.setDouble(3, score);
            stmt.setString(4, flag);
            
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Erreur lors de l'enregistrement du pattern suspect: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Récupère le score de suspicion d'un utilisateur (utilise Stream)
     */
    public double getSuspiciousScore(Integer userId) {
        String sql = "SELECT suspicious_score FROM bidding_patterns WHERE user_id = ?";
        List<Double> scores = new ArrayList<>();
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                scores.add(rs.getDouble("suspicious_score"));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération du score: " + e.getMessage());
            e.printStackTrace();
        }
        
        return scores.stream()
            .mapToDouble(Double::doubleValue)
            .max()
            .orElse(0.0);
    }
}

