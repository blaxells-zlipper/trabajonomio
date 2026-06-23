$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $root "usuario\backend-web-springboot"
Set-Location $backend

$env:SPRING_DATASOURCE_URL = "jdbc:mysql://localhost:3306/technova_ai?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:SPRING_DATASOURCE_USERNAME = "root"
if (-not $env:SPRING_DATASOURCE_PASSWORD) {
    $env:SPRING_DATASOURCE_PASSWORD = $env:MYSQL_PASSWORD
}

.\mvnw.cmd spring-boot:run
