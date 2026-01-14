package com.javafx.auth.service;

import java.util.List;

import com.javafx.auth.dao.DisputeDAO;
import com.javafx.auth.model.Dispute;

/**
 * Service pour la gestion des disputes
 */
public class DisputeService {
    private DisputeDAO disputeDAO;

    public DisputeService() {
        this.disputeDAO = new DisputeDAO();
    }

    /**
     * Crée une dispute
     */
    public boolean createDispute(Integer itemId, Integer buyerId, Integer sellerId, String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("La raison est obligatoire");
        }
        
        Dispute dispute = new Dispute(itemId, buyerId, sellerId, reason.trim());
        return disputeDAO.create(dispute);
    }

    /**
     * Récupère les disputes d'un utilisateur
     */
    public List<Dispute> getDisputesByUser(Integer userId) {
        return disputeDAO.findByUserId(userId);
    }

    /**
     * Récupère toutes les disputes (admin)
     */
    public List<Dispute> getAllDisputes() {
        return disputeDAO.findAll();
    }

    /**
     * Résout une dispute
     */
    public boolean resolveDispute(Integer disputeId, Dispute.DisputeStatus status, String resolution) {
        return disputeDAO.updateStatus(disputeId, status, resolution);
    }
}

