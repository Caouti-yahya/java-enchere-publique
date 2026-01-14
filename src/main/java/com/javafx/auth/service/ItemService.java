package com.javafx.auth.service;

import java.math.BigDecimal;
import java.util.List;

import com.javafx.auth.dao.CategoryDAO;
import com.javafx.auth.dao.ItemDAO;
import com.javafx.auth.model.Category;
import com.javafx.auth.model.Item;

/**
 * Service pour la gestion des items
 * Fournit la logique métier pour les opérations sur les items
 */
public class ItemService {
    private final ItemDAO itemDAO;
    private final CategoryDAO categoryDAO;

    public ItemService() {
        this.itemDAO = new ItemDAO();
        this.categoryDAO = new CategoryDAO();
    }

    /**
     * Crée un nouvel Item
     * @param title Le titre de l'Item
     * @param description La description de l'Item
     * @param price Le prix de l'Item
     * @param categoryId L'ID de la catégorie
     * @param sellerId L'ID du vendeur
     * @return Item créé si succès, null sinon
     * @throws IllegalArgumentException si les paramètres sont invalides
     */
    public Item createItem(String title, String description, String imageUrl, BigDecimal price, Integer categoryId, Integer sellerId) {
        return createItem(title, description, imageUrl, price, categoryId, sellerId, Item.AuctionStatus.ACTIVE, 168); // Default: 7 days
    }
    
    /**
     * Crée un nouvel Item avec statut et durée d'enchère personnalisés
     * @param title Le titre de l'Item
     * @param description La description de l'Item
     * @param imageUrl URL de l'image
     * @param price Le prix de l'Item
     * @param categoryId L'ID de la catégorie
     * @param sellerId L'ID du vendeur
     * @param auctionStatus Le statut initial de l'enchère (ACTIVE ou PENDING)
     * @param auctionDurationHours La durée de l'enchère en heures
     * @return Item créé si succès, null sinon
     * @throws IllegalArgumentException si les paramètres sont invalides
     */
    public Item createItem(String title, String description, String imageUrl, BigDecimal price, Integer categoryId, Integer sellerId, Item.AuctionStatus auctionStatus, int auctionDurationHours) {
        // Validation
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Le titre est obligatoire");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le prix doit être positif");
        }
        if (sellerId == null) {
            throw new IllegalArgumentException("L'ID du vendeur est obligatoire");
        }
        if (auctionStatus == null) {
            auctionStatus = Item.AuctionStatus.ACTIVE;
        }
        if (auctionDurationHours < 1) {
            throw new IllegalArgumentException("La durée de l'enchère doit être d'au moins 1 heure");
        }

        Item item = new Item(title.trim(), description, price, categoryId, sellerId);
        item.setImageUrl(imageUrl);
        item.setAuctionStatus(auctionStatus);
        
        try {
            if (itemDAO.create(item, auctionDurationHours)) {
                return item;
            }
        } catch (RuntimeException e) {
            // Re-lancer l'exception pour que le contrôleur puisse l'afficher
            throw e;
        }
        
        return null;
    }

    /**
     * Met à jour un Item
     * @param item L'Item à mettre à jour
     * @return true si la mise à jour a réussi
     * @throws IllegalArgumentException si les paramètres sont invalides
     */
    public boolean updateItem(Item item) {
        if (item.getId() == null) {
            throw new IllegalArgumentException("L'ID de l'Item est obligatoire pour la mise à jour");
        }
        if (item.getTitle() == null || item.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Le titre est obligatoire");
        }
        if (item.getPrice() == null || item.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le prix doit être positif");
        }

        return itemDAO.update(item);
    }

    /**
     * Supprime un Item
     * @param itemId L'ID de l'Item
     * @param sellerId L'ID du vendeur (pour vérification)
     * @return true si la suppression a réussi
     */
    public boolean deleteItem(Integer itemId, Integer sellerId) {
        return itemDAO.delete(itemId, sellerId);
    }

    /**
     * Récupère tous les items
     * @return Liste de tous les items
     */
    public List<Item> getAllItems() {
        return itemDAO.findAll();
    }

    /**
     * Récupère un Item par son ID
     * @param id L'ID de l'Item
     * @return Item si trouvé, null sinon
     */
    public Item getItemById(Integer id) {
        return itemDAO.findById(id);
    }

    /**
     * Récupère tous les items d'un vendeur
     * @param sellerId L'ID du vendeur
     * @return Liste des items du vendeur
     */
    public List<Item> getItemsBySeller(Integer sellerId) {
        return itemDAO.findBySellerId(sellerId);
    }

    /**
     * Recherche des items par mot-clé
     * @param keyword Le mot-clé de recherche
     * @return Liste des items correspondants
     */
    public List<Item> searchItems(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllItems();
        }
        return itemDAO.searchByKeyword(keyword.trim());
    }

    /**
     * Récupère toutes les catégories
     * @return Liste de toutes les catégories
     */
    public List<Category> getAllCategories() {
        return categoryDAO.findAll();
    }

    /**
     * Récupère une catégorie par son ID
     * @param id L'ID de la catégorie
     * @return Category si trouvée, null sinon
     */
    public Category getCategoryById(Integer id) {
        return categoryDAO.findById(id);
    }

    /**
     * Crée une nouvelle catégorie
     * @param name Le nom de la catégorie
     * @param description La description de la catégorie
     * @return Category créée si succès, null sinon
     * @throws IllegalArgumentException si les paramètres sont invalides
     */
    public Category createCategory(String name, String description) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Le nom de la catégorie est obligatoire");
        }

        Category category = new Category(name.trim(), description != null ? description.trim() : null);
        return categoryDAO.create(category);
    }
}
