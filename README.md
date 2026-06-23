# TechNova AI

Proyecto completo de tienda tecnologica con:

- Frontend web React + Vite.
- Backend Spring Boot conectado a MySQL.
- API auxiliar de administrador en Django.
- App movil Android nativa en Kotlin + Jetpack Compose.
- Base de datos SQL incluida en `base de datos/technova_ai.sql`.

## Requisitos

Instala o verifica:

- Java 17.
- Node.js 20 o superior.
- MySQL 8 o MariaDB.
- Python 3.11 o superior.
- Android Studio, solo si vas a ejecutar la app movil.

## 1. Clonar el repositorio

```powershell
git clone https://github.com/blaxells-zlipper/trabajonomio.git
cd trabajonomio
```

Todas las instrucciones siguientes se ejecutan desde la carpeta raiz del proyecto.

## 2. Configurar MySQL e importar la base de datos

La base se llama:

```text
technova_ai
```

Si tu usuario MySQL `root` no tiene password, ejecuta:

```powershell
.\scripts\start-database.ps1
```

Si tu MySQL tiene password, primero define la variable. Ejemplo:

```powershell
$env:MYSQL_PASSWORD="TU_PASSWORD_MYSQL"
.\scripts\start-database.ps1
```

El script crea la base `technova_ai` si no existe e importa `base de datos/technova_ai.sql` si la tabla `producto` aun no existe.

Para comprobar manualmente:

```powershell
$env:MYSQL_PWD="TU_PASSWORD_MYSQL"
mysql -uroot technova_ai -e "SELECT COUNT(*) AS productos FROM producto; SELECT COUNT(*) AS usuarios FROM usuario;"
```

## 3. Encender backend Spring Boot

Abre una terminal nueva:

```powershell
cd trabajonomio
$env:MYSQL_PASSWORD="TU_PASSWORD_MYSQL"
.\scripts\start-backend.ps1
```

Si tu MySQL no tiene password, omite la linea de `MYSQL_PASSWORD`.

El backend queda en:

```text
http://localhost:8081
```

Prueba rapida:

```powershell
Invoke-RestMethod http://localhost:8081/productos
```

## 4. Encender API Django de administrador

Abre otra terminal:

```powershell
cd trabajonomio
.\scripts\start-admin-django.ps1
```

Django queda en:

```text
http://localhost:8000
```

Prueba rapida:

```powershell
Invoke-RestMethod http://localhost:8000/api/admin/productos/
```

## 5. Encender frontend web React

Abre otra terminal:

```powershell
cd trabajonomio
.\scripts\start-frontend.ps1
```

La web queda en:

```text
http://localhost:5173
```

Mientras pruebes la web, deja abiertas las terminales de:

- Backend Spring Boot.
- Django admin.
- Frontend React.

La terminal de la base de datos no necesita quedarse abierta porque MySQL corre como servicio.

## 6. App movil Android Kotlin

La app esta en:

```text
usuario/android-kotlin-app
```

Primero enciende el backend Spring Boot, porque la app consume la misma API y la misma base MySQL.

Luego abre Android Studio y selecciona esta carpeta:

```text
usuario/android-kotlin-app
```

Ejecuta el modulo `app` en un emulador Android.

La app usa esta URL para emulador:

```text
http://10.0.2.2:8081
```

Si vas a probar en un celular fisico conectado a la misma red Wi-Fi, cambia `BASE_URL` en:

```text
usuario/android-kotlin-app/app/src/main/java/com/technova/ai/MainActivity.kt
```

Ejemplo:

```kotlin
private const val BASE_URL = "http://192.168.1.20:8081"
```

Tambien puedes compilar APK debug desde PowerShell:

```powershell
cd usuario/android-kotlin-app
.\gradlew.bat assembleDebug
```

APK generado:

```text
usuario/android-kotlin-app/app/build/outputs/apk/debug/app-debug.apk
```

## Usuarios de prueba

Cliente:

```text
correo: steven@gmail.com
password: maverick
```

Administrador:

```text
correo: admin@technova.com
password: Admin123
```

## Chat con IA

El chat funciona de dos maneras:

- Sin API key: responde con recomendaciones locales usando productos del catalogo.
- Con API key de Groq: llama al modelo configurado en el backend.

Para usar Groq:

```powershell
$env:GROQ_API_KEY="tu_api_key"
.\scripts\start-backend.ps1
```

## Recuperacion de password y correos

El envio real de correo requiere credenciales SMTP. Si no las configuras, el resto del sistema funciona igual.

Variables opcionales:

```powershell
$env:MAIL_USERNAME="tu_correo@gmail.com"
$env:MAIL_PASSWORD="tu_password_de_aplicacion"
```

## Problemas comunes

### Puerto 8081 ocupado

Si el backend dice que `Port 8081 was already in use`, ejecuta:

```powershell
$procId8081 = (Get-NetTCPConnection -LocalPort 8081).OwningProcess
Stop-Process -Id $procId8081 -Force
```

Luego vuelve a ejecutar:

```powershell
.\scripts\start-backend.ps1
```

### Frontend no conecta al backend

Verifica que el backend este encendido:

```powershell
Invoke-RestMethod http://localhost:8081/productos
```

### App Android no conecta

Si usas emulador, deja `BASE_URL` como `http://10.0.2.2:8081`.

Si usas celular fisico, cambia `BASE_URL` por la IP local de tu PC y asegúrate de que el celular y la PC esten en la misma red.

## Estructura principal

```text
base de datos/technova_ai.sql                 Base de datos MySQL
usuario/backend-web-springboot                Backend Spring Boot
usuario/frontend-web-react                    Frontend web React
administracion                                API Django para panel admin
usuario/android-kotlin-app                    App movil Kotlin
scripts                                       Scripts de arranque local
```
