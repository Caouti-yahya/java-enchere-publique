package com.javafx.auth.service;

import com.javafx.auth.dao.NotificationDAO;
import com.javafx.auth.model.Notification;

import java.util.List;
import java.util.stream.Stream;

/**
 * Service pour la gestion des notifications
 */
public class NotificationService {
    private NotificationDAO notificationDAO;

    public NotificationService() {
        this.notificationDAO = new NotificationDAO();
    }

    /**
     * Crée une notification
     */
    public void createNotification(Integer userId, Notification.NotificationType type, 
                                   String title, String message, Integer relatedItemId) {
        Notification notification = new Notification(userId, type, title, message);
        notification.setRelatedItemId(relatedItemId);
        notificationDAO.create(notification);
    }

    /**
     * Notifie un utilisateur qu'il a été surenchéri
     */
    public void notifyOutbid(Integer userId, Integer itemId, String itemTitle) {
        createNotification(
            userId,
            Notification.NotificationType.OUTBID,
            "Vous avez été surenchéri",
            "Quelqu'un a surenchéri sur '" + itemTitle + "'",
            itemId
        );
    }

    /**
     * Notifie qu'une enchère est sur le point de se terminer
     */
    public void notifyAuctionEnding(Integer userId, Integer itemId, String itemTitle) {
        createNotification(
            userId,
            Notification.NotificationType.AUCTION_ENDING,
            "Enchère se terminant bientôt",
            "L'enchère pour '" + itemTitle + "' se termine bientôt",
            itemId
        );
    }

    /**
     * Notifie qu'un utilisateur a gagné une enchère
     */
    public void notifyAuctionWon(Integer userId, Integer itemId, String itemTitle) {
        createNotification(
            userId,
            Notification.NotificationType.AUCTION_WON,
            "Vous avez gagné l'enchère",
            "Félicitations ! Vous avez gagné l'enchère pour '" + itemTitle + "'",
            itemId
        );
    }

    /**
     * Récupère les notifications d'un utilisateur
     */
    public List<Notification> getNotifications(Integer userId) {
        return notificationDAO.findByUserId(userId);
    }

    /**
     * Récupère les notifications non lues (utilise Stream)
     */
    public Stream<Notification> getUnreadNotifications(Integer userId) {
        return notificationDAO.findByUserIdStream(userId)
            .filter(n -> !n.isRead());
    }

    /**
     * Compte les notifications non lues
     */
    public long countUnreadNotifications(Integer userId) {
        return notificationDAO.countUnreadNotifications(userId);
    }

    /**
     * Marque une notification comme lue
     */
    public boolean markAsRead(Integer notificationId) {
        return notificationDAO.markAsRead(notificationId);
    }

    /**
     * Notifie un utilisateur que son enchère a été annulée
     */
    public void notifyBidCancelled(Integer userId, Integer itemId, String itemTitle, String reason) {
        createNotification(
            userId,
            Notification.NotificationType.BID_CANCELLED,
            "Enchère annulée",
            "Votre enchère sur '" + itemTitle + "' a été annulée. " + (reason != null ? reason : ""),
            itemId
        );
    }

    /**
     * Notifie un utilisateur que son offre a été annulée (alias pour bid cancellation)
     */
    public void notifyOfferCancelled(Integer userId, Integer itemId, String itemTitle, String reason) {
        createNotification(
            userId,
            Notification.NotificationType.OFFER_CANCELLED,
            "Offre annulée",
            "Votre offre sur '" + itemTitle + "' a été annulée. " + (reason != null ? reason : ""),
            itemId
        );
    }
}

