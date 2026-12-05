@echo off
REM ============================================================
REM  ParkSmart AI - Démarrage de l'interface JavaFX (backend démarré au préalable)
REM ============================================================
cd /d "%~dp0"
call mvn -q -pl frontend -am compile javafx:run
