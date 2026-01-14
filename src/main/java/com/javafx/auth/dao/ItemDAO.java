package com.javafx.auth.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import com.javafx.auth.database.DatabaseConnection;
import com.javafx.auth.model.Item;
import com.javafx.auth.model.User;

/**
 * Data Access Object pour la gestion des items dans la base de données
 * Implémente toutes les opérations CRUD (Create, Read, Update, Delete)
 */
public class ItemDAO {
    private DatabaseConnection dbConnection;

    public ItemDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }

    /**
     * Crée un nouvel item dans la base de données
     * @param item L'item à créer
     * @return true si la création a réussi, false sinon
     */
    public boolean create(Item item) {
        return create(item, 168); // Default: 7 days
    }
    
    /**
     * Crée un nouvel item dans la base de données avec durée d'enchère personnalisée
     * @param item L'item à créer
     * @param auctionDurationHours Durée de l'enchère en heures
     * @return true si la création a réussi, false sinon
     */
    public boolean create(Item item, int auctionDurationHours) {
        // Date de début : maintenant (ou auction_start_time si PENDING)
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        java.time.LocalDateTime startTime = item.getAuctionStartTime() != null ? item.getAuctionStartTime() : now;
        java.time.LocalDateTime endTime = startTime.plusHours(auctionDurationHours);
        
        // Statut d'enchère (ACTIVE par défaut si non défini)
        Item.AuctionStatus status = item.getAuctionStatus() != null ? item.getAuctionStatus() : Item.AuctionStatus.ACTIVE;
        
        String sql = "INSERT INTO items (title, description, image_url, price, category_id, seller_id, " +
                     "auction_status, start_price, auction_start_time, auction_end_time, version) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?::VARCHAR, ?, ?, ?, 0)";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, item.getTitle());
            
            // Gérer les valeurs NULL pour description et image_url
            if (item.getDescription() != null && !item.getDescription().trim().isEmpty()) {
                stmt.setString(2, item.getDescription());
            } else {
                stmt.setNull(2, Types.VARCHAR);
            }
            
            if (item.getImageUrl() != null && !item.getImageUrl().trim().isEmpty()) {
                stmt.setString(3, item.getImageUrl());
            } else {
                stmt.setNull(3, Types.VARCHAR);
            }
            
            stmt.setBigDecimal(4, item.getPrice());
            
            if (item.getCategoryId() != null) {
                stmt.setInt(5, item.getCategoryId());
            } else {
                stmt.setNull(5, Types.INTEGER);
            }
            
            stmt.setInt(6, item.getSellerId());
            
            // Paramètres d'enchère : utiliser le prix comme prix de départ
            // current_bid reste NULL jusqu'à la première enchère
            stmt.setString(7, status.name());
            stmt.setBigDecimal(8, item.getPrice());
            stmt.setTimestamp(9, Timestamp.valueOf(startTime));
            stmt.setTimestamp(10, Timestamp.valueOf(endTime));

            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                // Récupérer l'ID généré
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    item.setId(generatedKeys.getInt(1));
                    // Définir les propriétés d'enchère sur l'objet item
                    item.setAuctionStatus(status);
                    item.setStartPrice(item.getPrice());
                    item.setCurrentBid(null); // NULL jusqu'à la première enchère
                    item.setAuctionStartTime(startTime);
                    item.setAuctionEndTime(endTime);
                    item.setVersion(0);
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur SQL lors de la création de l'item: " + e.getMessage());
            System.err.println("SQL State: " + e.getSQLState());
            System.err.println("Error Code: " + e.getErrorCode());
            e.printStackTrace();
            // Propager l'erreur pour que le contrôleur puisse l'afficher
            throw new RuntimeException("Erreur lors de la création de l'item: " + e.getMessage(), e);
        }

        return false;
    }

    /**
     * Trouve un item par son ID
     * @param id L'ID de l'item
     * @return Item si trouvé, null sinon
     */
    public Item findById(Integer id) {
        String sql = "SELECT i.id, i.title, i.description, i.image_url, i.price, i.category_id, i.seller_id, i.created_at, " +
                     "u.name as seller_name, u.email as seller_email, " +
                     "i.auction_status, i.start_price, i.current_bid, i.current_bidder_id, " +
                     "i.auction_start_time, i.auction_end_time, i.soft_close_extension, i.version " +
                     "FROM items i " +
                     "LEFT JOIN users u ON i.seller_id = u.id " +
                     "WHERE i.id = ?";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToItem(rs);
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche de l'item: " + e.getMessage());
            e.printStackTrace();
        }

        return null;
    }

    /**
     * Récupère tous les items
     * @return Liste de tous les items
     */
    public List<Item> findAll() {
        List<Item> items = new ArrayList<>();
        String sql = "SELECT i.id, i.title, i.description, i.image_url, i.price, i.category_id, i.seller_id, i.created_at, " +
                     "u.name as seller_name, u.email as seller_email, " +
                     "c.name as category_name, " +
                     "i.auction_status, i.start_price, i.current_bid, i.current_bidder_id, " +
                     "i.auction_start_time, i.auction_end_time, i.soft_close_extension, i.version " +
                     "FROM items i " +
                     "LEFT JOIN users u ON i.seller_id = u.id " +
                     "LEFT JOIN categories c ON i.category_id = c.id " +
                     "ORDER BY i.created_at DESC";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                items.add(mapResultSetToItemWithCategory(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des items: " + e.getMessage());
            e.printStackTrace();
        }

        return items;
    }

    /**
     * Récupère tous les items d'un vendeur
     * @param sellerId L'ID du vendeur
     * @return Liste des items du vendeur
     */
    public List<Item> findBySellerId(Integer sellerId) {
        List<Item> items = new ArrayList<>();
        String sql = "SELECT i.id, i.title, i.description, i.image_url, i.price, i.category_id, i.seller_id, i.created_at, " +
                     "u.name as seller_name, u.email as seller_email, " +
                     "c.name as category_name, " +
                     "i.auction_status, i.start_price, i.current_bid, i.current_bidder_id, " +
                     "i.auction_start_time, i.auction_end_time, i.soft_close_extension, i.version " +
                     "FROM items i " +
                     "LEFT JOIN users u ON i.seller_id = u.id " +
                     "LEFT JOIN categories c ON i.category_id = c.id " +
                     "WHERE i.seller_id = ? " +
                     "ORDER BY i.created_at DESC";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, sellerId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                items.add(mapResultSetToItemWithCategory(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la récupération des items du vendeur: " + e.getMessage());
            e.printStackTrace();
        }

        return items;
    }

    /**
     * Recherche des items par mot-clé (titre et description)
     * @param keyword Le mot-clé de recherche
     * @return Liste des items correspondants
     */
    public List<Item> searchByKeyword(String keyword) {
        List<Item> items = new ArrayList<>();
        String sql = "SELECT i.id, i.title, i.description, i.image_url, i.price, i.category_id, i.seller_id, i.created_at, " +
                     "u.name as seller_name, u.email as seller_email, " +
                     "c.name as category_name, " +
                     "i.auction_status, i.start_price, i.current_bid, i.current_bidder_id, " +
                     "i.auction_start_time, i.auction_end_time, i.soft_close_extension, i.version " +
                     "FROM items i " +
                     "LEFT JOIN users u ON i.seller_id = u.id " +
                     "LEFT JOIN categories c ON i.category_id = c.id " +
                     "WHERE LOWER(i.title) LIKE LOWER(?) OR LOWER(i.description) LIKE LOWER(?) " +
                     "ORDER BY i.created_at DESC";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            String searchPattern = "%" + keyword + "%";
            stmt.setString(1, searchPattern);
            stmt.setString(2, searchPattern);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                items.add(mapResultSetToItemWithCategory(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur lors de la recherche d'items: " + e.getMessage());
            e.printStackTrace();
        }

        return items;
    }

    /**
     * Met à jour un item existant
     * @param item L'item à mettre à jour
     * @return true si la mise à jour a réussi, false sinon
     */
    public boolean update(Item item) {
        String sql = "UPDATE items SET title = ?, description = ?, image_url = ?, price = ?, category_id = ? WHERE id = ? AND seller_id = ?";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, item.getTitle());
            stmt.setString(2, item.getDescription());
            stmt.setString(3, item.getImageUrl());
            stmt.setBigDecimal(4, item.getPrice());
            
            if (item.getCategoryId() != null) {
                stmt.setInt(5, item.getCategoryId());
            } else {
                stmt.setNull(5, Types.INTEGER);
            }
            
            stmt.setInt(6, item.getId());
            stmt.setInt(7, item.getSellerId());

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors de la mise à jour de l'item: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    /**
     * Supprime un item de la base de données
     * @param id L'ID de l'item à supprimer
     * @param sellerId L'ID du vendeur (pour vérification de sécurité)
     * @return true si la suppression a réussi, false sinon
     */
    public boolean delete(Integer id, Integer sellerId) {
        String sql = "DELETE FROM items WHERE id = ? AND seller_id = ?";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            stmt.setInt(2, sellerId);

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors de la suppression de l'item: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    /**
     * Supprime un item de la base de données (méthode admin - sans vérification de vendeur)
     * @param id L'ID de l'item à supprimer
     * @return true si la suppression a réussi, false sinon
     */
    public boolean deleteByAdmin(Integer id) {
        String sql = "DELETE FROM items WHERE id = ?";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors de la suppression de l'item par admin: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    /**
     * Mappe un ResultSet vers un objet Item (sans catégorie)
     */
    private Item mapResultSetToItem(ResultSet rs) throws SQLException {
        Item item = new Item();
        item.setId(rs.getInt("id"));
        item.setTitle(rs.getString("title"));
        item.setDescription(rs.getString("description"));
        item.setImageUrl(rs.getString("image_url"));
        item.setPrice(rs.getBigDecimal("price"));
        
        int categoryId = rs.getInt("category_id");
        if (!rs.wasNull()) {
            item.setCategoryId(categoryId);
        }
        
        item.setSellerId(rs.getInt("seller_id"));

        Timestamp timestamp = rs.getTimestamp("created_at");
        if (timestamp != null) {
            item.setCreatedAt(timestamp.toLocalDateTime());
        }

        // Informations du vendeur
        User seller = new User();
        seller.setId(item.getSellerId());
        seller.setName(rs.getString("seller_name"));
        seller.setEmail(rs.getString("seller_email"));
        item.setSeller(seller);
        
        // Champs d'enchère (peuvent ne pas exister dans certaines requêtes)
        try {
            String auctionStatus = rs.getString("auction_status");
            if (auctionStatus != null) {
                item.setAuctionStatus(Item.AuctionStatus.valueOf(auctionStatus));
            }
            
            item.setStartPrice(rs.getBigDecimal("start_price"));
            item.setCurrentBid(rs.getBigDecimal("current_bid"));
            
            int bidderId = rs.getInt("current_bidder_id");
            if (!rs.wasNull()) {
                item.setCurrentBidderId(bidderId);
            }
            
            Timestamp startTime = rs.getTimestamp("auction_start_time");
            if (startTime != null) {
                item.setAuctionStartTime(startTime.toLocalDateTime());
            }
            
            Timestamp endTime = rs.getTimestamp("auction_end_time");
            if (endTime != null) {
                item.setAuctionEndTime(endTime.toLocalDateTime());
            }
            
            Timestamp softClose = rs.getTimestamp("soft_close_extension");
            if (softClose != null) {
                item.setSoftCloseExtension(softClose.toLocalDateTime());
            }
            
            item.setVersion(rs.getInt("version"));
        } catch (SQLException e) {
            // Ignorer si les colonnes n'existent pas
        }

        return item;
    }

    /**
     * Mappe un ResultSet vers un objet Item (avec catégorie)
     */
    private Item mapResultSetToItemWithCategory(ResultSet rs) throws SQLException {
        Item item = mapResultSetToItem(rs);
        
        // Informations de la catégorie
        String categoryName = rs.getString("category_name");
        if (categoryName != null) {
            com.javafx.auth.model.Category category = new com.javafx.auth.model.Category();
            category.setId(item.getCategoryId());
            category.setName(categoryName);
            item.setCategory(category);
        }
        
        // Champs d'enchère
        try {
            String auctionStatus = rs.getString("auction_status");
            if (auctionStatus != null) {
                item.setAuctionStatus(Item.AuctionStatus.valueOf(auctionStatus));
            }
            
            item.setStartPrice(rs.getBigDecimal("start_price"));
            item.setCurrentBid(rs.getBigDecimal("current_bid"));
            
            int bidderId = rs.getInt("current_bidder_id");
            if (!rs.wasNull()) {
                item.setCurrentBidderId(bidderId);
            }
            
            Timestamp startTime = rs.getTimestamp("auction_start_time");
            if (startTime != null) {
                item.setAuctionStartTime(startTime.toLocalDateTime());
            }
            
            Timestamp endTime = rs.getTimestamp("auction_end_time");
            if (endTime != null) {
                item.setAuctionEndTime(endTime.toLocalDateTime());
            }
            
            Timestamp softClose = rs.getTimestamp("soft_close_extension");
            if (softClose != null) {
                item.setSoftCloseExtension(softClose.toLocalDateTime());
            }
            
            item.setVersion(rs.getInt("version"));
        } catch (SQLException e) {
            // Ignorer si les colonnes n'existent pas encore
        }

        return item;
    }
    
    /**
     * Met à jour un item avec version (optimistic locking)
     */
    public boolean updateWithVersion(Item item) {
        String sql = "UPDATE items SET title = ?, description = ?, price = ?, category_id = ?, " +
                     "current_bid = ?, current_bidder_id = ?, version = version + 1 " +
                     "WHERE id = ? AND seller_id = ? AND version = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, item.getTitle());
            stmt.setString(2, item.getDescription());
            stmt.setBigDecimal(3, item.getPrice());
            
            if (item.getCategoryId() != null) {
                stmt.setInt(4, item.getCategoryId());
            } else {
                stmt.setNull(4, Types.INTEGER);
            }
            
            if (item.getCurrentBid() != null) {
                stmt.setBigDecimal(5, item.getCurrentBid());
            } else {
                stmt.setNull(5, Types.DECIMAL);
            }
            
            if (item.getCurrentBidderId() != null) {
                stmt.setInt(6, item.getCurrentBidderId());
            } else {
                stmt.setNull(6, Types.INTEGER);
            }
            
            stmt.setInt(7, item.getId());
            stmt.setInt(8, item.getSellerId());
            stmt.setInt(9, item.getVersion());
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors de la mise à jour avec version: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Met à jour l'heure de fin de l'enchère (anti-sniping)
     */
    public boolean updateAuctionEndTime(Integer itemId, java.time.LocalDateTime newEndTime) {
        String sql = "UPDATE items SET soft_close_extension = ? WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setTimestamp(1, java.sql.Timestamp.valueOf(newEndTime));
            stmt.setInt(2, itemId);
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lors de la mise à jour de l'heure de fin: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }
}


