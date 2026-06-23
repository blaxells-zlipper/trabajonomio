$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$mysqlService = Get-Service -Name "MySQL80" -ErrorAction SilentlyContinue
if ($mysqlService -and $mysqlService.Status -ne "Running") {
    Start-Service -Name "MySQL80"
}

$mysqlPassword = if ($env:MYSQL_PASSWORD) { $env:MYSQL_PASSWORD } else { "" }
$env:MYSQL_PWD = $mysqlPassword

mysql -uroot -e "CREATE DATABASE IF NOT EXISTS technova_ai CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"

$tableCount = mysql -uroot technova_ai -N -B -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'technova_ai' AND table_name = 'producto';"
if ([int]$tableCount -eq 0) {
    $env:MYSQL_PWD = $mysqlPassword
    Get-Content -Raw "base de datos\technova_ai.sql" | mysql -uroot technova_ai
}

mysql -uroot technova_ai -e "SELECT COUNT(*) AS productos FROM producto; SELECT COUNT(*) AS usuarios FROM usuario;"
Write-Host "Base lista: technova_ai en localhost:3306, usuario root."
