package com.javafx.auth.service;

import com.javafx.auth.dao.BidDAO;
import com.javafx.auth.dao.ItemDAO;
import com.javafx.auth.dao.UserDAO;
import com.javafx.auth.model.Bid;
import com.javafx.auth.model.Item;
import com.javafx.auth.model.User;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service pour les opérations administratives
 */
public class AdminService {
    private UserDAO userDAO;
    private BidDAO bidDAO;
    private ItemDAO itemDAO;
    private WalletService walletService;
    private NotificationService notificationService;

    public AdminService() {
        this.userDAO = new UserDAO();
        this.bidDAO = new BidDAO();
        this.itemDAO = new ItemDAO();
        this.walletService = new WalletService();
        this.notificationService = new NotificationService();
    }

    /**
     * Récupère tous les utilisateurs
     */
    public List<User> getAllUsers() {
        return userDAO.findAll();
    }

    /**
     * Supprime un utilisateur
     * @param userId ID de l'utilisateur à supprimer
     * @return true si la suppression a réussi
     */
    public boolean deleteUser(Integer userId) {
        // La suppression en cascade gère automatiquement les dépendances
        return userDAO.delete(userId);
    }

    /**
     * Bannit un utilisateur temporairement
     * @param userId ID de l'utilisateur à bannir
     * @param durationDays Nombre de jours de ban
     * @param reason Raison du ban
     * @param adminId ID de l'admin qui effectue le ban
     * @return true si le ban a réussi
     */
    public boolean banUser(Integer userId, int durationDays, String reason, Integer adminId) {
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(durationDays);
        return userDAO.banUser(userId, expiresAt, reason, adminId);
    }

    /**
     * Débannit un utilisateur
     * @param userId ID de l'utilisateur à débannir
     * @return true si le déban a réussi
     */
    public boolean unbanUser(Integer userId) {
        return userDAO.unbanUser(userId);
    }

    /**
     * Annule une enchère et notifie l'utilisateur
     * @param bidId ID de l'enchère à annuler
     * @param adminId ID de l'admin qui annule
     * @return true si l'annulation a réussi
     */
    public boolean cancelBid(Integer bidId, Integer adminId) {
        Optional<Bid> bidOpt = bidDAO.findById(bidId);
        if (!bidOpt.isPresent()) {
            return false;
        }

        Bid bid = bidOpt.get();
        
        // Vérifier si l'enchère est déjà annulée
        if (bid.getStatus() == Bid.BidStatus.REFUNDED) {
            return false;
        }

        // Rembourser l'utilisateur
        BigDecimal refundAmount = bid.getAmount();
        if (bid.isProxyBid() && bid.getProxyMaxAmount() != null) {
            // Pour les proxy bids, on rembourse le montant maximum
            refundAmount = bid.getProxyMaxAmount();
        }

        // Rembourser le solde verrouillé
        walletService.unlockAndRefundBid(bid.getBidderId(), refundAmount, bid.getItemId(), bid.getId());

        // Marquer l'enchère comme annulée
        if (!bidDAO.cancel(bidId)) {
            return false;
        }

        // Mettre à jour le statut dans l'objet
        bid.setStatus(Bid.BidStatus.REFUNDED);

        // Récupérer les détails de l'item pour la notification
        Item item = itemDAO.findById(bid.getItemId());
        String itemTitle = item != null ? item.getTitle() : "Item #" + bid.getItemId();

        // Si c'était l'enchère gagnante, mettre à jour l'item
        if (item != null && item.getCurrentBidderId() != null && item.getCurrentBidderId().equals(bid.getBidderId())) {
            // Trouver la prochaine meilleure enchère
            List<Bid> itemBids = bidDAO.findByItemId(bid.getItemId());
            Optional<Bid> nextBestBid = itemBids.stream()
                .filter(b -> !b.getId().equals(bidId))
                .filter(b -> b.getStatus() == Bid.BidStatus.ACTIVE || b.getStatus() == Bid.BidStatus.WINNING)
                .max((b1, b2) -> b1.getAmount().compareTo(b2.getAmount()));

            if (nextBestBid.isPresent()) {
                Bid newWinningBid = nextBestBid.get();
                item.setCurrentBid(newWinningBid.getAmount());
                item.setCurrentBidderId(newWinningBid.getBidderId());
                itemDAO.update(item);
                bidDAO.updateStatus(newWinningBid.getId(), Bid.BidStatus.WINNING);
            } else {
                // Plus d'enchères, remettre au prix de départ
                item.setCurrentBid(item.getStartPrice());
                item.setCurrentBidderId(null);
                itemDAO.update(item);
            }
        }

        // Notifier l'utilisateur
        notificationService.notifyBidCancelled(
            bid.getBidderId(),
            bid.getItemId(),
            itemTitle,
            "Votre enchère a été annulée par un administrateur"
        );

        return true;
    }

    /**
     * Récupère toutes les enchères
     */
    public List<Bid> getAllBids() {
        return bidDAO.findAll();
    }

    /**
     * Récupère les enchères d'un item
     */
    public List<Bid> getBidsByItemId(Integer itemId) {
        return bidDAO.findByItemId(itemId);
    }

    /**
     * Récupère tous les items
     */
    public List<Item> getAllItems() {
        return itemDAO.findAll();
    }

    /**
     * Supprime un item et rembourse tous les enchérisseurs
     * @param itemId ID de l'item à supprimer
     * @param adminId ID de l'admin qui supprime
     * @return true si la suppression a réussi
     */
    public boolean deleteItem(Integer itemId, Integer adminId) {
        Item item = itemDAO.findById(itemId);
        if (item == null) {
            return false;
        }

        String itemTitle = item.getTitle();

        // Récupérer toutes les enchères actives sur cet item
        List<Bid> activeBids = bidDAO.findByItemId(itemId).stream()
            .filter(b -> b.getStatus() == Bid.BidStatus.ACTIVE || b.getStatus() == Bid.BidStatus.WINNING)
            .collect(java.util.stream.Collectors.toList());

        // Rembourser tous les enchérisseurs
        for (Bid bid : activeBids) {
            BigDecimal refundAmount = bid.getAmount();
            if (bid.isProxyBid() && bid.getProxyMaxAmount() != null) {
                refundAmount = bid.getProxyMaxAmount();
            }

            // Rembourser le solde verrouillé
            walletService.unlockAndRefundBid(bid.getBidderId(), refundAmount, itemId, bid.getId());

            // Marquer l'enchère comme remboursée
            bidDAO.updateStatus(bid.getId(), Bid.BidStatus.REFUNDED);

            // Notifier l'utilisateur
            notificationService.notifyBidCancelled(
                bid.getBidderId(),
                itemId,
                itemTitle,
                "L'item a été supprimé par un administrateur. Votre enchère a été remboursée."
            );
        }

        // Notifier le vendeur si l'item avait des enchères
        if (!activeBids.isEmpty()) {
            notificationService.createNotification(
                item.getSellerId(),
                com.javafx.auth.model.Notification.NotificationType.AUCTION_LOST,
                "Item supprimé",
                "Votre item '" + itemTitle + "' a été supprimé par un administrateur.",
                itemId
            );
        }

        // Supprimer l'item (les enchères seront supprimées en cascade)
        return itemDAO.deleteByAdmin(itemId);
    }
}
