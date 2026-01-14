package com.javafx.auth.dao;

import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.User;

import java.sql.*;

/**
 * Data Access Object pour la gestion des utilisateurs dans la base de données
 */
public class UserDAO {
    private DatabaseConnection dbConnection;

    public UserDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }

    /**
     * Trouve un utilisateur par son email
     * @param email L'email de l'utilisateur
     * @return User si trouvé, null sinon
     */
    public User findByEmail(String email) {
        String sql = "SELECT id, name, email, password, created_at FROM users WHERE email = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setName(rs.getString("name"));
                user.setEmail(rs.getString("email"));
                user.setPassword(rs.getString("password"));
                
                Timestamp timestamp = rs.getTimestamp("created_at");
                if (timestamp != null) {
                    user.setCreatedAt(timestamp.toLocalDateTime());
                }
                
                return user;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche de l'utilisateur: " + e.getMessage());
            e.printStackTrace();
        }
        
        return null;
    }

    /**
     * Crée un nouvel utilisateur dans la base de données
     * @param user L'utilisateur à créer (le mot de passe doit déjà être hashé)
     * @return true si la création a réussi, false sinon
     */
    public boolean create(User user) {
        String sql = "INSERT INTO users (name, email, password) VALUES (?, ?, ?)";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setString(1, user.getName());
            stmt.setString(2, user.getEmail());
            stmt.setString(3, user.getPassword());
            
            int rowsAffected = stmt.executeUpdate();
            
            if (rowsAffected > 0) {
                // Récupérer l'ID généré
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    user.setId(generatedKeys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la création de l'utilisateur: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }

    /**
     * Vérifie si un email existe déjà dans la base de données
     * @param email L'email à vérifier
     * @return true si l'email existe, false sinon
     */
    public boolean emailExists(String email) {
        return findByEmail(email) != null;
    }
}


