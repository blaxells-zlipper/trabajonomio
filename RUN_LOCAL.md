# TECHNOVA AI - arranque local

Abre PowerShell en esta carpeta:

```powershell
cd "C:\Users\Mauricio\Desktop\trabajo hacer\technova\2026-1-4c24-pi-7b"
```

Si tu MySQL tiene password, define esta variable antes de ejecutar los scripts:

```powershell
$env:MYSQL_PASSWORD="tu_password_mysql"
```

## 1. Base de datos

```powershell
.\scripts\start-database.ps1
```

Esto usa tu MySQL local con:

- Host: `localhost`
- Puerto: `3306`
- Base: `technova_ai`
- Usuario: `root`
- Password: el valor de `$env:MYSQL_PASSWORD` o vacio si tu MySQL no usa password

## 2. Backend Spring Boot

En otra terminal:

```powershell
cd "C:\Users\Mauricio\Desktop\trabajo hacer\technova\2026-1-4c24-pi-7b"
.\scripts\start-backend.ps1
```

Backend: `http://localhost:8081`

## 3. Administrador Django

En otra terminal:

```powershell
cd "C:\Users\Mauricio\Desktop\trabajo hacer\technova\2026-1-4c24-pi-7b"
.\scripts\start-admin-django.ps1
```

Admin API: `http://localhost:8000`

## 4. Frontend React

En otra terminal:

```powershell
cd "C:\Users\Mauricio\Desktop\trabajo hacer\technova\2026-1-4c24-pi-7b"
.\scripts\start-frontend.ps1
```

Frontend: `http://localhost:5173`

## App movil Android / Kotlin

La app nativa esta en:

```text
usuario\android-kotlin-app
```

Primero enciende el backend:

```powershell
.\scripts\start-backend.ps1
```

Luego abre en Android Studio:

```text
C:\Users\Mauricio\Desktop\trabajo hacer\technova\2026-1-4c24-pi-7b\usuario\android-kotlin-app
```

Para compilar APK debug desde PowerShell:

```powershell
cd "C:\Users\Mauricio\Desktop\trabajo hacer\technova\2026-1-4c24-pi-7b\usuario\android-kotlin-app"
.\build-debug.ps1
```

APK generado:

```text
app\build\outputs\apk\debug\app-debug.apk
```

La app usa `http://10.0.2.2:8081` para conectarse al backend desde emulador Android. En celular fisico cambia `BASE_URL` en `MainActivity.kt` por la IP local de la PC.

## Verificacion rapida

Con backend y base encendidos:

```powershell
Invoke-RestMethod http://localhost:8081/productos
```
