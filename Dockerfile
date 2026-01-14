# Dockerfile pour l'application JavaFX
# Multi-stage build pour optimiser la taille de l'image

# Stage 1: Build
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

# Copier les fichiers de configuration Maven
COPY pom.xml .

# Télécharger les dépendances (cache layer)
RUN mvn dependency:go-offline -B

# Copier le code source
COPY src ./src

# Compiler l'application et créer un fat JAR avec toutes les dépendances
# Le plugin maven-shade-plugin crée un JAR avec toutes les dépendances incluses
RUN mvn clean package -DskipTests

# Stage 2: Runtime
FROM eclipse-temurin:17-jdk

# Installer les dépendances système nécessaires pour JavaFX
RUN apt-get update && apt-get install -y \
    libgl1-mesa-glx \
    libgl1-mesa-dri \
    libxrender1 \
    libxtst6 \
    libxi6 \
    libgtk-3-0 \
    && rm -rf /var/lib/apt/lists/*

# Créer un utilisateur non-root pour la sécurité
RUN useradd -m -u 1000 appuser

WORKDIR /app

# Copier le fat JAR depuis le stage de build
# Le maven-shade-plugin crée un JAR avec le nom original-original.jar
# On copie tous les JARs et on utilise celui qui est le fat JAR (sans original-original)
COPY --from=build /app/target/javafx-authentication-app-*.jar app.jar

# Changer le propriétaire
RUN chown -R appuser:appuser /app

USER appuser

# Variables d'environnement pour la base de données (peuvent être surchargées)
ENV DB_HOST=postgres
ENV DB_PORT=5432
ENV DB_NAME=authdb
ENV DB_USER=postgres
ENV DB_PASSWORD=postgres

# Note: JavaFX nécessite un display X11
# Pour Linux avec X11 forwarding:
#   xhost +local:docker
#   docker run -e DISPLAY=$DISPLAY -v /tmp/.X11-unix:/tmp/.X11-unix javafx-auth-app
ENTRYPOINT ["java", "-jar", "app.jar"]