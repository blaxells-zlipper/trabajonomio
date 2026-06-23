import jwt
import requests
from django.conf import settings
from django.http import JsonResponse
from django.views.decorators.csrf import csrf_exempt
from django.views.decorators.http import require_http_methods
import json

# ── Helper: URL de Spring Boot ────────────────────────────────────────────────
def springboot(path):
    return f"{settings.SPRINGBOOT_BASE_URL}{path}"


# ── Helper: Validar token JWT admin ──────────────────────────────────────────
def validar_admin(request):
    """
    Verifica que el request tenga un JWT válido y que el rol sea ADMIN.
    Retorna (True, None) si es válido, o (False, JsonResponse con error) si no.
    """
    auth_header = request.headers.get('Authorization', '')
    if not auth_header.startswith('Bearer '):
        return False, JsonResponse({'error': 'Token requerido'}, status=401)

    token = auth_header.split(' ')[1]
    try:
        payload = jwt.decode(
            token,
            settings.JWT_SECRET,
            algorithms=[settings.JWT_ALGORITHM]
        )
        # El subject del JWT es el correo — verificamos rol en Spring Boot
        return True, None
    except jwt.ExpiredSignatureError:
        return False, JsonResponse({'error': 'Token expirado'}, status=401)
    except jwt.InvalidTokenError:
        return False, JsonResponse({'error': 'Token inválido'}, status=401)


# ── Helper: Reenviar headers de auth a Spring Boot ───────────────────────────
def auth_headers(request):
    return {
        'Authorization': request.headers.get('Authorization', ''),
        'Content-Type': 'application/json',
    }


# ═════════════════════════════════════════════════════════════════════════════
# HU-03: Gestión del catálogo
# ═════════════════════════════════════════════════════════════════════════════

@csrf_exempt
@require_http_methods(['GET'])
def listar_productos(request):
    # Cambia /productos  →  /productos/admin/todos
    response = requests.get(
        springboot('/productos/admin/todos'),
        headers=auth_headers(request),
        timeout=10
    )
    return JsonResponse(response.json(), safe=False, status=response.status_code)


@csrf_exempt
@require_http_methods(['POST'])
def crear_producto(request):
    """
    POST /api/admin/productos/crear/
    Body: { nombre, marca, categoria, precio, stock, descripcion, imagenUrl, destacado, descuento }
    """
    valido, error = validar_admin(request)
    if not valido:
        return error

    try:
        body = json.loads(request.body)
    except json.JSONDecodeError:
        return JsonResponse({'error': 'Body inválido'}, status=400)

    # Disponible siempre true al crear
    body['disponible'] = True

    try:
        response = requests.post(
            springboot('/productos'),
            json=body,
            headers=auth_headers(request),
            timeout=10
        )
        return JsonResponse(response.json(), safe=False, status=response.status_code)
    except requests.exceptions.ConnectionError:
        return JsonResponse({'error': 'No se pudo conectar con Spring Boot'}, status=503)


@csrf_exempt
@require_http_methods(['PUT'])
def editar_producto(request, id):
    """
    PUT /api/admin/productos/<id>/editar/
    Body: campos a actualizar del producto
    """
    valido, error = validar_admin(request)
    if not valido:
        return error

    try:
        body = json.loads(request.body)
    except json.JSONDecodeError:
        return JsonResponse({'error': 'Body inválido'}, status=400)

    try:
        response = requests.put(
            springboot(f'/productos/{id}'),
            json=body,
            headers=auth_headers(request),
            timeout=10
        )
        return JsonResponse(response.json(), safe=False, status=response.status_code)
    except requests.exceptions.ConnectionError:
        return JsonResponse({'error': 'No se pudo conectar con Spring Boot'}, status=503)


@csrf_exempt
@require_http_methods(['PATCH'])
def deshabilitar_producto(request, id):
    """
    PATCH /api/admin/productos/<id>/deshabilitar/
    Deshabilita el producto sin eliminarlo de la BD.
    """
    valido, error = validar_admin(request)
    if not valido:
        return error

    try:
        response = requests.patch(
            springboot(f'/productos/{id}/deshabilitar'),
            headers=auth_headers(request),
            timeout=10
        )
        return JsonResponse(response.json(), safe=False, status=response.status_code)
    except requests.exceptions.ConnectionError:
        return JsonResponse({'error': 'No se pudo conectar con Spring Boot'}, status=503)


# ═════════════════════════════════════════════════════════════════════════════
# HU-09: Panel de estadísticas
# ═════════════════════════════════════════════════════════════════════════════

@csrf_exempt
@require_http_methods(['GET'])
def stats_ventas(request):
    """
    GET /api/admin/stats/ventas/?fechaInicio=yyyy-MM-dd&fechaFin=yyyy-MM-dd
    Delega a Spring Boot /admin/stats/ventas con los mismos query params.
    """
    valido, error = validar_admin(request)
    if not valido:
        return error

    params = {}
    if request.GET.get('fechaInicio'):
        params['fechaInicio'] = request.GET['fechaInicio']
    if request.GET.get('fechaFin'):
        params['fechaFin'] = request.GET['fechaFin']

    try:
        response = requests.get(
            springboot('/admin/stats/ventas'),
            params=params,
            headers=auth_headers(request),
            timeout=10
        )
        return JsonResponse(response.json(), safe=False, status=response.status_code)
    except requests.exceptions.ConnectionError:
        return JsonResponse({'error': 'No se pudo conectar con Spring Boot'}, status=503)


# ═════════════════════════════════════════════════════════════════════════════
# HU-10: Gestión de pedidos
# ═════════════════════════════════════════════════════════════════════════════

@csrf_exempt
@require_http_methods(['GET'])
def listar_pedidos(request):
    """
    GET /api/admin/pedidos/?estado=PENDIENTE
    Parámetro opcional: estado (PENDIENTE, ENVIADO, ENTREGADO, CANCELADO)
    """
    valido, error = validar_admin(request)
    if not valido:
        return error

    params = {}
    if request.GET.get('estado'):
        params['estado'] = request.GET['estado']

    try:
        response = requests.get(
            springboot('/pedidos/admin/todos'),
            params=params,
            headers=auth_headers(request),
            timeout=10
        )
        return JsonResponse(response.json(), safe=False, status=response.status_code)
    except requests.exceptions.ConnectionError:
        return JsonResponse({'error': 'No se pudo conectar con Spring Boot'}, status=503)


@csrf_exempt
@require_http_methods(['PATCH'])
def actualizar_estado_pedido(request, id):
    """
    PATCH /api/admin/pedidos/<id>/estado/
    Body: { "estado": "ENVIADO" }
    Spring Boot actualiza el estado y envía correo al usuario.
    """
    valido, error = validar_admin(request)
    if not valido:
        return error

    try:
        body = json.loads(request.body)
    except json.JSONDecodeError:
        return JsonResponse({'error': 'Body inválido'}, status=400)

    if 'estado' not in body:
        return JsonResponse({'error': 'El campo estado es requerido'}, status=400)

    try:
        response = requests.patch(
            springboot(f'/pedidos/admin/{id}/estado'),
            json=body,
            headers=auth_headers(request),
            timeout=10
        )
        return JsonResponse(response.json(), safe=False, status=response.status_code)
    except requests.exceptions.ConnectionError:
        return JsonResponse({'error': 'No se pudo conectar con Spring Boot'}, status=503)
    
@csrf_exempt
@require_http_methods(['PATCH'])
def habilitar_producto(request, id):
    valido, error = validar_admin(request)
    if not valido:
        return error
    try:
        response = requests.patch(
            springboot(f'/productos/{id}/habilitar'),
            headers=auth_headers(request),
            timeout=10
        )
        return JsonResponse(response.json(), safe=False, status=response.status_code)
    except requests.exceptions.ConnectionError:
        return JsonResponse({'error': 'No se pudo conectar con Spring Boot'}, status=503)