package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.*;
import org.example.ecommercebackend.repository.*;
import org.example.ecommercebackend.service.EmailService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/pedidos")
@CrossOrigin(origins = "*")
public class PedidoController {

    private static final String ERROR = "error";
    private static final String MENSAJE = "mensaje";
    private static final String CODIGO_CUPON = "codigoCupon";
    private static final String ESTADO = "estado";
    private static final String ENTREGADO = "ENTREGADO";

    private final PedidoRepository pedidoRepository;
    private final CarritoRepository carritoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;
    private final CuponRepository cuponRepository;

    public PedidoController(PedidoRepository pedidoRepository,
                            CarritoRepository carritoRepository,
                            UsuarioRepository usuarioRepository,
                            EmailService emailService,
                            CuponRepository cuponRepository) {
        this.pedidoRepository = pedidoRepository;
        this.carritoRepository = carritoRepository;
        this.usuarioRepository = usuarioRepository;
        this.emailService = emailService;
        this.cuponRepository = cuponRepository;
    }

    @GetMapping("/usuario/{usuarioId}")
    public List<Pedido> obtenerPorUsuario(@PathVariable Long usuarioId) {
        return pedidoRepository.findPedidosCompletosByUsuarioId(usuarioId);
    }

    @PostMapping("/checkout")
    public ResponseEntity<?> checkout(@RequestBody Map<String, Object> body) {
        Long usuarioId = Long.valueOf(body.get("usuarioId").toString());
        String direccion = body.get("direccionEnvio").toString();
        String metodoPago = body.get("metodoPago").toString();

        List<CarritoItem> carrito = carritoRepository.findByUsuarioId(usuarioId);
        if (carrito.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "El carrito está vacío"));
        }

        double totalBase = calcularTotalBase(carrito);

        String codigoCupon = obtenerCodigoCupon(body);
        ResultadoCupon resultadoCupon = aplicarCuponSiExiste(codigoCupon, totalBase);

        if (resultadoCupon.error() != null) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, resultadoCupon.error()));
        }

        Pedido pedido = crearPedido(
                usuarioId,
                direccion,
                metodoPago,
                resultadoCupon
        );

        Pedido pedidoGuardado = pedidoRepository.save(pedido);
        List<PedidoItem> items = crearItemsPedido(carrito, pedidoGuardado);

        pedidoGuardado.setItems(items);
        pedidoRepository.save(pedidoGuardado);
        carritoRepository.deleteByUsuarioId(usuarioId);

        return ResponseEntity.ok(crearRespuestaCheckout(
                pedidoGuardado,
                totalBase,
                resultadoCupon
        ));
    }

    @GetMapping("/admin/todos")
    public List<Pedido> listarTodos(@RequestParam(required = false) String estado) {
        if (estado != null && !estado.isBlank()) {
            return pedidoRepository.findByEstado(estado.toUpperCase());
        }

        return pedidoRepository.findAll();
    }

    @PatchMapping("/admin/{id}/estado")
    public ResponseEntity<?> actualizarEstado(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {

        Optional<Pedido> opt = pedidoRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        String nuevoEstado = body.get(ESTADO);
        if (nuevoEstado == null || nuevoEstado.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "El campo 'estado' es requerido"));
        }

        Pedido pedido = opt.get();
        pedido.setEstado(nuevoEstado.toUpperCase());

        if (ENTREGADO.equalsIgnoreCase(nuevoEstado) && pedido.getFechaEntrega() == null) {
            pedido.setFechaEntrega(LocalDateTime.now());
        }

        pedidoRepository.save(pedido);
        notificarCambioEstado(pedido, nuevoEstado);

        return ResponseEntity.ok(Map.of(
                MENSAJE, "Estado actualizado correctamente",
                ESTADO, pedido.getEstado()
        ));
    }

    private double calcularTotalBase(List<CarritoItem> carrito) {
        return carrito.stream()
                .mapToDouble(item -> item.getProducto().getPrecio() * item.getCantidad())
                .sum();
    }

    private String obtenerCodigoCupon(Map<String, Object> body) {
        if (!body.containsKey(CODIGO_CUPON) || body.get(CODIGO_CUPON) == null) {
            return null;
        }

        return body.get(CODIGO_CUPON).toString().toUpperCase().trim();
    }

    private ResultadoCupon aplicarCuponSiExiste(String codigoCupon, double totalBase) {
        if (codigoCupon == null || codigoCupon.isBlank()) {
            return new ResultadoCupon(totalBase, 0.0, null, null);
        }

        Optional<Cupon> cuponOpt = cuponRepository.findByCodigo(codigoCupon);
        if (cuponOpt.isEmpty()) {
            return new ResultadoCupon(totalBase, 0.0, null, "El cupón ingresado no existe");
        }

        Cupon cupon = cuponOpt.get();
        String error = validarCupon(cupon);

        if (error != null) {
            return new ResultadoCupon(totalBase, 0.0, null, error);
        }

        double descuentoAplicado = totalBase * cupon.getPorcentaje() / 100.0;
        double totalFinal = totalBase - descuentoAplicado;

        cupon.setVecesUsado(cupon.getVecesUsado() + 1);
        cuponRepository.save(cupon);

        return new ResultadoCupon(
                totalFinal,
                descuentoAplicado,
                cupon.getCodigo(),
                null
        );
    }

    private String validarCupon(Cupon cupon) {
        LocalDateTime ahora = LocalDateTime.now();

        if (!Boolean.TRUE.equals(cupon.getActivo())) {
            return "Este cupón no está disponible";
        }

        if (ahora.isAfter(cupon.getFechaExpiracion())) {
            return "Este cupón ha vencido";
        }

        if (ahora.isBefore(cupon.getFechaInicio())) {
            return "Este cupón aún no está vigente";
        }

        if (cupon.getLimiteUsos() != null && cupon.getVecesUsado() >= cupon.getLimiteUsos()) {
            return "Este cupón ya fue usado el máximo de veces permitido";
        }

        return null;
    }

    private Pedido crearPedido(Long usuarioId,
                               String direccion,
                               String metodoPago,
                               ResultadoCupon resultadoCupon) {
        Pedido pedido = new Pedido();
        pedido.setUsuarioId(usuarioId);
        pedido.setTotal(resultadoCupon.totalFinal());
        pedido.setEstado("PENDIENTE");
        pedido.setDireccionEnvio(direccion);
        pedido.setMetodoPago(metodoPago);
        pedido.setFecha(LocalDateTime.now());
        pedido.setNumeroOrden("TN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        if (resultadoCupon.codigoCuponUsado() != null) {
            pedido.setCuponAplicado(resultadoCupon.codigoCuponUsado());
            pedido.setDescuentoAplicado(resultadoCupon.descuentoAplicado());
        }

        return pedido;
    }

    private List<PedidoItem> crearItemsPedido(List<CarritoItem> carrito, Pedido pedidoGuardado) {
        return new ArrayList<>(carrito.stream()
                .map(carritoItem -> {
                    PedidoItem item = new PedidoItem();
                    item.setPedido(pedidoGuardado);
                    item.setProducto(carritoItem.getProducto());
                    item.setCantidad(carritoItem.getCantidad());
                    item.setPrecioUnitario(carritoItem.getProducto().getPrecio());
                    return item;
                })
                .toList());
    }

    private Map<String, Object> crearRespuestaCheckout(Pedido pedidoGuardado,
                                                       double totalBase,
                                                       ResultadoCupon resultadoCupon) {
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put(MENSAJE, "Pedido creado exitosamente");
        respuesta.put("numeroOrden", pedidoGuardado.getNumeroOrden());
        respuesta.put("totalBase", totalBase);
        respuesta.put("total", resultadoCupon.totalFinal());

        if (resultadoCupon.codigoCuponUsado() != null) {
            respuesta.put("cuponAplicado", resultadoCupon.codigoCuponUsado());
            respuesta.put("descuentoAplicado", resultadoCupon.descuentoAplicado());
        }

        return respuesta;
    }

    private void notificarCambioEstado(Pedido pedido, String nuevoEstado) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findById(pedido.getUsuarioId());

        usuarioOpt.ifPresent(usuario ->
                emailService.enviarCambioEstadoPedido(
                        usuario.getCorreo(),
                        pedido.getNumeroOrden(),
                        nuevoEstado.toUpperCase()
                )
        );
    }

    private record ResultadoCupon(
            double totalFinal,
            double descuentoAplicado,
            String codigoCuponUsado,
            String error
    ) {
    }
}