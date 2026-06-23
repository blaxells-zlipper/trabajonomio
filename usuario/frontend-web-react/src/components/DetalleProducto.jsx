import { useEffect, useState } from "react";
import "../styles/DetalleProducto.css";

function Estrellas({ valor, interactivo = false, onChange }) {
  const [hover, setHover] = useState(0);
  return (
    <div className="estrellas">
      {[1, 2, 3, 4, 5].map((n) => (
        <span
          key={n}
          className={`estrella ${n <= (hover || valor) ? "estrella--llena" : "estrella--vacia"}`}
          onClick={() => interactivo && onChange(n)}
          onMouseEnter={() => interactivo && setHover(n)}
          onMouseLeave={() => interactivo && setHover(0)}
          style={{ cursor: interactivo ? "pointer" : "default" }}
        >
          ★
        </span>
      ))}
    </div>
  );
}

function DetalleProducto({ producto, usuario, onCerrar, onAgregarAlCarrito }) {
  const [resenas, setResenas]           = useState([]);
  const [promedio, setPromedio]         = useState(0);
  const [totalResenas, setTotalResenas] = useState(0);
  const [cargando, setCargando]         = useState(true);

  const [calificacion, setCalificacion] = useState(0);
  const [titulo, setTitulo]             = useState("");
  const [comentario, setComentario]     = useState("");
  const [enviando, setEnviando]         = useState(false);
  const [mensajeForm, setMensajeForm]   = useState(null); 

  const cargarResenas = () => {
    setCargando(true);
    fetch(`http://localhost:8081/resenas/producto/${producto.id}`)
      .then((r) => r.json())
      .then((data) => {
        setResenas(data.resenas || []);
        setPromedio(data.promedio || 0);
        setTotalResenas(data.totalResenas || 0);
        setCargando(false);
      })
      .catch(() => setCargando(false));
  };

  useEffect(() => {
  cargarResenas();
  document.body.style.overflow = "hidden";
 
  if (usuario?.id) {
    fetch("http://localhost:8081/recomendaciones/visita", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ usuarioId: usuario.id, productoId: producto.id }),
    }).catch(() => {}); // silencioso — no afecta la UX si falla
  }
 
  return () => { document.body.style.overflow = ""; };
}, [producto.id]);
 

  const handleEnviarResena = () => {
    if (!usuario) {
      setMensajeForm({ tipo: "error", texto: "Debes iniciar sesión para dejar una reseña." });
      return;
    }
    if (calificacion === 0) {
      setMensajeForm({ tipo: "error", texto: "Selecciona una calificación de 1 a 5 estrellas." });
      return;
    }
    if (!titulo.trim() || !comentario.trim()) {
      setMensajeForm({ tipo: "error", texto: "El título y el comentario son obligatorios." });
      return;
    }

    setEnviando(true);
    setMensajeForm(null);

    fetch(`http://localhost:8081/resenas/producto/${producto.id}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        usuarioId:   usuario.id,
        titulo:      titulo.trim(),
        comentario:  comentario.trim(),
        calificacion,
      }),
    })
      .then((r) => r.json().then((data) => ({ status: r.status, data })))
      .then(({ status, data }) => {
        if (status === 201) {
          setMensajeForm({ tipo: "ok", texto: "¡Reseña publicada correctamente!" });
          setCalificacion(0);
          setTitulo("");
          setComentario("");
          cargarResenas();
        } else {
          setMensajeForm({ tipo: "error", texto: data.error || "No se pudo publicar la reseña." });
        }
        setEnviando(false);
      })
      .catch(() => {
        setMensajeForm({ tipo: "error", texto: "Error de conexión. Intenta de nuevo." });
        setEnviando(false);
      });
  };

  const formatearFecha = (iso) => {
    const d = new Date(iso);
    return d.toLocaleDateString("es-PE", { year: "numeric", month: "long", day: "numeric" });
  };

  return (
    <div className="detalle-overlay" onClick={(e) => e.target === e.currentTarget && onCerrar()}>
      <div className="detalle-panel">
        <button className="detalle-cerrar" onClick={onCerrar} aria-label="Cerrar">✕</button>
        <div className="detalle-producto">
          <div className="detalle-producto__imagen-wrap">
            <img
              className="detalle-producto__imagen"
              src={producto.imagenUrl}
              alt={producto.nombre}
            />
            {producto.descuento > 0 && (
              <span className="detalle-producto__badge-descuento">-{producto.descuento}%</span>
            )}
          </div>

          <div className="detalle-producto__info">
            <p className="detalle-producto__marca">{producto.marca}</p>
            <h2 className="detalle-producto__nombre">{producto.nombre}</h2>
            <div className="detalle-producto__rating">

  <div className="detalle-producto__rating-stars">
    <Estrellas valor={Math.round(promedio)} />
  </div>

  <div className="detalle-producto__rating-info">
    {promedio > 0 ? (
      <>
        <span className="detalle-producto__rating-num">
          {promedio.toFixed(1)}
        </span>

        <span className="detalle-producto__rating-separator">
          •
        </span>

        <span className="detalle-producto__rating-total">
          {totalResenas} {totalResenas === 1 ? "reseña" : "reseñas"}
        </span>
      </>
    ) : (
      <span className="detalle-producto__rating-empty">
        Sin calificaciones
      </span>
    )}
  </div>

</div>

            <p className="detalle-producto__precio">S/. {producto.precio}</p>
            {producto.descripcion && (
              <p className="detalle-producto__descripcion">{producto.descripcion}</p>
            )}
            <p className="detalle-producto__stock">
              <span className={`detalle-producto__stock-dot ${producto.stock === 0 ? "detalle-producto__stock-dot--agotado" : ""}`} />
              {producto.stock > 0
                ? `En stock (${producto.stock} unidades)`
                : "Sin stock"}
            </p>

            <button
              className="detalle-producto__btn-carrito"
              onClick={() => onAgregarAlCarrito(producto)}
              disabled={producto.stock === 0}
            >
              Agregar al carrito
            </button>
          </div>
        </div>

        <div className="resenas">
          <h3 className="resenas__titulo">Reseñas del producto</h3>

          <div className="resenas__form-wrap">
            {usuario ? (
              <div className="resenas__form">
                <p className="resenas__form-label">Deja tu reseña</p>

                <div className="resenas__form-estrellas">
                  <span className="resenas__form-hint">Calificación:</span>
                  <Estrellas valor={calificacion} interactivo onChange={setCalificacion} />
                  {calificacion > 0 && (
                    <span className="resenas__form-estrella-texto">
                      {["", "Muy malo", "Malo", "Regular", "Bueno", "Excelente"][calificacion]}
                    </span>
                  )}
                </div>

                <input
                  className="resenas__form-input"
                  type="text"
                  placeholder="Título de tu reseña"
                  value={titulo}
                  onChange={(e) => setTitulo(e.target.value)}
                  maxLength={80}
                />

                <textarea
                  className="resenas__form-textarea"
                  placeholder="Cuéntanos tu experiencia con este producto..."
                  value={comentario}
                  onChange={(e) => setComentario(e.target.value)}
                  rows={4}
                  maxLength={500}
                />

                {mensajeForm && (
                  <p className={`resenas__form-mensaje resenas__form-mensaje--${mensajeForm.tipo}`}>
                    {mensajeForm.texto}
                  </p>
                )}

                <button
                  className="resenas__form-btn"
                  onClick={handleEnviarResena}
                  disabled={enviando}
                >
                  {enviando ? "Publicando..." : "Publicar reseña"}
                </button>
              </div>
            ) : (
              <div className="resenas__form-locked">
                <span className="resenas__form-locked-icon">🔒</span>
                <p>Inicia sesión para dejar una reseña</p>
              </div>
            )}
          </div>

          <div className="resenas__lista">
            {cargando ? (
              <p className="resenas__cargando">Cargando reseñas...</p>
            ) : resenas.length === 0 ? (
              <p className="resenas__vacio">Aún no hay reseñas. ¡Sé el primero!</p>
            ) : (
              resenas.map((r) => (
                <div key={r.id} className="resena-card">
                  <div className="resena-card__header">
                    <div className="resena-card__avatar">
                      {r.usuario.nombre.charAt(0).toUpperCase()}
                    </div>
                    <div className="resena-card__meta">
                      <span className="resena-card__usuario">{r.usuario.nombre}</span>
                      <span className="resena-card__fecha">{formatearFecha(r.fechaCreacion)}</span>
                    </div>
                    <div className="resena-card__estrellas">
                      <Estrellas valor={r.calificacion} />
                    </div>
                  </div>
                  <h4 className="resena-card__titulo">{r.titulo}</h4>
                  <p className="resena-card__comentario">{r.comentario}</p>
                </div>
              ))
            )}
          </div>
        </div>

      </div>
    </div>
  );
}

export default DetalleProducto;