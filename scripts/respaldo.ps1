# Respaldo de la base de datos SEMVA (PostgreSQL).
# Uso, desde la carpeta del proyecto:   .\scripts\respaldo.ps1
# Requiere que la carpeta "bin" de PostgreSQL este en el PATH, para que exista pg_dump.
# La contrasena se pide al ejecutar; no se guarda en este archivo.

$carpeta = "respaldos"
if (-not (Test-Path $carpeta)) { New-Item -ItemType Directory -Path $carpeta | Out-Null }

$fecha = Get-Date -Format "yyyyMMdd_HHmm"
$archivo = Join-Path $carpeta "semva_$fecha.backup"

pg_dump -h localhost -U semva -F c -f $archivo semva

if ($LASTEXITCODE -eq 0) {
    Write-Host "Respaldo creado: $archivo"
} else {
    Write-Host "No se pudo crear el respaldo. Revisa el usuario, la contrasena y que PostgreSQL este activo."
}

# Para restaurar un respaldo en una base vacia:
#   pg_restore -h localhost -U semva -d semva --clean --if-exists respaldos\semva_AAAAMMDD_HHMM.backup
