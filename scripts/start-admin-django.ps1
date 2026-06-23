$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$admin = Join-Path $root "administracion"
Set-Location $admin

if (-not (Test-Path ".venv")) {
    python -m venv .venv
}

& ".\.venv\Scripts\python.exe" -m pip install --upgrade pip
& ".\.venv\Scripts\python.exe" -m pip install django==4.2 requests djangorestframework django-cors-headers PyJWT
& ".\.venv\Scripts\python.exe" manage.py runserver 8000

