package com.javafx.auth.dao;

import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.Notification;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * DAO pour la gestion des notifications avec Streams
 */
public class NotificationDAO {
    private DatabaseConnection dbConnection;

    public NotificationDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }

    public boolean create(Notification notification) {
        String sql = "INSERT INTO notifications (user_id, type, title, message, related_item_id) " +
                     "VALUES (?, ?::VARCHAR, ?, ?, ?)";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, notification.getUserId());
            stmt.setString(2, notification.getType().name());
            stmt.setString(3, notification.getTitle());
            stmt.setString(4, notification.getMessage());
            
            if (notification.getRelatedItemId() != null) {
                stmt.setInt(5, notification.getRelatedItemId());
            } else {
                stmt.setNull(5, Types.INTEGER);
            }
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    notification.setId(generatedKeys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la création de la notification: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    public List<Notification> findByUserId(Integer userId) {
        List<Notification> notifications = new ArrayList<>();
        String sql = "SELECT id, user_id, type, title, message, related_item_id, is_read, created_at " +
                     "FROM notifications WHERE user_id = ? ORDER BY created_at DESC";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                notifications.add(mapResultSetToNotification(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des notifications: " + e.getMessage());
            e.printStackTrace();
        }
        return notifications;
    }

    public Stream<Notification> findByUserIdStream(Integer userId) {
        String sql = "SELECT id, user_id, type, title, message, related_item_id, is_read, created_at " +
                     "FROM notifications WHERE user_id = ? ORDER BY created_at DESC";
        List<Notification> notifications = new ArrayList<>();
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                notifications.add(mapResultSetToNotification(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des notifications: " + e.getMessage());
            e.printStackTrace();
        }
        return notifications.stream();
    }

    public long countUnreadNotifications(Integer userId) {
        return findByUserIdStream(userId)
            .filter(n -> !n.isRead())
            .count();
    }

    public boolean markAsRead(Integer notificationId) {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, notificationId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors de la mise à jour de la notification: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    private Notification mapResultSetToNotification(ResultSet rs) {
        try {
            Notification notification = new Notification();
            notification.setId(rs.getInt("id"));
            notification.setUserId(rs.getInt("user_id"));
            notification.setType(Notification.NotificationType.valueOf(rs.getString("type")));
            notification.setTitle(rs.getString("title"));
            notification.setMessage(rs.getString("message"));
            
            int itemId = rs.getInt("related_item_id");
            if (!rs.wasNull()) {
                notification.setRelatedItemId(itemId);
            }
            
            notification.setRead(rs.getBoolean("is_read"));
            
            Timestamp createdAt = rs.getTimestamp("created_at");
            if (createdAt != null) {
                notification.setCreatedAt(createdAt.toLocalDateTime());
            }
            
            return notification;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du mapping de la notification", e);
        }
    }
}

