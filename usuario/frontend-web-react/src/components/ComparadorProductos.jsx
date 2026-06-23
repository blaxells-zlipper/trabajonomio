import { useEffect, useRef } from "react";
import "../styles/ComparadorProductos.css";

const CAMPOS = [
  { key: "precio",      label: "Precio",      formato: (v) => `S/. ${v}` },
  { key: "marca",       label: "Marca",       formato: (v) => v },
  { key: "categoria",   label: "Categoría",   formato: (v) => v },
  { key: "stock",       label: "Stock",       formato: (v) => `${v} unid.` },
  { key: "descuento",   label: "Descuento",   formato: (v) => v > 0 ? `-${v}%` : "Sin descuento" },
  { key: "descripcion", label: "Descripción", formato: (v) => v || "—" },
];

function valorDifiere(productos, key) {
  const valores = productos.map((p) => p[key]);
  return new Set(valores).size > 1;
}

function ComparadorProductos({ productos, onCerrar, onVerDetalle, onAgregarAlCarrito }) {
  const panelRef = useRef(null);

  useEffect(() => {
    document.body.style.overflow = "hidden";
    return () => { document.body.style.overflow = ""; };
  }, []);

  useEffect(() => {
    const handler = (e) => { if (e.key === "Escape") onCerrar(); };
    window.addEventListener("keydown", handler);
    return () => window.removeEventListener("keydown", handler);
  }, [onCerrar]);

  if (!productos || productos.length < 2) return null;

  return (
    <div
      className="comp-overlay"
      onClick={(e) => e.target === e.currentTarget && onCerrar()}
    >
      <div className="comp-panel" ref={panelRef}>
        {/* Cabecera */}
        <div className="comp-header">
          <div className="comp-header__left">
            <span className="comp-header__icon"></span>
            <div>
              <h2 className="comp-header__titulo">Comparador</h2>
              <p className="comp-header__sub">{productos.length} productos seleccionados</p>
            </div>
          </div>
          <button className="comp-cerrar" onClick={onCerrar} aria-label="Cerrar">✕</button>
        </div>

        <div className="comp-scroll">
          {/* Tarjetas de productos (fotos + nombre + botones) */}
          <div className="comp-productos" style={{ gridTemplateColumns: `180px repeat(${productos.length}, 1fr)` }}>
            {/* Celda vacía en la esquina */}
            <div className="comp-corner" />

            {productos.map((p) => (
              <div key={p.id} className="comp-producto-card">
                <div className="comp-producto-card__img-wrap">
                  <img
                    className="comp-producto-card__img"
                    src={p.imagenUrl}
                    alt={p.nombre}
                    loading="lazy"
                  />
                  {p.descuento > 0 && (
                    <span className="comp-producto-card__badge">-{p.descuento}%</span>
                  )}
                </div>
                <p className="comp-producto-card__marca">{p.marca}</p>
                <h3 className="comp-producto-card__nombre">{p.nombre}</h3>
                <p className="comp-producto-card__precio">S/. {p.precio}</p>
                <div className="comp-producto-card__acciones">
                  <button
                    className="comp-btn comp-btn--detalle"
                    onClick={() => onVerDetalle(p)}
                  >
                    Ver detalle
                  </button>
                  <button
                    className="comp-btn comp-btn--carrito"
                    onClick={() => onAgregarAlCarrito(p)}
                    disabled={p.stock === 0}
                  >
                    🛒
                  </button>
                </div>
              </div>
            ))}
          </div>

          <div className="comp-tabla-wrap">
            <table className="comp-tabla" style={{ gridTemplateColumns: `180px repeat(${productos.length}, 1fr)` }}>
              <tbody>
                {CAMPOS.map(({ key, label, formato }) => {
                  const difiere = valorDifiere(productos, key);
                  return (
                    <tr
                      key={key}
                      className={`comp-fila ${difiere ? "comp-fila--diferente" : ""}`}
                    >
                      <td className="comp-fila__label">
                        {label}
                        {difiere && <span className="comp-fila__badge-diff">≠</span>}
                      </td>
                      {productos.map((p) => (
                        <td
                          key={p.id}
                          className={`comp-fila__valor ${difiere ? "comp-fila__valor--resaltado" : ""}`}
                        >
                          {formato(p[key])}
                        </td>
                      ))}
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          {/* Leyenda */}
          <div className="comp-leyenda">
            <span className="comp-leyenda__dot" />
            <span>Las filas resaltadas indican diferencias entre productos</span>
          </div>
        </div>
      </div>
    </div>
  );
}

export default ComparadorProductos;