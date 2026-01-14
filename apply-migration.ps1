# Script PowerShell pour appliquer la migration complète
# Ce script ajoute toutes les colonnes de modération à la table users

Write-Host "Application de la migration pour ajouter les colonnes de modération..." -ForegroundColor Yellow

$sqlScript = Join-Path $PSScriptRoot "sql\add_role_column.sql"

if (-not (Test-Path $sqlScript)) {
    Write-Host "Erreur: Le fichier $sqlScript n'existe pas!" -ForegroundColor Red
    exit 1
}

# Lire le contenu du script SQL
$sqlContent = Get-Content $sqlScript -Raw

Write-Host "Exécution de la migration via Docker..." -ForegroundColor Cyan

# Vérifier si Docker est disponible
try {
    $dockerCheck = docker ps 2>&1
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Docker n'est pas disponible. Veuillez exécuter le SQL manuellement." -ForegroundColor Red
        Write-Host ""
        Write-Host "Contenu du script SQL à exécuter:" -ForegroundColor Yellow
        Write-Host $sqlContent
        exit 1
    }

    # Exécuter le script SQL via Docker
    $sqlContent | docker exec -i javafx-postgres psql -U postgres -d authdb
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host ""
        Write-Host "Migration appliquée avec succès!" -ForegroundColor Green
    } else {
        Write-Host ""
        Write-Host "Erreur lors de l'application de la migration." -ForegroundColor Red
        Write-Host "Veuillez exécuter manuellement le script SQL: $sqlScript" -ForegroundColor Yellow
    }
} catch {
    Write-Host "Erreur: $_" -ForegroundColor Red
    Write-Host ""
    Write-Host "Pour appliquer la migration manuellement:" -ForegroundColor Cyan
    Write-Host "1. Connectez-vous à PostgreSQL" -ForegroundColor White
    Write-Host "2. Exécutez le contenu du fichier: $sqlScript" -ForegroundColor White
    Write-Host ""
    Write-Host "Ou utilisez cette commande:" -ForegroundColor Cyan
    Write-Host "docker exec -i javafx-postgres psql -U postgres -d authdb -f /path/to/add_role_column.sql" -ForegroundColor White
}
