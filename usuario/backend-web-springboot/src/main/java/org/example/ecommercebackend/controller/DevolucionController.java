package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Devolucion;
import org.example.ecommercebackend.model.Pedido;
import org.example.ecommercebackend.repository.DevolucionRepository;
import org.example.ecommercebackend.repository.PedidoRepository;
import org.example.ecommercebackend.repository.UsuarioRepository;
import org.example.ecommercebackend.service.EmailService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/devoluciones")
@CrossOrigin(origins = "*")
public class DevolucionController {

    private static final String ERROR = "error";
    private static final String MENSAJE = "mensaje";
    private static final String USUARIO_ID = "usuarioId";
    private static final String PEDIDO_ID = "pedidoId";
    private static final String MOTIVO = "motivo";
    private static final String DESCRIPCION = "descripcion";
    private static final String ESTADO = "estado";
    private static final String NUMERO_ORDEN = "numeroOrden";
    private static final String TIPO_RESOLUCION = "tipoResolucion";
    private static final String COMENTARIO_ADMIN = "comentarioAdmin";
    private static final String FOTO_1 = "foto1";
    private static final String FOTO_2 = "foto2";
    private static final String FOTO_3 = "foto3";
    private static final String APROBADA = "APROBADA";
    private static final String RECHAZADA = "RECHAZADA";

    private static final List<String> MOTIVOS_VALIDOS = List.of(
            "PRODUCTO_DEFECTUOSO",
            "PRODUCTO_INCORRECTO",
            "PRODUCTO_DANADO_ENVIO",
            "NO_CUMPLE_EXPECTATIVAS",
            "OTRO"
    );

    private final DevolucionRepository devolucionRepository;
    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;

    public DevolucionController(DevolucionRepository devolucionRepository,
                                PedidoRepository pedidoRepository,
                                UsuarioRepository usuarioRepository,
                                EmailService emailService) {
        this.devolucionRepository = devolucionRepository;
        this.pedidoRepository = pedidoRepository;
        this.usuarioRepository = usuarioRepository;
        this.emailService = emailService;
    }

    @PostMapping
    public ResponseEntity<?> solicitarDevolucion(@RequestBody Map<String, Object> body) {

        Long usuarioId;
        Long pedidoId;
        String motivo;

        try {
            usuarioId = Long.valueOf(body.get(USUARIO_ID).toString());
            pedidoId = Long.valueOf(body.get(PEDIDO_ID).toString());
            motivo = body.get(MOTIVO).toString().toUpperCase();
        } catch (RuntimeException ignored) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Faltan campos obligatorios: usuarioId, pedidoId, motivo"));
        }

        if (!MOTIVOS_VALIDOS.contains(motivo)) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Motivo inválido", "motivosValidos", MOTIVOS_VALIDOS));
        }

        Optional<Pedido> pedidoOpt = pedidoRepository.findById(pedidoId);
        if (pedidoOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Pedido pedido = pedidoOpt.get();

        if (!pedido.getUsuarioId().equals(usuarioId)) {
            return ResponseEntity.status(403)
                    .body(Map.of(ERROR, "Este pedido no pertenece al usuario indicado"));
        }

        if (!"ENTREGADO".equalsIgnoreCase(pedido.getEstado())) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Solo se pueden devolver pedidos con estado ENTREGADO"));
        }

        if (pedido.getFechaEntrega() != null) {
            long dias = ChronoUnit.DAYS.between(pedido.getFechaEntrega(), LocalDateTime.now());
            if (dias > 7) {
                return ResponseEntity.badRequest()
                        .body(Map.of(ERROR, "El plazo de 7 días para solicitar devolución ha vencido"));
            }
        }

        if (devolucionRepository.findByPedidoId(pedidoId).isPresent()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Ya existe una solicitud de devolución para este pedido"));
        }

        Devolucion devolucion = new Devolucion();
        devolucion.setPedidoId(pedidoId);
        devolucion.setUsuarioId(usuarioId);
        devolucion.setNumeroOrden(pedido.getNumeroOrden());
        devolucion.setMotivo(motivo);
        devolucion.setDescripcion(body.get(DESCRIPCION) != null
                ? body.get(DESCRIPCION).toString()
                : null);
        devolucion.setEstado("PENDIENTE");
        devolucion.setFechaSolicitud(LocalDateTime.now());
        devolucion.setDatosBancariosEnviados(false);

        if (body.get(FOTO_1) != null) {
            devolucion.setFoto1(body.get(FOTO_1).toString());
        }

        if (body.get(FOTO_2) != null) {
            devolucion.setFoto2(body.get(FOTO_2).toString());
        }

        if (body.get(FOTO_3) != null) {
            devolucion.setFoto3(body.get(FOTO_3).toString());
        }

        Devolucion guardada = devolucionRepository.save(devolucion);

        usuarioRepository.findById(usuarioId).ifPresent(usuario ->
                emailService.enviarConfirmacionDevolucion(usuario.getCorreo(), pedido.getNumeroOrden())
        );

        return ResponseEntity.ok(Map.of(
                MENSAJE, "Tu solicitud de devolución ha sido recibida y será procesada por un administrador. Te notificaremos por correo con el resultado.",
                "devolucionId", guardada.getId(),
                ESTADO, guardada.getEstado(),
                NUMERO_ORDEN, guardada.getNumeroOrden()
        ));
    }

    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<?> misDevoluciones(@PathVariable Long usuarioId) {
        List<Devolucion> devoluciones =
                devolucionRepository.findByUsuarioIdOrderByFechaSolicitudDesc(usuarioId);

        List<Map<String, Object>> resultado = devoluciones.stream()
                .map(this::crearMapaDevolucionUsuario)
                .toList();

        return ResponseEntity.ok(resultado);
    }

    @PatchMapping("/{id}/datos-bancarios")
    public ResponseEntity<?> guardarDatosBancarios(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {

        Optional<Devolucion> opt = devolucionRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Devolucion devolucion = opt.get();

        if (!APROBADA.equalsIgnoreCase(devolucion.getEstado())) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Solo puedes enviar datos bancarios cuando la devolución está aprobada"));
        }

        if (Boolean.TRUE.equals(devolucion.getDatosBancariosEnviados())) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Los datos bancarios ya fueron enviados anteriormente"));
        }

        String banco = body.get("banco");
        String tipoCuenta = body.get("tipoCuenta");
        String numeroCci = body.get("numeroCci");

        if (banco == null || tipoCuenta == null || numeroCci == null
                || banco.isBlank() || tipoCuenta.isBlank() || numeroCci.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Banco, tipo de cuenta y número CCI son obligatorios"));
        }

        if (numeroCci.replaceAll("\\s", "").length() != 20) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "El número CCI debe tener exactamente 20 dígitos"));
        }

        devolucion.setBanco(banco);
        devolucion.setTipoCuenta(tipoCuenta);
        devolucion.setNumeroCci(numeroCci.replaceAll("\\s", ""));
        devolucion.setDatosBancariosEnviados(true);
        devolucionRepository.save(devolucion);

        pedidoRepository.findById(devolucion.getPedidoId()).ifPresent(pedido ->
                usuarioRepository.findById(devolucion.getUsuarioId()).ifPresent(usuario ->
                        emailService.enviarResolucionDevolucion(
                                usuario.getCorreo(),
                                devolucion.getNumeroOrden(),
                                "DATOS_BANCARIOS_RECIBIDOS",
                                "Hemos recibido tus datos bancarios. Procesaremos la transferencia en los próximos días hábiles."
                        )
                )
        );

        return ResponseEntity.ok(Map.of(
                MENSAJE, "Datos bancarios recibidos correctamente. Procesaremos tu reembolso en los próximos días hábiles."
        ));
    }

    @GetMapping("/admin/todas")
    public ResponseEntity<?> listarTodas(@RequestParam(required = false) String estado) {
        List<Devolucion> lista = (estado != null && !estado.isBlank())
                ? devolucionRepository.findByEstadoOrderByFechaSolicitudAsc(estado.toUpperCase())
                : devolucionRepository.findAll();

        List<Map<String, Object>> resultado = lista.stream()
                .map(this::crearMapaDevolucionAdmin)
                .toList();

        return ResponseEntity.ok(resultado);
    }

    @PatchMapping("/admin/{id}/resolver")
    public ResponseEntity<?> resolverDevolucion(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {

        Optional<Devolucion> opt = devolucionRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        String nuevoEstado = body.get(ESTADO);
        if (nuevoEstado == null ||
                (!nuevoEstado.equalsIgnoreCase(APROBADA) &&
                        !nuevoEstado.equalsIgnoreCase(RECHAZADA))) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "El campo 'estado' debe ser APROBADA o RECHAZADA"));
        }

        Devolucion devolucion = opt.get();

        if (APROBADA.equalsIgnoreCase(devolucion.getEstado()) ||
                RECHAZADA.equalsIgnoreCase(devolucion.getEstado())) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Esta solicitud ya fue resuelta anteriormente"));
        }

        devolucion.setEstado(nuevoEstado.toUpperCase());
        devolucion.setComentarioAdmin(body.get(COMENTARIO_ADMIN));
        devolucion.setFechaResolucion(LocalDateTime.now());

        if (body.containsKey(TIPO_RESOLUCION) && body.get(TIPO_RESOLUCION) != null) {
            devolucion.setTipoResolucion(body.get(TIPO_RESOLUCION).toUpperCase());
        }

        devolucionRepository.save(devolucion);

        usuarioRepository.findById(devolucion.getUsuarioId()).ifPresent(usuario ->
                emailService.enviarResolucionDevolucion(
                        usuario.getCorreo(),
                        devolucion.getNumeroOrden(),
                        nuevoEstado.toUpperCase(),
                        devolucion.getComentarioAdmin()
                )
        );

        return ResponseEntity.ok(Map.of(
                MENSAJE, "Solicitud de devolución resuelta correctamente",
                ESTADO, devolucion.getEstado()
        ));
    }

    private Map<String, Object> crearMapaDevolucionUsuario(Devolucion devolucion) {
        Map<String, Object> mapa = crearMapaBaseDevolucion(devolucion);

        pedidoRepository.findById(devolucion.getPedidoId()).ifPresent(pedido ->
                mapa.put("metodoPagoPedido", pedido.getMetodoPago())
        );

        return mapa;
    }

    private Map<String, Object> crearMapaDevolucionAdmin(Devolucion devolucion) {
        Map<String, Object> mapa = crearMapaBaseDevolucion(devolucion);

        mapa.put("banco", devolucion.getBanco());
        mapa.put("tipoCuenta", devolucion.getTipoCuenta());
        mapa.put("numeroCci", devolucion.getNumeroCci());
        mapa.put(FOTO_1, devolucion.getFoto1());
        mapa.put(FOTO_2, devolucion.getFoto2());
        mapa.put(FOTO_3, devolucion.getFoto3());

        agregarDatosUsuario(mapa, devolucion);
        agregarDatosPedido(mapa, devolucion);

        return mapa;
    }

    private Map<String, Object> crearMapaBaseDevolucion(Devolucion devolucion) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("id", devolucion.getId());
        mapa.put(PEDIDO_ID, devolucion.getPedidoId());
        mapa.put(USUARIO_ID, devolucion.getUsuarioId());
        mapa.put(NUMERO_ORDEN, devolucion.getNumeroOrden());
        mapa.put(MOTIVO, devolucion.getMotivo());
        mapa.put(DESCRIPCION, devolucion.getDescripcion());
        mapa.put(ESTADO, devolucion.getEstado());
        mapa.put(TIPO_RESOLUCION, devolucion.getTipoResolucion());
        mapa.put(COMENTARIO_ADMIN, devolucion.getComentarioAdmin());
        mapa.put("fechaSolicitud", devolucion.getFechaSolicitud());
        mapa.put("fechaResolucion", devolucion.getFechaResolucion());
        mapa.put("datosBancariosEnviados", devolucion.getDatosBancariosEnviados());

        return mapa;
    }

    private void agregarDatosUsuario(Map<String, Object> mapa, Devolucion devolucion) {
        usuarioRepository.findById(devolucion.getUsuarioId()).ifPresent(usuario -> {
            mapa.put("usuarioNombre", usuario.getNombre() + " " + usuario.getApellidos());
            mapa.put("usuarioCorreo", usuario.getCorreo());
            mapa.put("usuarioDni", usuario.getDni());
        });
    }

    private void agregarDatosPedido(Map<String, Object> mapa, Devolucion devolucion) {
        pedidoRepository.findById(devolucion.getPedidoId()).ifPresent(pedido -> {
            mapa.put("metodoPagoPedido", pedido.getMetodoPago());
            mapa.put("totalPedido", pedido.getTotal());
            mapa.put("fechaEntregaPedido", pedido.getFechaEntrega());

            if (pedido.getItems() != null) {
                List<Map<String, Object>> items = pedido.getItems().stream()
                        .map(this::crearMapaPedidoItem)
                        .toList();
                mapa.put("productos", items);
            }
        });
    }

    private Map<String, Object> crearMapaPedidoItem(org.example.ecommercebackend.model.PedidoItem item) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("nombreProducto", item.getProducto() != null ? item.getProducto().getNombre() : "—");
        mapa.put("imagenUrl", item.getProducto() != null ? item.getProducto().getImagenUrl() : null);
        mapa.put("cantidad", item.getCantidad());
        mapa.put("precioUnitario", item.getPrecioUnitario());

        return mapa;
    }
}