-- Script SQL pour créer les tables users, categories et items
-- Ce script est exécuté automatiquement au démarrage du conteneur PostgreSQL

-- Table des utilisateurs
CREATE TABLE IF NOT EXISTS users (
    id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) DEFAULT 'USER' CHECK (role IN ('USER', 'MODERATOR', 'ADMIN')),
    is_suspended BOOLEAN DEFAULT FALSE,
    suspension_reason TEXT,
    suspended_at TIMESTAMP,
    suspended_by INTEGER REFERENCES users(id) ON DELETE SET NULL,
    ban_expires_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Index sur email pour améliorer les performances de recherche
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);
CREATE INDEX IF NOT EXISTS idx_users_is_suspended ON users(is_suspended);
CREATE INDEX IF NOT EXISTS idx_users_ban_expires_at ON users(ban_expires_at);

-- Table des catégories
CREATE TABLE IF NOT EXISTS categories (
    id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Table des items (produits/articles)
CREATE TABLE IF NOT EXISTS items (
    id SERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    image_url TEXT,
    price DECIMAL(10, 2) NOT NULL,
    category_id INTEGER REFERENCES categories(id) ON DELETE SET NULL,
    seller_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Index pour améliorer les performances de recherche
CREATE INDEX IF NOT EXISTS idx_items_category_id ON items(category_id);
CREATE INDEX IF NOT EXISTS idx_items_seller_id ON items(seller_id);
CREATE INDEX IF NOT EXISTS idx_items_title ON items(title);

-- Index pour la recherche full-text (optionnel, mais utile pour la recherche)
CREATE INDEX IF NOT EXISTS idx_items_title_description ON items USING gin(to_tsvector('english', title || ' ' || COALESCE(description, '')));

-- Commentaires sur les tables
COMMENT ON TABLE users IS 'Table des utilisateurs avec authentification';
COMMENT ON COLUMN users.password IS 'Mot de passe hashé avec BCrypt';
COMMENT ON TABLE categories IS 'Table des catégories d''items';
COMMENT ON TABLE items IS 'Table des items/produits vendus par les utilisateurs';
COMMENT ON COLUMN items.seller_id IS 'Référence à l''utilisateur vendeur';
COMMENT ON COLUMN items.category_id IS 'Référence à la catégorie de l''item';

-- Insertion de quelques catégories par défaut
INSERT INTO categories (name, description) VALUES
    ('Électronique', 'Appareils électroniques, smartphones, ordinateurs, etc.'),
    ('Vêtements', 'Vêtements, chaussures, accessoires de mode'),
    ('Maison & Jardin', 'Meubles, décoration, outils de jardinage'),
    ('Livres', 'Livres neufs et d''occasion'),
    ('Véhicules', 'Voitures, motos, vélos'),
    ('Autre', 'Autres catégories')
ON CONFLICT (name) DO NOTHING;

-- ============================================
-- PHASE 2: Virtual Wallet & Escrow
-- ============================================

-- Table des wallets (portefeuilles virtuels)
CREATE TABLE IF NOT EXISTS wallets (
    id SERIAL PRIMARY KEY,
    user_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL UNIQUE,
    balance DECIMAL(15, 2) DEFAULT 0.00 NOT NULL CHECK (balance >= 0),
    locked_balance DECIMAL(15, 2) DEFAULT 0.00 NOT NULL CHECK (locked_balance >= 0),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_wallets_user_id ON wallets(user_id);

-- Table des transactions (Ledger - non-destructible)
CREATE TABLE IF NOT EXISTS transactions (
    id SERIAL PRIMARY KEY,
    wallet_id INTEGER REFERENCES wallets(id) ON DELETE CASCADE NOT NULL,
    transaction_type VARCHAR(50) NOT NULL, -- DEPOSIT, WITHDRAWAL, BID_LOCK, BID_REFUND, PAYMENT, ESCROW_RELEASE
    amount DECIMAL(15, 2) NOT NULL,
    balance_before DECIMAL(15, 2) NOT NULL,
    balance_after DECIMAL(15, 2) NOT NULL,
    related_item_id INTEGER REFERENCES items(id) ON DELETE SET NULL,
    related_bid_id INTEGER, -- Référence à bids(id) - défini plus tard
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_transactions_wallet_id ON transactions(wallet_id);
CREATE INDEX IF NOT EXISTS idx_transactions_type ON transactions(transaction_type);
CREATE INDEX IF NOT EXISTS idx_transactions_created_at ON transactions(created_at);
CREATE INDEX IF NOT EXISTS idx_transactions_item_id ON transactions(related_item_id);

-- ============================================
-- PHASE 3: Bidding Engine & Lifecycle
-- ============================================

-- Ajouter des colonnes à items pour les enchères
ALTER TABLE items ADD COLUMN IF NOT EXISTS auction_status VARCHAR(20) DEFAULT 'PENDING' CHECK (auction_status IN ('PENDING', 'ACTIVE', 'EXPIRED', 'SOLD', 'CANCELLED'));
ALTER TABLE items ADD COLUMN IF NOT EXISTS start_price DECIMAL(10, 2);
ALTER TABLE items ADD COLUMN IF NOT EXISTS current_bid DECIMAL(10, 2);
ALTER TABLE items ADD COLUMN IF NOT EXISTS current_bidder_id INTEGER REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE items ADD COLUMN IF NOT EXISTS auction_start_time TIMESTAMP;
ALTER TABLE items ADD COLUMN IF NOT EXISTS auction_end_time TIMESTAMP;
ALTER TABLE items ADD COLUMN IF NOT EXISTS soft_close_extension TIMESTAMP; -- Pour anti-sniping
ALTER TABLE items ADD COLUMN IF NOT EXISTS version INTEGER DEFAULT 0; -- Pour optimistic locking
ALTER TABLE items ADD COLUMN IF NOT EXISTS image_url TEXT;

CREATE INDEX IF NOT EXISTS idx_items_auction_status ON items(auction_status);
CREATE INDEX IF NOT EXISTS idx_items_auction_end_time ON items(auction_end_time);

-- Table des enchères (bids)
CREATE TABLE IF NOT EXISTS bids (
    id SERIAL PRIMARY KEY,
    item_id INTEGER REFERENCES items(id) ON DELETE CASCADE NOT NULL,
    bidder_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    amount DECIMAL(10, 2) NOT NULL CHECK (amount > 0),
    is_proxy_bid BOOLEAN DEFAULT FALSE,
    proxy_max_amount DECIMAL(10, 2), -- Plafond pour proxy bidding
    status VARCHAR(20) DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'OUTBID', 'WINNING', 'REFUNDED')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_bids_item_id ON bids(item_id);
CREATE INDEX IF NOT EXISTS idx_bids_bidder_id ON bids(bidder_id);
CREATE INDEX IF NOT EXISTS idx_bids_status ON bids(status);
CREATE INDEX IF NOT EXISTS idx_bids_created_at ON bids(created_at);

-- Ajouter la contrainte de clé étrangère pour transactions.related_bid_id
ALTER TABLE transactions ADD CONSTRAINT IF NOT EXISTS fk_transactions_bid_id 
    FOREIGN KEY (related_bid_id) REFERENCES bids(id) ON DELETE SET NULL;

-- ============================================
-- PHASE 4: Real-Time Features & Proxy Bidding
-- ============================================

-- Table des notifications
CREATE TABLE IF NOT EXISTS notifications (
    id SERIAL PRIMARY KEY,
    user_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    type VARCHAR(50) NOT NULL, -- OUTBID, AUCTION_ENDING, AUCTION_WON, AUCTION_LOST, PAYMENT_RECEIVED
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    related_item_id INTEGER REFERENCES items(id) ON DELETE CASCADE,
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_notifications_user_id ON notifications(user_id);
CREATE INDEX IF NOT EXISTS idx_notifications_is_read ON notifications(is_read);
CREATE INDEX IF NOT EXISTS idx_notifications_created_at ON notifications(created_at);

-- Table des watchlists
CREATE TABLE IF NOT EXISTS watchlists (
    id SERIAL PRIMARY KEY,
    user_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    item_id INTEGER REFERENCES items(id) ON DELETE CASCADE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    UNIQUE(user_id, item_id)
);

CREATE INDEX IF NOT EXISTS idx_watchlists_user_id ON watchlists(user_id);
CREATE INDEX IF NOT EXISTS idx_watchlists_item_id ON watchlists(item_id);

-- Table des messages de chat (Live Chat)
CREATE TABLE IF NOT EXISTS chat_messages (
    id SERIAL PRIMARY KEY,
    item_id INTEGER REFERENCES items(id) ON DELETE CASCADE NOT NULL,
    sender_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    message TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_chat_messages_item_id ON chat_messages(item_id);
CREATE INDEX IF NOT EXISTS idx_chat_messages_created_at ON chat_messages(created_at);

-- ============================================
-- PHASE 5: Trust, Safety & Optimization
-- ============================================

-- Table des reviews (avis)
CREATE TABLE IF NOT EXISTS reviews (
    id SERIAL PRIMARY KEY,
    reviewer_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    reviewed_user_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    item_id INTEGER REFERENCES items(id) ON DELETE CASCADE NOT NULL,
    rating INTEGER NOT NULL CHECK (rating >= 1 AND rating <= 5),
    comment TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    UNIQUE(reviewer_id, item_id) -- Un utilisateur ne peut donner qu'un avis par transaction
);

CREATE INDEX IF NOT EXISTS idx_reviews_reviewed_user_id ON reviews(reviewed_user_id);
CREATE INDEX IF NOT EXISTS idx_reviews_item_id ON reviews(item_id);

-- Table des disputes
CREATE TABLE IF NOT EXISTS disputes (
    id SERIAL PRIMARY KEY,
    item_id INTEGER REFERENCES items(id) ON DELETE CASCADE NOT NULL,
    buyer_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    seller_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    reason TEXT NOT NULL,
    status VARCHAR(20) DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_REVIEW', 'RESOLVED', 'REJECTED')),
    resolution TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    resolved_at TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_disputes_item_id ON disputes(item_id);
CREATE INDEX IF NOT EXISTS idx_disputes_status ON disputes(status);

-- Table pour détecter le shill bidding (patterns suspects)
CREATE TABLE IF NOT EXISTS bidding_patterns (
    id SERIAL PRIMARY KEY,
    user_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    item_id INTEGER REFERENCES items(id) ON DELETE CASCADE NOT NULL,
    suspicious_score DECIMAL(5, 2) DEFAULT 0.00,
    flags TEXT[], -- Array de flags: ['SELF_BID', 'RAPID_BIDDING', 'NO_WIN', etc.]
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_bidding_patterns_user_id ON bidding_patterns(user_id);
CREATE INDEX IF NOT EXISTS idx_bidding_patterns_suspicious_score ON bidding_patterns(suspicious_score);

-- Fonction pour calculer la réputation d'un utilisateur
CREATE OR REPLACE FUNCTION calculate_user_reputation(user_id_param INTEGER)
RETURNS DECIMAL(3, 2) AS $$
DECLARE
    avg_rating DECIMAL(3, 2);
BEGIN
    SELECT COALESCE(AVG(rating)::DECIMAL(3, 2), 0.00)
    INTO avg_rating
    FROM reviews
    WHERE reviewed_user_id = user_id_param;
    
    RETURN COALESCE(avg_rating, 0.00);
END;
$$ LANGUAGE plpgsql;

-- Ajouter une colonne de réputation calculée aux users (optionnel, peut être calculé à la volée)
ALTER TABLE users ADD COLUMN IF NOT EXISTS reputation DECIMAL(3, 2) DEFAULT 0.00;
