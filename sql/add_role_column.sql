-- Script SQL pour ajouter toutes les colonnes de modération à la table users
-- À exécuter si les colonnes n'existent pas encore

-- Ajouter les colonnes de rôle et suspension aux users
ALTER TABLE users ADD COLUMN IF NOT EXISTS role VARCHAR(20) DEFAULT 'USER' CHECK (role IN ('USER', 'MODERATOR', 'ADMIN'));
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_suspended BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS suspension_reason TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS suspended_at TIMESTAMP;
ALTER TABLE users ADD COLUMN IF NOT EXISTS suspended_by INTEGER REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS ban_expires_at TIMESTAMP;

-- Mettre à jour les utilisateurs existants pour qu'ils aient le rôle USER par défaut
UPDATE users SET role = 'USER' WHERE role IS NULL;
UPDATE users SET is_suspended = FALSE WHERE is_suspended IS NULL;

-- Créer les index si nécessaire
CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);
CREATE INDEX IF NOT EXISTS idx_users_is_suspended ON users(is_suspended);
CREATE INDEX IF NOT EXISTS idx_users_ban_expires_at ON users(ban_expires_at);
