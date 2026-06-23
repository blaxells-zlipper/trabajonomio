package org.example.ecommercebackend.controller;

import org.example.ecommercebackend.model.Direccion;
import org.example.ecommercebackend.model.PasswordResetToken;
import org.example.ecommercebackend.model.Pedido;
import org.example.ecommercebackend.model.Usuario;
import org.example.ecommercebackend.repository.DireccionRepository;
import org.example.ecommercebackend.repository.PasswordResetTokenRepository;
import org.example.ecommercebackend.repository.PedidoRepository;
import org.example.ecommercebackend.repository.UsuarioRepository;
import org.example.ecommercebackend.security.JwtUtil;
import org.example.ecommercebackend.service.EmailService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/usuarios")
@CrossOrigin(origins = "*")
public class UsuarioController {

    private static final String ERROR = "error";
    private static final String MENSAJE = "mensaje";
    private static final String NOMBRE = "nombre";
    private static final String APELLIDOS = "apellidos";
    private static final String CORREO = "correo";
    private static final String TELEFONO = "telefono";
    private static final String FECHA_NACIMIENTO = "fechaNacimiento";
    private static final String FOTO_PERFIL = "fotoPerfil";
    private static final String ADMIN = "ADMIN";
    private static final String CLIENTE = "CLIENTE";
    private static final String ACTIVO = "activo";

    private final UsuarioRepository repository;
    private final JwtUtil jwtUtil;
    private final DireccionRepository direccionRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final EmailService emailService;
    private final PedidoRepository pedidoRepository;

    public UsuarioController(UsuarioRepository repository,
                             JwtUtil jwtUtil,
                             DireccionRepository direccionRepository,
                             PasswordResetTokenRepository tokenRepository,
                             EmailService emailService,
                             PedidoRepository pedidoRepository) {
        this.repository = repository;
        this.jwtUtil = jwtUtil;
        this.direccionRepository = direccionRepository;
        this.tokenRepository = tokenRepository;
        this.emailService = emailService;
        this.pedidoRepository = pedidoRepository;
    }

    @PostMapping("/registro")
    public ResponseEntity<?> registrar(@RequestBody Usuario usuario) {
        if (repository.findByCorreo(usuario.getCorreo()) != null) {
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(Map.of(ERROR, "El correo ya está registrado"));
        }

        usuario.setRol(CLIENTE);
        usuario.setActivo(true);

        Usuario guardado = repository.save(usuario);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of(
                        MENSAJE, "Usuario registrado correctamente",
                        "id", guardado.getId(),
                        NOMBRE, guardado.getNombre()
                ));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String correo = body.get(CORREO);
        String password = body.get("password");

        Usuario encontrado = repository.findByCorreo(correo);

        if (encontrado == null || !encontrado.getPassword().equals(password)) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(ERROR, "Credenciales incorrectas"));
        }

        if (encontrado.getActivo() != null && !encontrado.getActivo()) {
            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(Map.of(ERROR, "Tu cuenta ha sido desactivada. Contacta al administrador."));
        }

        String token = jwtUtil.generarToken(encontrado.getCorreo());

        return ResponseEntity.ok(Map.of(
                "token", token,
                NOMBRE, encontrado.getNombre(),
                "rol", encontrado.getRol(),
                "id", encontrado.getId(),
                FOTO_PERFIL, encontrado.getFotoPerfil() != null ? encontrado.getFotoPerfil() : ""
        ));
    }

    @GetMapping("/{id}/perfil")
    public ResponseEntity<?> getPerfil(@PathVariable Long id) {
        Optional<Usuario> opt = repository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(crearMapaPerfil(opt.get()));
    }

    @PutMapping("/{id}/perfil")
    public ResponseEntity<?> updatePerfil(@PathVariable Long id,
                                          @RequestBody Map<String, String> body) {
        Optional<Usuario> opt = repository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Usuario usuario = opt.get();
        actualizarDatosPerfil(usuario, body);

        repository.save(usuario);
        return ResponseEntity.ok(Map.of(MENSAJE, "Perfil actualizado correctamente"));
    }

    @PatchMapping("/{id}/cambiar-password")
    public ResponseEntity<?> cambiarPassword(@PathVariable Long id,
                                             @RequestBody Map<String, String> body) {
        Optional<Usuario> opt = repository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Usuario usuario = opt.get();
        String actual = body.get("passwordActual");
        String nueva = body.get("passwordNueva");

        if (!actual.equals(usuario.getPassword())) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(ERROR, "La contraseña actual es incorrecta"));
        }

        usuario.setPassword(nueva);
        repository.save(usuario);

        return ResponseEntity.ok(Map.of(MENSAJE, "Contraseña actualizada correctamente"));
    }

    @GetMapping("/{id}/direcciones")
    public List<Direccion> getDirecciones(@PathVariable Long id) {
        return direccionRepository.findByUsuarioId(id);
    }

    @PostMapping("/{id}/direcciones")
    public ResponseEntity<?> addDireccion(@PathVariable Long id,
                                          @RequestBody Direccion dir) {
        dir.setUsuarioId(id);

        List<Direccion> existentes = direccionRepository.findByUsuarioId(id);
        if (existentes.isEmpty()) {
            dir.setPrincipal(true);
        }

        direccionRepository.save(dir);
        return ResponseEntity.ok(Map.of(MENSAJE, "Dirección agregada"));
    }

    @PutMapping("/{id}/direcciones/{dirId}")
    public ResponseEntity<?> updateDireccion(@PathVariable Long id,
                                             @PathVariable Long dirId,
                                             @RequestBody Direccion body) {
        Optional<Direccion> opt = direccionRepository.findById(dirId);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Direccion direccion = opt.get();
        direccion.setAlias(body.getAlias());
        direccion.setDireccion(body.getDireccion());
        direccion.setDistrito(body.getDistrito());
        direccion.setProvincia(body.getProvincia());
        direccion.setDepartamento(body.getDepartamento());
        direccion.setCodigoPostal(body.getCodigoPostal());
        direccion.setReferencia(body.getReferencia());
        direccion.setPrincipal(body.isPrincipal());

        direccionRepository.save(direccion);

        return ResponseEntity.ok(Map.of(MENSAJE, "Dirección actualizada"));
    }

    @DeleteMapping("/{id}/direcciones/{dirId}")
    public ResponseEntity<?> deleteDireccion(@PathVariable Long id,
                                             @PathVariable Long dirId) {
        direccionRepository.deleteById(dirId);
        return ResponseEntity.ok(Map.of(MENSAJE, "Dirección eliminada"));
    }

    @PatchMapping("/{id}/direcciones/{dirId}/principal")
    public ResponseEntity<?> marcarPrincipal(@PathVariable Long id,
                                             @PathVariable Long dirId) {
        List<Direccion> todas = direccionRepository.findByUsuarioId(id);

        todas.forEach(direccion -> {
            direccion.setPrincipal(direccion.getId().equals(dirId));
            direccionRepository.save(direccion);
        });

        return ResponseEntity.ok(Map.of(MENSAJE, "Dirección principal actualizada"));
    }

    @PostMapping("/recuperar-password")
    public ResponseEntity<?> solicitarRecuperacion(@RequestBody Map<String, String> body) {
        String correo = body.get(CORREO);

        if (correo == null || correo.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "El correo es obligatorio."));
        }

        Usuario usuario = repository.findByCorreo(correo.trim().toLowerCase());

        if (usuario == null) {
            return ResponseEntity.ok(
                    Map.of(MENSAJE, "Si el correo está registrado, recibirás un enlace en breve."));
        }

        tokenRepository.deleteByCorreo(correo);

        String token = UUID.randomUUID().toString();
        LocalDateTime expiracion = LocalDateTime.now().plusMinutes(30);
        tokenRepository.save(new PasswordResetToken(token, correo, expiracion));

        emailService.enviarEnlaceRecuperacion(correo, token);

        return ResponseEntity.ok(
                Map.of(MENSAJE, "Si el correo está registrado, recibirás un enlace en breve."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> body) {
        String token = body.get("token");
        String nuevaPassword = body.get("nuevaPassword");

        if (token == null || nuevaPassword == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "Token y nueva contraseña son obligatorios."));
        }

        ResponseEntity<?> errorPassword = validarNuevaPassword(nuevaPassword);
        if (errorPassword != null) {
            return errorPassword;
        }

        Optional<PasswordResetToken> optToken = tokenRepository.findByToken(token);

        if (optToken.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(ERROR, "El enlace no es válido o ya fue utilizado."));
        }

        PasswordResetToken resetToken = optToken.get();

        ResponseEntity<?> errorToken = validarTokenReset(resetToken);
        if (errorToken != null) {
            return errorToken;
        }

        Usuario usuario = repository.findByCorreo(resetToken.getCorreo());
        if (usuario == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(ERROR, "No se encontró el usuario asociado."));
        }

        usuario.setPassword(nuevaPassword);
        repository.save(usuario);

        resetToken.setUsado(true);
        tokenRepository.save(resetToken);

        return ResponseEntity.ok(Map.of(MENSAJE, "Contraseña actualizada correctamente."));
    }

    @GetMapping("/admin")
    public ResponseEntity<?> listarUsuarios(@RequestParam(required = false) String q) {
        List<Usuario> usuarios = buscarUsuarios(q);

        List<Map<String, Object>> resultado = usuarios.stream()
                .filter(this::noEsAdministrador)
                .map(this::crearMapaUsuarioAdmin)
                .toList();

        return ResponseEntity.ok(resultado);
    }

    @PatchMapping("/admin/{id}/toggle-activo")
    public ResponseEntity<?> toggleActivo(@PathVariable Long id) {
        Optional<Usuario> opt = repository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Usuario usuario = opt.get();

        if (ADMIN.equals(usuario.getRol())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(ERROR, "No se puede desactivar una cuenta de administrador."));
        }

        boolean nuevoEstado = !(usuario.getActivo() != null && usuario.getActivo());
        usuario.setActivo(nuevoEstado);
        repository.save(usuario);

        return ResponseEntity.ok(Map.of(
                MENSAJE, nuevoEstado ? "Cuenta activada correctamente." : "Cuenta desactivada correctamente.",
                ACTIVO, nuevoEstado
        ));
    }

    @GetMapping("/admin/{id}/historial")
    public ResponseEntity<?> historialCompras(@PathVariable Long id) {
        Optional<Usuario> opt = repository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        List<Pedido> pedidos = pedidoRepository.findPedidosCompletosByUsuarioId(id);
        return ResponseEntity.ok(pedidos);
    }

    private Map<String, Object> crearMapaPerfil(Usuario usuario) {
        return Map.of(
                NOMBRE, valorSeguro(usuario.getNombre()),
                APELLIDOS, valorSeguro(usuario.getApellidos()),
                CORREO, valorSeguro(usuario.getCorreo()),
                TELEFONO, valorSeguro(usuario.getTelefono()),
                "dni", valorSeguro(usuario.getDni()),
                FECHA_NACIMIENTO, valorSeguro(usuario.getFechaNacimiento()),
                FOTO_PERFIL, valorSeguro(usuario.getFotoPerfil())
        );
    }

    private void actualizarDatosPerfil(Usuario usuario, Map<String, String> body) {
        if (body.containsKey(NOMBRE)) {
            usuario.setNombre(body.get(NOMBRE));
        }

        if (body.containsKey(APELLIDOS)) {
            usuario.setApellidos(body.get(APELLIDOS));
        }

        if (body.containsKey(CORREO)) {
            usuario.setCorreo(body.get(CORREO));
        }

        if (body.containsKey(TELEFONO)) {
            usuario.setTelefono(body.get(TELEFONO));
        }

        if (body.containsKey("dni")) {
            usuario.setDni(body.get("dni"));
        }

        if (body.containsKey(FECHA_NACIMIENTO)) {
            usuario.setFechaNacimiento(body.get(FECHA_NACIMIENTO));
        }

        if (body.containsKey(FOTO_PERFIL)) {
            usuario.setFotoPerfil(body.get(FOTO_PERFIL));
        }
    }

    private ResponseEntity<?> validarNuevaPassword(String nuevaPassword) {
        if (nuevaPassword.length() < 8) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "La contraseña debe tener al menos 8 caracteres."));
        }

        if (!nuevaPassword.matches(".*[A-Z].*")) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "La contraseña debe contener al menos una letra mayúscula."));
        }

        if (!nuevaPassword.matches(".*\\d.*")) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR, "La contraseña debe contener al menos un número."));
        }

        return null;
    }

    private ResponseEntity<?> validarTokenReset(PasswordResetToken resetToken) {
        if (resetToken.isUsado()) {
            return ResponseEntity.status(HttpStatus.GONE)
                    .body(Map.of(ERROR, "Este enlace ya fue utilizado."));
        }

        if (LocalDateTime.now().isAfter(resetToken.getExpiracion())) {
            return ResponseEntity.status(HttpStatus.GONE)
                    .body(Map.of(ERROR, "El enlace ha expirado. Solicita uno nuevo."));
        }

        return null;
    }

    private List<Usuario> buscarUsuarios(String query) {
        if (query != null && !query.isBlank()) {
            return repository.buscarPorNombreOCorreo(query.trim());
        }

        return repository.findAll();
    }

    private boolean noEsAdministrador(Usuario usuario) {
        return !ADMIN.equals(usuario.getRol());
    }

    private Map<String, Object> crearMapaUsuarioAdmin(Usuario usuario) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("id", usuario.getId());
        mapa.put(NOMBRE, valorSeguro(usuario.getNombre()));
        mapa.put(APELLIDOS, valorSeguro(usuario.getApellidos()));
        mapa.put(CORREO, valorSeguro(usuario.getCorreo()));
        mapa.put(TELEFONO, valorSeguro(usuario.getTelefono()));
        mapa.put("dni", valorSeguro(usuario.getDni()));
        mapa.put(FECHA_NACIMIENTO, valorSeguro(usuario.getFechaNacimiento()));
        mapa.put("rol", usuario.getRol() != null ? usuario.getRol() : CLIENTE);
        mapa.put(ACTIVO, usuario.getActivo() == null || usuario.getActivo());

        return mapa;
    }

    private String valorSeguro(String valor) {
        return valor != null ? valor : "";
    }
}