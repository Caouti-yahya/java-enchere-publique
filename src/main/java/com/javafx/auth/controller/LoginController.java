package com.javafx.auth.controller;

import com.javafx.auth.Main;
import com.javafx.auth.service.AuthService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller pour l'écran de connexion
 */
public class LoginController {
    @FXML
    private TextField emailField;
    
    @FXML
    private PasswordField passwordField;
    
    @FXML
    private Label messageLabel;
    
    @FXML
    private javafx.scene.control.Button loginButton;
    
    @FXML
    private javafx.scene.control.Button registerButton;
    
    private AuthService authService;
    private Main mainApp;

    public LoginController() {
        this.authService = new AuthService();
    }

    /**
     * Initialise le controller (appelé par JavaFX après le chargement du FXML)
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
     * Gère l'action du bouton de connexion
     */
    @FXML
    private void handleLogin() {
        String email = emailField.getText().trim();
        String password = passwordField.getText();

        // Validation des champs
        if (email.isEmpty() || password.isEmpty()) {
            showMessage("Veuillez remplir tous les champs", true);
            return;
        }

        // Validation du format email
        if (!isValidEmail(email)) {
            showMessage("Format d'email invalide", true);
            return;
        }

        // Tentative de connexion
        try {
            var user = authService.login(email, password);
            
            if (user != null) {
                // Vérifier si l'utilisateur est banni (double vérification)
                if (user.isBanned()) {
                    // Afficher le timer de ban
                    if (mainApp != null) {
                        mainApp.showBanTimerScene(user);
                    }
                    showMessage("Votre compte est suspendu", true);
                } else {
                    // Ouvrir une nouvelle fenêtre pour cet utilisateur
                    if (mainApp != null) {
                        mainApp.showUserWindow(user);
                    }
                    
                    // Effacer les champs pour permettre une nouvelle connexion
                    emailField.clear();
                    passwordField.clear();
                    showMessage("Connexion réussie ! Fenêtre ouverte pour " + user.getName(), false);
                }
            } else {
                showMessage("Email ou mot de passe incorrect", true);
            }
        } catch (IllegalStateException e) {
            // Utilisateur banni - récupérer l'utilisateur pour afficher le timer
            try {
                // Recharger l'utilisateur pour obtenir les infos de ban
                com.javafx.auth.dao.UserDAO userDAO = new com.javafx.auth.dao.UserDAO();
                com.javafx.auth.model.User bannedUser = userDAO.findByEmail(email);
                if (bannedUser != null && bannedUser.isBanned()) {
                    if (mainApp != null) {
                        mainApp.showBanTimerScene(bannedUser);
                    }
                }
            } catch (Exception ex) {
                // Si on ne peut pas charger l'utilisateur, afficher juste le message
                showMessage(e.getMessage(), true);
            }
        } catch (Exception e) {
            showMessage("Erreur lors de la connexion: " + e.getMessage(), true);
            e.printStackTrace();
        }
    }

    /**
     * Gère l'action du bouton d'inscription (redirection vers l'écran d'inscription)
     */
    @FXML
    private void handleRegister() {
        if (mainApp != null) {
            mainApp.showRegisterScene();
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
}
