-- Script SQL pour ajouter les fonctionnalités de modération
-- À exécuter après init.sql

-- Ajouter les colonnes de rôle et suspension aux users
ALTER TABLE users ADD COLUMN IF NOT EXISTS role VARCHAR(20) DEFAULT 'USER' CHECK (role IN ('USER', 'MODERATOR', 'ADMIN'));
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_suspended BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS suspension_reason TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS suspended_at TIMESTAMP;
ALTER TABLE users ADD COLUMN IF NOT EXISTS suspended_by INTEGER REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS ban_expires_at TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);
CREATE INDEX IF NOT EXISTS idx_users_is_suspended ON users(is_suspended);
CREATE INDEX IF NOT EXISTS idx_users_ban_expires_at ON users(ban_expires_at);

-- Table pour les rapports de modération
CREATE TABLE IF NOT EXISTS moderation_reports (
    id SERIAL PRIMARY KEY,
    reported_item_id INTEGER REFERENCES items(id) ON DELETE CASCADE NOT NULL,
    reported_user_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    reporter_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    reason TEXT NOT NULL,
    status VARCHAR(20) DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'REVIEWING', 'RESOLVED', 'DISMISSED')),
    moderator_id INTEGER REFERENCES users(id) ON DELETE SET NULL,
    resolution_notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    resolved_at TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_moderation_reports_item_id ON moderation_reports(reported_item_id);
CREATE INDEX IF NOT EXISTS idx_moderation_reports_user_id ON moderation_reports(reported_user_id);
CREATE INDEX IF NOT EXISTS idx_moderation_reports_status ON moderation_reports(status);

-- Table pour les actions de modération
CREATE TABLE IF NOT EXISTS moderation_actions (
    id SERIAL PRIMARY KEY,
    moderator_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    target_user_id INTEGER REFERENCES users(id) ON DELETE CASCADE,
    target_item_id INTEGER REFERENCES items(id) ON DELETE CASCADE,
    action_type VARCHAR(50) NOT NULL, -- SUSPEND_USER, UNSUSPEND_USER, DELETE_ITEM, WARN_USER
    reason TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_moderation_actions_moderator_id ON moderation_actions(moderator_id);
CREATE INDEX IF NOT EXISTS idx_moderation_actions_target_user_id ON moderation_actions(target_user_id);
CREATE INDEX IF NOT EXISTS idx_moderation_actions_action_type ON moderation_actions(action_type);

-- Créer un utilisateur admin par défaut (mot de passe: admin123)
-- Note: Le hash BCrypt pour "admin123" doit être généré et remplacé
INSERT INTO users (name, email, password, role) 
VALUES ('Administrateur', 'admin@example.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5GyYJqJqJqJqK', 'ADMIN')
ON CONFLICT (email) DO UPDATE SET role = 'ADMIN';
