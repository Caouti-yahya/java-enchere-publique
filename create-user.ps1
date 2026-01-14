# Script PowerShell pour créer un utilisateur
# Usage: .\create-user.ps1 [name] [email] [password]

Write-Host "=== Création d'un utilisateur ===" -ForegroundColor Cyan

# Vérifier si Docker est en cours d'exécution
$dockerRunning = docker ps --filter "name=javafx-postgres" --format "{{.Names}}" 2>$null
if (-not $dockerRunning) {
    Write-Host "❌ Le conteneur PostgreSQL n'est pas en cours d'exécution" -ForegroundColor Red
    Write-Host "Lancez: docker-compose up -d" -ForegroundColor Yellow
    exit 1
}

Write-Host "✅ PostgreSQL est en cours d'exécution" -ForegroundColor Green

# Compiler le projet
Write-Host "`nCompilation du projet..." -ForegroundColor Cyan
if (Get-Command mvn -ErrorAction SilentlyContinue) {
    mvn clean compile -q
    if ($LASTEXITCODE -ne 0) {
        Write-Host "❌ Erreur de compilation" -ForegroundColor Red
        exit 1
    }
    
    # Exécuter le script
    Write-Host "Création de l'utilisateur..." -ForegroundColor Cyan
    mvn exec:java -Dexec.mainClass="com.javafx.auth.CreateUser" -Dexec.args="$args" -q
} else {
    Write-Host "❌ Maven n'est pas installé" -ForegroundColor Red
    Write-Host "Installez Maven ou utilisez un IDE pour compiler et exécuter CreateUser.java" -ForegroundColor Yellow
    exit 1
}

Write-Host "`n✅ Terminé !" -ForegroundColor Green

