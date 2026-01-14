package com.javafx.auth.controller;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.javafx.auth.Main;
import com.javafx.auth.model.Bid;
import com.javafx.auth.model.Item;
import com.javafx.auth.model.User;
import com.javafx.auth.service.BiddingService;
import com.javafx.auth.service.ItemService;
import com.javafx.auth.service.NotificationService;
import com.javafx.auth.service.WalletService;
import com.javafx.auth.service.WatchlistService;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Controller pour la page de détails d'item avec enchères
 */
public class ItemDetailController {
    @FXML
    private Label titleLabel;
    
    @FXML
    private ImageView itemImageView;
    
    @FXML
    private Label descriptionLabel;
    
    @FXML
    private Label sellerLabel;
    
    @FXML
    private Label categoryLabel;
    
    @FXML
    private Label statusLabel;
    
    @FXML
    private Label currentBidLabel;
    
    @FXML
    private Label startPriceLabel;
    
    @FXML
    private Label timeRemainingLabel;
    
    @FXML
    private TextField bidAmountField;
    
    @FXML
    private CheckBox proxyBidCheckBox;
    
    @FXML
    private TextField proxyMaxAmountField;
    
    @FXML
    private Button placeBidButton;
    
    @FXML
    private Button addToWatchlistButton;
    
    @FXML
    private Button backButton;
    
    @FXML
    private VBox bidsHistoryBox;
    
    @FXML
    private Label walletBalanceLabel;
    
    @FXML
    private Label minBidLabel;
    
    private ItemService itemService;
    private BiddingService biddingService;
    private WalletService walletService;
    private WatchlistService watchlistService;
    private NotificationService notificationService;
    private Main mainApp;
    private User currentUser;
    private Item currentItem;
    private Timeline countdownTimer;
    private ObservableList<Bid> bidsList;

    public ItemDetailController() {
        this.itemService = new ItemService();
        // BiddingService will be set by Main with initialized BidQueueManager
        this.biddingService = null;
        this.walletService = new WalletService();
        this.watchlistService = new WatchlistService();
        this.notificationService = new NotificationService();
        this.bidsList = FXCollections.observableArrayList();
    }
    
    /**
     * Sets the bidding service (called by Main to use the initialized service with BidQueueManager)
     */
    public void setBiddingService(BiddingService biddingService) {
        this.biddingService = biddingService;
    }

    @FXML
    private void initialize() {
        // Initialisation
    }

    /**
     * Initialise le controller avec l'item et l'utilisateur
     */
    public void setMainApp(Main mainApp, User user, Item item) {
        this.mainApp = mainApp;
        this.currentUser = user;
        this.currentItem = item;
        
        if (item != null) {
            loadItemDetails();
            loadBidsHistory();
            updateWatchlistButton();
            updateWalletBalance();
            startCountdownTimer();
        }
    }

    /**
     * Charge les détails de l'item
     */
    private void loadItemDetails() {
        // Recharger l'item pour avoir les dernières données
        currentItem = itemService.getItemById(currentItem.getId());
        
        titleLabel.setText(currentItem.getTitle());
        descriptionLabel.setText(currentItem.getDescription() != null ? currentItem.getDescription() : "Aucune description");
        
        // Image
        if (currentItem.getImageUrl() != null && !currentItem.getImageUrl().isEmpty()) {
            try {
                File imageFile = new File(currentItem.getImageUrl());
                if (imageFile.exists() && imageFile.isFile()) {
                    // Charger l'image de manière asynchrone pour éviter les problèmes de rendu
                    Image image = new Image(imageFile.toURI().toString(), true); // true = background loading
                    // Attendre que l'image soit chargée avant de l'afficher
                    image.progressProperty().addListener((obs, oldVal, newVal) -> {
                        if (newVal.doubleValue() == 1.0) {
                            itemImageView.setImage(image);
                        }
                    });
                    // Si l'image est déjà chargée
                    if (image.getProgress() == 1.0) {
                        itemImageView.setImage(image);
                    }
                }
            } catch (Exception e) {
                // Image par défaut si erreur - ignorer silencieusement
                System.err.println("Erreur lors du chargement de l'image: " + e.getMessage());
            }
        }
        
        // Vendeur
        if (currentItem.getSeller() != null) {
            sellerLabel.setText("Vendeur: " + currentItem.getSeller().getName());
        } else {
            sellerLabel.setText("Vendeur: Inconnu");
        }
        
        // Catégorie
        if (currentItem.getCategory() != null) {
            categoryLabel.setText("Catégorie: " + currentItem.getCategory().getName());
        } else {
            categoryLabel.setText("Catégorie: Non définie");
        }
        
        // Statut de l'enchère
        if (currentItem.getAuctionStatus() != null) {
            String statusText = switch (currentItem.getAuctionStatus()) {
                case PENDING -> "⏳ En attente";
                case ACTIVE -> "🟢 Enchère active";
                case EXPIRED -> "🔴 Enchère terminée";
                case SOLD -> "✅ Vendu";
                case CANCELLED -> "❌ Annulée";
            };
            statusLabel.setText(statusText);
        }
        
        // Prix de départ
        if (currentItem.getStartPrice() != null) {
            startPriceLabel.setText("Prix de départ: " + String.format("%.2f DH", currentItem.getStartPrice()));
        } else if (currentItem.getPrice() != null) {
            startPriceLabel.setText("Prix: " + String.format("%.2f DH", currentItem.getPrice()));
        }
        
        // Meilleure enchère actuelle
        if (currentItem.getCurrentBid() != null) {
            currentBidLabel.setText("Meilleure enchère: " + String.format("%.2f DH", currentItem.getCurrentBid()));
        } else {
            currentBidLabel.setText("Aucune enchère");
        }
        
        // Montant minimum pour enchérir
        updateMinBidLabel();
        
        // Désactiver le formulaire si l'enchère n'est pas active ou si c'est l'item de l'utilisateur
        boolean canBid = currentItem.getAuctionStatus() == Item.AuctionStatus.ACTIVE 
                        && !currentItem.getSellerId().equals(currentUser.getId());
        placeBidButton.setDisable(!canBid);
        bidAmountField.setDisable(!canBid);
        proxyBidCheckBox.setDisable(!canBid);
        proxyMaxAmountField.setDisable(!canBid || !proxyBidCheckBox.isSelected());
        
        proxyBidCheckBox.setOnAction(e -> {
            proxyMaxAmountField.setDisable(!proxyBidCheckBox.isSelected());
        });
    }

    /**
     * Met à jour le label du montant minimum
     */
    private void updateMinBidLabel() {
        BigDecimal minBid;
        if (currentItem.getCurrentBid() != null) {
            minBid = currentItem.getCurrentBid().add(new BigDecimal("0.01"));
        } else if (currentItem.getStartPrice() != null) {
            minBid = currentItem.getStartPrice();
        } else {
            minBid = currentItem.getPrice();
        }
        
        if (minBid != null) {
            minBidLabel.setText("Enchère minimum: " + String.format("%.2f DH", minBid));
        }
    }

    /**
     * Charge l'historique des enchères
     */
    private void loadBidsHistory() {
        bidsHistoryBox.getChildren().clear();
        
        if (biddingService == null) {
            Label errorLabel = new Label("Service d'enchères non disponible");
            bidsHistoryBox.getChildren().add(errorLabel);
            return;
        }
        
        List<Bid> bids = biddingService.getBidsForItem(currentItem.getId());
        bidsList.clear();
        bidsList.addAll(bids);
        
        if (bids.isEmpty()) {
            Label noBidsLabel = new Label("Aucune enchère pour le moment");
            noBidsLabel.setStyle("-fx-text-fill: #6B7280; -fx-font-size: 14px;");
            bidsHistoryBox.getChildren().add(noBidsLabel);
        } else {
            for (Bid bid : bids) {
                VBox bidCard = createBidCard(bid);
                bidsHistoryBox.getChildren().add(bidCard);
            }
        }
    }

    /**
     * Crée une carte pour une enchère
     */
    private VBox createBidCard(Bid bid) {
        VBox card = new VBox(5);
        card.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #E5E7EB; " +
            "-fx-border-width: 1px; " +
            "-fx-border-radius: 4px; " +
            "-fx-background-radius: 4px; " +
            "-fx-padding: 10px;"
        );
        
        HBox headerBox = new HBox(10);
        headerBox.setAlignment(Pos.CENTER_LEFT);
        
        Label amountLabel = new Label(String.format("%.2f DH", bid.getAmount()));
        amountLabel.setStyle("-fx-font-weight: 600; -fx-font-size: 16px; -fx-text-fill: #10B981;");
        
        Label statusBadge = new Label();
        String statusText = switch (bid.getStatus()) {
            case ACTIVE -> "🟢 Active";
            case WINNING -> "⭐ Gagnante";
            case OUTBID -> "🔴 Surenchérie";
            case REFUNDED -> "💰 Remboursée";
        };
        statusBadge.setText(statusText);
        statusBadge.setStyle("-fx-font-size: 12px;");
        
        if (bid.isProxyBid()) {
            Label proxyLabel = new Label("🤖 Proxy");
            proxyLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #2563EB;");
            headerBox.getChildren().addAll(amountLabel, proxyLabel, statusBadge);
        } else {
            headerBox.getChildren().addAll(amountLabel, statusBadge);
        }
        
        Label dateLabel = new Label();
        if (bid.getCreatedAt() != null) {
            dateLabel.setText("Le " + bid.getCreatedAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm")));
        }
        dateLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #6B7280;");
        
        card.getChildren().addAll(headerBox, dateLabel);
        
        return card;
    }

    /**
     * Démarre le compteur de temps restant
     */
    private void startCountdownTimer() {
        if (countdownTimer != null) {
            countdownTimer.stop();
        }
        
        countdownTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> updateTimeRemaining()));
        countdownTimer.setCycleCount(Timeline.INDEFINITE);
        countdownTimer.play();
        
        updateTimeRemaining();
    }

    /**
     * Met à jour le temps restant
     */
    private void updateTimeRemaining() {
        if (currentItem.getAuctionEndTime() == null) {
            timeRemainingLabel.setText("Pas d'enchère");
            return;
        }
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime endTime = currentItem.getAuctionEndTime();
        
        if (now.isAfter(endTime)) {
            timeRemainingLabel.setText("⏰ Enchère terminée");
            timeRemainingLabel.setStyle("-fx-text-fill: #EF4444; -fx-font-weight: 600;");
            if (countdownTimer != null) {
                countdownTimer.stop();
            }
            return;
        }
        
        java.time.Duration duration = java.time.Duration.between(now, endTime);
        long days = duration.toDays();
        long hours = duration.toHours() % 24;
        long minutes = duration.toMinutes() % 60;
        long seconds = duration.getSeconds() % 60;
        
        String timeText;
        if (days > 0) {
            timeText = String.format("⏰ %dj %dh %dm %ds", days, hours, minutes, seconds);
        } else if (hours > 0) {
            timeText = String.format("⏰ %dh %dm %ds", hours, minutes, seconds);
        } else if (minutes > 0) {
            timeText = String.format("⏰ %dm %ds", minutes, seconds);
        } else {
            timeText = String.format("⏰ %ds", seconds);
        }
        
        timeRemainingLabel.setText(timeText);
        timeRemainingLabel.setStyle("-fx-text-fill: #2563EB; -fx-font-weight: 600;");
    }

    /**
     * Met à jour le bouton watchlist
     */
    private void updateWatchlistButton() {
        // Check if table exists first
        if (!watchlistService.tableExists()) {
            // Hide button if table doesn't exist
            if (addToWatchlistButton != null) {
                addToWatchlistButton.setVisible(false);
                addToWatchlistButton.setManaged(false);
            }
            return;
        }
        
        try {
            boolean inWatchlist = watchlistService.isInWatchlist(currentUser.getId(), currentItem.getId());
            if (inWatchlist) {
                addToWatchlistButton.setText("➖ Retirer de la watchlist");
            } else {
                addToWatchlistButton.setText("➕ Ajouter à la watchlist");
            }
            // Make sure button is visible if table exists
            if (addToWatchlistButton != null) {
                addToWatchlistButton.setVisible(true);
                addToWatchlistButton.setManaged(true);
            }
        } catch (Exception e) {
            // Hide button on any error
            if (addToWatchlistButton != null) {
                addToWatchlistButton.setVisible(false);
                addToWatchlistButton.setManaged(false);
            }
        }
    }

    /**
     * Met à jour le solde du wallet
     */
    private void updateWalletBalance() {
        walletService.getWallet(currentUser.getId()).ifPresent(wallet -> {
            walletBalanceLabel.setText(
                String.format("Solde: %.2f DH (Disponible: %.2f DH)", 
                    wallet.getBalance(), 
                    wallet.getAvailableBalance())
            );
        });
    }

    /**
     * Gère l'action du bouton "Placer une enchère"
     */
    @FXML
    private void handlePlaceBid() {
        if (currentItem == null || currentUser == null) {
            return;
        }
        
        BigDecimal amount;
        try {
            amount = new BigDecimal(bidAmountField.getText().trim());
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Montant invalide");
            return;
        }
        
        boolean isProxy = proxyBidCheckBox.isSelected();
        BigDecimal proxyMax = null;
        
        if (isProxy) {
            try {
                proxyMax = new BigDecimal(proxyMaxAmountField.getText().trim());
                if (proxyMax.compareTo(amount) < 0) {
                    showAlert(Alert.AlertType.ERROR, "Erreur", "Le montant maximum proxy doit être supérieur au montant de l'enchère");
                    return;
                }
            } catch (NumberFormatException e) {
                showAlert(Alert.AlertType.ERROR, "Erreur", "Montant maximum proxy invalide");
                return;
            }
        }
        
        // Check if bidding service is initialized
        if (biddingService == null) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Service d'enchères non initialisé. Veuillez réessayer.");
            return;
        }
        
        // Disable button during processing
        placeBidButton.setDisable(true);
        
        try {
            CompletableFuture<Bid> bidFuture = biddingService.placeBid(
                currentItem.getId(),
                currentUser.getId(),
                amount,
                isProxy,
                proxyMax
            );
            
            // Handle async result
            bidFuture.whenComplete((bid, throwable) -> {
                javafx.application.Platform.runLater(() -> {
                    placeBidButton.setDisable(false);
                    
                    if (throwable != null) {
                        String errorMessage = throwable.getCause() != null ? 
                            throwable.getCause().getMessage() : throwable.getMessage();
                        showAlert(Alert.AlertType.ERROR, "Erreur", errorMessage);
                    } else if (bid != null) {
                        showAlert(Alert.AlertType.INFORMATION, "Succès", "Enchère placée avec succès !");
                        loadItemDetails();
                        loadBidsHistory();
                        updateWalletBalance();
                    }
                });
            });
        } catch (IllegalArgumentException | IllegalStateException e) {
            placeBidButton.setDisable(false);
            showAlert(Alert.AlertType.ERROR, "Erreur", e.getMessage());
        } catch (Exception e) {
            placeBidButton.setDisable(false);
            showAlert(Alert.AlertType.ERROR, "Erreur", "Une erreur est survenue: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Gère l'action du bouton "Ajouter/Retirer de la watchlist"
     */
    @FXML
    private void handleWatchlist() {
        if (currentItem == null || currentUser == null) {
            return;
        }
        
        try {
            boolean inWatchlist = watchlistService.isInWatchlist(currentUser.getId(), currentItem.getId());
            
            if (inWatchlist) {
                if (watchlistService.removeFromWatchlist(currentUser.getId(), currentItem.getId())) {
                    showAlert(Alert.AlertType.INFORMATION, "Succès", "Item retiré de la watchlist");
                    updateWatchlistButton();
                }
            } else {
                if (watchlistService.addToWatchlist(currentUser.getId(), currentItem.getId())) {
                    showAlert(Alert.AlertType.INFORMATION, "Succès", "Item ajouté à la watchlist");
                    updateWatchlistButton();
                }
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Erreur", 
                "Impossible d'accéder à la watchlist. La table 'watchlists' n'existe peut-être pas dans la base de données.\n\n" +
                "Veuillez exécuter le script SQL: sql/create_watchlists_table.sql");
            System.err.println("Erreur watchlist: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Gère l'action du bouton "Retour"
     */
    @FXML
    private void handleBack() {
        if (countdownTimer != null) {
            countdownTimer.stop();
        }
        if (mainApp != null && currentUser != null) {
            // Obtenir le stage actuel depuis la scène du bouton
            javafx.stage.Stage currentStage = null;
            if (backButton != null && backButton.getScene() != null) {
                currentStage = (javafx.stage.Stage) backButton.getScene().getWindow();
            }
            mainApp.showDashboardScene(currentUser, currentStage);
        }
    }

    /**
     * Affiche une alerte
     */
    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}

