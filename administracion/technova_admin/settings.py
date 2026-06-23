from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent

SECRET_KEY = 'technova-django-admin-secret-2024'

DEBUG = True

ALLOWED_HOSTS = ['localhost', '127.0.0.1']

INSTALLED_APPS = [
    'corsheaders',
    'rest_framework',
    'admin_panel',
]

MIDDLEWARE = [
    'corsheaders.middleware.CorsMiddleware',
    'django.middleware.common.CommonMiddleware',
]

ROOT_URLCONF = 'technova_admin.urls'

CORS_ALLOWED_ORIGINS = [
    'http://localhost:5173',  # React
]

CORS_ALLOW_CREDENTIALS = True

# ── Sin base de datos propia ──────────────────────────────────────────────────
# Django no tocará MySQL. Spring Boot es el único dueño de la BD.
DATABASES = {}

# ── URL base de Spring Boot ───────────────────────────────────────────────────
SPRINGBOOT_BASE_URL = 'http://localhost:8081'

# ── JWT (misma clave que JwtUtil.java) ───────────────────────────────────────
JWT_SECRET = 'technova-clave-super-secreta-2024-abc123xyz'
JWT_ALGORITHM = 'HS256'

DEFAULT_AUTO_FIELD = 'django.db.models.BigAutoField'

LANGUAGE_CODE = 'es-pe'
TIME_ZONE = 'America/Lima'
USE_TZ = True