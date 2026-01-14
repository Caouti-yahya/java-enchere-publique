-- Script SQL pour ajouter la colonne role à la table users
-- À exécuter si la colonne role n'existe pas encore

-- Ajouter la colonne role si elle n'existe pas
ALTER TABLE users ADD COLUMN IF NOT EXISTS role VARCHAR(20) DEFAULT 'USER' CHECK (role IN ('USER', 'MODERATOR', 'ADMIN'));

-- Mettre à jour les utilisateurs existants pour qu'ils aient le rôle USER par défaut
UPDATE users SET role = 'USER' WHERE role IS NULL;

-- Créer l'index si nécessaire
CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);
