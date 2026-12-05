@echo off
REM ============================================================
REM  ParkSmart AI - Création de la base MySQL + données de démo
REM  Usage : setup-database.cmd [utilisateur] [chemin\vers\mysql.exe]
REM  Par défaut : root, mysql du PATH (ou XAMPP : C:\xampp\mysql\bin\mysql.exe)
REM ============================================================
setlocal
cd /d "%~dp0"
set DBUSER=%1
if "%DBUSER%"=="" set DBUSER=root
set MYSQL=%2
if "%MYSQL%"=="" (
  where mysql >nul 2>nul && (set MYSQL=mysql) || (set MYSQL=C:\xampp\mysql\bin\mysql.exe)
)
echo Création du schéma (database\schema.sql)...
"%MYSQL%" -u %DBUSER% -p --default-character-set=utf8mb4 < database\schema.sql || goto :error
echo Insertion des données (database\seed.sql)...
"%MYSQL%" -u %DBUSER% -p --default-character-set=utf8mb4 parksmart < database\seed.sql || goto :error
echo Base parksmart prête.
exit /b 0
:error
echo ERREUR : vérifiez que MySQL est démarré et les identifiants.
exit /b 1
