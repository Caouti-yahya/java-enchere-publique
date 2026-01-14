package com.javafx.auth.controller;

import java.io.File;

import com.javafx.auth.Main;
import com.javafx.auth.model.Item;
import com.javafx.auth.model.User;
import com.javafx.auth.service.ItemService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import java.math.BigDecimal;

/**
 * Controller pour le dashboard principal (liste des items avec recherche)
 */
public class DashboardController {
    @FXML
    private Label welcomeLabel;
    
    @FXML
    private TextField searchField;
    
    @FXML
    private Button searchButton;
    
    @FXML
    private Button addItemButton;
    
    @FXML
    private Button myItemsButton;
    
    @FXML
    private Button notificationsButton;
    
    @FXML
    private Button walletButton;
    
    @FXML
    private Button logoutButton;
    
    @FXML
    private Button adminDashboardButton;
    
    @FXML
    private GridPane itemsGrid;
    
    private ItemService itemService;
    private Main mainApp;
    private User currentUser;
    private ObservableList<Item> itemsList;

    public DashboardController() {
        this.itemService = new ItemService();
        this.itemsList = FXCollections.observableArrayList();
    }

    /**
     * Initialise le controller
     */
    @FXML
    private void initialize() {
        // La grille sera remplie dynamiquement
    }

    /**
     * Méthode appelée par Main pour passer la référence à l'application principale et l'utilisateur
     */
    public void setMainApp(Main mainApp, User user) {
        this.mainApp = mainApp;
        this.currentUser = user;
        
        if (user != null) {
            welcomeLabel.setText("Bienvenue, " + user.getName() + " !");
            
            // Afficher le bouton admin dashboard seulement pour les admins
            if (user.isAdmin()) {
                adminDashboardButton.setVisible(true);
                adminDashboardButton.setManaged(true);
            } else {
                adminDashboardButton.setVisible(false);
                adminDashboardButton.setManaged(false);
            }
        }
        
        loadItems();
    }

    /**
     * Charge tous les items
     */
    private void loadItems() {
        itemsList.clear();
        itemsList.addAll(itemService.getAllItems());
        displayItemsInGrid();
    }

    /**
     * Affiche les items dans une grille de cartes
     */
    private void displayItemsInGrid() {
        itemsGrid.getChildren().clear();
        
        int columnCount = 4; // Nombre de colonnes dans la grille
        int row = 0;
        int col = 0;
        
        for (Item item : itemsList) {
            VBox card = createItemCard(item);
            itemsGrid.add(card, col, row);
            
            col++;
            if (col >= columnCount) {
                col = 0;
                row++;
            }
        }
    }
    
    /**
     * Crée une carte pour un item
     */
    private VBox createItemCard(Item item) {
        VBox card = new VBox(10);
        card.setPrefWidth(200);
        card.setPrefHeight(280);
        card.setMaxWidth(200);
        card.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #E5E7EB; " +
            "-fx-border-width: 1px; " +
            "-fx-border-radius: 4px; " +
            "-fx-background-radius: 4px; " +
            "-fx-padding: 10px; " +
            "-fx-cursor: hand;"
        );
        
        // Effet hover
        card.setOnMouseEntered(e -> {
            card.setStyle(
                "-fx-background-color: #F9FAFB; " +
                "-fx-border-color: #2563EB; " +
                "-fx-border-width: 1px; " +
                "-fx-border-radius: 4px; " +
                "-fx-background-radius: 4px; " +
                "-fx-padding: 10px; " +
                "-fx-cursor: hand;"
            );
        });
        card.setOnMouseExited(e -> {
            card.setStyle(
                "-fx-background-color: white; " +
                "-fx-border-color: #E5E7EB; " +
                "-fx-border-width: 1px; " +
                "-fx-border-radius: 4px; " +
                "-fx-background-radius: 4px; " +
                "-fx-padding: 10px; " +
                "-fx-cursor: hand;"
            );
        });
        
        // Clic pour voir les détails ou éditer si c'est l'item de l'utilisateur
        card.setOnMouseClicked(e -> {
            if (e.getClickCount() == 1) {
                handleItemClick(item);
            }
        });
        
        // Image
        ImageView imageView = new ImageView();
        imageView.setFitWidth(180);
        imageView.setFitHeight(150);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);
        
        // Conteneur pour l'image avec fond
        StackPane imageContainer = new StackPane();
        imageContainer.setPrefWidth(180);
        imageContainer.setPrefHeight(150);
        imageContainer.setStyle("-fx-background-color: #F3F4F6; -fx-background-radius: 4px;");
        
        if (item.getImageUrl() != null && !item.getImageUrl().isEmpty()) {
            try {
                File imageFile = new File(item.getImageUrl());
                if (imageFile.exists()) {
                    Image image = new Image(imageFile.toURI().toString());
                    imageView.setImage(image);
                    imageContainer.getChildren().add(imageView);
                } else {
                    // Label par défaut si le fichier n'existe pas
                    Label noImageLabel = new Label("📷\nPas d'image");
                    noImageLabel.setStyle("-fx-text-fill: #9CA3AF; -fx-font-size: 12px; -fx-alignment: center;");
                    noImageLabel.setAlignment(Pos.CENTER);
                    imageContainer.getChildren().add(noImageLabel);
                }
            } catch (Exception ex) {
                // Label par défaut en cas d'erreur
                Label noImageLabel = new Label("📷\nPas d'image");
                noImageLabel.setStyle("-fx-text-fill: #9CA3AF; -fx-font-size: 12px; -fx-alignment: center;");
                noImageLabel.setAlignment(Pos.CENTER);
                imageContainer.getChildren().add(noImageLabel);
            }
        } else {
            // Label par défaut si pas d'image
            Label noImageLabel = new Label("📷\nPas d'image");
            noImageLabel.setStyle("-fx-text-fill: #9CA3AF; -fx-font-size: 12px; -fx-alignment: center;");
            noImageLabel.setAlignment(Pos.CENTER);
            imageContainer.getChildren().add(noImageLabel);
        }
        
        // Nom de l'item
        Label titleLabel = new Label(item.getTitle());
        titleLabel.setWrapText(true);
        titleLabel.setMaxWidth(180);
        titleLabel.setStyle("-fx-font-weight: 600; -fx-font-size: 14px; -fx-text-fill: #111827;");
        
        // Prix
        Label priceLabel = new Label();
        if (item.getPrice() != null) {
            priceLabel.setText(String.format("%.2f DH", item.getPrice()));
        } else {
            priceLabel.setText("Prix non défini");
        }
        priceLabel.setStyle("-fx-font-weight: 600; -fx-font-size: 16px; -fx-text-fill: #10B981;");
        
        // Catégorie (optionnel)
        Label categoryLabel = new Label();
        if (item.getCategory() != null && item.getCategory().getName() != null) {
            categoryLabel.setText(item.getCategory().getName());
        } else {
            categoryLabel.setText("Sans catégorie");
        }
        categoryLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #6B7280;");
        
        // Vendeur (optionnel)
        Label sellerLabel = new Label();
        if (item.getSeller() != null && item.getSeller().getName() != null) {
            sellerLabel.setText("Par: " + item.getSeller().getName());
        } else {
            sellerLabel.setText("");
        }
        sellerLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #9CA3AF;");
        
        // Conteneur pour le prix et la catégorie
        VBox infoBox = new VBox(5);
        infoBox.getChildren().addAll(priceLabel, categoryLabel, sellerLabel);
        
        card.getChildren().addAll(imageContainer, titleLabel, infoBox);
        card.setAlignment(Pos.TOP_CENTER);
        
        return card;
    }

    /**
     * Gère l'action du bouton de recherche
     */
    @FXML
    private void handleSearch() {
        String keyword = searchField.getText().trim();
        itemsList.clear();
        
        if (keyword.isEmpty()) {
            itemsList.addAll(itemService.getAllItems());
        } else {
            itemsList.addAll(itemService.searchItems(keyword));
        }
        
        displayItemsInGrid();
    }

    /**
     * Gère l'action du bouton "Ajouter un item"
     */
    @FXML
    private void handleAddItem() {
        if (mainApp != null && currentUser != null) {
            // Obtenir le stage actuel depuis la scène du bouton
            javafx.stage.Stage currentStage = null;
            if (addItemButton != null && addItemButton.getScene() != null) {
                currentStage = (javafx.stage.Stage) addItemButton.getScene().getWindow();
            }
            mainApp.showItemFormScene(null, currentUser, currentStage);
        }
    }

    /**
     * Gère l'action du bouton "Mes items"
     */
    @FXML
    private void handleMyItems() {
        if (mainApp != null && currentUser != null) {
            // Obtenir le stage actuel depuis la scène du bouton
            javafx.stage.Stage currentStage = null;
            if (myItemsButton != null && myItemsButton.getScene() != null) {
                currentStage = (javafx.stage.Stage) myItemsButton.getScene().getWindow();
            }
            mainApp.showMyItemsScene(currentUser, currentStage);
        }
    }

    /**
     * Gère l'action du bouton "Notifications"
     */
    @FXML
    private void handleNotifications() {
        if (mainApp != null && currentUser != null) {
            // Obtenir le stage actuel depuis la scène du bouton
            javafx.stage.Stage currentStage = null;
            if (notificationsButton != null && notificationsButton.getScene() != null) {
                currentStage = (javafx.stage.Stage) notificationsButton.getScene().getWindow();
            }
            mainApp.showNotificationsScene(currentUser, currentStage);
        }
    }

    /**
     * Gère l'action du bouton "Wallet"
     */
    @FXML
    private void handleWallet() {
        if (mainApp != null && currentUser != null) {
            // Obtenir le stage actuel depuis la scène du bouton
            javafx.stage.Stage currentStage = null;
            if (walletButton != null && walletButton.getScene() != null) {
                currentStage = (javafx.stage.Stage) walletButton.getScene().getWindow();
            }
            mainApp.showWalletScene(currentUser, currentStage);
        }
    }

    /**
     * Gère l'action du bouton "Admin Dashboard"
     */
    @FXML
    private void handleAdminDashboard() {
        if (mainApp != null && currentUser != null) {
            javafx.stage.Stage currentStage = (javafx.stage.Stage) adminDashboardButton.getScene().getWindow();
            mainApp.showAdminDashboardScene(currentUser, currentStage);
        }
    }

    /**
     * Gère l'action du bouton "Déconnexion"
     */
    @FXML
    private void handleLogout() {
        if (mainApp != null) {
            javafx.stage.Stage currentStage = (javafx.stage.Stage) logoutButton.getScene().getWindow();
            mainApp.showLoginScene(currentStage);
        }
    }

    /**
     * Gère le clic sur un item
     */
    private void handleItemClick(Item item) {
        if (mainApp != null) {
            // Obtenir le stage actuel depuis la scène (utiliser n'importe quel nœud disponible)
            javafx.stage.Stage currentStage = null;
            if (itemsGrid != null && itemsGrid.getScene() != null) {
                currentStage = (javafx.stage.Stage) itemsGrid.getScene().getWindow();
            }
            // Toujours afficher les détails, mais permettre l'édition si c'est l'item de l'utilisateur
            mainApp.showItemDetailScene(item, currentUser, currentStage);
        }
    }

    /**
     * Rafraîchit la liste des items
     */
    public void refreshItems() {
        loadItems();
    }
}
