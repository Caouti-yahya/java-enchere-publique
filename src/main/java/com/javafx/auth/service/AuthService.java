package com.javafx.auth.service;

import com.javafx.auth.dao.UserDAO;
import com.javafx.auth.model.User;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Service d'authentification gérant l'inscription et la connexion
 */
public class AuthService {
    private UserDAO userDAO;
    
    // Nombre de rounds pour BCrypt (plus élevé = plus sécurisé mais plus lent)
    private static final int BCRYPT_ROUNDS = 12;

    public AuthService() {
        this.userDAO = new UserDAO();
    }

    /**
     * Inscrit un nouvel utilisateur
     * @param name Le nom de l'utilisateur
     * @param email L'email de l'utilisateur
     * @param password Le mot de passe en clair (sera hashé)
     * @return User créé si succès, null si échec
     * @throws IllegalArgumentException si l'email existe déjà
     */
    public User register(String name, String email, String password) throws IllegalArgumentException {
        return register(name, email, password, User.Role.USER);
    }

    /**
     * Inscrit un nouvel utilisateur avec un rôle spécifique
     * @param name Le nom de l'utilisateur
     * @param email L'email de l'utilisateur
     * @param password Le mot de passe en clair (sera hashé)
     * @param role Le rôle de l'utilisateur (USER, ADMIN, MODERATOR)
     * @return User créé si succès, null si échec
     * @throws IllegalArgumentException si l'email existe déjà
     */
    public User register(String name, String email, String password, User.Role role) throws IllegalArgumentException {
        // Vérifier si l'email existe déjà
        if (userDAO.emailExists(email)) {
            throw new IllegalArgumentException("Cet email est déjà utilisé");
        }

        // Hasher le mot de passe avec BCrypt
        String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt(BCRYPT_ROUNDS));

        // Créer l'utilisateur
        User user = new User(name, email, hashedPassword);
        user.setRole(role != null ? role : User.Role.USER);
        
        if (userDAO.create(user)) {
            return user;
        }
        
        return null;
    }

    /**
     * Connecte un utilisateur en vérifiant ses identifiants
     * @param email L'email de l'utilisateur
     * @param password Le mot de passe en clair
     * @return User si authentification réussie, null sinon
     * @throws IllegalStateException si l'utilisateur est banni (avec message contenant les infos de ban)
     */
    public User login(String email, String password) {
        // Trouver l'utilisateur par email
        User user = userDAO.findByEmail(email);
        
        if (user == null) {
            return null; // Utilisateur non trouvé
        }

        // Vérifier le mot de passe avec BCrypt
        if (BCrypt.checkpw(password, user.getPassword())) {
            // Vérifier si l'utilisateur est banni
            if (user.isBanned()) {
                // Créer une exception avec les informations de ban
                String banMessage = "Votre compte est suspendu";
                if (user.getSuspensionReason() != null && !user.getSuspensionReason().isEmpty()) {
                    banMessage += ": " + user.getSuspensionReason();
                }
                if (user.getBanExpiresAt() != null) {
                    banMessage += ". Le ban expire le: " + user.getBanExpiresAt().toString();
                }
                throw new IllegalStateException(banMessage);
            }
            
            // Ne pas retourner le mot de passe hashé dans l'objet User
            user.setPassword(null);
            return user;
        }
        
        return null; // Mot de passe incorrect
    }
}



