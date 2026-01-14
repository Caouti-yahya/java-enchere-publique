# Guide d'installation JavaFX pour Windows

Si vous obtenez l'erreur "JavaFX runtime components are missing", voici comment résoudre le problème.

## Pourquoi cette erreur ?

Depuis Java 11, JavaFX n'est plus inclus dans le JDK. Il faut l'ajouter manuellement ou utiliser Maven.

## Solution 1 : Utiliser Maven (RECOMMANDÉ)

Maven télécharge et configure JavaFX automatiquement.

### Installation de Maven

**Avec Chocolatey (si installé):**
```powershell
choco install maven
```

**Installation manuelle:**
1. Télécharger : https://maven.apache.org/download.cgi
2. Extraire dans `C:\Program Files\Apache\maven`
3. Ajouter `C:\Program Files\Apache\maven\bin` au PATH
4. Redémarrer PowerShell
5. Vérifier : `mvn -version`

**Puis lancer:**
```powershell
# 1. Démarrer PostgreSQL
docker-compose up -d

# 2. Lancer l'application
mvn clean javafx:run
```

---

## Solution 2 : Utiliser le script PowerShell fourni

Nous avons créé un script qui utilise Docker si Maven n'est pas installé :

```powershell
.\run-app.ps1
```

---

## Solution 3 : Télécharger JavaFX SDK manuellement

1. **Télécharger JavaFX SDK :**
   - Aller sur : https://openjfx.io/
   - Télécharger JavaFX 17 pour Windows
   - Extraire dans un dossier (ex: `C:\javafx-sdk-17`)

2. **Lancer avec JavaFX :**
```powershell
# Compiler d'abord (avec Maven via Docker ou installé)
mvn clean package

# Puis lancer avec JavaFX dans le module-path
java --module-path "C:\javafx-sdk-17\lib" `
     --add-modules javafx.controls,javafx.fxml `
     -jar target/javafx-authentication-app-1.0-SNAPSHOT.jar
```

---

## Solution 4 : Utiliser un IDE (PLUS SIMPLE)

### IntelliJ IDEA Community (GRATUIT)

1. Télécharger : https://www.jetbrains.com/idea/download/
2. Installer
3. Ouvrir le projet (dossier `java-prjt`)
4. IntelliJ télécharge Maven automatiquement
5. Clic droit sur `Main.java` → Run 'Main.main()'

**C'est tout !** IntelliJ gère JavaFX automatiquement.

### VS Code

1. Installer VS Code
2. Installer l'extension "Extension Pack for Java" (Microsoft)
3. Installer l'extension "JavaFX for Visual Studio Code"
4. Ouvrir le dossier `java-prjt`
5. VS Code télécharge Maven automatiquement
6. Lancer via le menu Run

---

## Vérification

Vérifiez que vous avez Java 17+ :

```powershell
java -version
```

Si pas installé, télécharger depuis : https://adoptium.net/

---

## Recommandation

**La méthode la plus simple : Installer IntelliJ IDEA Community Edition**
- Gère Maven automatiquement
- Configure JavaFX automatiquement
- Facilite le développement
- Gratuit et open-source

