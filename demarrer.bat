@echo off
cd /d "%~dp0"
set "GHARSA_BROKER_USER=admin"
set "GHARSA_BROKER_PASSWORD="
set /p GHARSA_BROKER_PASSWORD=Mot de passe du broker :
echo [1/3] Broker Artemis
start "Broker Artemis" cmd /k "C:\artemis\gharsa-broker\bin\artemis run"
timeout /t 25 /nobreak >nul

echo [2/3] Backend
start "Backend Gharsa" /d "%~dp0backend" cmd /k mvn compile exec:java
timeout /t 30 /nobreak >nul

echo [3/3] Simulateur (parcelle 3, une mesure toutes les 5 s, vitesse x60)
start "Simulateur" /d "%~dp0sensor-nodes" cmd /k mvn compile exec:java "-Dexec.args=3 5 60"