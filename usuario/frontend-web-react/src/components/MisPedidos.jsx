import { useState, useEffect, useRef } from "react";
import "../styles/MisPedidos.css";

const API = "http://localhost:8081";

const ESTADOS = [
  { key: "PENDIENTE",      label: "Pendiente",      },
  { key: "CONFIRMADO",     label: "Confirmado",     },
  { key: "EN_PREPARACION", label: "En preparación", },
  { key: "ENVIADO",        label: "Enviado",         },
  { key: "EN_CAMINO",      label: "En camino",       },
  { key: "ENTREGADO",      label: "Entregado",       },
  { key: "CANCELADO",      label: "Cancelado",      },
];

const COLORES_ESTADO = {
  PENDIENTE:      { bg: "#fff8e1", color: "#b7791f", borde: "#f6d860" },
  CONFIRMADO:     { bg: "#e8f5e9", color: "#276749", borde: "#68d391" },
  EN_PREPARACION: { bg: "#e3f2fd", color: "#1565c0", borde: "#63b3ed" },
  ENVIADO:        { bg: "#f3e5f5", color: "#7b1fa2", borde: "#b794f4" },
  EN_CAMINO:      { bg: "#fff3e0", color: "#e65100", borde: "#fbd38d" },
  ENTREGADO:      { bg: "#e8f5e9", color: "#276749", borde: "#48bb78" },
  CANCELADO:      { bg: "#fff0f0", color: "#c0392b", borde: "#fc8181" },
};

const COLORES_DEVOLUCION = {
  PENDIENTE:   { bg: "#fff8e1", color: "#b7791f", borde: "#f6d860", label: "Solicitud pendiente" },
  EN_REVISION: { bg: "#e3f2fd", color: "#1565c0", borde: "#63b3ed", label: "En revisión" },
  APROBADA:    { bg: "#e8f5e9", color: "#276749", borde: "#48bb78", label: "Aprobada" },
  RECHAZADA:   { bg: "#fff0f0", color: "#c0392b", borde: "#fc8181", label: "Rechazada" },
};

const MOTIVOS_DEVOLUCION = [
  { key: "PRODUCTO_DEFECTUOSO",    label: "Producto defectuoso",               foto: true },
  { key: "PRODUCTO_INCORRECTO",    label: "Producto incorrecto (me enviaron otro)", foto: true },
  { key: "PRODUCTO_DANADO_ENVIO",  label: "Producto dañado en el envío",       foto: true },
  { key: "NO_CUMPLE_EXPECTATIVAS", label: "No cumple mis expectativas",        foto: false },
  { key: "OTRO",                   label: "Otro motivo",                       foto: false },
];

const BANCOS_PERU = [
  "BCP (Banco de Crédito del Perú)",
  "BBVA Perú",
  "Interbank",
  "Scotiabank Perú",
  "BanBif",
  "Banco Pichincha",
  "Mibanco",
  "GNB Perú",
  "Caja Arequipa",
  "Caja Huancayo",
  "Caja Trujillo",
  "Otro",
];

function formatFecha(iso) {
  if (!iso) return "—";
  return new Date(iso).toLocaleDateString("es-PE", {
    day: "2-digit", month: "short", year: "numeric",
    hour: "2-digit", minute: "2-digit",
  });
}

function formatFechaSolo(iso) {
  if (!iso) return "—";
  return new Date(iso).toLocaleDateString("es-PE", {
    day: "2-digit", month: "long", year: "numeric",
    });
}

function dentroDeVentanaDevolucion(fechaEntregaIso) {
  if (!fechaEntregaIso) return true;
  const diff = (Date.now() - new Date(fechaEntregaIso).getTime()) / (1000 * 60 * 60 * 24);
  return diff <= 7;
}

// Convierte File a base64
function fileToBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload  = () => resolve(reader.result);
    reader.onerror = reject;
    reader.readAsDataURL(file);
  });
}

export default function MisPedidos({ usuario, onCerrar }) {
  const [pedidos, setPedidos]             = useState([]);
  const [cargando, setCargando]           = useState(true);
  const [error, setError]                 = useState(null);
  const [pedidoDetalle, setPedidoDetalle] = useState(null);
  const [historial, setHistorial]         = useState([]);
  const [cargandoHist, setCargandoHist]   = useState(false);
  const [devoluciones, setDevoluciones]   = useState({});

  // Modal devolución
  const [modalDevolucion, setModalDevolucion] = useState(null);
  const [motivoSel, setMotivoSel]             = useState("");
  const [descripcion, setDescripcion]         = useState("");
  const [fotos, setFotos]                     = useState([]);   // array de base64 (máx 3)
  const [enviandoDev, setEnviandoDev]         = useState(false);
  const [errorDev, setErrorDev]               = useState(null);
  const fotoInputRef                          = useRef();

  // Formulario bancario
  const [modalBancario, setModalBancario] = useState(null); // devolucion object
  const [formBanco, setFormBanco]         = useState({ banco: "", tipoCuenta: "", numeroCci: "" });
  const [enviandoBanco, setEnviandoBanco] = useState(false);
  const [errorBanco, setErrorBanco]       = useState(null);

  useEffect(() => {
    cargarPedidos();
  }, [usuario.id]);

  const cargarPedidos = () => {
    setCargando(true);
    fetch(`${API}/pedidos/usuario/${usuario.id}`)
      .then(r => { if (!r.ok) throw new Error(`HTTP ${r.status}`); return r.json(); })
      .then(data => { setPedidos(Array.isArray(data) ? data : []); setCargando(false); cargarDevoluciones(); })
      .catch(err => { setError(`No se pudieron cargar los pedidos (${err.message})`); setCargando(false); });
  };

  const cargarDevoluciones = async () => {
    try {
      const res  = await fetch(`${API}/devoluciones/usuario/${usuario.id}`);
      if (!res.ok) return;
      const data = await res.json();
      const mapa = {};
      data.forEach(d => { mapa[d.pedidoId] = d; });
      setDevoluciones(mapa);
    } catch { /* silencioso */ }
  };

  const verDetalle = async (pedido) => {
    setPedidoDetalle(pedido);
    setCargandoHist(true);
    setHistorial([]);
    try {
      const res = await fetch(`${API}/pedidos/${pedido.id}/historial`);
      if (res.ok) { const data = await res.json(); setHistorial(Array.isArray(data) ? data : []); }
    } catch { /* historial opcional */ }
    setCargandoHist(false);
  };

  // ── Fotos ────────────────────────────────────────────────────────────────
  const agregarFoto = async (e) => {
    const archivos = Array.from(e.target.files);
    const disponibles = 3 - fotos.length;
    const aAgregar   = archivos.slice(0, disponibles);
    const nuevas     = await Promise.all(aAgregar.map(f => fileToBase64(f)));
    setFotos(prev => [...prev, ...nuevas]);
    e.target.value = "";
  };

  const quitarFoto = (idx) => setFotos(prev => prev.filter((_, i) => i !== idx));

  // ── Modal devolución ─────────────────────────────────────────────────────
  const abrirModalDevolucion = (e, pedido) => {
    e.stopPropagation();
    setModalDevolucion(pedido);
    setMotivoSel(""); setDescripcion(""); setFotos([]); setErrorDev(null);
  };

  const cerrarModalDevolucion = () => { setModalDevolucion(null); setErrorDev(null); };

  const motivoRequiereFoto = MOTIVOS_DEVOLUCION.find(m => m.key === motivoSel)?.foto ?? false;

  const enviarDevolucion = async () => {
    if (!motivoSel) { setErrorDev("Por favor selecciona un motivo."); return; }
    if (motivoRequiereFoto && fotos.length === 0) {
      setErrorDev("Este motivo requiere al menos 1 foto del producto."); return;
    }
    setEnviandoDev(true); setErrorDev(null);
    try {
      const body = {
        usuarioId:   usuario.id,
        pedidoId:    modalDevolucion.id,
        motivo:      motivoSel,
        descripcion: descripcion.trim() || null,
      };
      if (fotos[0]) body.foto1 = fotos[0];
      if (fotos[1]) body.foto2 = fotos[1];
      if (fotos[2]) body.foto3 = fotos[2];

      const res  = await fetch(`${API}/devoluciones`, {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
      });
      const data = await res.json();
      if (!res.ok) { setErrorDev(data.error || "No se pudo enviar la solicitud."); setEnviandoDev(false); return; }

      setDevoluciones(prev => ({
        ...prev,
        [modalDevolucion.id]: {
          pedidoId: modalDevolucion.id, estado: "PENDIENTE", motivo: motivoSel,
          numeroOrden: modalDevolucion.numeroOrden, fechaSolicitud: new Date().toISOString(),
          metodoPagoPedido: modalDevolucion.metodoPago,
        },
      }));
      cerrarModalDevolucion();
    } catch { setErrorDev("Error de conexión. Intenta nuevamente."); }
    setEnviandoDev(false);
  };

  // ── Formulario bancario ──────────────────────────────────────────────────
  const abrirFormBancario = (e, devol) => {
    e.stopPropagation();
    setModalBancario(devol);
    setFormBanco({ banco: "", tipoCuenta: "", numeroCci: "" });
    setErrorBanco(null);
  };

  const cerrarFormBancario = () => { setModalBancario(null); setErrorBanco(null); };

  const enviarDatosBancarios = async () => {
    const cci = formBanco.numeroCci.replace(/\s/g, "");
    if (!formBanco.banco || !formBanco.tipoCuenta || !cci) {
      setErrorBanco("Todos los campos son obligatorios."); return;
    }
    if (cci.length !== 20) { setErrorBanco("El CCI debe tener exactamente 20 dígitos."); return; }

    setEnviandoBanco(true); setErrorBanco(null);
    try {
      const res = await fetch(`${API}/devoluciones/${modalBancario.id}/datos-bancarios`, {
        method: "PATCH", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ banco: formBanco.banco, tipoCuenta: formBanco.tipoCuenta, numeroCci: cci }),
      });
      const data = await res.json();
      if (!res.ok) { setErrorBanco(data.error || "Error al enviar datos."); setEnviandoBanco(false); return; }
      // Actualizar estado local
      setDevoluciones(prev => ({
        ...prev,
        [modalBancario.pedidoId]: { ...prev[modalBancario.pedidoId], datosBancariosEnviados: true },
      }));
      cerrarFormBancario();
    } catch { setErrorBanco("Error de conexión."); }
    setEnviandoBanco(false);
  };

  const estadoInfo   = (key) => ESTADOS.find(e => e.key === key) || { label: key, icono: "📋" };
  const indiceEstado = (key) => key === "CANCELADO" ? -1 : ESTADOS.findIndex(e => e.key === key);

  // ── Render ────────────────────────────────────────────────────────────────
  return (
    <>
      <div className="pedidos-overlay" onClick={e => e.target === e.currentTarget && onCerrar()}>
        <div className="pedidos-panel">

          <div className="pedidos-header">
            <div className="pedidos-header-left">
              {pedidoDetalle && (
                <button className="pedidos-volver" onClick={() => { setPedidoDetalle(null); setHistorial([]); }}>
                   Volver
                </button>
              )}
              <h2 className="pedidos-titulo">
                {pedidoDetalle ? `Pedido ${pedidoDetalle.numeroOrden}` : "Mis Pedidos"}
              </h2>
            </div>
            <button className="pedidos-cerrar" onClick={onCerrar}>✕</button>
          </div>

          {/* ── LISTA ──────────────────────────────────────────────────────── */}
          {!pedidoDetalle && (
            <div className="pedidos-contenido">
              {cargando && <div className="pedidos-cargando"><span className="pedidos-spinner" /> Cargando tus pedidos...</div>}
              {!cargando && error && <div className="pedidos-vacio"><span className="pedidos-vacio-icono">⚠️</span><p>{error}</p></div>}
              {!cargando && !error && pedidos.length === 0 && (
                <div className="pedidos-vacio">
                  <span className="pedidos-vacio-icono">🛍️</span>
                  <p>Aún no tienes pedidos realizados.</p>
                  <small>Cuando realices una compra, podrás seguirla aquí.</small>
                </div>
              )}

              {!cargando && !error && pedidos.map(p => {
                const est   = estadoInfo(p.estado);
                const col   = COLORES_ESTADO[p.estado] || {};
                const devol = devoluciones[p.id];
                const puedeDevolver = p.estado === "ENTREGADO" && !devol
                  && dentroDeVentanaDevolucion(p.fechaEntrega);

                return (
                  <div key={p.id} className="pedido-card" onClick={() => verDetalle(p)}>
                    <div className="pedido-card-top">
                      <div>
                        <span className="pedido-orden">#{p.numeroOrden}</span>
                        <span className="pedido-fecha">{formatFechaSolo(p.fecha)}</span>
                      </div>
                      <span className="pedido-estado-badge"
                        style={{ background: col.bg, color: col.color, border: `1px solid ${col.borde}` }}>
                        {est.icono} {est.label}
                      </span>
                    </div>

                    <div className="pedido-card-mid">
                      <span className="pedido-items-count">{p.items?.length || 0} producto{(p.items?.length || 0) !== 1 ? "s" : ""}</span>
                      <span className="pedido-total">S/. {p.total?.toFixed(2)}</span>
                    </div>

                    {p.estado !== "CANCELADO" && (
                      <div className="pedido-mini-progreso">
                        {ESTADOS.filter(e => e.key !== "CANCELADO").map((e, i) => {
                          const actual = indiceEstado(p.estado);
                          const activo = i <= actual;
                          return (
                            <div key={e.key} className={`pedido-mini-paso ${activo ? "activo" : ""}`}>
                              <div className="pedido-mini-circulo">{activo ? "✓" : ""}</div>
                              {i < ESTADOS.filter(e => e.key !== "CANCELADO").length - 1 && (
                                <div className={`pedido-mini-linea ${activo && i < actual ? "activo" : ""}`} />
                              )}
                            </div>
                          );
                        })}
                      </div>
                    )}

                    {devol && (
                      <div className="devolucion-badge-card"
                        style={{ background: COLORES_DEVOLUCION[devol.estado]?.bg, color: COLORES_DEVOLUCION[devol.estado]?.color, borderColor: COLORES_DEVOLUCION[devol.estado]?.borde }}>
                        {COLORES_DEVOLUCION[devol.estado]?.icono} Devolución: {COLORES_DEVOLUCION[devol.estado]?.label}
                      </div>
                    )}

                    {/* Botón datos bancarios si aprobada + efectivo + no enviado aún */}
                    {devol?.estado === "APROBADA"
                      && devol?.metodoPagoPedido === "EFECTIVO"
                      && !devol?.datosBancariosEnviados && (
                      <button className="btn-bancario-card" onClick={e => { e.stopPropagation(); abrirFormBancario(e, devol); }}>
                        Enviar datos para reembolso
                      </button>
                    )}
                    {devol?.datosBancariosEnviados && (
                      <div className="devolucion-badge-card" style={{ background:"#e8f5e9", color:"#276749", borderColor:"#48bb78" }}>
                        Datos bancarios enviados — reembolso en proceso
                      </div>
                    )}

                    {puedeDevolver && (
                      <button className="btn-solicitar-devolucion" onClick={e => abrirModalDevolucion(e, p)}>
                        ↩ Solicitar devolución
                      </button>
                    )}
                    <div className="pedido-card-footer"><span className="pedido-ver-mas">Ver detalle</span></div>
                  </div>
                );
              })}
            </div>
          )}

          {/* ── DETALLE ────────────────────────────────────────────────────── */}
          {pedidoDetalle && (
            <div className="pedidos-contenido">
              <div className="detalle-estado-actual"
                style={{ background: COLORES_ESTADO[pedidoDetalle.estado]?.bg, borderColor: COLORES_ESTADO[pedidoDetalle.estado]?.borde }}>
                <span className="detalle-estado-icono">{estadoInfo(pedidoDetalle.estado).icono}</span>
                <div>
                  <p className="detalle-estado-label" style={{ color: COLORES_ESTADO[pedidoDetalle.estado]?.color }}>
                    {estadoInfo(pedidoDetalle.estado).label}
                  </p>
                </div>
              </div>

              <div className="detalle-info">
                {[
                  ["N° de orden",       pedidoDetalle.numeroOrden],
                  ["Fecha de compra",   formatFecha(pedidoDetalle.fecha)],
                  pedidoDetalle.fechaEntrega ? ["Fecha de entrega", formatFecha(pedidoDetalle.fechaEntrega)] : null,
                  ["Dirección",         pedidoDetalle.direccionEnvio],
                  ["Método de pago",    pedidoDetalle.metodoPago || "—"],
                  ["Total",             `S/. ${pedidoDetalle.total?.toFixed(2)}`],
                ].filter(Boolean).map(([lbl, val], i) => (
                  <div key={i} className="detalle-fila">
                    <span className="detalle-lbl">{lbl}</span>
                    <span className={`detalle-val${lbl === "Total" ? " detalle-val--total" : ""}`}>{val}</span>
                  </div>
                ))}
              </div>

              {pedidoDetalle.items?.length > 0 && (
                <div className="detalle-seccion">
                  <h3 className="detalle-seccion-titulo">Productos</h3>
                  <div className="detalle-items">
                    {pedidoDetalle.items.map(item => (
                      <div key={item.id} className="detalle-item">
                        {item.producto?.imagenUrl && <img src={item.producto.imagenUrl} alt={item.producto.nombre} className="detalle-item-img" />}
                        <div className="detalle-item-info">
                          <p className="detalle-item-nombre">{item.producto?.nombre || "Producto"}</p>
                          <p className="detalle-item-meta">{item.cantidad} × S/. {item.precioUnitario?.toFixed(2)}</p>
                        </div>
                        <span className="detalle-item-subtotal">S/. {(item.cantidad * item.precioUnitario).toFixed(2)}</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              {/* Sección devolución en detalle */}
              {(() => {
                const devol = devoluciones[pedidoDetalle.id];
                const puedeDevolver = pedidoDetalle.estado === "ENTREGADO" && !devol
                  && dentroDeVentanaDevolucion(pedidoDetalle.fechaEntrega);
                return (
                  <div className="detalle-seccion">
                    <h3 className="detalle-seccion-titulo">Devolución</h3>
                    {puedeDevolver && (
                      <div className="devolucion-info-detalle devolucion-disponible">
                        <div className="devolucion-icono-grande">↩</div>
                        <div>
                          <p className="devolucion-titulo-det">¿Hay un problema con tu pedido?</p>
                          <p className="devolucion-sub-det">Tienes hasta 7 días desde la entrega para solicitar una devolución.</p>
                          <button className="btn-solicitar-devolucion btn-solicitar-devolucion--detalle"
                            onClick={e => abrirModalDevolucion(e, pedidoDetalle)}>
                            ↩ Solicitar devolución
                          </button>
                        </div>
                      </div>
                    )}
                    {devol && (
                      <div className="devolucion-estado-detalle"
                        style={{ background: COLORES_DEVOLUCION[devol.estado]?.bg, borderColor: COLORES_DEVOLUCION[devol.estado]?.borde }}>
                        <div className="devolucion-estado-top">
                          <span className="devolucion-estado-icono">{COLORES_DEVOLUCION[devol.estado]?.icono}</span>
                          <div>
                            <p className="devolucion-estado-label" style={{ color: COLORES_DEVOLUCION[devol.estado]?.color }}>
                              {COLORES_DEVOLUCION[devol.estado]?.label}
                            </p>
                            <p className="devolucion-estado-fecha">Solicitada el {formatFecha(devol.fechaSolicitud)}</p>
                          </div>
                        </div>
                        <div className="devolucion-estado-filas">
                          <div className="devolucion-estado-fila">
                            <span className="devolucion-estado-lbl">Motivo</span>
                            <span className="devolucion-estado-val">
                              {MOTIVOS_DEVOLUCION.find(m => m.key === devol.motivo)?.label || devol.motivo}
                            </span>
                          </div>
                          {devol.tipoResolucion && (
                            <div className="devolucion-estado-fila">
                              <span className="devolucion-estado-lbl">Resolución</span>
                              <span className="devolucion-estado-val">
                                {devol.tipoResolucion === "REEMBOLSO" ? "💳 Reembolso" : "🔄 Cambio"}
                              </span>
                            </div>
                          )}
                          {devol.comentarioAdmin && (
                            <div className="devolucion-estado-fila devolucion-estado-fila--col">
                              <span className="devolucion-estado-lbl">Comentario</span>
                              <span className="devolucion-comentario">{devol.comentarioAdmin}</span>
                            </div>
                          )}
                          {devol.fechaResolucion && (
                            <div className="devolucion-estado-fila">
                              <span className="devolucion-estado-lbl">Resuelta el</span>
                              <span className="devolucion-estado-val">{formatFecha(devol.fechaResolucion)}</span>
                            </div>
                          )}
                        </div>
                        {/* Botón datos bancarios en detalle */}
                        {devol.estado === "APROBADA" && devol.metodoPagoPedido === "EFECTIVO" && !devol.datosBancariosEnviados && (
                          <button className="btn-bancario-detalle" onClick={e => abrirFormBancario(e, devol)}>
                            Completar datos para reembolso bancario
                          </button>
                        )}
                        {devol.datosBancariosEnviados && (
                          <div className="devolucion-bancario-ok">
                            ✅ Datos bancarios enviados — tu reembolso será procesado en los próximos días hábiles.
                          </div>
                        )}
                      </div>
                    )}
                    {!puedeDevolver && !devol && (
                      <p className="devolucion-no-disponible">
                        {pedidoDetalle.estado !== "ENTREGADO"
                          ? "Las devoluciones están disponibles una vez que el pedido sea entregado."
                          : "El plazo de 7 días para solicitar devolución ha vencido."}
                      </p>
                    )}
                  </div>
                );
              })()}

              <div className="detalle-seccion">
                <h3 className="detalle-seccion-titulo">Historial de estados</h3>
                {cargandoHist && <p className="pedidos-cargando-txt">Cargando historial...</p>}
                {!cargandoHist && historial.length === 0 && <p className="pedidos-cargando-txt">Sin historial disponible.</p>}
                {!cargandoHist && historial.length > 0 && (
                  <div className="timeline">
                    {historial.map((h, i) => {
                      const col = COLORES_ESTADO[h.estado] || {};
                      const ei  = estadoInfo(h.estado);
                      return (
                        <div key={h.id} className="timeline-item">
                          <div className="timeline-izq">
                            <div className="timeline-circulo" style={{ background: col.bg, border: `2px solid ${col.borde}` }}>{ei.icono}</div>
                            {i < historial.length - 1 && <div className="timeline-linea" />}
                          </div>
                          <div className="timeline-der">
                            <p className="timeline-estado" style={{ color: col.color }}>{ei.label}</p>
                            <p className="timeline-desc">{h.descripcion}</p>
                            <p className="timeline-fecha">{formatFecha(h.fechaHora)}</p>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>
            </div>
          )}
        </div>
      </div>

      {/* ── MODAL SOLICITAR DEVOLUCIÓN ──────────────────────────────────────── */}
      {modalDevolucion && (
        <div className="devolucion-modal-overlay" onClick={e => e.target === e.currentTarget && cerrarModalDevolucion()}>
          <div className="devolucion-modal">
            <div className="devolucion-modal-header">
              <div className="devolucion-modal-header-left">
                <span className="devolucion-modal-icono">↩</span>
                <div>
                  <h3 className="devolucion-modal-titulo">Solicitar devolución</h3>
                  <p className="devolucion-modal-orden">Pedido #{modalDevolucion.numeroOrden}</p>
                </div>
              </div>
              <button className="devolucion-modal-cerrar" onClick={cerrarModalDevolucion}>✕</button>
            </div>

            <div className="devolucion-modal-body">
              <div className="devolucion-aviso">
                <span>📅</span>
                <p>Tienes <strong>7 días</strong> desde la recepción. Tu solicitud será revisada por un administrador y te notificaremos el resultado.</p>
              </div>

              {/* Motivo */}
              <div className="devolucion-campo">
                <label className="devolucion-label">Motivo <span className="devolucion-requerido">*</span></label>
                <div className="devolucion-motivos">
                  {MOTIVOS_DEVOLUCION.map(m => (
                    <label key={m.key} className={`devolucion-motivo-opcion ${motivoSel === m.key ? "seleccionado" : ""}`}>
                      <input type="radio" name="motivo" value={m.key} checked={motivoSel === m.key} onChange={() => setMotivoSel(m.key)} />
                      <span>{m.label}{m.foto && <span className="devolucion-foto-badge">📷 fotos requeridas</span>}</span>
                    </label>
                  ))}
                </div>
              </div>

              {/* Fotos — solo si el motivo las requiere */}
              {motivoRequiereFoto && (
                <div className="devolucion-campo">
                  <label className="devolucion-label">
                    Fotos del producto <span className="devolucion-requerido">*</span>
                    <span className="devolucion-opcional"> (mín. 1, máx. 3)</span>
                  </label>
                  <div className="devolucion-fotos-grid">
                    {fotos.map((f, i) => (
                      <div key={i} className="devolucion-foto-thumb">
                        <img src={f} alt={`foto ${i + 1}`} />
                        <button className="devolucion-foto-quitar" onClick={() => quitarFoto(i)}>✕</button>
                      </div>
                    ))}
                    {fotos.length < 3 && (
                      <button className="devolucion-foto-agregar" onClick={() => fotoInputRef.current.click()}>
                        <span>+</span>
                        <small>Agregar foto</small>
                      </button>
                    )}
                  </div>
                  <input ref={fotoInputRef} type="file" accept="image/*" multiple style={{ display: "none" }} onChange={agregarFoto} />
                </div>
              )}

              {/* Descripción */}
              <div className="devolucion-campo">
                <label className="devolucion-label">Descripción <span className="devolucion-opcional">(opcional)</span></label>
                <textarea className="devolucion-textarea" placeholder="Describe el problema con más detalle..."
                  value={descripcion} onChange={e => setDescripcion(e.target.value)} maxLength={500} rows={3} />
                <span className="devolucion-chars">{descripcion.length}/500</span>
              </div>

              {errorDev && <div className="devolucion-error">⚠️ {errorDev}</div>}
            </div>

            <div className="devolucion-modal-footer">
              <button className="devolucion-btn-cancelar" onClick={cerrarModalDevolucion}>Cancelar</button>
              <button className="devolucion-btn-enviar" onClick={enviarDevolucion} disabled={enviandoDev || !motivoSel}>
                {enviandoDev ? <><span className="pedidos-spinner devolucion-spinner-btn" /> Enviando...</> : "Enviar solicitud"}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ── MODAL DATOS BANCARIOS ───────────────────────────────────────────── */}
      {modalBancario && (
        <div className="devolucion-modal-overlay" onClick={e => e.target === e.currentTarget && cerrarFormBancario()}>
          <div className="devolucion-modal devolucion-modal--bancario">
            <div className="devolucion-modal-header devolucion-modal-header--bancario">
              <div className="devolucion-modal-header-left">
                <span className="devolucion-modal-icono">🔄</span>
                <div>
                  <h3 className="devolucion-modal-titulo">Solicitud de Reembolso Aprobada</h3>
                  <p className="devolucion-modal-orden">Pedido #{modalBancario.numeroOrden}</p>
                </div>
              </div>
              <button className="devolucion-modal-cerrar" onClick={cerrarFormBancario}>✕</button>
            </div>

            <div className="devolucion-modal-body">
              <div className="bancario-intro">
                <p>Tu solicitud de devolución ha sido <strong>aprobada</strong>. Debido a que tu método de pago original fue <strong>Efectivo Contra Entrega</strong>, por políticas de seguridad de nuestro personal de reparto no realizamos devoluciones de dinero físico en efectivo.</p>
                <p>Para proceder, completa tus datos bancarios para realizar una <strong>Transferencia Bancaria Directa</strong>.</p>
              </div>

              <div className="devolucion-campo">
                <label className="devolucion-label">Banco <span className="devolucion-requerido">*</span></label>
                <select className="bancario-select"
                  value={formBanco.banco} onChange={e => setFormBanco(f => ({ ...f, banco: e.target.value }))}>
                  <option value="">Seleccionar banco...</option>
                  {BANCOS_PERU.map(b => <option key={b} value={b}>{b}</option>)}
                </select>
              </div>

              <div className="devolucion-campo">
                <label className="devolucion-label">Tipo de cuenta <span className="devolucion-requerido">*</span></label>
                <select className="bancario-select"
                  value={formBanco.tipoCuenta} onChange={e => setFormBanco(f => ({ ...f, tipoCuenta: e.target.value }))}>
                  <option value="">Seleccionar tipo...</option>
                  <option value="Ahorros">Ahorros</option>
                  <option value="Corriente">Corriente</option>
                </select>
              </div>

              <div className="devolucion-campo">
                <label className="devolucion-label">Número de Cuenta CCI <span className="devolucion-requerido">*</span></label>
                <input className="bancario-input"
                  placeholder="Escribe aquí los 20 dígitos del CCI"
                  value={formBanco.numeroCci}
                  onChange={e => setFormBanco(f => ({ ...f, numeroCci: e.target.value.replace(/\D/g, "") }))}
                  maxLength={20}
                />
                <span className="devolucion-chars">{formBanco.numeroCci.length}/20 dígitos</span>
              </div>

              <div className="bancario-aviso">
                <span>⚠️</span>
                <p>Por regulaciones fiscales y prevención de fraudes, el titular de la cuenta bancaria debe coincidir obligatoriamente con el nombre y DNI registrados en tu cuenta TechNova AI.</p>
              </div>

              {errorBanco && <div className="devolucion-error">⚠️ {errorBanco}</div>}
            </div>

            <div className="devolucion-modal-footer">
              <button className="devolucion-btn-cancelar" onClick={cerrarFormBancario}>Cancelar</button>
              <button className="devolucion-btn-enviar devolucion-btn-enviar--bancario"
                onClick={enviarDatosBancarios} disabled={enviandoBanco}>
                {enviandoBanco ? <><span className="pedidos-spinner devolucion-spinner-btn" /> Enviando...</> : "Enviar datos de reembolso"}
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}