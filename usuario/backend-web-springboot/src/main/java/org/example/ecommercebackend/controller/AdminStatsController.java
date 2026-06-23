package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Pedido;
import org.example.ecommercebackend.model.PedidoItem;
import org.example.ecommercebackend.repository.PedidoRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RestController
@RequestMapping("/admin/stats")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:8000"})
public class AdminStatsController {

    private final PedidoRepository pedidoRepository;

    public AdminStatsController(PedidoRepository pedidoRepository) {
        this.pedidoRepository = pedidoRepository;
    }

    /**
     * GET /admin/stats/ventas
     * Parámetros opcionales: fechaInicio, fechaFin (formato: yyyy-MM-dd)
     * Devuelve: total vendido, cantidad de pedidos, top 5 productos más vendidos
     */
    @GetMapping("/ventas")
    public Map<String, Object> getEstadisticasVentas(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin) {

        RangoFechas rangoActual = obtenerRangoActual(fechaInicio, fechaFin);
        List<Pedido> pedidos = pedidoRepository.findAll();

        List<Pedido> pedidosPeriodo = filtrarPedidosPorRango(
                pedidos,
                rangoActual.desde(),
                rangoActual.hasta()
        );

        double totalPeriodo = calcularTotalPedidos(pedidosPeriodo);

        RangoFechas rangoAnterior = obtenerRangoAnterior(rangoActual);
        double totalAnterior = calcularTotalPedidos(
                filtrarPedidosPorRango(pedidos, rangoAnterior.desde(), rangoAnterior.hasta())
        );

        List<Map<String, Object>> topProductos = obtenerTopProductosMasVendidos(pedidosPeriodo);

        return construirRespuesta(
                totalPeriodo,
                totalAnterior,
                pedidosPeriodo.size(),
                topProductos,
                rangoActual
        );
    }

    private RangoFechas obtenerRangoActual(LocalDate fechaInicio, LocalDate fechaFin) {
        LocalDateTime desde = fechaInicio != null
                ? fechaInicio.atStartOfDay()
                : LocalDate.now().withDayOfMonth(1).atStartOfDay();

        LocalDateTime hasta = fechaFin != null
                ? fechaFin.plusDays(1).atStartOfDay()
                : LocalDateTime.now();

        return new RangoFechas(desde, hasta);
    }

    private RangoFechas obtenerRangoAnterior(RangoFechas rangoActual) {
        long duracionDias = ChronoUnit.DAYS.between(rangoActual.desde(), rangoActual.hasta());
        LocalDateTime desdeAnterior = rangoActual.desde().minusDays(duracionDias);

        return new RangoFechas(desdeAnterior, rangoActual.desde());
    }

    private List<Pedido> filtrarPedidosPorRango(
            List<Pedido> pedidos,
            LocalDateTime desde,
            LocalDateTime hasta) {

        return pedidos.stream()
                .filter(pedido -> estaDentroDelRango(pedido, desde, hasta))
                .toList();
    }

    private boolean estaDentroDelRango(Pedido pedido, LocalDateTime desde, LocalDateTime hasta) {
        return pedido.getFecha() != null
                && !pedido.getFecha().isBefore(desde)
                && pedido.getFecha().isBefore(hasta);
    }

    private double calcularTotalPedidos(List<Pedido> pedidos) {
        return pedidos.stream()
                .mapToDouble(pedido -> pedido.getTotal() != null ? pedido.getTotal() : 0.0)
                .sum();
    }

    private List<Map<String, Object>> obtenerTopProductosMasVendidos(List<Pedido> pedidosPeriodo) {
        Map<Long, Long> conteoProductos = new HashMap<>();
        Map<Long, String> nombresProductos = new HashMap<>();

        for (Pedido pedido : pedidosPeriodo) {
            contarProductosDelPedido(pedido, conteoProductos, nombresProductos);
        }

        return construirTopProductos(conteoProductos, nombresProductos);
    }

    private void contarProductosDelPedido(
            Pedido pedido,
            Map<Long, Long> conteoProductos,
            Map<Long, String> nombresProductos) {

        if (pedido.getItems() == null) {
            return;
        }

        for (PedidoItem item : pedido.getItems()) {
            registrarProductoVendido(item, conteoProductos, nombresProductos);
        }
    }

    private void registrarProductoVendido(
            PedidoItem item,
            Map<Long, Long> conteoProductos,
            Map<Long, String> nombresProductos) {

        if (item.getProducto() == null) {
            return;
        }

        Long productoId = item.getProducto().getId();
        Long cantidad = item.getCantidad() != null ? item.getCantidad().longValue() : 1L;

        conteoProductos.merge(productoId, cantidad, Long::sum);
        nombresProductos.put(productoId, item.getProducto().getNombre());
    }

    private List<Map<String, Object>> construirTopProductos(
            Map<Long, Long> conteoProductos,
            Map<Long, String> nombresProductos) {

        return conteoProductos.entrySet().stream()
                .sorted(Map.Entry.<Long, Long>comparingByValue().reversed())
                .limit(5)
                .map(entry -> construirProductoVendido(entry, nombresProductos))
                .toList();
    }

    private Map<String, Object> construirProductoVendido(
            Map.Entry<Long, Long> entry,
            Map<Long, String> nombresProductos) {

        Map<String, Object> producto = new LinkedHashMap<>();
        producto.put("productoId", entry.getKey());
        producto.put("nombre", nombresProductos.get(entry.getKey()));
        producto.put("cantidadVendida", entry.getValue());

        return producto;
    }

    private Map<String, Object> construirRespuesta(
            double totalPeriodo,
            double totalAnterior,
            int cantidadPedidos,
            List<Map<String, Object>> topProductos,
            RangoFechas rangoActual) {

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("totalPeriodoActual", totalPeriodo);
        respuesta.put("totalPeriodoAnterior", totalAnterior);
        respuesta.put("cantidadPedidos", cantidadPedidos);
        respuesta.put("topProductosMasVendidos", topProductos);
        respuesta.put("desde", rangoActual.desde().toString());
        respuesta.put("hasta", rangoActual.hasta().toString());

        return respuesta;
    }

    private record RangoFechas(LocalDateTime desde, LocalDateTime hasta) {
    }
}