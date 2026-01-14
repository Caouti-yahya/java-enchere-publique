package com.javafx.auth.service;

import com.javafx.auth.dao.WatchlistDAO;
import com.javafx.auth.model.Item;

import java.util.List;

/**
 * Service pour la gestion des watchlists
 */
public class WatchlistService {
    private WatchlistDAO watchlistDAO;

    public WatchlistService() {
        this.watchlistDAO = new WatchlistDAO();
    }

    /**
     * Ajoute un item à la watchlist
     */
    public boolean addToWatchlist(Integer userId, Integer itemId) {
        return watchlistDAO.addToWatchlist(userId, itemId);
    }

    /**
     * Retire un item de la watchlist
     */
    public boolean removeFromWatchlist(Integer userId, Integer itemId) {
        return watchlistDAO.removeFromWatchlist(userId, itemId);
    }

    /**
     * Vérifie si un item est dans la watchlist
     */
    public boolean isInWatchlist(Integer userId, Integer itemId) {
        return watchlistDAO.isInWatchlist(userId, itemId);
    }

    /**
     * Récupère tous les items de la watchlist
     */
    public List<Item> getWatchlistItems(Integer userId) {
        return watchlistDAO.getWatchlistItems(userId);
    }
    
    /**
     * Vérifie si la table watchlists existe dans la base de données
     */
    public boolean tableExists() {
        return watchlistDAO.tableExists();
    }
}

