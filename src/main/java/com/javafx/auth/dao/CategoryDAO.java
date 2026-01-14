package com.javafx.auth.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.Category;

/**
 * Data Access Object pour la gestion des catégories dans la base de données
 */
public class CategoryDAO {
    private DatabaseConnection dbConnection;

    public CategoryDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }

    /**
     * Récupère toutes les catégories
     * @return Liste de toutes les catégories
     */
    public List<Category> findAll() {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT id, name, description, created_at FROM categories ORDER BY name";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Category category = new Category();
                category.setId(rs.getInt("id"));
                category.setName(rs.getString("name"));
                category.setDescription(rs.getString("description"));

                Timestamp timestamp = rs.getTimestamp("created_at");
                if (timestamp != null) {
                    category.setCreatedAt(timestamp.toLocalDateTime());
                }

                categories.add(category);
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des catégories: " + e.getMessage());
            e.printStackTrace();
        }

        return categories;
    }

    /**
     * Trouve une catégorie par son ID
     * @param id L'ID de la catégorie
     * @return Category si trouvée, null sinon
     */
    public Category findById(Integer id) {
        String sql = "SELECT id, name, description, created_at FROM categories WHERE id = ?";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                Category category = new Category();
                category.setId(rs.getInt("id"));
                category.setName(rs.getString("name"));
                category.setDescription(rs.getString("description"));

                Timestamp timestamp = rs.getTimestamp("created_at");
                if (timestamp != null) {
                    category.setCreatedAt(timestamp.toLocalDateTime());
                }

                return category;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche de la catégorie: " + e.getMessage());
            e.printStackTrace();
        }

        return null;
    }

    /**
     * Trouve une catégorie par son nom
     * @param name Le nom de la catégorie
     * @return Category si trouvée, null sinon
     */
    public Category findByName(String name) {
        String sql = "SELECT id, name, description, created_at FROM categories WHERE name = ?";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, name);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                Category category = new Category();
                category.setId(rs.getInt("id"));
                category.setName(rs.getString("name"));
                category.setDescription(rs.getString("description"));

                Timestamp timestamp = rs.getTimestamp("created_at");
                if (timestamp != null) {
                    category.setCreatedAt(timestamp.toLocalDateTime());
                }

                return category;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche de la catégorie: " + e.getMessage());
            e.printStackTrace();
        }

        return null;
    }

    /**
     * Crée une nouvelle catégorie
     * @param category La catégorie à créer
     * @return Category créée avec ID si succès, null sinon
     */
    public Category create(Category category) {
        // Vérifier si une catégorie avec le même nom existe déjà
        if (findByName(category.getName()) != null) {
            System.err.println("Une catégorie avec ce nom existe déjà");
            return null;
        }

        String sql = "INSERT INTO categories (name, description, created_at) VALUES (?, ?, NOW()) RETURNING id";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, category.getName());
            stmt.setString(2, category.getDescription());

            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                category.setId(rs.getInt("id"));
                category.setCreatedAt(java.time.LocalDateTime.now());
                return category;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la création de la catégorie: " + e.getMessage());
            e.printStackTrace();
        }

        return null;
    }
}


