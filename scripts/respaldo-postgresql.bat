@echo off
setlocal enabledelayedexpansion
REM Respaldo de PostgreSQL del Congreso Smart City.
REM No escribe credenciales en el repositorio: se leen de variables de entorno.
REM Uso: set DB_PASSWORD=... && scripts\respaldo-postgresql.bat

set DB_HOST=localhost
set DB_PORT=5433
set DB_NAME=congreso_smart_city
if "%DB_USERNAME%"=="" set DB_USERNAME=postgres

set DEST=backups
if not exist "%DEST%" mkdir "%DEST%"

for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd_HHmmss"') do set STAMP=%%i

set PGDUMP=pg_dump
where pg_dump >nul 2>&1
if errorlevel 1 set PGDUMP="C:\Program Files\PostgreSQL\16\bin\pg_dump.exe"

set PGPASSWORD=%DB_PASSWORD%

echo [%DATE%] Generando respaldo completo...
%PGDUMP% -h %DB_HOST% -p %DB_PORT% -U %DB_USERNAME% -d %DB_NAME% -Fp -f "%DEST%\congreso_smart_city_%STAMP%.sql"
if errorlevel 1 goto :error

echo [%DATE%] Generando respaldo solo de esquema...
%PGDUMP% -h %DB_HOST% -p %DB_PORT% -U %DB_USERNAME% -d %DB_NAME% --schema-only -Fp -f "%DEST%\esquema_%STAMP%.sql"
if errorlevel 1 goto :error

for %%F in ("%DEST%\congreso_smart_city_%STAMP%.sql") do if %%~zF LEQ 0 goto :error

echo Respaldos creados en %CD%\%DEST%
forfiles /p "%DEST%" /m *.sql /d -7 /c "cmd /c del @path" >nul 2>&1
set PGPASSWORD=
exit /b 0

:error
echo ERROR: no se pudo generar el respaldo. Verifique pg_dump, host, puerto y credenciales.
set PGPASSWORD=
exit /b 1
