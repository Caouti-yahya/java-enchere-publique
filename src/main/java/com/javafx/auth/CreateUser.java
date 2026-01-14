package com.javafx.auth;

import com.javafx.auth.service.AuthService;
import com.javafx.auth.model.User;

/**
 * Script utilitaire pour créer un utilisateur
 */
public class CreateUser {
    public static void main(String[] args) {
        String name = "user";
        String email = "user@example.com";
        String password = "user123";
        
        // Si des arguments sont fournis, les utiliser
        if (args.length >= 1) {
            name = args[0];
        }
        if (args.length >= 2) {
            email = args[1];
        }
        if (args.length >= 3) {
            password = args[2];
        }
        
        System.out.println("Création de l'utilisateur...");
        System.out.println("Nom: " + name);
        System.out.println("Email: " + email);
        System.out.println("Mot de passe: " + password);
        
        try {
            AuthService authService = new AuthService();
            User user = authService.register(name, email, password);
            
            if (user != null) {
                System.out.println("\n✅ Utilisateur créé avec succès !");
                System.out.println("ID: " + user.getId());
                System.out.println("Nom: " + user.getName());
                System.out.println("Email: " + user.getEmail());
                
                // Créer aussi un wallet pour cet utilisateur
                com.javafx.auth.service.WalletService walletService = new com.javafx.auth.service.WalletService();
                walletService.getOrCreateWallet(user.getId());
                System.out.println("✅ Wallet créé pour l'utilisateur");
            } else {
                System.out.println("\n❌ Erreur: Impossible de créer l'utilisateur");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("\n❌ Erreur: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("\n❌ Erreur lors de la création: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

