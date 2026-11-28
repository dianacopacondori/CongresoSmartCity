@echo off
setlocal enabledelayedexpansion
REM Restauracion de PostgreSQL. Requiere confirmacion explicita.
REM Uso: set DB_PASSWORD=... && set ARCHIVO=backups\congreso_smart_city_YYYYMMDD_HHMMSS.sql ^&^& set CONFIRMAR_RESTAURACION=SI ^&^& scripts\restaurar-postgresql.bat

if /i not "%CONFIRMAR_RESTAURACION%"=="SI" (
  echo ABORTADO: defina CONFIRMAR_RESTAURACION=SI para autorizar la restauracion.
  exit /b 1
)
if "%ARCHIVO%"=="" (
  echo ABORTADO: defina ARCHIVO con la ruta del archivo .sql a restaurar.
  exit /b 1
)
if not exist "%ARCHIVO%" (
  echo ABORTADO: no existe %ARCHIVO%
  exit /b 1
)

set DB_HOST=localhost
set DB_PORT=5433
set DB_NAME=congreso_smart_city
if "%DB_USERNAME%"=="" set DB_USERNAME=postgres

set PSQL=psql
where psql >nul 2>&1
if errorlevel 1 set PSQL="C:\Program Files\PostgreSQL\16\bin\psql.exe"

set PGPASSWORD=%DB_PASSWORD%

echo Restaurando %ARCHIVO% en %DB_NAME%...
%PSQL% -h %DB_HOST% -p %DB_PORT% -U %DB_USERNAME% -d postgres -c "DROP DATABASE IF EXISTS %DB_NAME%;"
if errorlevel 1 goto :error
%PSQL% -h %DB_HOST% -p %DB_PORT% -U %DB_USERNAME% -d postgres -c "CREATE DATABASE %DB_NAME%;"
if errorlevel 1 goto :error
%PSQL% -h %DB_HOST% -p %DB_PORT% -U %DB_USERNAME% -d %DB_NAME% -v ON_ERROR_STOP=1 -f "%ARCHIVO%"
if errorlevel 1 goto :error

if exist "uploads" (
  echo Restaurando carpeta uploads desde uploads_respaldo...
  if exist "uploads_respaldo" xcopy /E /I /Y "uploads_respaldo\*" "uploads\" >nul
)

set PGPASSWORD=
echo Restauracion terminada. Inicie la aplicacion y valide los datos.
exit /b 0

:error
echo ERROR: la restauracion fallo. No inicie la aplicacion hasta corregirlo.
set PGPASSWORD=
exit /b 1
