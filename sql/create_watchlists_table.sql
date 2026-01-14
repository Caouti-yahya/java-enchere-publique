-- Migration script to create the watchlists table if it doesn't exist
-- This table allows users to save items they're interested in

-- Table des watchlists
CREATE TABLE IF NOT EXISTS watchlists (
    id SERIAL PRIMARY KEY,
    user_id INTEGER REFERENCES users(id) ON DELETE CASCADE NOT NULL,
    item_id INTEGER REFERENCES items(id) ON DELETE CASCADE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    UNIQUE(user_id, item_id)
);

-- Create indexes for better query performance
CREATE INDEX IF NOT EXISTS idx_watchlists_user_id ON watchlists(user_id);
CREATE INDEX IF NOT EXISTS idx_watchlists_item_id ON watchlists(item_id);

COMMENT ON TABLE watchlists IS 'Table permettant aux utilisateurs de sauvegarder des items pour suivre leurs enchères';
