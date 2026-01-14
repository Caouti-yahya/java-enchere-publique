package com.javafx.auth.dao;

import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.User;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
        String sql = "SELECT id, name, email, password, created_at, role, is_suspended, suspension_reason, suspended_at, suspended_by, ban_expires_at FROM users WHERE email = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToUser(rs);
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche de l'utilisateur: " + e.getMessage());
            e.printStackTrace();
        }
        
        return null;
    }

    /**
     * Trouve un utilisateur par son ID
     * @param id L'ID de l'utilisateur
     * @return User si trouvé, null sinon
     */
    public User findById(Integer id) {
        String sql = "SELECT id, name, email, password, created_at, role, is_suspended, suspension_reason, suspended_at, suspended_by, ban_expires_at FROM users WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToUser(rs);
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche de l'utilisateur: " + e.getMessage());
            e.printStackTrace();
        }
        
        return null;
    }

    /**
     * Récupère tous les utilisateurs
     * @return Liste de tous les utilisateurs
     */
    public List<User> findAll() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT id, name, email, password, created_at, role, is_suspended, suspension_reason, suspended_at, suspended_by, ban_expires_at FROM users ORDER BY created_at DESC";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                users.add(mapResultSetToUser(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des utilisateurs: " + e.getMessage());
            e.printStackTrace();
        }
        
        return users;
    }

    /**
     * Supprime un utilisateur
     * @param userId L'ID de l'utilisateur à supprimer
     * @return true si la suppression a réussi, false sinon
     */
    public boolean delete(Integer userId) {
        String sql = "DELETE FROM users WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors de la suppression de l'utilisateur: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }

    /**
     * Bannit un utilisateur temporairement
     * @param userId L'ID de l'utilisateur à bannir
     * @param expiresAt Date d'expiration du ban
     * @param reason Raison du ban
     * @param adminId ID de l'admin qui effectue le ban
     * @return true si le ban a réussi, false sinon
     */
    public boolean banUser(Integer userId, LocalDateTime expiresAt, String reason, Integer adminId) {
        String sql = "UPDATE users SET is_suspended = TRUE, suspension_reason = ?, suspended_at = CURRENT_TIMESTAMP, suspended_by = ?, ban_expires_at = ? WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, reason);
            if (adminId != null) {
                stmt.setInt(2, adminId);
            } else {
                stmt.setNull(2, Types.INTEGER);
            }
            if (expiresAt != null) {
                stmt.setTimestamp(3, Timestamp.valueOf(expiresAt));
            } else {
                stmt.setNull(3, Types.TIMESTAMP);
            }
            stmt.setInt(4, userId);
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors du ban de l'utilisateur: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }

    /**
     * Débannit un utilisateur
     * @param userId L'ID de l'utilisateur à débannir
     * @return true si le déban a réussi, false sinon
     */
    public boolean unbanUser(Integer userId) {
        String sql = "UPDATE users SET is_suspended = FALSE, ban_expires_at = NULL WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors du déban de l'utilisateur: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }

    /**
     * Vérifie si un utilisateur est actuellement banni
     * @param userId L'ID de l'utilisateur
     * @return true si l'utilisateur est banni, false sinon
     */
    public boolean isBanned(Integer userId) {
        String sql = "SELECT is_suspended, ban_expires_at FROM users WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                boolean isSuspended = rs.getBoolean("is_suspended");
                if (isSuspended) {
                    Timestamp banExpiresAt = rs.getTimestamp("ban_expires_at");
                    if (banExpiresAt != null) {
                        return LocalDateTime.now().isBefore(banExpiresAt.toLocalDateTime());
                    }
                    return true; // Suspension permanente
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la vérification du ban: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }

    /**
     * Mappe un ResultSet vers un objet User
     */
    private User mapResultSetToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("id"));
        user.setName(rs.getString("name"));
        user.setEmail(rs.getString("email"));
        user.setPassword(rs.getString("password"));
        
        Timestamp timestamp = rs.getTimestamp("created_at");
        if (timestamp != null) {
            user.setCreatedAt(timestamp.toLocalDateTime());
        }
        
        // Modération fields
        String roleStr = rs.getString("role");
        if (roleStr != null) {
            try {
                user.setRole(User.Role.valueOf(roleStr));
            } catch (IllegalArgumentException e) {
                user.setRole(User.Role.USER);
            }
        }
        
        user.setSuspended(rs.getBoolean("is_suspended"));
        user.setSuspensionReason(rs.getString("suspension_reason"));
        
        Timestamp suspendedAt = rs.getTimestamp("suspended_at");
        if (suspendedAt != null) {
            user.setSuspendedAt(suspendedAt.toLocalDateTime());
        }
        
        int suspendedBy = rs.getInt("suspended_by");
        if (!rs.wasNull()) {
            user.setSuspendedBy(suspendedBy);
        }
        
        Timestamp banExpiresAt = rs.getTimestamp("ban_expires_at");
        if (banExpiresAt != null) {
            user.setBanExpiresAt(banExpiresAt.toLocalDateTime());
        }
        
        return user;
    }

    /**
     * Crée un nouvel utilisateur dans la base de données
     * @param user L'utilisateur à créer (le mot de passe doit déjà être hashé)
     * @return true si la création a réussi, false sinon
     */
    public boolean create(User user) {
        String sql = "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setString(1, user.getName());
            stmt.setString(2, user.getEmail());
            stmt.setString(3, user.getPassword());
            stmt.setString(4, user.getRole() != null ? user.getRole().name() : User.Role.USER.name());
            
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


