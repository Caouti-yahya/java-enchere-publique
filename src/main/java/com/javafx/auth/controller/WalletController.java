package com.javafx.auth.controller;

import com.javafx.auth.Main;
import com.javafx.auth.model.Transaction;
import com.javafx.auth.model.User;
import com.javafx.auth.model.Wallet;
import com.javafx.auth.service.WalletService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

/**
 * Controller pour la gestion du wallet
 */
public class WalletController {
    @FXML
    private Label balanceLabel;
    
    @FXML
    private Label availableBalanceLabel;
    
    @FXML
    private Label lockedBalanceLabel;
    
    @FXML
    private TextField depositAmountField;
    
    @FXML
    private Button depositButton;
    
    @FXML
    private TextField withdrawAmountField;
    
    @FXML
    private Button withdrawButton;
    
    @FXML
    private ComboBox<String> transactionTypeFilter;
    
    @FXML
    private TableView<Transaction> transactionsTable;
    
    @FXML
    private TableColumn<Transaction, String> dateColumn;
    
    @FXML
    private TableColumn<Transaction, String> typeColumn;
    
    @FXML
    private TableColumn<Transaction, BigDecimal> amountColumn;
    
    @FXML
    private TableColumn<Transaction, BigDecimal> balanceAfterColumn;
    
    @FXML
    private TableColumn<Transaction, String> descriptionColumn;
    
    @FXML
    private Button backButton;
    
    private WalletService walletService;
    private Main mainApp;
    private User currentUser;
    private ObservableList<Transaction> transactionsList;
    private ObservableList<Transaction> filteredTransactionsList;

    public WalletController() {
        this.walletService = new WalletService();
        this.transactionsList = FXCollections.observableArrayList();
        this.filteredTransactionsList = FXCollections.observableArrayList();
    }

    @FXML
    private void initialize() {
        // Configuration des colonnes
        dateColumn.setCellValueFactory(cellData -> {
            Transaction t = cellData.getValue();
            if (t.getCreatedAt() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    t.getCreatedAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });
        
        typeColumn.setCellValueFactory(cellData -> {
            Transaction t = cellData.getValue();
            String typeText = switch (t.getTransactionType()) {
                case DEPOSIT -> "💰 Dépôt";
                case WITHDRAWAL -> "💸 Retrait";
                case BID_LOCK -> "🔒 Verrouillage enchère";
                case BID_REFUND -> "↩️ Remboursement";
                case PAYMENT -> "💳 Paiement";
                case ESCROW_RELEASE -> "✅ Libération escrow";
            };
            return new javafx.beans.property.SimpleStringProperty(typeText);
        });
        
        amountColumn.setCellValueFactory(new PropertyValueFactory<>("amount"));
        amountColumn.setCellFactory(column -> new TableCell<Transaction, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal amount, boolean empty) {
                super.updateItem(amount, empty);
                if (empty || amount == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f DH", amount));
                    if (amount.compareTo(BigDecimal.ZERO) < 0) {
                        setStyle("-fx-text-fill: #EF4444;");
                    } else {
                        setStyle("-fx-text-fill: #10B981;");
                    }
                }
            }
        });
        
        balanceAfterColumn.setCellValueFactory(new PropertyValueFactory<>("balanceAfter"));
        balanceAfterColumn.setCellFactory(column -> new TableCell<Transaction, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal balance, boolean empty) {
                super.updateItem(balance, empty);
                if (empty || balance == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f DH", balance));
                }
            }
        });
        
        descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));
        
        // Configuration du filtre
        transactionTypeFilter.getItems().addAll("Tous", "Dépôts", "Retraits", "Enchères", "Paiements");
        transactionTypeFilter.setValue("Tous");
        transactionTypeFilter.setOnAction(e -> filterTransactions());
        
        transactionsTable.setItems(filteredTransactionsList);
    }

    /**
     * Initialise le controller
     */
    public void setMainApp(Main mainApp, User user) {
        this.mainApp = mainApp;
        this.currentUser = user;
        
        loadWalletData();
    }

    /**
     * Charge les données du wallet
     */
    private void loadWalletData() {
        walletService.getWallet(currentUser.getId()).ifPresent(wallet -> {
            balanceLabel.setText(String.format("%.2f DH", wallet.getBalance()));
            availableBalanceLabel.setText(String.format("%.2f DH", wallet.getAvailableBalance()));
            lockedBalanceLabel.setText(String.format("%.2f DH", wallet.getLockedBalance()));
        });
        
        loadTransactions();
    }

    /**
     * Charge les transactions
     */
    private void loadTransactions() {
        transactionsList.clear();
        transactionsList.addAll(
            walletService.getTransactionHistory(currentUser.getId())
                .collect(Collectors.toList())
        );
        filterTransactions();
    }

    /**
     * Filtre les transactions
     */
    private void filterTransactions() {
        String filter = transactionTypeFilter.getValue();
        if (filter == null || "Tous".equals(filter)) {
            filteredTransactionsList.setAll(transactionsList);
        } else {
            filteredTransactionsList.setAll(
                transactionsList.stream()
                    .filter(t -> {
                        return switch (filter) {
                            case "Dépôts" -> t.getTransactionType() == Transaction.TransactionType.DEPOSIT;
                            case "Retraits" -> t.getTransactionType() == Transaction.TransactionType.WITHDRAWAL;
                            case "Enchères" -> t.getTransactionType() == Transaction.TransactionType.BID_LOCK 
                                            || t.getTransactionType() == Transaction.TransactionType.BID_REFUND;
                            case "Paiements" -> t.getTransactionType() == Transaction.TransactionType.PAYMENT 
                                             || t.getTransactionType() == Transaction.TransactionType.ESCROW_RELEASE;
                            default -> true;
                        };
                    })
                    .collect(Collectors.toList())
            );
        }
    }

    /**
     * Gère l'action du bouton "Déposer"
     */
    @FXML
    private void handleDeposit() {
        String amountText = depositAmountField.getText().trim();
        if (amountText.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Veuillez entrer un montant");
            return;
        }
        
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountText);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                showAlert(Alert.AlertType.ERROR, "Erreur", "Le montant doit être positif");
                return;
            }
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Montant invalide");
            return;
        }
        
        try {
            if (walletService.deposit(currentUser.getId(), amount, "Dépôt manuel")) {
                showAlert(Alert.AlertType.INFORMATION, "Succès", "Dépôt effectué avec succès");
                depositAmountField.clear();
                loadWalletData();
            } else {
                showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible d'effectuer le dépôt");
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Une erreur est survenue: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Gère l'action du bouton "Retirer"
     */
    @FXML
    private void handleWithdraw() {
        String amountText = withdrawAmountField.getText().trim();
        if (amountText.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Veuillez entrer un montant");
            return;
        }
        
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountText);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                showAlert(Alert.AlertType.ERROR, "Erreur", "Le montant doit être positif");
                return;
            }
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Montant invalide");
            return;
        }
        
        try {
            if (walletService.withdraw(currentUser.getId(), amount, "Retrait manuel")) {
                showAlert(Alert.AlertType.INFORMATION, "Succès", "Retrait effectué avec succès");
                withdrawAmountField.clear();
                loadWalletData();
            } else {
                showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible d'effectuer le retrait. Vérifiez votre solde disponible.");
            }
        } catch (IllegalArgumentException e) {
            showAlert(Alert.AlertType.ERROR, "Erreur", e.getMessage());
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Une erreur est survenue: " + e.getMessage());
            e.printStackTrace();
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

