@echo off
REM ============================================================
REM  ParkSmart AI - Démarrage du backend
REM    REST : http://localhost:8080/api      SOAP/WSDL : http://localhost:8081/ws/parking?wsdl
REM  Configuration : fichier .env (copie de .env.example) ou variables d'environnement
REM ============================================================
cd /d "%~dp0"
call mvn -q -pl backend -am compile exec:java
