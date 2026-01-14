package com.javafx.auth.controller;

import com.javafx.auth.Main;
import com.javafx.auth.model.User;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Controller pour l'affichage du timer de ban
 */
public class BanTimerController {
    @FXML
    private Label banReasonLabel;
    
    @FXML
    private Label timerLabel;
    
    @FXML
    private Button closeButton;
    
    private Main mainApp;
    private User bannedUser;
    private Timeline timeline;
    
    @FXML
    private void initialize() {
        // Timeline pour mettre à jour le timer chaque seconde
        timeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> updateTimer()));
        timeline.setCycleCount(Timeline.INDEFINITE);
    }
    
    /**
     * Initialise le controller avec l'utilisateur banni
     */
    public void setMainApp(Main mainApp, User user) {
        this.mainApp = mainApp;
        this.bannedUser = user;
        
        // Afficher la raison du ban
        if (user.getSuspensionReason() != null && !user.getSuspensionReason().isEmpty()) {
            banReasonLabel.setText("Raison: " + user.getSuspensionReason());
        } else {
            banReasonLabel.setText("Votre compte a été suspendu par un administrateur.");
        }
        
        // Démarrer le timer
        updateTimer();
        timeline.play();
    }
    
    /**
     * Met à jour l'affichage du timer
     */
    private void updateTimer() {
        if (bannedUser == null) {
            return;
        }
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = bannedUser.getBanExpiresAt();
        
        if (expiresAt == null) {
            // Ban permanent
            timerLabel.setText("Ban permanent");
            timeline.stop();
            return;
        }
        
        if (now.isAfter(expiresAt) || now.isEqual(expiresAt)) {
            // Le ban a expiré
            timerLabel.setText("Ban expiré ! Vous pouvez vous reconnecter.");
            timeline.stop();
            return;
        }
        
        // Calculer le temps restant
        long days = ChronoUnit.DAYS.between(now, expiresAt);
        long hours = ChronoUnit.HOURS.between(now, expiresAt) % 24;
        long minutes = ChronoUnit.MINUTES.between(now, expiresAt) % 60;
        long seconds = ChronoUnit.SECONDS.between(now, expiresAt) % 60;
        
        String timeRemaining;
        if (days > 0) {
            timeRemaining = String.format("%d jour(s), %d heure(s), %d minute(s), %d seconde(s)", 
                days, hours, minutes, seconds);
        } else if (hours > 0) {
            timeRemaining = String.format("%d heure(s), %d minute(s), %d seconde(s)", 
                hours, minutes, seconds);
        } else if (minutes > 0) {
            timeRemaining = String.format("%d minute(s), %d seconde(s)", minutes, seconds);
        } else {
            timeRemaining = String.format("%d seconde(s)", seconds);
        }
        
        timerLabel.setText(timeRemaining);
    }
    
    /**
     * Gère la fermeture de la fenêtre
     */
    @FXML
    private void handleClose() {
        if (timeline != null) {
            timeline.stop();
        }
        if (mainApp != null) {
            javafx.stage.Stage currentStage = (javafx.stage.Stage) closeButton.getScene().getWindow();
            mainApp.showLoginScene(currentStage);
        }
    }
}
