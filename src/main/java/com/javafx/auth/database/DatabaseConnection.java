package com.javafx.auth.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Classe de gestion de la connexion à la base de données PostgreSQL
 * Utilise le pattern Singleton pour garantir une seule instance de connexion
 * Supporte les variables d'environnement pour la configuration Docker
 */
public class DatabaseConnection {
    // Paramètres de connexion (avec support des variables d'environnement pour Docker)
    private static final String DB_HOST = System.getenv().getOrDefault("DB_HOST", "localhost");
    private static final String DB_PORT = System.getenv().getOrDefault("DB_PORT", "5432");
    private static final String DB_NAME = System.getenv().getOrDefault("DB_NAME", "authdb");
    private static final String DB_USER = System.getenv().getOrDefault("DB_USER", "postgres");
    private static final String DB_PASSWORD = System.getenv().getOrDefault("DB_PASSWORD", "postgres");
    
    private static final String URL = "jdbc:postgresql://" + DB_HOST + ":" + DB_PORT + "/" + DB_NAME;
    private static final String USER = DB_USER;
    private static final String PASSWORD = DB_PASSWORD;
    
    private static DatabaseConnection instance;

    /**
     * Constructeur privé pour le pattern Singleton
     */
    private DatabaseConnection() {
        try {
            // Chargement du driver PostgreSQL
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("Erreur: Driver PostgreSQL non trouvé");
            e.printStackTrace();
        }
    }

    /**
     * Méthode pour obtenir l'instance unique de DatabaseConnection
     * @return L'instance unique
     */
    public static DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    /**
     * Obtient une nouvelle connexion à la base de données
     * Chaque appel crée une nouvelle connexion pour éviter les problèmes de fermeture
     * @return Connection à PostgreSQL
     * @throws SQLException si la connexion échoue
     */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
