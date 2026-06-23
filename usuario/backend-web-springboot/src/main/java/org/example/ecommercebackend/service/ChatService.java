package org.example.ecommercebackend.service;

import org.example.ecommercebackend.dto.ChatMensajeRequest;
import org.example.ecommercebackend.model.Producto;
import org.example.ecommercebackend.repository.ProductoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private static final Logger log = Logger.getLogger(ChatService.class.getName());

    private static final int MAX_PRODUCTOS_PROMPT = 30;
    private static final int MAX_HISTORIAL_TURNOS = 10;
    private static final int MAX_TOKENS = 800;
    private static final double TEMPERATURE = 0.4;

    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String GROQ_MODEL = "llama-3.3-70b-versatile";

    private static final String ROLE = "role";
    private static final String CONTENT = "content";
    private static final String SYSTEM = "system";
    private static final String USER = "user";
    private static final String CHOICES = "choices";
    private static final String MESSAGE = "message";

    @Value("${openai.api.key}")
    private String groqApiKey;

    private final ProductoRepository productoRepository;
    private final RestTemplate restTemplate = new RestTemplate();

    public ChatService(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    public String responder(String mensajeUsuario,
                            List<ChatMensajeRequest.MensajeHistorial> historial) {

        List<Producto> catalogo = obtenerCatalogoDisponible();

        log.log(Level.INFO, "=== ChatService: productos cargados: {0}", catalogo.size());
        log.log(Level.INFO, "=== ChatService: API key primeros 8 chars: {0}", obtenerResumenApiKey());

        if (groqApiKey == null || groqApiKey.isBlank()) {
            return responderSinApiKey(mensajeUsuario, catalogo);
        }

        String catalogoTexto = construirCatalogoTexto(catalogo);
        String systemPrompt = construirSystemPrompt(catalogoTexto);

        List<Map<String, String>> messages = construirMensajes(systemPrompt, historial, mensajeUsuario);
        Map<String, Object> body = construirBody(messages);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(groqApiKey);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        return llamarGroq(entity);
    }

    private List<Producto> obtenerCatalogoDisponible() {
        return productoRepository.findByDisponibleTrue()
                .stream()
                .filter(producto -> producto.getStock() != null && producto.getStock() > 0)
                .limit(MAX_PRODUCTOS_PROMPT)
                .toList();
    }

    private String obtenerResumenApiKey() {
        if (groqApiKey == null || groqApiKey.length() <= 8) {
            return "NULL O CORTA";
        }

        return groqApiKey.substring(0, 8) + "...";
    }

    private String responderSinApiKey(String mensajeUsuario, List<Producto> catalogo) {
        String filtro = mensajeUsuario == null ? "" : mensajeUsuario.toLowerCase(Locale.ROOT);

        List<Producto> candidatos = catalogo.stream()
                .filter(producto ->
                        filtro.isBlank()
                                || contiene(producto.getNombre(), filtro)
                                || contiene(producto.getMarca(), filtro)
                                || contiene(producto.getCategoria(), filtro)
                                || contiene(producto.getDescripcion(), filtro))
                .limit(5)
                .toList();

        if (candidatos.isEmpty()) {
            candidatos = catalogo.stream().limit(5).toList();
        }

        if (candidatos.isEmpty()) {
            return "En este momento no encontre productos disponibles en el catalogo.";
        }

        String recomendaciones = candidatos.stream()
                .map(producto -> String.format(
                        "- %s %s: S/. %.2f, stock %d.",
                        producto.getMarca(),
                        producto.getNombre(),
                        producto.getPrecio(),
                        producto.getStock()))
                .collect(Collectors.joining("\n"));

        return """
                Puedo ayudarte con estas opciones del catalogo TechNova:
                %s

                Para una recomendacion mas precisa dime tu presupuesto y para que lo necesitas.
                """.formatted(recomendaciones);
    }

    private boolean contiene(String valor, String filtro) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(filtro);
    }

    private String construirCatalogoTexto(List<Producto> catalogo) {
        if (catalogo.isEmpty()) {
            return "(No hay productos disponibles en este momento)";
        }

        return catalogo.stream()
                .map(this::formatearProducto)
                .collect(Collectors.joining("\n"));
    }

    private String formatearProducto(Producto producto) {
        return String.format(
                "- ID:%d | %s | %s | %s | S/.%.2f | Stock:%d | %s",
                producto.getId(),
                producto.getNombre(),
                producto.getMarca(),
                producto.getCategoria(),
                producto.getPrecio(),
                producto.getStock(),
                producto.getDescripcion() != null ? producto.getDescripcion() : ""
        );
    }

    private String construirSystemPrompt(String catalogoTexto) {
        return """
                Eres TechNova AI, un asistente de recomendaciones tecnológicas para la tienda TechNova.
                Tu única función es ayudar a los clientes a encontrar productos tecnológicos adecuados.

                REGLAS OBLIGATORIAS:
                1. SOLO puedes recomendar productos que aparezcan en el CATÁLOGO ACTUAL que se te proporciona.
                2. NUNCA inventes productos, marcas, precios ni especificaciones.
                3. NUNCA recomiendes productos con stock 0 o sin stock.
                4. Antes de recomendar, SIEMPRE pregunta: presupuesto máximo y tipo de uso si no los tienes.
                5. NUNCA recomiendes productos cuyo precio supere el presupuesto indicado.
                6. Si el presupuesto es insuficiente, indícalo con amabilidad y sugiere la mejor alternativa.
                7. Si el usuario pide una configuración completa, valida compatibilidad entre componentes.
                8. Responde siempre en español, con lenguaje simple y amigable.
                9. Si la pregunta no es sobre tecnología, responde: 'Solo puedo ayudarte con productos tecnológicos en TechNova.'
                10. Si el mensaje es ambiguo, pide más contexto antes de responder.
                11. Explica brevemente POR QUÉ recomiendas cada producto.
                12. Usa viñetas o numerado para listar recomendaciones.

                CATÁLOGO ACTUAL (solo estos productos existen y tienen stock):
                """ + catalogoTexto;
    }

    private List<Map<String, String>> construirMensajes(
            String systemPrompt,
            List<ChatMensajeRequest.MensajeHistorial> historial,
            String mensajeUsuario) {

        List<Map<String, String>> messages = new ArrayList<>();

        messages.add(crearMensaje(SYSTEM, systemPrompt));
        agregarHistorial(messages, historial);
        messages.add(crearMensaje(USER, mensajeUsuario));

        return messages;
    }

    private void agregarHistorial(
            List<Map<String, String>> messages,
            List<ChatMensajeRequest.MensajeHistorial> historial) {

        if (historial == null) {
            return;
        }

        int inicio = Math.max(0, historial.size() - MAX_HISTORIAL_TURNOS);

        for (int i = inicio; i < historial.size(); i++) {
            ChatMensajeRequest.MensajeHistorial mensajeHistorial = historial.get(i);
            messages.add(crearMensaje(mensajeHistorial.getRol(), mensajeHistorial.getTexto()));
        }
    }

    private Map<String, String> crearMensaje(String role, String content) {
        Map<String, String> mensaje = new LinkedHashMap<>();
        mensaje.put(ROLE, role);
        mensaje.put(CONTENT, content);

        return mensaje;
    }

    private Map<String, Object> construirBody(List<Map<String, String>> messages) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", GROQ_MODEL);
        body.put("messages", messages);
        body.put("max_tokens", MAX_TOKENS);
        body.put("temperature", TEMPERATURE);

        return body;
    }

    private String llamarGroq(HttpEntity<Map<String, Object>> entity) {
        try {
            log.log(Level.INFO, "=== ChatService: llamando a Groq ({0})...", GROQ_MODEL);

            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    GROQ_URL,
                    HttpMethod.POST,
                    entity,
                    new ParameterizedTypeReference<>() {
                    }
            );

            log.log(Level.INFO, "=== ChatService: Groq respondió con status: {0}", response.getStatusCode());

            return extraerContenidoRespuesta(response.getBody());

        } catch (HttpStatusCodeException exception) {
            log.log(
                    Level.SEVERE,
                    "=== Groq HTTP ERROR: {0} | {1}",
                    new Object[]{exception.getStatusCode(), exception.getResponseBodyAsString()}
            );

            throw new ChatServiceException(
                    "Groq HTTP: " + exception.getStatusCode() + " - " + exception.getResponseBodyAsString(),
                    exception
            );

        } catch (RestClientException exception) {
            log.log(Level.SEVERE, "=== Error de conexión con Groq: {0}", exception.getMessage());

            throw new ChatServiceException("Error de conexión con Groq: " + exception.getMessage(), exception);

        } catch (ClassCastException | IndexOutOfBoundsException | NullPointerException exception) {
            log.log(Level.SEVERE, "=== Error procesando respuesta de Groq: {0}", exception.getMessage());

            throw new ChatServiceException("Error procesando respuesta de Groq", exception);
        }
    }

    private String extraerContenidoRespuesta(Map<String, Object> responseBody) {
        if (responseBody == null) {
            throw new ChatServiceException("Respuesta vacía de Groq");
        }

        Object choicesObject = responseBody.get(CHOICES);

        if (!(choicesObject instanceof List<?> choices) || choices.isEmpty()) {
            throw new ChatServiceException("La respuesta de Groq no contiene opciones válidas");
        }

        Object firstChoice = choices.get(0);

        if (!(firstChoice instanceof Map<?, ?> choiceMap)) {
            throw new ChatServiceException("La primera opción de Groq tiene formato inválido");
        }

        Object messageObject = choiceMap.get(MESSAGE);

        if (!(messageObject instanceof Map<?, ?> messageMap)) {
            throw new ChatServiceException("El mensaje de Groq tiene formato inválido");
        }

        Object contentObject = messageMap.get(CONTENT);

        if (!(contentObject instanceof String content)) {
            throw new ChatServiceException("El contenido de Groq tiene formato inválido");
        }

        return content;
    }

    private static class ChatServiceException extends RuntimeException {

        ChatServiceException(String message) {
            super(message);
        }

        ChatServiceException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
