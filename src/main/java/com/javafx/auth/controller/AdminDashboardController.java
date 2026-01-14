package com.javafx.auth.controller;

import com.javafx.auth.Main;
import com.javafx.auth.dao.UserDAO;
import com.javafx.auth.model.Bid;
import com.javafx.auth.model.Item;
import com.javafx.auth.model.User;
import com.javafx.auth.service.AdminService;
import com.javafx.auth.service.ItemService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.util.Callback;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Controller pour le dashboard administrateur
 */
public class AdminDashboardController {
    @FXML
    private Label welcomeLabel;
    
    @FXML
    private Button actAsClientButton;
    
    @FXML
    private Button logoutButton;
    
    // User management
    @FXML
    private TextField userSearchField;
    
    @FXML
    private Button userSearchButton;
    
    @FXML
    private Button refreshUsersButton;
    
    @FXML
    private TableView<User> usersTable;
    
    @FXML
    private TableColumn<User, Integer> userIdColumn;
    
    @FXML
    private TableColumn<User, String> userNameColumn;
    
    @FXML
    private TableColumn<User, String> userEmailColumn;
    
    @FXML
    private TableColumn<User, String> userRoleColumn;
    
    @FXML
    private TableColumn<User, String> userStatusColumn;
    
    @FXML
    private TableColumn<User, String> userBanExpiresColumn;
    
    @FXML
    private TableColumn<User, Void> userActionsColumn;
    
    // Bid management
    @FXML
    private TextField bidSearchField;
    
    @FXML
    private Button bidSearchButton;
    
    @FXML
    private Button refreshBidsButton;
    
    @FXML
    private TableView<BidTableRow> bidsTable;
    
    @FXML
    private TableColumn<BidTableRow, Integer> bidIdColumn;
    
    @FXML
    private TableColumn<BidTableRow, String> bidItemColumn;
    
    @FXML
    private TableColumn<BidTableRow, String> bidBidderColumn;
    
    @FXML
    private TableColumn<BidTableRow, String> bidAmountColumn;
    
    @FXML
    private TableColumn<BidTableRow, String> bidStatusColumn;
    
    @FXML
    private TableColumn<BidTableRow, String> bidCreatedColumn;
    
    @FXML
    private TableColumn<BidTableRow, Void> bidActionsColumn;
    
    // Item management
    @FXML
    private TextField itemSearchField;
    
    @FXML
    private Button itemSearchButton;
    
    @FXML
    private Button refreshItemsButton;
    
    @FXML
    private TableView<ItemTableRow> itemsTable;
    
    @FXML
    private TableColumn<ItemTableRow, Integer> itemIdColumn;
    
    @FXML
    private TableColumn<ItemTableRow, String> itemTitleColumn;
    
    @FXML
    private TableColumn<ItemTableRow, String> itemSellerColumn;
    
    @FXML
    private TableColumn<ItemTableRow, String> itemPriceColumn;
    
    @FXML
    private TableColumn<ItemTableRow, String> itemStatusColumn;
    
    @FXML
    private TableColumn<ItemTableRow, String> itemBidsCountColumn;
    
    @FXML
    private TableColumn<ItemTableRow, String> itemCreatedColumn;
    
    @FXML
    private TableColumn<ItemTableRow, Void> itemActionsColumn;
    
    private AdminService adminService;
    private ItemService itemService;
    private UserDAO userDAO;
    private Main mainApp;
    private User currentAdmin;
    private ObservableList<User> usersList;
    private ObservableList<BidTableRow> bidsList;
    private ObservableList<ItemTableRow> itemsList;
    
    // Helper class for bid table rows
    public static class BidTableRow {
        private Bid bid;
        private String itemTitle;
        private String bidderName;
        
        public BidTableRow(Bid bid, String itemTitle, String bidderName) {
            this.bid = bid;
            this.itemTitle = itemTitle;
            this.bidderName = bidderName;
        }
        
        public Bid getBid() { return bid; }
        public String getItemTitle() { return itemTitle; }
        public String getBidderName() { return bidderName; }
        public Integer getId() { return bid.getId(); }
        public String getAmount() { return String.format("%.2f DH", bid.getAmount()); }
        public String getStatus() { return bid.getStatus().name(); }
        public String getCreated() {
            if (bid.getCreatedAt() != null) {
                return bid.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            }
            return "";
        }
    }
    
    // Helper class for item table rows
    public static class ItemTableRow {
        private Item item;
        private String sellerName;
        private int bidsCount;
        
        public ItemTableRow(Item item, String sellerName, int bidsCount) {
            this.item = item;
            this.sellerName = sellerName;
            this.bidsCount = bidsCount;
        }
        
        public Item getItem() { return item; }
        public String getSellerName() { return sellerName; }
        public Integer getId() { return item.getId(); }
        public String getTitle() { return item.getTitle(); }
        public String getPrice() {
            if (item.getPrice() != null) {
                return String.format("%.2f DH", item.getPrice());
            }
            return "N/A";
        }
        public String getStatus() {
            if (item.getAuctionStatus() != null) {
                return item.getAuctionStatus().name();
            }
            return "N/A";
        }
        public String getBidsCount() { return String.valueOf(bidsCount); }
        public String getCreated() {
            if (item.getCreatedAt() != null) {
                return item.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            }
            return "";
        }
    }
    
    public AdminDashboardController() {
        this.adminService = new AdminService();
        this.itemService = new ItemService();
        this.userDAO = new UserDAO();
        this.usersList = FXCollections.observableArrayList();
        this.bidsList = FXCollections.observableArrayList();
        this.itemsList = FXCollections.observableArrayList();
    }
    
    @FXML
    private void initialize() {
        setupUsersTable();
        setupBidsTable();
        setupItemsTable();
    }
    
    /**
     * Configure la table des utilisateurs
     */
    private void setupUsersTable() {
        userIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        userNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        userEmailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        userRoleColumn.setCellValueFactory(cellData -> {
            User user = cellData.getValue();
            return new javafx.beans.property.SimpleStringProperty(user.getRole().name());
        });
        userStatusColumn.setCellValueFactory(cellData -> {
            User user = cellData.getValue();
            String status = user.isBanned() ? "Banni" : "Actif";
            return new javafx.beans.property.SimpleStringProperty(status);
        });
        userBanExpiresColumn.setCellValueFactory(cellData -> {
            User user = cellData.getValue();
            if (user.getBanExpiresAt() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    user.getBanExpiresAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });
        
        // Actions column
        userActionsColumn.setCellFactory(new Callback<TableColumn<User, Void>, TableCell<User, Void>>() {
            @Override
            public TableCell<User, Void> call(TableColumn<User, Void> param) {
                return new TableCell<User, Void>() {
                    private final Button deleteBtn = new Button("Supprimer");
                    private final Button banBtn = new Button("Bannir");
                    private final Button unbanBtn = new Button("Débannir");
                    private final HBox hbox = new HBox(5);
                    
                    {
                        deleteBtn.setStyle("-fx-background-color: #DC2626; -fx-text-fill: white;");
                        banBtn.setStyle("-fx-background-color: #F59E0B; -fx-text-fill: white;");
                        unbanBtn.setStyle("-fx-background-color: #10B981; -fx-text-fill: white;");
                        hbox.setAlignment(javafx.geometry.Pos.CENTER);
                        hbox.getChildren().addAll(deleteBtn, banBtn, unbanBtn);
                        
                        deleteBtn.setOnAction(e -> {
                            User user = getTableView().getItems().get(getIndex());
                            handleDeleteUser(user);
                        });
                        
                        banBtn.setOnAction(e -> {
                            User user = getTableView().getItems().get(getIndex());
                            handleBanUser(user);
                        });
                        
                        unbanBtn.setOnAction(e -> {
                            User user = getTableView().getItems().get(getIndex());
                            handleUnbanUser(user);
                        });
                    }
                    
                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty) {
                            setGraphic(null);
                        } else {
                            User user = getTableView().getItems().get(getIndex());
                            // Ne pas permettre de supprimer/bannir soi-même
                            if (user.getId().equals(currentAdmin != null ? currentAdmin.getId() : -1)) {
                                deleteBtn.setDisable(true);
                                banBtn.setDisable(true);
                            } else {
                                deleteBtn.setDisable(false);
                                banBtn.setDisable(false);
                            }
                            unbanBtn.setVisible(user.isBanned());
                            banBtn.setVisible(!user.isBanned());
                            setGraphic(hbox);
                        }
                    }
                };
            }
        });
        
        usersTable.setItems(usersList);
    }
    
    /**
     * Configure la table des enchères
     */
    private void setupBidsTable() {
        bidIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        bidItemColumn.setCellValueFactory(new PropertyValueFactory<>("itemTitle"));
        bidBidderColumn.setCellValueFactory(new PropertyValueFactory<>("bidderName"));
        bidAmountColumn.setCellValueFactory(new PropertyValueFactory<>("amount"));
        bidStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        bidCreatedColumn.setCellValueFactory(new PropertyValueFactory<>("created"));
        
        // Actions column
        bidActionsColumn.setCellFactory(new Callback<TableColumn<BidTableRow, Void>, TableCell<BidTableRow, Void>>() {
            @Override
            public TableCell<BidTableRow, Void> call(TableColumn<BidTableRow, Void> param) {
                return new TableCell<BidTableRow, Void>() {
                    private final Button cancelBtn = new Button("Annuler");
                    private final HBox hbox = new HBox(5);
                    
                    {
                        cancelBtn.setStyle("-fx-background-color: #DC2626; -fx-text-fill: white;");
                        hbox.setAlignment(javafx.geometry.Pos.CENTER);
                        hbox.getChildren().add(cancelBtn);
                        
                        cancelBtn.setOnAction(e -> {
                            BidTableRow row = getTableView().getItems().get(getIndex());
                            handleCancelBid(row.getBid());
                        });
                    }
                    
                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty) {
                            setGraphic(null);
                        } else {
                            BidTableRow row = getTableView().getItems().get(getIndex());
                            cancelBtn.setDisable(row.getBid().getStatus() == Bid.BidStatus.REFUNDED);
                            setGraphic(hbox);
                        }
                    }
                };
            }
        });
        
        bidsTable.setItems(bidsList);
    }
    
    /**
     * Configure la table des items
     */
    private void setupItemsTable() {
        itemIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        itemTitleColumn.setCellValueFactory(new PropertyValueFactory<>("title"));
        itemSellerColumn.setCellValueFactory(new PropertyValueFactory<>("sellerName"));
        itemPriceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        itemStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        itemBidsCountColumn.setCellValueFactory(new PropertyValueFactory<>("bidsCount"));
        itemCreatedColumn.setCellValueFactory(new PropertyValueFactory<>("created"));
        
        // Actions column
        itemActionsColumn.setCellFactory(new Callback<TableColumn<ItemTableRow, Void>, TableCell<ItemTableRow, Void>>() {
            @Override
            public TableCell<ItemTableRow, Void> call(TableColumn<ItemTableRow, Void> param) {
                return new TableCell<ItemTableRow, Void>() {
                    private final Button deleteBtn = new Button("Supprimer");
                    private final HBox hbox = new HBox(5);
                    
                    {
                        deleteBtn.setStyle("-fx-background-color: #DC2626; -fx-text-fill: white;");
                        hbox.setAlignment(javafx.geometry.Pos.CENTER);
                        hbox.getChildren().add(deleteBtn);
                        
                        deleteBtn.setOnAction(e -> {
                            ItemTableRow row = getTableView().getItems().get(getIndex());
                            handleDeleteItem(row.getItem());
                        });
                    }
                    
                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty) {
                            setGraphic(null);
                        } else {
                            setGraphic(hbox);
                        }
                    }
                };
            }
        });
        
        itemsTable.setItems(itemsList);
    }
    
    /**
     * Initialise le controller avec l'application principale et l'admin
     */
    public void setMainApp(Main mainApp, User admin) {
        this.mainApp = mainApp;
        this.currentAdmin = admin;
        
        if (admin != null) {
            welcomeLabel.setText("Admin Dashboard - " + admin.getName());
        }
        
        loadUsers();
        loadBids();
        loadItems();
    }
    
    /**
     * Charge tous les utilisateurs
     */
    @FXML
    public void loadUsers() {
        usersList.clear();
        usersList.addAll(adminService.getAllUsers());
    }
    
    /**
     * Charge toutes les enchères
     */
    @FXML
    public void loadBids() {
        bidsList.clear();
        List<Bid> bids = adminService.getAllBids();
        
        for (Bid bid : bids) {
            Item item = itemService.getItemById(bid.getItemId());
            String itemTitle = item != null ? item.getTitle() : "Item #" + bid.getItemId();
            
            User bidder = userDAO.findById(bid.getBidderId());
            String bidderName = bidder != null ? bidder.getName() : "User #" + bid.getBidderId();
            
            bidsList.add(new BidTableRow(bid, itemTitle, bidderName));
        }
    }
    
    /**
     * Charge tous les items
     */
    @FXML
    public void loadItems() {
        itemsList.clear();
        List<Item> items = adminService.getAllItems();
        
        for (Item item : items) {
            User seller = userDAO.findById(item.getSellerId());
            String sellerName = seller != null ? seller.getName() : "User #" + item.getSellerId();
            
            // Compter les enchères actives
            List<Bid> itemBids = adminService.getBidsByItemId(item.getId());
            int activeBidsCount = (int) itemBids.stream()
                .filter(b -> b.getStatus() == Bid.BidStatus.ACTIVE || b.getStatus() == Bid.BidStatus.WINNING)
                .count();
            
            itemsList.add(new ItemTableRow(item, sellerName, activeBidsCount));
        }
    }
    
    /**
     * Recherche d'utilisateurs
     */
    @FXML
    private void handleUserSearch() {
        String keyword = userSearchField.getText().trim().toLowerCase();
        if (keyword.isEmpty()) {
            loadUsers();
            return;
        }
        
        usersList.clear();
        adminService.getAllUsers().stream()
            .filter(u -> u.getName().toLowerCase().contains(keyword) || 
                        u.getEmail().toLowerCase().contains(keyword))
            .forEach(usersList::add);
    }
    
    /**
     * Recherche d'enchères
     */
    @FXML
    private void handleBidSearch() {
        String keyword = bidSearchField.getText().trim();
        if (keyword.isEmpty()) {
            loadBids();
            return;
        }
        
        try {
            Integer bidId = Integer.parseInt(keyword);
            bidsList.clear();
            adminService.getAllBids().stream()
                .filter(b -> b.getId().equals(bidId))
                .forEach(b -> {
                    Item item = itemService.getItemById(b.getItemId());
                    String itemTitle = item != null ? item.getTitle() : "Item #" + b.getItemId();
                    User bidder = userDAO.findById(b.getBidderId());
                    String bidderName = bidder != null ? bidder.getName() : "User #" + b.getBidderId();
                    bidsList.add(new BidTableRow(b, itemTitle, bidderName));
                });
        } catch (NumberFormatException e) {
            // Recherche par titre d'item
            bidsList.clear();
            adminService.getAllBids().forEach(b -> {
                Item item = itemService.getItemById(b.getItemId());
                if (item != null && item.getTitle().toLowerCase().contains(keyword.toLowerCase())) {
                    User bidder = userDAO.findById(b.getBidderId());
                    String bidderName = bidder != null ? bidder.getName() : "User #" + b.getBidderId();
                    bidsList.add(new BidTableRow(b, item.getTitle(), bidderName));
                }
            });
        }
    }
    
    /**
     * Recherche d'items
     */
    @FXML
    private void handleItemSearch() {
        String keyword = itemSearchField.getText().trim().toLowerCase();
        if (keyword.isEmpty()) {
            loadItems();
            return;
        }
        
        itemsList.clear();
        adminService.getAllItems().stream()
            .filter(item -> {
                try {
                    Integer itemId = Integer.parseInt(keyword);
                    return item.getId().equals(itemId);
                } catch (NumberFormatException e) {
                    return item.getTitle().toLowerCase().contains(keyword);
                }
            })
            .forEach(item -> {
                User seller = userDAO.findById(item.getSellerId());
                String sellerName = seller != null ? seller.getName() : "User #" + item.getSellerId();
                List<Bid> itemBids = adminService.getBidsByItemId(item.getId());
                int activeBidsCount = (int) itemBids.stream()
                    .filter(b -> b.getStatus() == Bid.BidStatus.ACTIVE || b.getStatus() == Bid.BidStatus.WINNING)
                    .count();
                itemsList.add(new ItemTableRow(item, sellerName, activeBidsCount));
            });
    }
    
    /**
     * Supprime un utilisateur
     */
    private void handleDeleteUser(User user) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmation de suppression");
        alert.setHeaderText("Supprimer l'utilisateur");
        alert.setContentText("Êtes-vous sûr de vouloir supprimer l'utilisateur " + user.getName() + " (" + user.getEmail() + ") ?\nCette action est irréversible.");
        
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (adminService.deleteUser(user.getId())) {
                showAlert("Succès", "Utilisateur supprimé avec succès", Alert.AlertType.INFORMATION);
                loadUsers();
            } else {
                showAlert("Erreur", "Impossible de supprimer l'utilisateur", Alert.AlertType.ERROR);
            }
        }
    }
    
    /**
     * Bannit un utilisateur
     */
    private void handleBanUser(User user) {
        Dialog<BanDialogResult> dialog = new Dialog<>();
        dialog.setTitle("Bannir un utilisateur");
        dialog.setHeaderText("Bannir " + user.getName());
        
        TextField durationField = new TextField();
        durationField.setPromptText("Nombre de jours");
        TextArea reasonArea = new TextArea();
        reasonArea.setPromptText("Raison du ban");
        reasonArea.setPrefRowCount(3);
        
        javafx.scene.layout.VBox vbox = new javafx.scene.layout.VBox(10);
        vbox.getChildren().addAll(
            new Label("Durée du ban (jours):"),
            durationField,
            new Label("Raison:"),
            reasonArea
        );
        vbox.setPadding(new Insets(20));
        dialog.getDialogPane().setContent(vbox);
        
        ButtonType banButtonType = new ButtonType("Bannir", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(banButtonType, ButtonType.CANCEL);
        
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == banButtonType) {
                try {
                    int days = Integer.parseInt(durationField.getText());
                    String reason = reasonArea.getText();
                    return new BanDialogResult(days, reason);
                } catch (NumberFormatException e) {
                    showAlert("Erreur", "Veuillez entrer un nombre valide de jours", Alert.AlertType.ERROR);
                    return null;
                }
            }
            return null;
        });
        
        Optional<BanDialogResult> result = dialog.showAndWait();
        result.ifPresent(banResult -> {
            if (adminService.banUser(user.getId(), banResult.days, banResult.reason, currentAdmin.getId())) {
                showAlert("Succès", "Utilisateur banni avec succès", Alert.AlertType.INFORMATION);
                loadUsers();
            } else {
                showAlert("Erreur", "Impossible de bannir l'utilisateur", Alert.AlertType.ERROR);
            }
        });
    }
    
    /**
     * Débannit un utilisateur
     */
    private void handleUnbanUser(User user) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmation de déban");
        alert.setHeaderText("Débannir l'utilisateur");
        alert.setContentText("Êtes-vous sûr de vouloir débannir l'utilisateur " + user.getName() + " ?");
        
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (adminService.unbanUser(user.getId())) {
                showAlert("Succès", "Utilisateur débanni avec succès", Alert.AlertType.INFORMATION);
                loadUsers();
            } else {
                showAlert("Erreur", "Impossible de débannir l'utilisateur", Alert.AlertType.ERROR);
            }
        }
    }
    
    /**
     * Annule une enchère
     */
    private void handleCancelBid(Bid bid) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmation d'annulation");
        alert.setHeaderText("Annuler l'enchère");
        alert.setContentText("Êtes-vous sûr de vouloir annuler cette enchère ?\nL'utilisateur sera notifié et remboursé.");
        
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (adminService.cancelBid(bid.getId(), currentAdmin.getId())) {
                showAlert("Succès", "Enchère annulée avec succès. L'utilisateur a été notifié.", Alert.AlertType.INFORMATION);
                loadBids();
                loadItems(); // Refresh items to update bid counts
            } else {
                showAlert("Erreur", "Impossible d'annuler l'enchère", Alert.AlertType.ERROR);
            }
        }
    }
    
    /**
     * Supprime un item
     */
    private void handleDeleteItem(Item item) {
        // Compter les enchères actives
        List<Bid> activeBids = adminService.getBidsByItemId(item.getId()).stream()
            .filter(b -> b.getStatus() == Bid.BidStatus.ACTIVE || b.getStatus() == Bid.BidStatus.WINNING)
            .collect(java.util.stream.Collectors.toList());
        
        String message = "Êtes-vous sûr de vouloir supprimer cet item ?\n";
        if (!activeBids.isEmpty()) {
            message += "Attention: " + activeBids.size() + " enchère(s) active(s) seront annulées et remboursées.\n";
            message += "Tous les enchérisseurs et le vendeur seront notifiés.";
        } else {
            message += "Le vendeur sera notifié.";
        }
        
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmation de suppression");
        alert.setHeaderText("Supprimer l'item: " + item.getTitle());
        alert.setContentText(message);
        
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (adminService.deleteItem(item.getId(), currentAdmin.getId())) {
                showAlert("Succès", "Item supprimé avec succès. Tous les utilisateurs concernés ont été notifiés et remboursés.", Alert.AlertType.INFORMATION);
                loadItems();
                loadBids(); // Refresh bids as some may have been cancelled
            } else {
                showAlert("Erreur", "Impossible de supprimer l'item", Alert.AlertType.ERROR);
            }
        }
    }
    
    /**
     * Agit en tant que client (ouvre le dashboard normal)
     */
    @FXML
    private void handleActAsClient() {
        if (mainApp != null && currentAdmin != null) {
            javafx.stage.Stage currentStage = (javafx.stage.Stage) actAsClientButton.getScene().getWindow();
            mainApp.showDashboardScene(currentAdmin, currentStage);
        }
    }
    
    /**
     * Déconnexion
     */
    @FXML
    private void handleLogout() {
        if (mainApp != null) {
            javafx.stage.Stage currentStage = (javafx.stage.Stage) logoutButton.getScene().getWindow();
            mainApp.showLoginScene(currentStage);
        }
    }
    
    /**
     * Affiche une alerte
     */
    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    /**
     * Classe helper pour le résultat du dialog de ban
     */
    private static class BanDialogResult {
        final int days;
        final String reason;
        
        BanDialogResult(int days, String reason) {
            this.days = days;
            this.reason = reason;
        }
    }
}
