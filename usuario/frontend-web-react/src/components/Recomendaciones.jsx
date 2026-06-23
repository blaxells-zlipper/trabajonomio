import { useEffect, useState } from "react";
import "../styles/Recomendaciones.css";

function Recomendaciones({ usuario, onAgregarAlCarrito, onToggleFavorito, onVerDetalle, refreshKey }) {
  const [productos, setProductos] = useState([]);
  const [cargando, setCargando]   = useState(true);
  const [titulo, setTitulo]       = useState("Productos recomendados para ti");

  useEffect(() => {
    setCargando(true);
    const url = usuario
      ? `http://localhost:8081/recomendaciones?usuarioId=${usuario.id}`
      : `http://localhost:8081/recomendaciones`;

    fetch(url)
      .then((r) => r.json())
      .then((data) => {
        setProductos(Array.isArray(data) ? data : []);
        setTitulo(
          usuario
            ? `Recomendados para ti, ${usuario.nombre}`
            : "Los más populares"
        );
        setCargando(false);
      })
      .catch(() => setCargando(false));
  }, [usuario?.id, refreshKey]);

  if (cargando) {
    return (
      <section className="recomendaciones">
        <h2 className="recomendaciones__titulo">{titulo}</h2>
        <div className="recomendaciones__skeleton-grid">
          {[...Array(5)].map((_, i) => (
            <div key={i} className="recomendaciones__skeleton-card" />
          ))}
        </div>
      </section>
    );
  }

  if (productos.length === 0) return null;

  return (
    <section className="recomendaciones">
      <div className="recomendaciones__cabecera">
        <h2 className="recomendaciones__titulo">
          {usuario ? "✨ " : "🔥 "}
          {titulo}
        </h2>
        {usuario && (
          <span className="recomendaciones__badge">Personalizado</span>
        )}
      </div>

      <div className="recomendaciones__grid">
        {productos.map((producto) => (
          <div key={producto.id} className="rec-card">
            <div
              className="rec-card__img-wrap"
              onClick={() => onVerDetalle(producto)}
            >
              <img
                className="rec-card__img"
                src={producto.imagenUrl}
                alt={producto.nombre}
                loading="lazy"
              />
              {producto.descuento > 0 && (
                <span className="rec-card__badge-descuento">
                  -{producto.descuento}%
                </span>
              )}
              {producto.destacado && (
                <span className="rec-card__badge-destacado">Destacado</span>
              )}
            </div>

            <div className="rec-card__info">
              <p className="rec-card__marca">{producto.marca}</p>
              <h3
                className="rec-card__nombre"
                onClick={() => onVerDetalle(producto)}
              >
                {producto.nombre}
              </h3>
              <p className="rec-card__precio">S/. {producto.precio}</p>

              <div className="rec-card__botones">
                <button
                  className="rec-card__btn-carrito"
                  onClick={() => onAgregarAlCarrito(producto)}
                  disabled={producto.stock === 0}
                >
                  {producto.stock === 0 ? "Sin stock" : "Agregar"}
                </button>
                <button
                  className="rec-card__btn-favorito"
                  onClick={() => onToggleFavorito(producto.id)}
                  title="Agregar a favoritos"
                >
                  ❤️
                </button>
              </div>
            </div>
          </div>
        ))}
      </div>
    </section>
  );
}

export default Recomendaciones;