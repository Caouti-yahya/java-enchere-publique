# Script simple pour créer un utilisateur via SQL direct
# Utilise Docker pour insérer directement dans la base de données

Write-Host "=== Création de l'utilisateur 'user' ===" -ForegroundColor Cyan

# Vérifier si Docker est en cours d'exécution
$dockerRunning = docker ps --filter "name=javafx-postgres" --format "{{.Names}}" 2>$null
if (-not $dockerRunning) {
    Write-Host "❌ Le conteneur PostgreSQL n'est pas en cours d'exécution" -ForegroundColor Red
    Write-Host "Lancez: docker-compose up -d" -ForegroundColor Yellow
    exit 1
}

Write-Host "✅ PostgreSQL est en cours d'exécution" -ForegroundColor Green

# Générer le hash BCrypt pour "user123"
# Note: BCrypt génère un hash différent à chaque fois, donc on doit utiliser Java
# Pour l'instant, on va créer un script SQL qui utilise pgcrypto ou on compile Java

Write-Host "`nCompilation et exécution du script Java..." -ForegroundColor Cyan

# Vérifier si Maven est disponible
if (Get-Command mvn -ErrorAction SilentlyContinue) {
    # Compiler
    mvn clean compile -q 2>&1 | Out-Null
    
    if ($LASTEXITCODE -eq 0) {
        # Exécuter
        $classpath = "target/classes;target/dependency/*"
        if (Test-Path "target/dependency") {
            $classpath = "target/classes;" + ((Get-ChildItem "target/dependency" -Filter "*.jar" | ForEach-Object { $_.FullName }) -join ";")
        } else {
            # Essayer avec Maven exec
            mvn exec:java -Dexec.mainClass="com.javafx.auth.CreateUser" -Dexec.args="user user@example.com user123" -q
            exit $LASTEXITCODE
        }
        
        java -cp $classpath com.javafx.auth.CreateUser user user@example.com user123
    } else {
        Write-Host "❌ Erreur de compilation" -ForegroundColor Red
        exit 1
    }
} else {
    Write-Host "❌ Maven n'est pas installé" -ForegroundColor Red
    Write-Host "`nAlternative: Utilisez l'interface graphique de l'application pour créer l'utilisateur" -ForegroundColor Yellow
    Write-Host "Ou installez Maven et réessayez" -ForegroundColor Yellow
    exit 1
}

