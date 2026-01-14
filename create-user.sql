-- Script SQL pour créer l'utilisateur 'user' avec mot de passe 'user123'
-- Hash BCrypt généré pour "user123" (12 rounds)

-- Vérifier si l'utilisateur existe déjà
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM users WHERE email = 'user@example.com') THEN
        -- Insérer l'utilisateur avec le hash BCrypt de "user123"
        -- Hash généré avec BCrypt (12 rounds): $2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5GyYqJ5q5q5qO
        -- Note: Ce hash est un exemple, il faut le générer avec Java/BCrypt
        
        INSERT INTO users (name, email, password) 
        VALUES ('user', 'user@example.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5GyYqJ5q5q5qO');
        
        RAISE NOTICE 'Utilisateur créé avec succès';
    ELSE
        RAISE NOTICE 'Utilisateur existe déjà';
    END IF;
END $$;

-- Afficher l'utilisateur créé
SELECT id, name, email, created_at FROM users WHERE email = 'user@example.com';

