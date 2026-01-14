#!/bin/bash
# Script bash pour appliquer la migration de la colonne role
# Ce script ajoute la colonne role à la table users si elle n'existe pas

echo "Application de la migration pour ajouter la colonne 'role'..."

# Paramètres de connexion (ajustez si nécessaire)
DB_HOST="localhost"
DB_PORT="5432"
DB_NAME="authdb"
DB_USER="postgres"
DB_PASSWORD="postgres"

# Chemin vers le script SQL
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SQL_SCRIPT="$SCRIPT_DIR/sql/add_role_column.sql"

if [ ! -f "$SQL_SCRIPT" ]; then
    echo "Erreur: Le fichier $SQL_SCRIPT n'existe pas!"
    exit 1
fi

echo "Connexion à la base de données..."

# Exporter le mot de passe pour psql
export PGPASSWORD="$DB_PASSWORD"

# Exécuter le script SQL
psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -f "$SQL_SCRIPT"

if [ $? -eq 0 ]; then
    echo "Migration appliquée avec succès!"
else
    echo "Erreur lors de l'application de la migration"
    exit 1
fi

# Nettoyer
unset PGPASSWORD
