package com.javafx.auth.dao;

import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.ChatMessage;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO pour la gestion des messages de chat
 */
public class ChatMessageDAO {
    private DatabaseConnection dbConnection;

    public ChatMessageDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }

    /**
     * Crée un message de chat
     */
    public boolean create(ChatMessage message) {
        String sql = "INSERT INTO chat_messages (item_id, sender_id, message) VALUES (?, ?, ?)";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, message.getItemId());
            stmt.setInt(2, message.getSenderId());
            stmt.setString(3, message.getMessage());
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    message.setId(generatedKeys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la création du message: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Récupère tous les messages d'un item
     */
    public List<ChatMessage> findByItemId(Integer itemId) {
        List<ChatMessage> messages = new ArrayList<>();
        String sql = "SELECT cm.id, cm.item_id, cm.sender_id, cm.message, cm.created_at, " +
                     "u.id as user_id, u.name as user_name, u.email as user_email " +
                     "FROM chat_messages cm " +
                     "JOIN users u ON cm.sender_id = u.id " +
                     "WHERE cm.item_id = ? " +
                     "ORDER BY cm.created_at ASC";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, itemId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                ChatMessage message = new ChatMessage();
                message.setId(rs.getInt("id"));
                message.setItemId(rs.getInt("item_id"));
                message.setSenderId(rs.getInt("sender_id"));
                message.setMessage(rs.getString("message"));
                
                Timestamp createdAt = rs.getTimestamp("created_at");
                if (createdAt != null) {
                    message.setCreatedAt(createdAt.toLocalDateTime());
                }
                
                // Informations de l'expéditeur
                com.javafx.auth.model.User sender = new com.javafx.auth.model.User();
                sender.setId(rs.getInt("user_id"));
                sender.setName(rs.getString("user_name"));
                sender.setEmail(rs.getString("user_email"));
                message.setSender(sender);
                
                messages.add(message);
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des messages: " + e.getMessage());
            e.printStackTrace();
        }
        
        return messages;
    }
}

