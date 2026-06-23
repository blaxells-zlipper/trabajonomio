import { useState, useEffect } from "react";
import "../../styles/admin/AdminDevoluciones.css";

const API = "http://localhost:8081";

const MOTIVOS_LABEL = {
  PRODUCTO_DEFECTUOSO:    "Producto defectuoso",
  PRODUCTO_INCORRECTO:    "Producto incorrecto",
  PRODUCTO_DANADO_ENVIO:  "Dañado en el envío",
  NO_CUMPLE_EXPECTATIVAS: "No cumple expectativas",
  OTRO:                   "Otro motivo",
};

const ESTADO_STYLE = {
  PENDIENTE:  { bg: "#fff8e1", color: "#b7791f", label: "Pendiente" },
  APROBADA:   { bg: "#e8f5e9", color: "#276749", label: "Aprobada"  },
  RECHAZADA:  { bg: "#fff0f0", color: "#c0392b", label: "Rechazada" },
};

const FILTROS = ["TODAS", "PENDIENTE", "APROBADA", "RECHAZADA"];

function formatFecha(iso) {
  if (!iso) return "—";
  return new Date(iso).toLocaleDateString("es-PE", {
    day: "2-digit", month: "short", year: "numeric",
    hour: "2-digit", minute: "2-digit",
  });
}

export default function AdminDevoluciones() {
  const [devoluciones,  setDevoluciones]  = useState([]);
  const [loading,       setLoading]       = useState(true);
  const [error,         setError]         = useState("");
  const [toast,         setToast]         = useState("");
  const [filtro,        setFiltro]        = useState("TODAS");
  const [detalle,       setDetalle]       = useState(null);   // devolución abierta
  const [resolviendo,   setResolviendo]   = useState(false);
  const [fotoAbierta,   setFotoAbierta]   = useState(null);   // base64 de foto en zoom

  // Form resolución
  const [formRes, setFormRes] = useState({
    estado:         "",
    tipoResolucion: "",
    comentarioAdmin:"",
  });
  const [errorRes, setErrorRes] = useState("");

  const mostrarToast = (msg) => { setToast(msg); setTimeout(() => setToast(""), 3500); };

  const cargar = async (estado) => {
    setLoading(true); setError("");
    try {
      const url = estado && estado !== "TODAS"
        ? `${API}/devoluciones/admin/todas?estado=${estado}`
        : `${API}/devoluciones/admin/todas`;
      const res  = await fetch(url);
      const data = await res.json();
      if (!res.ok) { setError(data.error || "Error al cargar"); return; }
      setDevoluciones(Array.isArray(data) ? data : []);
    } catch { setError("No se pudo conectar con el servidor"); }
    finally { setLoading(false); }
  };

  useEffect(() => { cargar(filtro); }, [filtro]);

  const abrirDetalle = (d) => {
    setDetalle(d);
    setFormRes({ estado: "", tipoResolucion: "", comentarioAdmin: "" });
    setErrorRes("");
  };

  const resolver = async () => {
    if (!formRes.estado) { setErrorRes("Selecciona APROBADA o RECHAZADA."); return; }
    if (formRes.estado === "APROBADA" && !formRes.tipoResolucion) {
      setErrorRes("Selecciona el tipo de resolución (Reembolso o Cambio)."); return;
    }
    setResolviendo(true); setErrorRes("");
    try {
      const res  = await fetch(`${API}/devoluciones/admin/${detalle.id}/resolver`, {
        method:  "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          estado:          formRes.estado,
          tipoResolucion:  formRes.tipoResolucion || null,
          comentarioAdmin: formRes.comentarioAdmin || null,
        }),
      });
      const data = await res.json();
      if (!res.ok) { setErrorRes(data.error || "Error al resolver"); setResolviendo(false); return; }
      mostrarToast(`✅ Devolución ${formRes.estado.toLowerCase()} — usuario notificado por correo`);
      setDetalle(null);
      cargar(filtro);
    } catch { setErrorRes("Error de conexión."); }
    setResolviendo(false);
  };

  const fotosDevolucion = (d) =>
    [d.foto1, d.foto2, d.foto3].filter(Boolean);

  const requiereFoto = ["PRODUCTO_DEFECTUOSO","PRODUCTO_INCORRECTO","PRODUCTO_DANADO_ENVIO"]
    .includes(detalle?.motivo);

  // ── Render ────────────────────────────────────────────────────────────────
  return (
    <div className="admin-devoluciones">

      {/* Zoom de foto */}
      {fotoAbierta && (
        <div className="foto-zoom-overlay" onClick={() => setFotoAbierta(null)}>
          <img src={fotoAbierta} alt="Evidencia" className="foto-zoom-img" />
          <button className="foto-zoom-cerrar" onClick={() => setFotoAbierta(null)}>✕</button>
        </div>
      )}

      {/* Panel de detalle/resolución */}
      {detalle && (
        <div className="dev-detalle-overlay" onClick={e => e.target === e.currentTarget && setDetalle(null)}>
          <div className="dev-detalle-panel">

            <div className="dev-detalle-header">
              <div>
                <h2 className="dev-detalle-titulo">Devolución #{detalle.id}</h2>
                <p className="dev-detalle-orden">{detalle.numeroOrden}</p>
              </div>
              <button className="dev-detalle-cerrar" onClick={() => setDetalle(null)}>✕</button>
            </div>

            <div className="dev-detalle-body">

              {/* Info del usuario */}
              <div className="dev-seccion">
                <h3 className="dev-seccion-titulo">Usuario</h3>
                <div className="dev-fila"><span className="dev-lbl">Nombre</span><span className="dev-val">{detalle.usuarioNombre || "—"}</span></div>
                <div className="dev-fila"><span className="dev-lbl">Correo</span><span className="dev-val">{detalle.usuarioCorreo || "—"}</span></div>
                <div className="dev-fila"><span className="dev-lbl">DNI</span><span className="dev-val">{detalle.usuarioDni || "—"}</span></div>
              </div>

              {/* Info del pedido */}
              <div className="dev-seccion">
                <h3 className="dev-seccion-titulo">Pedido</h3>
                <div className="dev-fila"><span className="dev-lbl">N° Orden</span><span className="dev-val">{detalle.numeroOrden}</span></div>
                <div className="dev-fila"><span className="dev-lbl">Total</span><span className="dev-val dev-val--total">S/. {detalle.totalPedido?.toFixed(2)}</span></div>
                <div className="dev-fila"><span className="dev-lbl">Método de pago</span>
                  <span className={`dev-val ${detalle.metodoPagoPedido === "EFECTIVO" ? "dev-val--efectivo" : ""}`}>
                    {detalle.metodoPagoPedido === "EFECTIVO" ? "Efectivo" : detalle.metodoPagoPedido}
                  </span>
                </div>
                <div className="dev-fila"><span className="dev-lbl">Fecha entrega</span><span className="dev-val">{formatFecha(detalle.fechaEntregaPedido)}</span></div>
                {/* Productos */}
                {detalle.productos?.length > 0 && (
                  <div className="dev-productos">
                    {detalle.productos.map((p, i) => (
                      <div key={i} className="dev-producto-item">
                        {p.imagenUrl && <img src={p.imagenUrl} alt={p.nombreProducto} className="dev-producto-img" />}
                        <div>
                          <p className="dev-producto-nombre">{p.nombreProducto}</p>
                          <p className="dev-producto-meta">{p.cantidad} × S/. {p.precioUnitario?.toFixed(2)}</p>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {/* Motivo y descripción */}
              <div className="dev-seccion">
                <h3 className="dev-seccion-titulo">Solicitud</h3>
                <div className="dev-fila"><span className="dev-lbl">Motivo</span><span className="dev-val">{MOTIVOS_LABEL[detalle.motivo] || detalle.motivo}</span></div>
                <div className="dev-fila"><span className="dev-lbl">Solicitada</span><span className="dev-val">{formatFecha(detalle.fechaSolicitud)}</span></div>
                {detalle.descripcion && (
                  <div className="dev-descripcion">
                    <span className="dev-lbl">Descripción del cliente</span>
                    <p>{detalle.descripcion}</p>
                  </div>
                )}
              </div>

              {/* Fotos si las hay */}
              {requiereFoto && (
                <div className="dev-seccion">
                  <h3 className="dev-seccion-titulo">📷 Evidencia fotográfica</h3>
                  {fotosDevolucion(detalle).length === 0 ? (
                    <p className="dev-sin-fotos">El cliente no adjuntó fotos.</p>
                  ) : (
                    <div className="dev-fotos-grid">
                      {fotosDevolucion(detalle).map((f, i) => (
                        <img key={i} src={f} alt={`Evidencia ${i + 1}`}
                          className="dev-foto-thumb" onClick={() => setFotoAbierta(f)} />
                      ))}
                    </div>
                  )}
                </div>
              )}

              {/* Datos bancarios si los hay */}
              {detalle.datosBancariosEnviados && (
                <div className="dev-seccion dev-seccion--bancario">
                  <h3 className="dev-seccion-titulo">🏦 Datos bancarios del cliente</h3>
                  <div className="dev-fila"><span className="dev-lbl">Banco</span><span className="dev-val">{detalle.banco}</span></div>
                  <div className="dev-fila"><span className="dev-lbl">Tipo de cuenta</span><span className="dev-val">{detalle.tipoCuenta}</span></div>
                  <div className="dev-fila"><span className="dev-lbl">CCI</span><span className="dev-val dev-val--cci">{detalle.numeroCci}</span></div>
                </div>
              )}

              {/* Resolución — solo si está PENDIENTE */}
              {detalle.estado === "PENDIENTE" && (
                <div className="dev-seccion dev-seccion--resolver">
                  <h3 className="dev-seccion-titulo">Resolver solicitud</h3>

                  <div className="dev-resolver-opciones">
                    {["APROBADA", "RECHAZADA"].map(op => (
                      <label key={op} className={`dev-resolver-opcion ${formRes.estado === op ? "seleccionado" : ""} ${op === "APROBADA" ? "verde" : "rojo"}`}>
                        <input type="radio" name="resEstado" value={op}
                          checked={formRes.estado === op}
                          onChange={() => setFormRes(f => ({ ...f, estado: op }))} />
                        <span>{op === "APROBADA" ? "Aprobar" : "Rechazar"}</span>
                      </label>
                    ))}
                  </div>

                  {formRes.estado === "APROBADA" && (
                    <div className="dev-campo">
                      <label className="dev-lbl">Tipo de resolución <span style={{color:"#e05252"}}>*</span></label>
                      <div className="dev-resolver-opciones" style={{marginTop:6}}>
                        {["REEMBOLSO", "CAMBIO"].map(op => (
                          <label key={op} className={`dev-resolver-opcion ${formRes.tipoResolucion === op ? "seleccionado" : ""}`}>
                            <input type="radio" name="tipoRes" value={op}
                              checked={formRes.tipoResolucion === op}
                              onChange={() => setFormRes(f => ({ ...f, tipoResolucion: op }))} />
                            <span>{op === "REEMBOLSO" ? "💳 Reembolso" : "🔄 Cambio de producto"}</span>
                          </label>
                        ))}
                      </div>
                      {detalle.metodoPagoPedido === "EFECTIVO" && formRes.tipoResolucion === "REEMBOLSO" && (
                        <div className="dev-aviso-efectivo">
                          El cliente pagó en efectivo. Al aprobar con reembolso, se le pedirán sus datos bancarios para hacer una transferencia.
                        </div>
                      )}
                    </div>
                  )}

                  <div className="dev-campo">
                    <label className="dev-lbl">Comentario para el cliente <span style={{color:"#aaa",fontWeight:400}}>(opcional)</span></label>
                    <textarea className="dev-textarea" rows={3}
                      placeholder="Ej: Hemos validado el estado del producto y procedemos con el reembolso..."
                      value={formRes.comentarioAdmin}
                      onChange={e => setFormRes(f => ({ ...f, comentarioAdmin: e.target.value }))}
                      maxLength={500}
                    />
                  </div>

                  {errorRes && <div className="dev-error">⚠️ {errorRes}</div>}

                  <button className="dev-btn-resolver" onClick={resolver} disabled={resolviendo || !formRes.estado}>
                    {resolviendo ? "Procesando..." : "Confirmar resolución"}
                  </button>
                </div>
              )}

              {/* Si ya fue resuelta */}
              {detalle.estado !== "PENDIENTE" && (
                <div className="dev-seccion">
                  <h3 className="dev-seccion-titulo">✅ Resolución</h3>
                  <div className="dev-fila"><span className="dev-lbl">Estado</span>
                    <span className="dev-val" style={{ color: ESTADO_STYLE[detalle.estado]?.color, fontWeight:700 }}>
                      {ESTADO_STYLE[detalle.estado]?.label}
                    </span>
                  </div>
                  {detalle.tipoResolucion && (
                    <div className="dev-fila"><span className="dev-lbl">Tipo</span><span className="dev-val">{detalle.tipoResolucion}</span></div>
                  )}
                  {detalle.comentarioAdmin && (
                    <div className="dev-descripcion"><span className="dev-lbl">Comentario enviado</span><p>{detalle.comentarioAdmin}</p></div>
                  )}
                  <div className="dev-fila"><span className="dev-lbl">Resuelta el</span><span className="dev-val">{formatFecha(detalle.fechaResolucion)}</span></div>
                </div>
              )}

            </div>
          </div>
        </div>
      )}

      {/* ── TABLA PRINCIPAL ─────────────────────────────────────────────────── */}
      <div className="dev-page-header">
        <h1 className="admin-page-title">↩ Devoluciones</h1>
      </div>

      <div className="dev-filtros">
        {FILTROS.map(f => (
          <button key={f} className={`dev-filtro-btn ${filtro === f ? "active" : ""}`}
            onClick={() => setFiltro(f)}>
            {f}
          </button>
        ))}
      </div>

      {toast   && <div className="admin-toast">{toast}</div>}
      {loading && <div className="admin-loading">Cargando devoluciones...</div>}
      {error   && <div className="admin-error">{error}</div>}

      {!loading && !error && devoluciones.length === 0 && (
        <div className="admin-empty">No hay devoluciones {filtro !== "TODAS" ? `con estado ${filtro}` : "registradas"}.</div>
      )}

      {!loading && devoluciones.length > 0 && (
        <div className="dev-tabla-wrap">
          <table className="dev-tabla">
            <thead>
              <tr>
                <th>Orden</th>
                <th>Cliente</th>
                <th>Motivo</th>
                <th>Método pago</th>
                <th>Solicitada</th>
                <th>Estado</th>
                <th>Fotos</th>
                <th>Acción</th>
              </tr>
            </thead>
            <tbody>
              {devoluciones.map(d => {
                const est   = ESTADO_STYLE[d.estado] || { bg: "#f5f5f5", color: "#666", label: d.estado };
                const fotos = [d.foto1, d.foto2, d.foto3].filter(Boolean);
                return (
                  <tr key={d.id}>
                    <td><span className="dev-orden-chip">{d.numeroOrden}</span></td>
                    <td>
                      <p className="dev-nombre">{d.usuarioNombre || "—"}</p>
                      <p className="dev-correo">{d.usuarioCorreo || "—"}</p>
                    </td>
                    <td className="dev-motivo">{MOTIVOS_LABEL[d.motivo] || d.motivo}</td>
                    <td>
                      <span className={`dev-metodo-badge ${d.metodoPagoPedido === "EFECTIVO" ? "dev-metodo-badge--efectivo" : ""}`}>
                        {d.metodoPagoPedido === "EFECTIVO" ? " Efectivo" : d.metodoPagoPedido || "—"}
                      </span>
                    </td>
                    <td className="dev-fecha">{formatFecha(d.fechaSolicitud)}</td>
                    <td>
                      <span className="dev-estado-badge"
                        style={{ background: est.bg + "cc", color: est.color, border: `1px solid ${est.color}44` }}>
                        {est.label}
                      </span>
                    </td>
                    <td>
                      {fotos.length > 0 ? (
                        <div className="dev-fotos-mini">
                          {fotos.map((f, i) => (
                            <img key={i} src={f} alt="" className="dev-foto-mini"
                              onClick={() => setFotoAbierta(f)} />
                          ))}
                        </div>
                      ) : <span className="dev-sin-fotos-mini">—</span>}
                    </td>
                    <td>
                      <button className="dev-btn-ver" onClick={() => abrirDetalle(d)}>
                        Ver detalle
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}