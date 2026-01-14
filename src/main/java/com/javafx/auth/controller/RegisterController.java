package com.javafx.auth.controller;

import com.javafx.auth.Main;
import com.javafx.auth.service.AuthService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller pour l'écran d'inscription
 */
public class RegisterController {
    @FXML
    private TextField nameField;
    
    @FXML
    private TextField emailField;
    
    @FXML
    private PasswordField passwordField;
    
    @FXML
    private PasswordField confirmPasswordField;
    
    @FXML
    private Label messageLabel;
    
    @FXML
    private javafx.scene.control.Button registerButton;
    
    @FXML
    private javafx.scene.control.Button backButton;
    
    private AuthService authService;
    private Main mainApp;

    public RegisterController() {
        this.authService = new AuthService();
    }

    /**
     * Initialise le controller
     */
    @FXML
    private void initialize() {
        messageLabel.setText("");
        messageLabel.setVisible(false);
        messageLabel.setManaged(false);
    }

    /**
     * Méthode appelée par Main pour passer la référence à l'application principale
     */
    public void setMainApp(Main mainApp) {
        this.mainApp = mainApp;
    }

    /**
     * Gère l'action du bouton d'inscription
     */
    @FXML
    private void handleRegister() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        // Validation des champs vides
        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            showMessage("Veuillez remplir tous les champs", true);
            return;
        }

        // Validation du format email
        if (!isValidEmail(email)) {
            showMessage("Format d'email invalide", true);
            return;
        }

        // Validation de la longueur du mot de passe
        if (password.length() < 6) {
            showMessage("Le mot de passe doit contenir au moins 6 caractères", true);
            return;
        }

        // Validation de la confirmation du mot de passe
        if (!password.equals(confirmPassword)) {
            showMessage("Les mots de passe ne correspondent pas", true);
            return;
        }

        // Tentative d'inscription
        try {
            var user = authService.register(name, email, password);
            
            if (user != null) {
                showMessage("Inscription réussie ! Vous pouvez maintenant vous connecter.", false);
                messageLabel.setStyle("-fx-text-fill: #00aa00;");
                
                // Effacer les champs après succès
                clearFields();
                
                // Optionnel: rediriger vers l'écran de connexion après 2 secondes
                // ou directement
                if (mainApp != null) {
                    // mainApp.showLoginScene();
                }
            } else {
                showMessage("Erreur lors de l'inscription", true);
            }
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage(), true);
        } catch (Exception e) {
            showMessage("Erreur lors de l'inscription: " + e.getMessage(), true);
            e.printStackTrace();
        }
    }

    /**
     * Gère l'action du bouton retour (retour à l'écran de connexion)
     */
    @FXML
    private void handleBack() {
        if (mainApp != null) {
            mainApp.showLoginScene();
        }
    }

    /**
     * Affiche un message à l'utilisateur
     * @param message Le message à afficher
     * @param isError true si c'est une erreur (rouge), false si succès (vert)
     */
    private void showMessage(String message, boolean isError) {
        messageLabel.setText(message);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
        
        if (isError) {
            messageLabel.getStyleClass().removeAll("success");
            if (!messageLabel.getStyleClass().contains("error")) {
                messageLabel.getStyleClass().add("error");
            }
        } else {
            messageLabel.getStyleClass().removeAll("error");
            if (!messageLabel.getStyleClass().contains("success")) {
                messageLabel.getStyleClass().add("success");
            }
        }
    }

    /**
     * Valide le format d'un email
     * @param email L'email à valider
     * @return true si le format est valide
     */
    private boolean isValidEmail(String email) {
        String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";
        return email.matches(emailRegex);
    }

    /**
     * Efface tous les champs du formulaire
     */
    private void clearFields() {
        nameField.clear();
        emailField.clear();
        passwordField.clear();
        confirmPasswordField.clear();
    }
}



