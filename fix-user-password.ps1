# Script pour générer un hash BCrypt valide et mettre à jour l'utilisateur

Write-Host "=== Génération du hash BCrypt pour 'user123' ===" -ForegroundColor Cyan

# Vérifier si Maven est disponible
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Write-Host "❌ Maven n'est pas installé" -ForegroundColor Red
    Write-Host "`nSolution alternative:" -ForegroundColor Yellow
    Write-Host "L'utilisateur a été créé mais le mot de passe doit être mis à jour." -ForegroundColor Yellow
    Write-Host "`nPour corriger:" -ForegroundColor Yellow
    Write-Host "1. Lancez l'application JavaFX" -ForegroundColor Yellow
    Write-Host "2. Connectez-vous avec:" -ForegroundColor Yellow
    Write-Host "   Email: user@example.com" -ForegroundColor Cyan
    Write-Host "   Mot de passe: user123" -ForegroundColor Cyan
    Write-Host "`nSi la connexion échoue, utilisez l'interface pour créer un nouveau compte" -ForegroundColor Yellow
    exit 0
}

# Compiler le projet si nécessaire
if (-not (Test-Path "target\classes\com\javafx\auth\CreateUser.class")) {
    Write-Host "Compilation..." -ForegroundColor Cyan
    mvn clean compile -q 2>&1 | Out-Null
}

# Créer un script Java temporaire pour générer le hash
$hashScript = @"
import org.mindrot.jbcrypt.BCrypt;
public class GenerateHash {
    public static void main(String[] args) {
        String hash = BCrypt.hashpw("user123", BCrypt.gensalt(12));
        System.out.println(hash);
    }
}
"@

$hashScript | Out-File -FilePath "GenerateHash.java" -Encoding UTF8

# Compiler et exécuter pour générer le hash
Write-Host "Génération du hash BCrypt..." -ForegroundColor Cyan

# Utiliser Maven pour compiler et exécuter
mvn exec:java -Dexec.mainClass="GenerateHash" -q 2>&1 | ForEach-Object {
    if ($_ -match '^\$2a\$') {
        $hash = $_
        Write-Host "Hash généré: $hash" -ForegroundColor Green
        
        # Mettre à jour dans la base de données
        $updateSql = "UPDATE users SET password = '$hash' WHERE email = 'user@example.com';"
        $updateSql | docker exec -i javafx-postgres psql -U postgres -d authdb
        
        Write-Host "`n✅ Mot de passe mis à jour avec succès !" -ForegroundColor Green
    }
}

# Nettoyer
Remove-Item "GenerateHash.java" -ErrorAction SilentlyContinue

