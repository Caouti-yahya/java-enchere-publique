# Script PowerShell pour appliquer toutes les migrations nécessaires
# Ce script applique toutes les migrations pour corriger les erreurs de colonnes/tables manquantes

Write-Host "Application de toutes les migrations nécessaires..." -ForegroundColor Yellow
Write-Host ""

# Liste des scripts de migration à exécuter
$migrations = @(
    "sql\add_role_column.sql"
)

$allSuccess = $true

foreach ($migration in $migrations) {
    $migrationPath = Join-Path $PSScriptRoot $migration
    
    if (-not (Test-Path $migrationPath)) {
        Write-Host "Erreur: Le fichier $migrationPath n'existe pas!" -ForegroundColor Red
        $allSuccess = $false
        continue
    }
    
    Write-Host "Application de: $migration" -ForegroundColor Cyan
    
    try {
        Get-Content $migrationPath | docker exec -i javafx-postgres psql -U postgres -d authdb 2>&1 | Out-Null
        
        if ($LASTEXITCODE -eq 0) {
            Write-Host "  ✓ Migration appliquée avec succès" -ForegroundColor Green
        } else {
            Write-Host "  ✗ Erreur lors de l'application de la migration" -ForegroundColor Red
            $allSuccess = $false
        }
    } catch {
        Write-Host "  ✗ Erreur: $_" -ForegroundColor Red
        $allSuccess = $false
    }
    
    Write-Host ""
}

if ($allSuccess) {
    Write-Host "Toutes les migrations ont été appliquées avec succès!" -ForegroundColor Green
    Write-Host ""
    Write-Host "Vous pouvez maintenant redémarrer votre application." -ForegroundColor Cyan
} else {
    Write-Host "Certaines migrations ont échoué. Veuillez vérifier les erreurs ci-dessus." -ForegroundColor Yellow
    Write-Host ""
    Write-Host "Pour appliquer manuellement, exécutez:" -ForegroundColor Cyan
    Write-Host "Get-Content sql\add_role_column.sql | docker exec -i javafx-postgres psql -U postgres -d authdb" -ForegroundColor White
}
