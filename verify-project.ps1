# Script de vérification complète du projet

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  VÉRIFICATION COMPLÈTE DU PROJET" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

$errors = 0
$warnings = 0

# 1. Vérifier Docker
Write-Host "[1/6] Vérification de Docker..." -ForegroundColor Yellow
$dockerRunning = docker ps --filter "name=javafx-postgres" --format "{{.Names}}" 2>$null
if ($dockerRunning) {
    Write-Host "  ✅ PostgreSQL est en cours d'exécution" -ForegroundColor Green
} else {
    Write-Host "  ❌ PostgreSQL n'est pas démarré" -ForegroundColor Red
    Write-Host "     Lancez: docker-compose up -d" -ForegroundColor Yellow
    $errors++
}
Write-Host ""

# 2. Vérifier les tables de la base de données
Write-Host "[2/6] Vérification des tables de la base de données..." -ForegroundColor Yellow
$tables = @("users", "categories", "items", "wallets", "transactions", "bids", "notifications", "reviews", "disputes", "bidding_patterns", "watchlists", "chat_messages")
$missingTables = @()

foreach ($table in $tables) {
    $exists = docker exec -i javafx-postgres psql -U postgres -d authdb -t -c "SELECT EXISTS (SELECT FROM information_schema.tables WHERE table_schema = 'public' AND table_name = '$table');" 2>$null
    if ($exists -match "t") {
        Write-Host "  ✅ Table '$table' existe" -ForegroundColor Green
    } else {
        Write-Host "  ❌ Table '$table' manquante" -ForegroundColor Red
        $missingTables += $table
        $errors++
    }
}
Write-Host ""

# 3. Vérifier les colonnes d'enchères dans items
Write-Host "[3/6] Vérification des colonnes d'enchères..." -ForegroundColor Yellow
$auctionColumns = @("auction_status", "start_price", "current_bid", "auction_end_time", "version")
foreach ($col in $auctionColumns) {
    $exists = docker exec -i javafx-postgres psql -U postgres -d authdb -t -c "SELECT EXISTS (SELECT FROM information_schema.columns WHERE table_name = 'items' AND column_name = '$col');" 2>$null
    if ($exists -match "t") {
        Write-Host "  ✅ Colonne 'items.$col' existe" -ForegroundColor Green
    } else {
        Write-Host "  ❌ Colonne 'items.$col' manquante" -ForegroundColor Red
        $errors++
    }
}
Write-Host ""

# 4. Vérifier l'utilisateur de test
Write-Host "[4/6] Vérification de l'utilisateur de test..." -ForegroundColor Yellow
$userExists = docker exec -i javafx-postgres psql -U postgres -d authdb -t -c "SELECT COUNT(*) FROM users WHERE email = 'user@example.com';" 2>$null
if ($userExists -match "1") {
    Write-Host "  ✅ Utilisateur 'user@example.com' existe" -ForegroundColor Green
    
    # Vérifier le wallet
    $walletExists = docker exec -i javafx-postgres psql -U postgres -d authdb -t -c "SELECT COUNT(*) FROM wallets WHERE user_id = (SELECT id FROM users WHERE email = 'user@example.com');" 2>$null
    if ($walletExists -match "1") {
        Write-Host "  ✅ Wallet créé pour l'utilisateur" -ForegroundColor Green
    } else {
        Write-Host "  ⚠️  Wallet non créé (sera créé automatiquement à la connexion)" -ForegroundColor Yellow
        $warnings++
    }
} else {
    Write-Host "  ⚠️  Utilisateur 'user@example.com' n'existe pas" -ForegroundColor Yellow
    Write-Host "     Créez-le via l'interface ou le script create-user-final.sql" -ForegroundColor Yellow
    $warnings++
}
Write-Host ""

# 5. Vérifier les catégories
Write-Host "[5/6] Vérification des catégories..." -ForegroundColor Yellow
$categoryCount = docker exec -i javafx-postgres psql -U postgres -d authdb -t -c "SELECT COUNT(*) FROM categories;" 2>$null
if ($categoryCount -match "[1-9]") {
    Write-Host "  ✅ $categoryCount catégories trouvées" -ForegroundColor Green
} else {
    Write-Host "  ⚠️  Aucune catégorie trouvée" -ForegroundColor Yellow
    $warnings++
}
Write-Host ""

# 6. Vérifier les fichiers Java
Write-Host "[6/6] Vérification des fichiers Java..." -ForegroundColor Yellow
$requiredFiles = @(
    "src/main/java/com/javafx/auth/Main.java",
    "src/main/java/com/javafx/auth/service/WalletService.java",
    "src/main/java/com/javafx/auth/service/BiddingService.java",
    "src/main/java/com/javafx/auth/service/AuctionStateMachineService.java",
    "src/main/java/com/javafx/auth/dao/WalletDAO.java",
    "src/main/java/com/javafx/auth/dao/BidDAO.java"
)

foreach ($file in $requiredFiles) {
    if (Test-Path $file) {
        Write-Host "  ✅ $file" -ForegroundColor Green
    } else {
        Write-Host "  ❌ $file manquant" -ForegroundColor Red
        $errors++
    }
}
Write-Host ""

# Résumé
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  RÉSUMÉ" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

if ($errors -eq 0 -and $warnings -eq 0) {
    Write-Host "✅ Tout est parfait ! Le projet est prêt à être utilisé." -ForegroundColor Green
} elseif ($errors -eq 0) {
    Write-Host "⚠️  $warnings avertissement(s) - Le projet fonctionne mais certaines fonctionnalités peuvent nécessiter une attention" -ForegroundColor Yellow
} else {
    Write-Host "❌ $errors erreur(s) trouvée(s) - Veuillez corriger avant d'utiliser le projet" -ForegroundColor Red
    if ($warnings -gt 0) {
        Write-Host "⚠️  $warnings avertissement(s) supplémentaire(s)" -ForegroundColor Yellow
    }
}

Write-Host ""
Write-Host "Pour lancer l'application dans IntelliJ IDEA:" -ForegroundColor Cyan
Write-Host "  1. Ouvrez le projet dans IntelliJ" -ForegroundColor White
Write-Host "  2. Clic droit sur Main.java → Run 'Main.main()'" -ForegroundColor White
Write-Host "  3. Ou utilisez Maven: javafx:run" -ForegroundColor White
Write-Host ""

