package com.javafx.auth.controller;

import com.javafx.auth.Main;
import com.javafx.auth.model.Notification;
import com.javafx.auth.model.User;
import com.javafx.auth.service.NotificationService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller pour le centre de notifications
 */
public class NotificationsController {
    @FXML
    private Label unreadCountLabel;
    
    @FXML
    private ComboBox<String> typeFilter;
    
    @FXML
    private Button markAllReadButton;
    
    @FXML
    private VBox notificationsBox;
    
    @FXML
    private Button backButton;
    
    private NotificationService notificationService;
    private Main mainApp;
    private User currentUser;
    private ObservableList<Notification> notificationsList;

    public NotificationsController() {
        this.notificationService = new NotificationService();
        this.notificationsList = FXCollections.observableArrayList();
    }

    @FXML
    private void initialize() {
        // Configuration du filtre
        typeFilter.getItems().addAll("Toutes", "Surenchéri", "Enchère terminant", "Enchère gagnée", "Autres");
        typeFilter.setValue("Toutes");
        typeFilter.setOnAction(e -> filterNotifications());
    }

    /**
     * Initialise le controller
     */
    public void setMainApp(Main mainApp, User user) {
        this.mainApp = mainApp;
        this.currentUser = user;
        
        loadNotifications();
    }

    /**
     * Charge les notifications
     */
    private void loadNotifications() {
        notificationsList.clear();
        List<Notification> notifications = notificationService.getNotifications(currentUser.getId());
        notificationsList.addAll(notifications);
        
        updateUnreadCount();
        filterNotifications();
    }

    /**
     * Filtre les notifications
     */
    private void filterNotifications() {
        notificationsBox.getChildren().clear();
        
        String filter = typeFilter.getValue();
        List<Notification> filtered = notificationsList.stream()
            .filter(n -> {
                if (filter == null || "Toutes".equals(filter)) {
                    return true;
                }
                return switch (filter) {
                    case "Surenchéri" -> n.getType() == Notification.NotificationType.OUTBID;
                    case "Enchère terminant" -> n.getType() == Notification.NotificationType.AUCTION_ENDING;
                    case "Enchère gagnée" -> n.getType() == Notification.NotificationType.AUCTION_WON;
                    default -> true;
                };
            })
            .toList();
        
        if (filtered.isEmpty()) {
            Label noNotificationsLabel = new Label("Aucune notification");
            noNotificationsLabel.setStyle("-fx-text-fill: #6B7280; -fx-font-size: 14px;");
            notificationsBox.getChildren().add(noNotificationsLabel);
        } else {
            for (Notification notification : filtered) {
                VBox notificationCard = createNotificationCard(notification);
                notificationsBox.getChildren().add(notificationCard);
            }
        }
    }

    /**
     * Crée une carte de notification
     */
    private VBox createNotificationCard(Notification notification) {
        VBox card = new VBox(8);
        card.setStyle(
            "-fx-background-color: " + (notification.isRead() ? "white" : "#EFF6FF") + "; " +
            "-fx-border-color: #E5E7EB; " +
            "-fx-border-width: 1px; " +
            "-fx-border-radius: 4px; " +
            "-fx-background-radius: 4px; " +
            "-fx-padding: 15px;"
        );
        
        HBox headerBox = new HBox(10);
        headerBox.setAlignment(Pos.CENTER_LEFT);
        
        Label titleLabel = new Label(notification.getTitle());
        titleLabel.setStyle("-fx-font-weight: " + (notification.isRead() ? "400" : "600") + "; -fx-font-size: 16px;");
        
        Label typeBadge = new Label();
        String typeText = switch (notification.getType()) {
            case OUTBID -> "🔴 Surenchéri";
            case AUCTION_ENDING -> "⏰ Terminant";
            case AUCTION_WON -> "🎉 Gagnée";
            default -> "📢 Notification";
        };
        typeBadge.setText(typeText);
        typeBadge.setStyle("-fx-font-size: 11px; -fx-padding: 2px 8px; -fx-background-color: #F3F4F6; -fx-background-radius: 12px;");
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        if (!notification.isRead()) {
            Label unreadBadge = new Label("●");
            unreadBadge.setStyle("-fx-text-fill: #2563EB; -fx-font-size: 16px;");
            headerBox.getChildren().addAll(titleLabel, typeBadge, spacer, unreadBadge);
        } else {
            headerBox.getChildren().addAll(titleLabel, typeBadge, spacer);
        }
        
        Label messageLabel = new Label(notification.getMessage());
        messageLabel.setWrapText(true);
        messageLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #374151;");
        
        Label dateLabel = new Label();
        if (notification.getCreatedAt() != null) {
            dateLabel.setText("Le " + notification.getCreatedAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm")));
        }
        dateLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #6B7280;");
        
        HBox actionBox = new HBox(10);
        actionBox.setAlignment(Pos.CENTER_RIGHT);
        
        if (!notification.isRead()) {
            Button markReadButton = new Button("Marquer comme lu");
            markReadButton.setStyle("-fx-font-size: 12px;");
            markReadButton.setOnAction(e -> {
                notificationService.markAsRead(notification.getId());
                loadNotifications();
            });
            actionBox.getChildren().add(markReadButton);
        }
        
        card.getChildren().addAll(headerBox, messageLabel, dateLabel, actionBox);
        
        // Clic pour marquer comme lu
        card.setOnMouseClicked(e -> {
            if (!notification.isRead()) {
                notificationService.markAsRead(notification.getId());
                loadNotifications();
            }
        });
        
        return card;
    }

    /**
     * Met à jour le compteur de notifications non lues
     */
    private void updateUnreadCount() {
        long unreadCount = notificationService.countUnreadNotifications(currentUser.getId());
        if (unreadCount > 0) {
            unreadCountLabel.setText(unreadCount + " non lue(s)");
            unreadCountLabel.setStyle("-fx-font-weight: 600; -fx-text-fill: #2563EB;");
        } else {
            unreadCountLabel.setText("Toutes lues");
            unreadCountLabel.setStyle("-fx-text-fill: #6B7280;");
        }
    }

    /**
     * Gère l'action du bouton "Marquer tout comme lu"
     */
    @FXML
    private void handleMarkAllRead() {
        for (Notification notification : notificationsList) {
            if (!notification.isRead()) {
                notificationService.markAsRead(notification.getId());
            }
        }
        loadNotifications();
    }

    /**
     * Gère l'action du bouton "Retour"
     */
    @FXML
    private void handleBack() {
        if (mainApp != null && currentUser != null) {
            // Obtenir le stage actuel depuis la scène du bouton
            javafx.stage.Stage currentStage = null;
            if (backButton != null && backButton.getScene() != null) {
                currentStage = (javafx.stage.Stage) backButton.getScene().getWindow();
            }
            mainApp.showDashboardScene(currentUser, currentStage);
        }
    }
}

