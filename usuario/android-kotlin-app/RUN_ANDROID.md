# TechNova AI Android

Esta app Kotlin usa el mismo backend Spring Boot y la misma base `technova_ai`.

## Encender backend antes de abrir la app

Desde la raiz del proyecto:

```powershell
.\scripts\start-backend.ps1
```

Para probar el panel/admin de la web tambien puedes encender Django, pero la app movil usa principalmente Spring Boot.

## Abrir en Android Studio

Abre esta carpeta:

```text
C:\Users\Mauricio\Desktop\trabajo hacer\technova\2026-1-4c24-pi-7b\usuario\android-kotlin-app
```

Luego ejecuta `app` en un emulador.

## URL del backend

La app esta configurada para emulador Android:

```text
http://10.0.2.2:8081
```

Si pruebas en celular fisico, cambia `BASE_URL` en `MainActivity.kt` por la IP local de tu PC, por ejemplo:

```text
http://192.168.1.20:8081
```

