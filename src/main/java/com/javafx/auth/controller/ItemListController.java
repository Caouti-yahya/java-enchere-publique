package com.javafx.auth.controller;

import java.io.File;

import com.javafx.auth.Main;
import com.javafx.auth.model.Item;
import com.javafx.auth.model.User;
import com.javafx.auth.service.ItemService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Controller pour l'affichage de la liste des items d'un vendeur
 */
public class ItemListController {
    @FXML
    private Label titleLabel;
    
    @FXML
    private Button addItemButton;
    
    @FXML
    private Button backButton;
    
    @FXML
    private GridPane itemsGrid;
    
    private ItemService itemService;
    private Main mainApp;
    private User currentUser;
    private ObservableList<Item> itemsList;

    public ItemListController() {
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
     * Méthode appelée par Main pour initialiser le controller
     */
    public void setMainApp(Main mainApp, User user) {
        this.mainApp = mainApp;
        this.currentUser = user;
        
        titleLabel.setText("Mes Items");
        loadMyItems();
    }

    /**
     * Charge les items de l'utilisateur
     */
    private void loadMyItems() {
        if (currentUser != null) {
            itemsList.clear();
            itemsList.addAll(itemService.getItemsBySeller(currentUser.getId()));
            displayItemsInGrid();
        }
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
        
        // Clic pour voir les détails ou éditer
        card.setOnMouseClicked(e -> {
            if (e.getClickCount() == 1) {
                if (mainApp != null && currentUser != null) {
                    mainApp.showItemDetailScene(item, currentUser);
                }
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
            } catch (Exception e) {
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
        
        // Boutons d'action (éditer et supprimer) en haut à droite
        Button editButton = new Button("✏️");
        editButton.setStyle(
            "-fx-background-color: transparent; " +
            "-fx-border-color: transparent; " +
            "-fx-padding: 4px; " +
            "-fx-cursor: hand; " +
            "-fx-font-size: 12px;"
        );
        editButton.setOnAction(e -> {
            e.consume(); // Empêcher le clic de se propager à la carte
            handleEditItem(item, editButton);
        });
        
        Button deleteButton = new Button("🗑️");
        deleteButton.setStyle(
            "-fx-background-color: transparent; " +
            "-fx-border-color: transparent; " +
            "-fx-padding: 4px; " +
            "-fx-cursor: hand; " +
            "-fx-font-size: 12px;"
        );
        deleteButton.setOnAction(e -> {
            e.consume(); // Empêcher le clic de se propager à la carte
            handleDeleteItem(item);
        });
        
        // HBox pour les boutons d'action
        HBox buttonsBox = new HBox(5);
        buttonsBox.setAlignment(Pos.TOP_RIGHT);
        buttonsBox.getChildren().addAll(editButton, deleteButton);
        buttonsBox.setStyle("-fx-background-color: rgba(255, 255, 255, 0.8); -fx-background-radius: 4px; -fx-padding: 2px;");
        
        // Conteneur pour l'image avec boutons d'action
        StackPane imageWithButton = new StackPane();
        imageWithButton.getChildren().add(imageContainer);
        StackPane.setAlignment(buttonsBox, Pos.TOP_RIGHT);
        StackPane.setMargin(buttonsBox, new Insets(5, 5, 0, 0));
        imageWithButton.getChildren().add(buttonsBox);
        
        // Conteneur pour le prix
        HBox bottomBox = new HBox(10);
        bottomBox.setAlignment(Pos.CENTER_LEFT);
        bottomBox.getChildren().add(priceLabel);
        HBox.setHgrow(priceLabel, Priority.ALWAYS);
        
        card.getChildren().addAll(imageWithButton, titleLabel, bottomBox);
        card.setAlignment(Pos.TOP_CENTER);
        
        return card;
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

    /**
     * Gère l'édition d'un item
     */
    private void handleEditItem(Item item, javafx.scene.Node sourceNode) {
        if (mainApp != null && currentUser != null) {
            // Obtenir le stage actuel depuis le nœud source
            javafx.stage.Stage currentStage = null;
            if (sourceNode != null && sourceNode.getScene() != null) {
                currentStage = (javafx.stage.Stage) sourceNode.getScene().getWindow();
            }
            mainApp.showItemFormScene(item, currentUser, currentStage);
        }
    }

    /**
     * Gère la suppression d'un item
     */
    private void handleDeleteItem(Item item) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmation de suppression");
        alert.setHeaderText("Supprimer l'item");
        alert.setContentText("Êtes-vous sûr de vouloir supprimer '" + item.getTitle() + "' ?");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                if (itemService.deleteItem(item.getId(), currentUser.getId())) {
                    itemsList.remove(item);
                    Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
                    successAlert.setTitle("Succès");
                    successAlert.setHeaderText(null);
                    successAlert.setContentText("Item supprimé avec succès");
                    successAlert.showAndWait();
                } else {
                    Alert errorAlert = new Alert(Alert.AlertType.ERROR);
                    errorAlert.setTitle("Erreur");
                    errorAlert.setHeaderText(null);
                    errorAlert.setContentText("Impossible de supprimer l'item");
                    errorAlert.showAndWait();
                }
            }
        });
    }

    /**
     * Rafraîchit la liste des items
     */
    public void refreshItems() {
        loadMyItems();
    }
}


