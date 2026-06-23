from django.urls import path
from . import views

urlpatterns = [
    path('productos/',                        views.listar_productos,       name='listar_productos'),
    path('productos/crear/',                  views.crear_producto,         name='crear_producto'),
    path('productos/<int:id>/editar/',        views.editar_producto,        name='editar_producto'),
    path('productos/<int:id>/deshabilitar/',  views.deshabilitar_producto,  name='deshabilitar_producto'),
    path('productos/<int:id>/habilitar/',     views.habilitar_producto,     name='habilitar_producto'),

    path('stats/ventas/',                     views.stats_ventas,           name='stats_ventas'),

    path('pedidos/',                          views.listar_pedidos,         name='listar_pedidos'),
    path('pedidos/<int:id>/estado/',          views.actualizar_estado_pedido, name='actualizar_estado'),
]