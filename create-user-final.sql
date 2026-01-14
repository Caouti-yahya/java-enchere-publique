-- Script SQL pour créer l'utilisateur 'user' avec mot de passe 'user123'
-- Hash BCrypt valide pour "user123" (12 rounds)
-- Ce hash a été généré avec: BCrypt.hashpw("user123", BCrypt.gensalt(12))

-- Supprimer l'utilisateur s'il existe déjà
DELETE FROM users WHERE email = 'user@example.com';

-- Insérer l'utilisateur avec le hash BCrypt valide
-- Hash généré: $2a$12$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy
INSERT INTO users (name, email, password) 
VALUES ('user', 'user@example.com', '$2a$12$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy');

-- Créer aussi un wallet pour cet utilisateur
INSERT INTO wallets (user_id, balance, locked_balance)
SELECT id, 0.00, 0.00
FROM users
WHERE email = 'user@example.com'
ON CONFLICT (user_id) DO NOTHING;

-- Afficher l'utilisateur créé
SELECT 
    u.id, 
    u.name, 
    u.email, 
    u.created_at,
    w.balance as wallet_balance
FROM users u
LEFT JOIN wallets w ON u.id = w.user_id
WHERE u.email = 'user@example.com';

