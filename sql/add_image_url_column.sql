-- Script pour ajouter la colonne image_url à la table items si elle n'existe pas
-- Exécutez ce script dans votre base de données PostgreSQL

-- Vérifier et ajouter la colonne image_url si elle n'existe pas
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 
        FROM information_schema.columns 
        WHERE table_name = 'items' 
        AND column_name = 'image_url'
    ) THEN
        ALTER TABLE items ADD COLUMN image_url TEXT;
        RAISE NOTICE 'Colonne image_url ajoutée à la table items';
    ELSE
        RAISE NOTICE 'Colonne image_url existe déjà';
    END IF;
END $$;

