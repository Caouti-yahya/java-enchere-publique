package com.javafx.auth.controller;

import com.javafx.auth.Main;
import com.javafx.auth.model.Category;
import com.javafx.auth.model.Item;
import com.javafx.auth.model.User;
import com.javafx.auth.service.ItemService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Controller pour le formulaire de création/édition d'item
 */
public class ItemFormController {
    @FXML
    private Label titleLabel;
    
    @FXML
    private TextField itemTitleField;
    
    @FXML
    private TextArea descriptionArea;
    
    @FXML
    private TextField priceField;
    
    @FXML
    private ComboBox<Category> categoryComboBox;
    
    @FXML
    private Button saveButton;
    
    @FXML
    private Button cancelButton;
    
    @FXML
    private Button deleteButton;
    
    @FXML
    private Button chooseImageButton;
    
    @FXML
    private Label imagePathLabel;
    
    @FXML
    private Button newCategoryButton;
    
    @FXML
    private ComboBox<String> auctionStatusComboBox;
    
    @FXML
    private ComboBox<String> durationTypeComboBox;
    
    @FXML
    private Label durationLabel;
    
    @FXML
    private TextField auctionDurationDaysField;
    
    @FXML
    private TextField auctionDurationHoursField;
    
    @FXML
    private TextField auctionDurationMinutesField;
    
    private ItemService itemService;
    private Main mainApp;
    private User currentUser;
    private Item currentItem; // null si création, non-null si édition
    private ObservableList<Category> categoriesList;
    private String currentImagePath;

    public ItemFormController() {
        this.itemService = new ItemService();
        this.categoriesList = FXCollections.observableArrayList();
    }

    /**
     * Initialise le controller
     */
    @FXML
    private void initialize() {
        // Charger les catégories
        categoriesList.addAll(itemService.getAllCategories());
        categoryComboBox.setItems(categoriesList);
        categoryComboBox.setCellFactory(listView -> new javafx.scene.control.ListCell<Category>() {
            @Override
            protected void updateItem(Category category, boolean empty) {
                super.updateItem(category, empty);
                if (empty || category == null) {
                    setText(null);
                } else {
                    setText(category.getName());
                }
            }
        });
        categoryComboBox.setButtonCell(new javafx.scene.control.ListCell<Category>() {
            @Override
            protected void updateItem(Category category, boolean empty) {
                super.updateItem(category, empty);
                if (empty || category == null) {
                    setText(null);
                } else {
                    setText(category.getName());
                }
            }
        });
        
        // Initialiser le ComboBox des statuts d'enchère
        if (auctionStatusComboBox != null) {
            auctionStatusComboBox.getItems().addAll("ACTIVE", "PENDING");
            auctionStatusComboBox.setValue("ACTIVE");
        }
        
        // Initialiser le ComboBox du type de durée
        if (durationTypeComboBox != null) {
            durationTypeComboBox.getItems().addAll("Jours", "Heures et Minutes");
            durationTypeComboBox.setValue("Jours");
            
            // Listener pour changer les champs affichés
            durationTypeComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue != null) {
                    if ("Jours".equals(newValue)) {
                        // Afficher le champ jours
                        durationLabel.setText("Durée (jours):");
                        auctionDurationDaysField.setVisible(true);
                        auctionDurationDaysField.setManaged(true);
                        auctionDurationHoursField.setVisible(false);
                        auctionDurationHoursField.setManaged(false);
                        auctionDurationMinutesField.setVisible(false);
                        auctionDurationMinutesField.setManaged(false);
                    } else if ("Heures et Minutes".equals(newValue)) {
                        // Afficher les champs heures et minutes
                        durationLabel.setText("Durée:");
                        auctionDurationDaysField.setVisible(false);
                        auctionDurationDaysField.setManaged(false);
                        auctionDurationHoursField.setVisible(true);
                        auctionDurationHoursField.setManaged(true);
                        auctionDurationMinutesField.setVisible(true);
                        auctionDurationMinutesField.setManaged(true);
                    }
                }
            });
            
            // Déclencher le listener pour l'état initial
            durationTypeComboBox.getSelectionModel().select(0);
        }
        
        // Valeur par défaut pour la durée (7 jours)
        if (auctionDurationDaysField != null && auctionDurationDaysField.getText().isEmpty()) {
            auctionDurationDaysField.setText("7");
        }
    }

    /**
     * Méthode appelée par Main pour initialiser le formulaire
     */
    public void setMainApp(Main mainApp, User user, Item item) {
        this.mainApp = mainApp;
        this.currentUser = user;
        this.currentItem = item;

        if (item != null) {
            // Mode édition
            titleLabel.setText("Modifier l'item");
            itemTitleField.setText(item.getTitle());
            descriptionArea.setText(item.getDescription());
            priceField.setText(item.getPrice().toString());
            currentImagePath = item.getImageUrl();
            
            if (item.getCategoryId() != null) {
                Category category = itemService.getCategoryById(item.getCategoryId());
                categoryComboBox.setValue(category);
            }
            
            // Afficher le bouton de suppression en mode édition
            if (deleteButton != null) {
                deleteButton.setVisible(true);
                deleteButton.setManaged(true);
            }
            
            updateImageLabel();
        } else {
            // Mode création
            titleLabel.setText("Nouvel item");
            itemTitleField.clear();
            descriptionArea.clear();
            priceField.clear();
            categoryComboBox.setValue(null);
            currentImagePath = null;
            
            // Masquer le bouton de suppression en mode création
            if (deleteButton != null) {
                deleteButton.setVisible(false);
                deleteButton.setManaged(false);
            }
            
            updateImageLabel();
        }
    }

    /**
     * Gère l'action du bouton "Enregistrer"
     */
    @FXML
    private void handleSave() {
        // Validation
        if (itemTitleField.getText().trim().isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Le titre est obligatoire");
            return;
        }

        // Validation du prix
        String priceText = priceField.getText().trim();
        if (priceText.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Le prix est obligatoire");
            return;
        }
        
        BigDecimal price;
        try {
            price = new BigDecimal(priceText);
            if (price.compareTo(BigDecimal.ZERO) < 0) {
                showAlert(Alert.AlertType.ERROR, "Erreur", "Le prix doit être positif");
                return;
            }
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Le prix doit être un nombre valide (ex: 10.50)");
            return;
        }

        Category selectedCategory = categoryComboBox.getValue();
        Integer categoryId = selectedCategory != null ? selectedCategory.getId() : null;

        try {
            if (currentItem != null) {
                // Mode édition
                currentItem.setTitle(itemTitleField.getText().trim());
                currentItem.setDescription(descriptionArea.getText());
                currentItem.setPrice(price);
                currentItem.setCategoryId(categoryId);
                currentItem.setImageUrl(currentImagePath);

                if (itemService.updateItem(currentItem)) {
                    showAlert(Alert.AlertType.INFORMATION, "Succès", "Item modifié avec succès");
                    handleCancel(); // Retourner à la liste
                } else {
                    showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de modifier l'item");
                }
            } else {
                // Mode création
                // Récupérer le statut et la durée d'enchère
                String statusText = auctionStatusComboBox != null && auctionStatusComboBox.getValue() != null 
                    ? auctionStatusComboBox.getValue() 
                    : "ACTIVE";
                Item.AuctionStatus auctionStatus = Item.AuctionStatus.valueOf(statusText);
                
                int durationHours = 168; // Default: 7 days
                String durationType = durationTypeComboBox != null && durationTypeComboBox.getValue() != null
                    ? durationTypeComboBox.getValue()
                    : "Jours";
                
                try {
                    if ("Jours".equals(durationType)) {
                        // Mode jours
                        if (auctionDurationDaysField != null && !auctionDurationDaysField.getText().trim().isEmpty()) {
                            int days = Integer.parseInt(auctionDurationDaysField.getText().trim());
                            if (days < 1) {
                                showAlert(Alert.AlertType.ERROR, "Erreur", "La durée de l'enchère doit être d'au moins 1 jour");
                                return;
                            }
                            durationHours = days * 24;
                        }
                    } else if ("Heures et Minutes".equals(durationType)) {
                        // Mode heures et minutes
                        int hours = 0;
                        int minutes = 0;
                        
                        if (auctionDurationHoursField != null && !auctionDurationHoursField.getText().trim().isEmpty()) {
                            hours = Integer.parseInt(auctionDurationHoursField.getText().trim());
                            if (hours < 0) {
                                showAlert(Alert.AlertType.ERROR, "Erreur", "Le nombre d'heures doit être positif");
                                return;
                            }
                        }
                        
                        if (auctionDurationMinutesField != null && !auctionDurationMinutesField.getText().trim().isEmpty()) {
                            minutes = Integer.parseInt(auctionDurationMinutesField.getText().trim());
                            if (minutes < 0 || minutes >= 60) {
                                showAlert(Alert.AlertType.ERROR, "Erreur", "Le nombre de minutes doit être entre 0 et 59");
                                return;
                            }
                        }
                        
                        if (hours == 0 && minutes == 0) {
                            showAlert(Alert.AlertType.ERROR, "Erreur", "Veuillez spécifier au moins 1 heure ou 1 minute");
                            return;
                        }
                        
                        // Convertir heures + minutes en heures totales (arrondir à l'heure supérieure)
                        durationHours = hours;
                        if (minutes > 0) {
                            durationHours++; // Arrondir à l'heure supérieure si il y a des minutes
                        }
                        if (durationHours < 1) {
                            durationHours = 1; // Minimum 1 heure
                        }
                    }
                } catch (NumberFormatException e) {
                    showAlert(Alert.AlertType.ERROR, "Erreur", "La durée de l'enchère doit être un nombre valide");
                    return;
                }
                
                Item newItem = itemService.createItem(
                    itemTitleField.getText().trim(),
                    descriptionArea.getText(),
                    currentImagePath,
                    price,
                    categoryId,
                    currentUser.getId(),
                    auctionStatus,
                    durationHours
                );

                if (newItem != null) {
                    showAlert(Alert.AlertType.INFORMATION, "Succès", "Item créé avec succès");
                    
                    // Notifier tous les dashboards actifs pour rafraîchir la liste
                    if (mainApp != null) {
                        mainApp.notifyAllDashboardsRefresh();
                    }
                    
                    handleCancel(); // Retourner à la liste
                } else {
                    showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de créer l'item");
                }
            }
        } catch (IllegalArgumentException e) {
            showAlert(Alert.AlertType.ERROR, "Erreur de validation", e.getMessage());
        } catch (Exception e) {
            String errorMessage = "Une erreur est survenue lors de l'enregistrement.\n\n";
            if (e.getCause() != null) {
                errorMessage += "Détails: " + e.getCause().getMessage();
            } else {
                errorMessage += "Détails: " + e.getMessage();
            }
            showAlert(Alert.AlertType.ERROR, "Erreur d'enregistrement", errorMessage);
            e.printStackTrace();
        }
    }

    /**
     * Gère l'action du bouton "Annuler"
     */
    @FXML
    private void handleCancel() {
        if (mainApp != null && currentUser != null) {
            // Obtenir le stage actuel depuis la scène du bouton
            javafx.stage.Stage currentStage = null;
            if (cancelButton != null && cancelButton.getScene() != null) {
                currentStage = (javafx.stage.Stage) cancelButton.getScene().getWindow();
            }
            mainApp.showMyItemsScene(currentUser, currentStage);
        }
    }
    
    /**
     * Gère l'action du bouton "Supprimer"
     */
    @FXML
    private void handleDelete() {
        if (currentItem == null || currentUser == null) {
            return;
        }
        
        // Confirmation avant suppression
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirmation de suppression");
        confirmAlert.setHeaderText("Supprimer l'item");
        confirmAlert.setContentText("Êtes-vous sûr de vouloir supprimer '" + currentItem.getTitle() + "' ?\n\nCette action est irréversible.");
        
        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    if (itemService.deleteItem(currentItem.getId(), currentUser.getId())) {
                        showAlert(Alert.AlertType.INFORMATION, "Succès", "Item supprimé avec succès");
                        handleCancel(); // Retourner à la liste
                    } else {
                        showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de supprimer l'item");
                    }
                } catch (Exception e) {
                    showAlert(Alert.AlertType.ERROR, "Erreur", "Une erreur est survenue lors de la suppression: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        });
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
    
    /**
     * Choisir une image et la copier dans le dossier uploads
     */
    @FXML
    private void handleChooseImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Choisir une image");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );
        
        File file = fileChooser.showOpenDialog(chooseImageButton.getScene().getWindow());
        if (file != null) {
            try {
                Path uploadsDir = getUploadsDir();
                Files.createDirectories(uploadsDir);
                
                String extension = getExtension(file.getName());
                String newFileName = UUID.randomUUID() + (extension.isEmpty() ? "" : "." + extension);
                Path target = uploadsDir.resolve(newFileName);
                
                Files.copy(file.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
                currentImagePath = target.toAbsolutePath().toString();
                updateImageLabel();
            } catch (IOException e) {
                showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de copier l'image : " + e.getMessage());
            }
        }
    }
    
    private void updateImageLabel() {
        if (imagePathLabel != null) {
            imagePathLabel.setText(currentImagePath != null ? new File(currentImagePath).getName() : "Aucune image sélectionnée");
        }
    }
    
    private Path getUploadsDir() {
        String userHome = System.getProperty("user.home");
        return Path.of(userHome, ".javafx-auction", "uploads");
    }
    
    private String getExtension(String fileName) {
        int idx = fileName.lastIndexOf('.');
        if (idx == -1 || idx == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(idx + 1);
    }
    
    /**
     * Gère l'action du bouton "Nouvelle catégorie"
     * Ouvre une boîte de dialogue pour créer une nouvelle catégorie
     */
    @FXML
    private void handleNewCategory() {
        // Créer une boîte de dialogue personnalisée
        Dialog<Category> dialog = new Dialog<>();
        dialog.setTitle("Nouvelle catégorie");
        dialog.setHeaderText("Créer une nouvelle catégorie");
        
        // Créer les champs du formulaire
        TextField nameField = new TextField();
        nameField.setPromptText("Nom de la catégorie");
        TextArea descriptionArea = new TextArea();
        descriptionArea.setPromptText("Description (optionnel)");
        descriptionArea.setPrefRowCount(3);
        descriptionArea.setWrapText(true);
        
        VBox vbox = new VBox(10);
        vbox.getChildren().addAll(
            new Label("Nom *:"),
            nameField,
            new Label("Description:"),
            descriptionArea
        );
        vbox.setPadding(new Insets(20));
        
        dialog.getDialogPane().setContent(vbox);
        dialog.getDialogPane().getButtonTypes().addAll(
            ButtonType.OK,
            ButtonType.CANCEL
        );
        
        // Validation : le nom est obligatoire
        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.setDisable(true);
        
        nameField.textProperty().addListener((observable, oldValue, newValue) -> {
            okButton.setDisable(newValue == null || newValue.trim().isEmpty());
        });
        
        // Convertir le résultat en Category
        dialog.setResultConverter(buttonType -> {
            if (buttonType == ButtonType.OK) {
                String name = nameField.getText().trim();
                String description = descriptionArea.getText().trim();
                
                if (name.isEmpty()) {
                    return null;
                }
                
                try {
                    Category newCategory = itemService.createCategory(name, description.isEmpty() ? null : description);
                    if (newCategory != null) {
                        // Rafraîchir la liste des catégories
                        categoriesList.clear();
                        categoriesList.addAll(itemService.getAllCategories());
                        
                        // Sélectionner la nouvelle catégorie
                        categoryComboBox.setValue(newCategory);
                        
                        showAlert(Alert.AlertType.INFORMATION, "Succès", "Catégorie créée avec succès");
                        return newCategory;
                    } else {
                        showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de créer la catégorie. Une catégorie avec ce nom existe peut-être déjà.");
                        return null;
                    }
                } catch (IllegalArgumentException e) {
                    showAlert(Alert.AlertType.ERROR, "Erreur de validation", e.getMessage());
                    return null;
                } catch (Exception e) {
                    showAlert(Alert.AlertType.ERROR, "Erreur", "Une erreur est survenue: " + e.getMessage());
                    return null;
                }
            }
            return null;
        });
        
        // Afficher la boîte de dialogue
        dialog.showAndWait();
    }
}



