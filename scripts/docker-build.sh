#!/bin/bash
# Script pour construire l'image Docker de l'application

echo "Construction de l'image Docker pour l'application JavaFX..."

docker build -t javafx-auth-app:latest .

echo "Construction terminée!"
echo ""
echo "Pour lancer l'application avec Docker:"
echo "  docker-compose -f docker-compose.full.yml up"
echo ""
echo "Note: JavaFX nécessite un display X11. Sur Linux:"
echo "  xhost +local:docker"
echo "  docker-compose -f docker-compose.full.yml up"



