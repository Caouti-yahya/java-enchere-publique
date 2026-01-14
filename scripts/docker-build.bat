@echo off
REM Script Windows pour construire l'image Docker

echo Construction de l'image Docker pour l'application JavaFX...

docker build -t javafx-auth-app:latest .

echo.
echo Construction terminee!
echo.
echo Pour lancer l'application avec Docker:
echo   docker-compose -f docker-compose.full.yml up
echo.
echo Note: JavaFX dans Docker necessite une configuration speciale sur Windows.
echo Il est recommande d'executer l'application localement avec: mvn javafx:run



