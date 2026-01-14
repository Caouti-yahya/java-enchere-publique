# Script PowerShell pour appliquer la migration de la colonne role
# Ce script ajoute la colonne role à la table users si elle n'existe pas

Write-Host "Application de la migration pour ajouter la colonne 'role'..." -ForegroundColor Yellow

# Paramètres de connexion (ajustez si nécessaire)
$dbHost = "localhost"
$dbPort = "5432"
$dbName = "authdb"
$dbUser = "postgres"
$dbPassword = "postgres"

# Chemin vers le script SQL
$sqlScript = Join-Path $PSScriptRoot "sql\add_role_column.sql"

if (-not (Test-Path $sqlScript)) {
    Write-Host "Erreur: Le fichier $sqlScript n'existe pas!" -ForegroundColor Red
    exit 1
}

# Lire le contenu du script SQL
$sqlContent = Get-Content $sqlScript -Raw

Write-Host "Connexion à la base de données..." -ForegroundColor Cyan

# Utiliser psql si disponible, sinon utiliser une connexion .NET
try {
    # Essayer avec psql d'abord
    $env:PGPASSWORD = $dbPassword
    $result = & psql -h $dbHost -p $dbPort -U $dbUser -d $dbName -f $sqlScript 2>&1
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "Migration appliquée avec succès!" -ForegroundColor Green
    } else {
        Write-Host "Erreur lors de l'application de la migration:" -ForegroundColor Red
        Write-Host $result
        exit 1
    }
} catch {
    Write-Host "psql n'est pas disponible. Tentative avec une autre méthode..." -ForegroundColor Yellow
    
    # Alternative: utiliser .NET pour exécuter le SQL
    try {
        Add-Type -Path "C:\Program Files\PostgreSQL\*\bin\Npgsql.dll" -ErrorAction SilentlyContinue
        
        $connectionString = "Host=$dbHost;Port=$dbPort;Database=$dbName;Username=$dbUser;Password=$dbPassword"
        
        # Note: Cette méthode nécessite Npgsql.dll
        # Pour une solution plus simple, utilisez pgAdmin ou exécutez manuellement:
        Write-Host ""
        Write-Host "Pour appliquer la migration manuellement:" -ForegroundColor Cyan
        Write-Host "1. Connectez-vous à PostgreSQL avec pgAdmin ou psql" -ForegroundColor White
        Write-Host "2. Exécutez le contenu du fichier: $sqlScript" -ForegroundColor White
        Write-Host ""
        Write-Host "Ou utilisez cette commande psql:" -ForegroundColor Cyan
        Write-Host "psql -h $dbHost -p $dbPort -U $dbUser -d $dbName -f `"$sqlScript`"" -ForegroundColor White
    } catch {
        Write-Host "Impossible d'appliquer automatiquement la migration." -ForegroundColor Red
        Write-Host "Veuillez exécuter manuellement le script SQL: $sqlScript" -ForegroundColor Yellow
    }
}
