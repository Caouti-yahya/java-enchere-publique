package com.javafx.auth.dao;

import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.Review;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO pour la gestion des reviews avec Streams
 */
public class ReviewDAO {
    private DatabaseConnection dbConnection;

    public ReviewDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }

    public boolean create(Review review) {
        String sql = "INSERT INTO reviews (reviewer_id, reviewed_user_id, item_id, rating, comment) " +
                     "VALUES (?, ?, ?, ?, ?)";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, review.getReviewerId());
            stmt.setInt(2, review.getReviewedUserId());
            stmt.setInt(3, review.getItemId());
            stmt.setInt(4, review.getRating());
            stmt.setString(5, review.getComment());
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    review.setId(generatedKeys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la création de l'avis: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    public List<Review> findByReviewedUserId(Integer reviewedUserId) {
        List<Review> reviews = new ArrayList<>();
        String sql = "SELECT id, reviewer_id, reviewed_user_id, item_id, rating, comment, created_at " +
                     "FROM reviews WHERE reviewed_user_id = ? ORDER BY created_at DESC";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, reviewedUserId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                reviews.add(mapResultSetToReview(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des avis: " + e.getMessage());
            e.printStackTrace();
        }
        return reviews;
    }

    /**
     * Calcule la réputation moyenne d'un utilisateur (utilise Stream)
     */
    public double calculateAverageRating(Integer reviewedUserId) {
        String sql = "SELECT rating FROM reviews WHERE reviewed_user_id = ?";
        List<Integer> ratings = new ArrayList<>();
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, reviewedUserId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                ratings.add(rs.getInt("rating"));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors du calcul de la réputation: " + e.getMessage());
            e.printStackTrace();
        }
        
        return ratings.stream()
            .mapToInt(Integer::intValue)
            .average()
            .orElse(0.0);
    }

    private Review mapResultSetToReview(ResultSet rs) {
        try {
            Review review = new Review();
            review.setId(rs.getInt("id"));
            review.setReviewerId(rs.getInt("reviewer_id"));
            review.setReviewedUserId(rs.getInt("reviewed_user_id"));
            review.setItemId(rs.getInt("item_id"));
            review.setRating(rs.getInt("rating"));
            review.setComment(rs.getString("comment"));
            
            Timestamp createdAt = rs.getTimestamp("created_at");
            if (createdAt != null) {
                review.setCreatedAt(createdAt.toLocalDateTime());
            }
            
            return review;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du mapping de l'avis", e);
        }
    }
}

