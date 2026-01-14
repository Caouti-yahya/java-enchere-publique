# Script pour compiler uniquement avec Docker (sans Maven local)
# Crée un JAR exécutable que vous pouvez lancer avec Java

Write-Host "Compilation de l'application avec Docker..." -ForegroundColor Green
Write-Host ""

# Compiler et créer le JAR
docker run --rm `
    -v ${PWD}:/app `
    -w /app `
    maven:3.9-eclipse-temurin-17 `
    mvn clean package -DskipTests

if ($LASTEXITCODE -eq 0) {
    Write-Host ""
    Write-Host "Compilation réussie!" -ForegroundColor Green
    Write-Host ""
    Write-Host "Pour lancer l'application, vous avez besoin:" -ForegroundColor Yellow
    Write-Host "1. Java JDK 17+ installé" -ForegroundColor White
    Write-Host "2. JavaFX SDK téléchargé (https://openjfx.io/)" -ForegroundColor White
    Write-Host ""
    Write-Host "Ou utilisez simplement: .\run-app.ps1" -ForegroundColor Cyan
} else {
    Write-Host ""
    Write-Host "Erreur lors de la compilation" -ForegroundColor Red
}
