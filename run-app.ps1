# Script PowerShell pour compiler et lancer l'application JavaFX
# Utilise Docker si Maven n'est pas installé localement

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  JavaFX Authentication App Launcher" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Vérifier si Maven est installé
$mavenInstalled = Get-Command mvn -ErrorAction SilentlyContinue

if ($mavenInstalled) {
    Write-Host "Maven détecté localement" -ForegroundColor Green
    Write-Host ""
    
    # Vérifier que PostgreSQL est démarré
    Write-Host "Vérification de PostgreSQL..." -ForegroundColor Yellow
    $postgresRunning = docker ps --filter "name=javafx-postgres" --format "{{.Names}}" | Select-String "javafx-postgres"
    
    if (-not $postgresRunning) {
        Write-Host "Démarrage de PostgreSQL..." -ForegroundColor Yellow
        docker-compose up -d
        Start-Sleep -Seconds 3
    } else {
        Write-Host "PostgreSQL est déjà en cours d'exécution" -ForegroundColor Green
    }
    
    Write-Host ""
    Write-Host "Lancement de l'application avec Maven..." -ForegroundColor Green
    Write-Host ""
    
    # Lancer avec Maven JavaFX plugin
    mvn clean javafx:run
    
} else {
    Write-Host "Maven non détecté localement" -ForegroundColor Yellow
    Write-Host "Utilisation de Docker pour compiler et lancer..." -ForegroundColor Yellow
    Write-Host ""
    
    # Vérifier que Docker est disponible
    $dockerInstalled = Get-Command docker -ErrorAction SilentlyContinue
    if (-not $dockerInstalled) {
        Write-Host "ERREUR: Docker n'est pas installé!" -ForegroundColor Red
        Write-Host ""
        Write-Host "Solutions:" -ForegroundColor Yellow
        Write-Host "1. Installez Maven: https://maven.apache.org/download.cgi" -ForegroundColor White
        Write-Host "2. Installez Docker Desktop: https://www.docker.com/products/docker-desktop" -ForegroundColor White
        Write-Host "3. Utilisez un IDE (IntelliJ IDEA, Eclipse, VS Code)" -ForegroundColor White
        exit 1
    }
    
    # Vérifier que PostgreSQL est démarré
    Write-Host "Vérification de PostgreSQL..." -ForegroundColor Yellow
    $postgresRunning = docker ps --filter "name=javafx-postgres" --format "{{.Names}}" | Select-String "javafx-postgres"
    
    if (-not $postgresRunning) {
        Write-Host "Démarrage de PostgreSQL..." -ForegroundColor Yellow
        docker-compose up -d
        Start-Sleep -Seconds 3
    } else {
        Write-Host "PostgreSQL est déjà en cours d'exécution" -ForegroundColor Green
    }
    
    Write-Host ""
    Write-Host "Compilation et lancement avec Docker..." -ForegroundColor Green
    Write-Host "Note: Sur Windows, JavaFX dans Docker peut avoir des limitations d'affichage." -ForegroundColor Yellow
    Write-Host ""
    
    # Lancer avec Docker et Maven
    docker run --rm -it `
        -v ${PWD}:/app `
        -w /app `
        -e DISPLAY=host.docker.internal:0.0 `
        --network host `
        maven:3.9-eclipse-temurin-17 `
        mvn clean javafx:run
    
    if ($LASTEXITCODE -ne 0) {
        Write-Host ""
        Write-Host "ERREUR lors du lancement avec Docker." -ForegroundColor Red
        Write-Host ""
        Write-Host "Solutions recommandées:" -ForegroundColor Yellow
        Write-Host "1. Installez Maven localement (recommandé)" -ForegroundColor White
        Write-Host "2. Utilisez un IDE qui gère JavaFX automatiquement" -ForegroundColor White
        Write-Host "3. Téléchargez JavaFX SDK et configurez manuellement" -ForegroundColor White
    }
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
