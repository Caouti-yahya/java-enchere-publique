# Application JavaFX - Système d'Authentification

Application desktop JavaFX avec système d'authentification complet (Login & Register) utilisant PostgreSQL via Docker.

## Technologies utilisées

- **Java 17+**
- **JavaFX 17** (interface graphique)
- **PostgreSQL 15** (base de données)
- **Docker & Docker Compose** (conteneur PostgreSQL)
- **JDBC** (accès à la base de données)
- **BCrypt** (hashage sécurisé des mots de passe)
- **Maven** (gestion des dépendances)

## Architecture

Le projet suit une architecture **MVC (Model-View-Controller)** :

- **Model** : `User.java` - Modèle de données
- **View** : `login.fxml`, `register.fxml` - Interfaces utilisateur
- **Controller** : `LoginController.java`, `RegisterController.java` - Logique de présentation
- **DAO** : `UserDAO.java` - Accès aux données
- **Service** : `AuthService.java` - Logique métier d'authentification
- **Database** : `DatabaseConnection.java` - Gestion de la connexion BD

## Structure du projet

```
java-prjt/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/javafx/auth/
│   │   │       ├── Main.java                    # Point d'entrée de l'application
│   │   │       ├── controller/
│   │   │       │   ├── LoginController.java     # Controller pour l'écran de connexion
│   │   │       │   └── RegisterController.java  # Controller pour l'écran d'inscription
│   │   │       ├── model/
│   │   │       │   └── User.java                # Modèle utilisateur
│   │   │       ├── dao/
│   │   │       │   └── UserDAO.java             # Data Access Object pour User
│   │   │       ├── service/
│   │   │       │   └── AuthService.java         # Service d'authentification
│   │   │       └── database/
│   │   │           └── DatabaseConnection.java  # Gestion de la connexion PostgreSQL
│   │   └── resources/
│   │       └── com/javafx/auth/view/
│   │           ├── login.fxml                   # Interface de connexion
│   │           └── register.fxml                # Interface d'inscription
├── sql/
│   └── init.sql                                 # Script SQL d'initialisation
├── docker-compose.yml                           # Configuration Docker pour PostgreSQL
├── pom.xml                                      # Configuration Maven
└── README.md                                    # Ce fichier
```

## Prérequis

Avant de lancer l'application, assurez-vous d'avoir installé :

1. **Java JDK 17 ou supérieur**
   ```bash
   java -version
   ```

2. **Maven 3.6+**
   ```bash
   mvn -version
   ```

3. **Docker et Docker Compose**
   ```bash
   docker --version
   docker-compose --version
   ```

## Instructions d'installation et de lancement

### Étape 1 : Démarrer PostgreSQL avec Docker

Lancez PostgreSQL dans un conteneur Docker :

```bash
docker-compose up -d
```

Cette commande va :
- Télécharger l'image PostgreSQL 15 (si nécessaire)
- Créer et démarrer le conteneur `javafx-postgres`
- Exécuter automatiquement le script `sql/init.sql` pour créer la table `users`
- Exposer PostgreSQL sur le port 5432

**Vérification** : Vérifiez que le conteneur est démarré :
```bash
docker ps
```

Vous devriez voir le conteneur `javafx-postgres` en cours d'exécution.

### Étape 2 : Compiler et lancer l'application

#### ⚠️ IMPORTANT : JavaFX n'est plus inclus dans Java 11+

Depuis Java 11, JavaFX doit être ajouté manuellement. **La méthode la plus simple est d'utiliser Maven** qui gère JavaFX automatiquement.

#### Option 1 : Avec Maven (si installé)

```powershell
# Compiler et lancer directement (Maven gère JavaFX automatiquement)
mvn clean javafx:run
```

#### Option 2 : Script PowerShell automatique (SANS Maven installé)

Nous avons créé un script qui détecte si Maven est installé et utilise Docker si nécessaire :

```powershell
# Le script détecte automatiquement si Maven est installé
.\run-app.ps1
```

#### Option 3 : Utiliser Docker manuellement

```powershell
# 1. Démarrer PostgreSQL
docker-compose up -d

# 2. Compiler et lancer avec Docker
docker run --rm -it -v ${PWD}:/app -w /app maven:3.9-eclipse-temurin-17 mvn clean javafx:run
```

**Note**: Sur Windows, JavaFX dans Docker peut avoir des limitations d'affichage. Il est recommandé d'installer Maven ou d'utiliser un IDE.

#### Option 4 : Utiliser un IDE (RECOMMANDÉ - Plus simple)

**IntelliJ IDEA Community (Gratuit)** :
1. Télécharger : https://www.jetbrains.com/idea/download/
2. Ouvrir le projet (dossier `java-prjt`)
3. IntelliJ télécharge Maven automatiquement
4. Clic droit sur `Main.java` → Run 'Main.main()'

**VS Code** :
1. Installer l'extension "Extension Pack for Java"
2. Installer l'extension "JavaFX for Visual Studio Code"
3. Ouvrir le dossier du projet
4. Lancer via le menu Run

Voir le fichier `INSTALL-JAVAFX.md` pour plus de détails sur l'installation de JavaFX.

## Utilisation de l'application

### Écran de Connexion

1. Ouvrez l'application
2. Entrez votre email et mot de passe
3. Cliquez sur "Se connecter"
4. Ou cliquez sur "S'inscrire" pour créer un compte

### Écran d'Inscription

1. Remplissez tous les champs :
   - Nom complet
   - Email (format valide)
   - Mot de passe (minimum 6 caractères)
   - Confirmation du mot de passe
2. Cliquez sur "S'inscrire"
3. Après inscription réussie, retournez à l'écran de connexion

## Fonctionnalités implémentées

✅ **Écran Login** : Email et mot de passe avec validation  
✅ **Écran Register** : Nom, email, mot de passe et confirmation  
✅ **Validation des champs** : Vérification des champs vides, format email, longueur du mot de passe  
✅ **Sécurité** : Mots de passe hashés avec BCrypt (12 rounds)  
✅ **Vérification d'identifiants** : Comparaison sécurisée lors de la connexion  
✅ **Messages d'erreur/succès** : Affichage dans l'interface JavaFX  
✅ **Redirection** : Navigation entre Login et Register  

## Base de données

### Configuration PostgreSQL

- **Base de données** : `authdb`
- **Utilisateur** : `postgres`
- **Mot de passe** : `postgres`
- **Port** : `5432`
- **Host** : `localhost`

### Structure de la table `users`

```sql
CREATE TABLE users (
    id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,  -- Hash BCrypt
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

### Accès à la base de données

Pour accéder directement à PostgreSQL :

```bash
docker exec -it javafx-postgres psql -U postgres -d authdb
```

Commandes SQL utiles :
```sql
-- Voir tous les utilisateurs
SELECT id, name, email, created_at FROM users;

-- Supprimer un utilisateur
DELETE FROM users WHERE email = 'exemple@email.com';

-- Vider la table
TRUNCATE TABLE users;
```

## Docker

### Configuration Docker

Le projet inclut plusieurs configurations Docker :

1. **docker-compose.yml** (recommandé) - PostgreSQL uniquement
   - Utilisé pour le développement local
   - L'application JavaFX s'exécute localement avec Maven

2. **docker-compose.full.yml** (optionnel) - PostgreSQL + Application complète
   - Pour déployer toute l'application dans Docker
   - ⚠️ **Note importante**: JavaFX nécessite un affichage graphique, ce qui complique l'exécution dans Docker
   - Principalement utile pour Linux avec X11 forwarding

### Commandes Docker utiles

#### Développement local (recommandé)

```bash
# Démarrer seulement PostgreSQL
docker-compose up -d

# Arrêter PostgreSQL
docker-compose down

# Arrêter et supprimer les volumes (⚠️ supprime les données)
docker-compose down -v

# Voir les logs PostgreSQL
docker-compose logs postgres

# Redémarrer PostgreSQL
docker-compose restart
```

#### Construire l'image Docker de l'application

```bash
# Construire l'image
docker build -t javafx-auth-app:latest .
```

#### Exécution complète dans Docker (avancé)

**⚠️ Attention**: JavaFX nécessite un affichage graphique. Sur Linux, vous pouvez utiliser X11 forwarding :

```bash
# Autoriser Docker à accéder au display X11 (Linux)
xhost +local:docker

# Lancer avec docker-compose full
docker-compose -f docker-compose.full.yml up

# Après utilisation, retirer l'accès (sécurité)
xhost -local:docker
```

**Recommandation**: Pour le développement, utilisez `docker-compose.yml` pour PostgreSQL et exécutez l'application localement avec `mvn javafx:run`.

## Sécurité

- ✅ Mots de passe hashés avec **BCrypt** (12 rounds)
- ✅ Validation du format email côté client
- ✅ Validation de la longueur minimale du mot de passe (6 caractères)
- ✅ Utilisation de `PreparedStatement` pour éviter les injections SQL
- ✅ Gestion des exceptions et messages d'erreur sécurisés

## Dépannage

### Erreur : "Driver PostgreSQL non trouvé"
- Vérifiez que Maven a bien téléchargé les dépendances : `mvn clean install`

### Erreur : "Connection refused" à PostgreSQL
- Vérifiez que Docker est démarré : `docker ps`
- Vérifiez que le conteneur PostgreSQL est en cours d'exécution : `docker-compose ps`
- Vérifiez les logs : `docker-compose logs postgres`

### Erreur : "Email already exists"
- L'email est déjà utilisé. Essayez avec un autre email ou supprimez l'utilisateur de la base de données.

### L'application ne se lance pas
- Vérifiez la version de Java : `java -version` (doit être 17+)
- Vérifiez que JavaFX est disponible (inclus dans JavaFX 17+)

## Prochaines améliorations possibles

- [ ] Écran Dashboard après connexion réussie
- [ ] Gestion de session utilisateur
- [ ] Mot de passe oublié
- [ ] Changement de mot de passe
- [ ] Amélioration de l'interface graphique (CSS)
- [ ] Tests unitaires (JUnit)
- [ ] Logging avec Log4j ou SLF4J

## Auteur

Application créée dans le cadre d'un projet JavaFX avec authentification.

## Licence

Ce projet est à des fins éducatives.
