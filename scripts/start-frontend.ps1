$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$frontend = Join-Path $root "usuario\frontend-web-react"
Set-Location $frontend

if (-not (Test-Path "node_modules")) {
    npm install
}

npm run dev -- --host 0.0.0.0

