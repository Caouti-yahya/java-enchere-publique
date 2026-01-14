# Script pour créer l'utilisateur directement via Java
# Génère le hash BCrypt et insère dans la base de données

Write-Host "=== Création de l'utilisateur 'user' ===" -ForegroundColor Cyan

# Vérifier si Docker est en cours d'exécution
$dockerRunning = docker ps --filter "name=javafx-postgres" --format "{{.Names}}" 2>$null
if (-not $dockerRunning) {
    Write-Host "❌ Le conteneur PostgreSQL n'est pas en cours d'exécution" -ForegroundColor Red
    Write-Host "Lancez: docker-compose up -d" -ForegroundColor Yellow
    exit 1
}

Write-Host "✅ PostgreSQL est en cours d'exécution" -ForegroundColor Green

# Vérifier si les classes sont compilées
if (-not (Test-Path "target\classes\com\javafx\auth\CreateUser.class")) {
    Write-Host "`nCompilation nécessaire..." -ForegroundColor Yellow
    
    # Essayer de compiler avec javac si disponible
    if (Get-Command javac -ErrorAction SilentlyContinue) {
        Write-Host "Compilation avec javac..." -ForegroundColor Cyan
        # Trouver tous les fichiers Java et compiler
        # Pour simplifier, on va utiliser Maven si disponible
        if (Get-Command mvn -ErrorAction SilentlyContinue) {
            mvn clean compile -q 2>&1 | Out-Null
            if ($LASTEXITCODE -ne 0) {
                Write-Host "❌ Erreur de compilation" -ForegroundColor Red
                exit 1
            }
        } else {
            Write-Host "❌ Maven n'est pas disponible pour compiler" -ForegroundColor Red
            Write-Host "Veuillez compiler le projet avec Maven ou un IDE" -ForegroundColor Yellow
            exit 1
        }
    }
}

# Vérifier si Maven est disponible pour exécuter
if (Get-Command mvn -ErrorAction SilentlyContinue) {
    Write-Host "`nCréation de l'utilisateur..." -ForegroundColor Cyan
    mvn exec:java -Dexec.mainClass="com.javafx.auth.CreateUser" -Dexec.args="user user@example.com user123" 2>&1
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "`n✅ Utilisateur créé avec succès !" -ForegroundColor Green
        Write-Host "Email: user@example.com" -ForegroundColor Cyan
        Write-Host "Mot de passe: user123" -ForegroundColor Cyan
    } else {
        Write-Host "`n❌ Erreur lors de la création" -ForegroundColor Red
    }
} else {
    Write-Host "`n❌ Maven n'est pas installé" -ForegroundColor Red
    Write-Host "`nAlternative: Utilisez l'interface graphique de l'application" -ForegroundColor Yellow
    Write-Host "1. Lancez l'application JavaFX" -ForegroundColor Yellow
    Write-Host "2. Cliquez sur 'S'inscrire'" -ForegroundColor Yellow
    Write-Host "3. Remplissez:" -ForegroundColor Yellow
    Write-Host "   - Nom: user" -ForegroundColor Yellow
    Write-Host "   - Email: user@example.com" -ForegroundColor Yellow
    Write-Host "   - Mot de passe: user123" -ForegroundColor Yellow
}

