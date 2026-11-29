# Entregable — Gestor Congreso Smart City

## Verificación del paquete

```powershell
$esperado = (Get-Content .\entregable\gestor-congreso-smart-city-1.0.0.zip.sha256).Split(' ')[0]
$real = (Get-FileHash .\entregable\gestor-congreso-smart-city-1.0.0.zip -Algorithm SHA256).Hash
if ($real -eq $esperado) { "OK" } else { "SHA-256 NO COINCIDE" }
```

## Arranque rápido

Requisitos: Java 17+ y PostgreSQL con la base `congreso_smart_city` en `localhost:5433`.

```powershell
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "<password-local>"
java -jar entregable\gestor-congreso-smart-city-1.0.0.jar
```

Si se usa el archivo local no versionado:

```powershell
$env:SPRING_PROFILES_ACTIVE = "local"
java -jar entregable\gestor-congreso-smart-city-1.0.0.jar
```

El JAR de entrega **no incluye** `application-local.properties`. En el repositorio de
desarrollo ese archivo se importa automáticamente desde `classpath:`; en una instalación
limpia hay que definir `DB_USERNAME` y `DB_PASSWORD` como variables de entorno.

## Respaldos y restauración

Ver `docs/CAPITULO_3_PLAN_MANTENIMIENTO_Y_RESPALDOS.md`.

```powershell
scripts\respaldo-postgresql.bat
$env:ARCHIVO = "backups\congreso_smart_city_AAAA...sql"
$env:CONFIRMAR_RESTAURACION = "SI"
scripts\restaurar-postgresql.bat
```

## Nota MySQL

El proyecto usa PostgreSQL. `scripts/respaldo-mysql.sh` se entrega solo para cumplir la
literalidad de la pauta y no se emplea en el despliegue actual.
