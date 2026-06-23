package org.example.ecommercebackend.service;

import org.example.ecommercebackend.model.*;
import org.example.ecommercebackend.repository.*;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RecomendacionService {

    private final PedidoRepository pedidoRepository;
    private final FavoritoRepository favoritoRepository;
    private final ProductoVisitaRepository visitaRepository;
    private final ResenaRepository resenaRepository;
    private final ProductoRepository productoRepository;
    private final ConfigRecomendacionRepository configRepository;

    public RecomendacionService(
            PedidoRepository pedidoRepository,
            FavoritoRepository favoritoRepository,
            ProductoVisitaRepository visitaRepository,
            ResenaRepository resenaRepository,
            ProductoRepository productoRepository,
            ConfigRecomendacionRepository configRepository) {
        this.pedidoRepository = pedidoRepository;
        this.favoritoRepository = favoritoRepository;
        this.visitaRepository = visitaRepository;
        this.resenaRepository = resenaRepository;
        this.productoRepository = productoRepository;
        this.configRepository = configRepository;
    }

    public List<Producto> recomendar(Long usuarioId) {
        ConfigRecomendacion cfg = obtenerConfig();
        int cantidad = Math.max(cfg.getCantidadResultados(), 5);

        Map<String, Double> scoreCategoria = new LinkedHashMap<>();

        if (usuarioId != null) {
            acumularDesdePedidos(usuarioId, scoreCategoria, cfg.getPesoPedidos());
            acumularDesdeFavoritos(usuarioId, scoreCategoria, cfg.getPesoFavoritos());
            acumularDesdeVisitas(usuarioId, scoreCategoria, cfg.getPesoVisitas());
            acumularDesdeResenas(usuarioId, scoreCategoria, cfg.getPesoResenas());
        }

        boolean usuarioNuevo = scoreCategoria.isEmpty();
        Set<Long> yaComprados = obtenerIdsComprados(usuarioId);

        List<Producto> candidatos;

        if (usuarioNuevo) {
            candidatos = productosMasPopulares(yaComprados, cantidad * 2);
        } else {
            List<String> topCategorias = scoreCategoria.entrySet().stream()
                    .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                    .map(Map.Entry::getKey)
                    .toList();

            candidatos = productosPorCategorias(topCategorias, yaComprados, cantidad * 2);

            if (candidatos.size() < cantidad) {
                Set<Long> yaEnCandidatos = candidatos.stream()
                        .map(Producto::getId)
                        .collect(java.util.stream.Collectors.toSet());

                yaEnCandidatos.addAll(yaComprados);

                List<Producto> relleno = productosMasPopulares(
                        yaEnCandidatos,
                        cantidad - candidatos.size()
                );

                candidatos.addAll(relleno);
            }
        }

        List<Producto> resultado = new ArrayList<>();

        if (Boolean.TRUE.equals(cfg.getForzarDestacados())) {
            List<Producto> destacados = productoRepository.findByDisponibleTrue().stream()
                    .filter(producto -> Boolean.TRUE.equals(producto.getDestacado()))
                    .filter(producto -> !yaComprados.contains(producto.getId()))
                    .limit(3)
                    .toList();

            resultado.addAll(destacados);
        }

        if (Boolean.TRUE.equals(cfg.getForzarPromociones())) {
            Set<Long> yaEnResultado = resultado.stream()
                    .map(Producto::getId)
                    .collect(java.util.stream.Collectors.toSet());

            List<Producto> promociones = productoRepository.findByDisponibleTrue().stream()
                    .filter(producto -> producto.getDescuento() != null && producto.getDescuento() > 0)
                    .filter(producto -> !yaComprados.contains(producto.getId()))
                    .filter(producto -> !yaEnResultado.contains(producto.getId()))
                    .limit(3)
                    .toList();

            resultado.addAll(promociones);
        }

        Set<Long> idsResultado = resultado.stream()
                .map(Producto::getId)
                .collect(java.util.stream.Collectors.toSet());

        candidatos.stream()
                .filter(producto -> !idsResultado.contains(producto.getId()))
                .forEach(resultado::add);

        return resultado.stream()
                .limit(cantidad)
                .toList();
    }

    public ConfigRecomendacion obtenerConfig() {
        return configRepository.findById(1L)
                .orElseGet(() -> configRepository.save(new ConfigRecomendacion()));
    }

    public ConfigRecomendacion guardarConfig(ConfigRecomendacion config) {
        config.setId(1L);

        if (config.getCantidadResultados() == null || config.getCantidadResultados() < 5) {
            config.setCantidadResultados(5);
        }

        return configRepository.save(config);
    }

    private void acumularDesdePedidos(Long usuarioId, Map<String, Double> score, int peso) {
        List<Pedido> pedidos = pedidoRepository.findPedidosCompletosByUsuarioId(usuarioId);

        for (Pedido pedido : pedidos) {
            if (pedido.getItems() == null) {
                continue;
            }

            for (PedidoItem item : pedido.getItems()) {
                if (item.getProducto() == null) {
                    continue;
                }

                String categoria = item.getProducto().getCategoria();
                double incremento = peso * item.getCantidad();

                score.merge(categoria, incremento, Double::sum);
            }
        }
    }

    private void acumularDesdeFavoritos(Long usuarioId, Map<String, Double> score, int peso) {
        List<Favorito> favoritos = favoritoRepository.findByUsuarioId(usuarioId);

        for (Favorito favorito : favoritos) {
            if (favorito.getProducto() == null) {
                continue;
            }

            String categoria = favorito.getProducto().getCategoria();
            score.merge(categoria, (double) peso, Double::sum);
        }
    }

    private void acumularDesdeVisitas(Long usuarioId, Map<String, Double> score, int peso) {
        List<Object[]> visitas = visitaRepository.categoriasMasVisitadasPorUsuario(usuarioId);

        for (Object[] fila : visitas) {
            String categoria = (String) fila[0];
            Long conteo = (Long) fila[1];

            score.merge(categoria, peso * conteo.doubleValue(), Double::sum);
        }
    }

    private void acumularDesdeResenas(Long usuarioId, Map<String, Double> score, int peso) {
        resenaRepository.findAll().stream()
                .filter(resena -> resena.getUsuario() != null
                        && resena.getUsuario().getId().equals(usuarioId)
                        && resena.getCalificacion() >= 4
                        && resena.getProducto() != null)
                .forEach(resena -> {
                    String categoria = resena.getProducto().getCategoria();
                    score.merge(categoria, (double) peso, Double::sum);
                });
    }

    private Set<Long> obtenerIdsComprados(Long usuarioId) {
        if (usuarioId == null) {
            return Collections.emptySet();
        }

        return pedidoRepository.findPedidosCompletosByUsuarioId(usuarioId).stream()
                .filter(pedido -> pedido.getItems() != null)
                .flatMap(pedido -> pedido.getItems().stream())
                .filter(item -> item.getProducto() != null)
                .map(item -> item.getProducto().getId())
                .collect(java.util.stream.Collectors.toSet());
    }

    private List<Producto> productosPorCategorias(
            List<String> categorias,
            Set<Long> excluir,
            int limite) {

        return productoRepository.findByDisponibleTrue().stream()
                .filter(producto -> !excluir.contains(producto.getId()))
                .filter(producto -> categorias.contains(producto.getCategoria()))
                .sorted(Comparator.comparingInt(producto -> obtenerIndiceCategoria(categorias, producto)))
                .limit(limite)
                .toList();
    }

    private int obtenerIndiceCategoria(List<String> categorias, Producto producto) {
        int indice = categorias.indexOf(producto.getCategoria());
        return indice == -1 ? Integer.MAX_VALUE : indice;
    }

    private List<Producto> productosMasPopulares(Set<Long> excluir, int limite) {
        Map<Long, Long> conteo = new HashMap<>();

        pedidoRepository.findAll().stream()
                .filter(pedido -> pedido.getItems() != null)
                .flatMap(pedido -> pedido.getItems().stream())
                .filter(item -> item.getProducto() != null)
                .forEach(item -> conteo.merge(item.getProducto().getId(), 1L, Long::sum));

        return productoRepository.findByDisponibleTrue().stream()
                .filter(producto -> !excluir.contains(producto.getId()))
                .sorted((productoA, productoB) -> Long.compare(
                        conteo.getOrDefault(productoB.getId(), 0L),
                        conteo.getOrDefault(productoA.getId(), 0L)
                ))
                .limit(limite)
                .toList();
    }
}