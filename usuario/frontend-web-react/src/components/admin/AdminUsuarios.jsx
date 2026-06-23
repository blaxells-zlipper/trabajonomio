import { useState, useEffect } from "react";
import "../../styles/admin/AdminUsuarios.css";

const API = "http://localhost:8081";

function formatFecha(f) {
  if (!f) return "—";
  return new Date(f).toLocaleDateString("es-PE", {
    day: "2-digit", month: "short", year: "numeric",
  });
}

export default function AdminUsuarios() {
  const [usuarios,       setUsuarios]       = useState([]);
  const [loading,        setLoading]        = useState(true);
  const [error,          setError]          = useState("");
  const [toast,          setToast]          = useState("");
  const [busqueda,       setBusqueda]       = useState("");
  const [toggling,       setToggling]       = useState(null);  // id siendo toggled

  // Modal historial
  const [historialModal,  setHistorialModal]  = useState(false);
  const [usuarioSel,      setUsuarioSel]      = useState(null);
  const [historial,       setHistorial]       = useState([]);
  const [loadingHistorial,setLoadingHistorial] = useState(false);

  const mostrarToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(""), 3500);
  };

  // ── Cargar usuarios ────────────────────────────────────────────────────────
  const cargarUsuarios = async (q = "") => {
    setLoading(true);
    setError("");
    try {
      const url = q.trim()
        ? `${API}/usuarios/admin?q=${encodeURIComponent(q.trim())}`
        : `${API}/usuarios/admin`;
      const res  = await fetch(url);
      const data = await res.json();
      if (!res.ok) { setError(data.error || "Error al cargar usuarios"); return; }
      setUsuarios(Array.isArray(data) ? data : []);
    } catch {
      setError("No se pudo conectar con el servidor");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { cargarUsuarios(); }, []);

  // Búsqueda con debounce sencillo
  useEffect(() => {
    const timer = setTimeout(() => cargarUsuarios(busqueda), 350);
    return () => clearTimeout(timer);
  }, [busqueda]);

  // ── Toggle activo/inactivo ─────────────────────────────────────────────────
  const toggleActivo = async (usuario) => {
    setToggling(usuario.id);
    try {
      const res  = await fetch(`${API}/usuarios/admin/${usuario.id}/toggle-activo`, {
        method: "PATCH",
      });
      const data = await res.json();
      if (!res.ok) { mostrarToast(`❌ ${data.error || "Error al cambiar estado"}`); return; }
      mostrarToast(data.activo ? "✅ Cuenta activada" : "⏸ Cuenta desactivada");
      cargarUsuarios(busqueda);
    } catch {
      mostrarToast("❌ Error de conexión");
    } finally {
      setToggling(null);
    }
  };

  // ── Ver historial ──────────────────────────────────────────────────────────
  const verHistorial = async (usuario) => {
    setUsuarioSel(usuario);
    setHistorialModal(true);
    setHistorial([]);
    setLoadingHistorial(true);
    try {
      const res  = await fetch(`${API}/usuarios/admin/${usuario.id}/historial`);
      const data = await res.json();
      setHistorial(Array.isArray(data) ? data : []);
    } catch {
      setHistorial([]);
    } finally {
      setLoadingHistorial(false);
    }
  };

  const cerrarHistorial = () => {
    setHistorialModal(false);
    setUsuarioSel(null);
    setHistorial([]);
  };

  const colorEstado = {
    PENDIENTE: "#f59e0b",
    ENVIADO:   "#3b82f6",
    ENTREGADO: "#10b981",
    CANCELADO: "#ef4444",
  };

  // ── Render ─────────────────────────────────────────────────────────────────
  return (
    <div className="admin-usuarios">

      {/* Cabecera */}
      <div className="usuarios-page-header">
        <h1 className="admin-page-title">Gestión de usuarios</h1>
        <span className="usuarios-total">{usuarios.length} usuario{usuarios.length !== 1 ? "s" : ""}</span>
      </div>

      {/* Buscador */}
      <div className="usuarios-buscador-wrap">
        <span className="usuarios-buscador-icon"></span>
        <input
          className="usuarios-buscador"
          type="text"
          placeholder="Buscar por nombre, apellidos o correo..."
          value={busqueda}
          onChange={(e) => setBusqueda(e.target.value)}
        />
        {busqueda && (
          <button className="usuarios-buscador-clear" onClick={() => setBusqueda("")}>✕</button>
        )}
      </div>

      {toast   && <div className="admin-toast">{toast}</div>}
      {loading && <div className="admin-loading">Cargando usuarios...</div>}
      {error   && <div className="admin-error">{error}</div>}

      {!loading && !error && usuarios.length === 0 && (
        <div className="admin-empty">
          {busqueda ? `No se encontraron usuarios para "${busqueda}"` : "No hay usuarios registrados aún."}
        </div>
      )}

      {!loading && usuarios.length > 0 && (
        <div className="usuarios-tabla-wrap">
          <table className="usuarios-tabla">
            <thead>
              <tr>
                <th>ID</th>
                <th>Nombre</th>
                <th>Correo</th>
                <th>Teléfono</th>
                <th>DNI</th>
                <th>Estado</th>
                <th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              {usuarios.map((u) => (
                <tr key={u.id} className={!u.activo ? "usuario-fila--inactivo" : ""}>
                  <td className="usuarios-id">#{u.id}</td>
                  <td>
                    <div className="usuario-nombre">{u.nombre} {u.apellidos}</div>
                    {u.fechaNacimiento && (
                      <small className="usuario-fnac"> {formatFecha(u.fechaNacimiento)}</small>
                    )}
                  </td>
                  <td className="usuario-correo">{u.correo}</td>
                  <td>{u.telefono || <span className="usuario-vacio">—</span>}</td>
                  <td>{u.dni     || <span className="usuario-vacio">—</span>}</td>
                  <td>
                    <span
                      className="usuario-estado-badge"
                      style={{
                        background: u.activo ? "#10b98122" : "#6b728022",
                        color:      u.activo ? "#10b981"   : "#9ca3af",
                        border:     `1px solid ${u.activo ? "#10b98155" : "#6b728055"}`,
                      }}
                    >
                      {u.activo ? "Activo" : "Inactivo"}
                    </span>
                  </td>
                  <td>
                    <div className="usuario-acciones">
                      {/* Ver historial */}
                      <button
                        className="usuario-btn-historial"
                        onClick={() => verHistorial(u)}
                        title="Ver historial de compras"
                      >
                        Historial
                      </button>
                      {/* Toggle activo */}
                      <button
                        className={`usuario-btn-toggle ${u.activo ? "usuario-btn-toggle--off" : "usuario-btn-toggle--on"}`}
                        onClick={() => toggleActivo(u)}
                        disabled={toggling === u.id}
                        title={u.activo ? "Desactivar cuenta" : "Activar cuenta"}
                      >
                        {toggling === u.id ? "..." : u.activo ? "⏸ Desactivar" : "▶ Activar"}
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {historialModal && usuarioSel && (
        <div className="historial-modal-overlay" onClick={(e) => e.target === e.currentTarget && cerrarHistorial()}>
          <div className="historial-modal">

            <div className="historial-modal-header">
              <div>
                <h2>🛍 Historial de compras</h2>
                <p className="historial-modal-sub">
                  {usuarioSel.nombre} {usuarioSel.apellidos}
                  <span className="historial-modal-correo"> · {usuarioSel.correo}</span>
                </p>
              </div>
              <button className="historial-modal-cerrar" onClick={cerrarHistorial}>✕</button>
            </div>

            <div className="historial-modal-body">
              {loadingHistorial && <div className="admin-loading">Cargando historial...</div>}

              {!loadingHistorial && historial.length === 0 && (
                <div className="admin-empty">Este usuario no tiene pedidos registrados.</div>
              )}

              {!loadingHistorial && historial.map((pedido) => (
                <div key={pedido.id} className="historial-pedido-card">
                  <div className="historial-pedido-header">
                    <div className="historial-pedido-info">
                      <span className="historial-orden">{pedido.numeroOrden}</span>
                      <span className="historial-fecha">
                        {new Date(pedido.fecha).toLocaleDateString("es-PE", {
                          day: "2-digit", month: "short", year: "numeric",
                          hour: "2-digit", minute: "2-digit",
                        })}
                      </span>
                    </div>
                    <div className="historial-pedido-derecha">
                      <span
                        className="historial-estado-badge"
                        style={{ backgroundColor: colorEstado[pedido.estado] || "#6b7280" }}
                      >
                        {pedido.estado}
                      </span>
                      <span className="historial-total">S/ {pedido.total?.toFixed(2)}</span>
                    </div>
                  </div>

                  {pedido.items && pedido.items.length > 0 && (
                    <div className="historial-items">
                      {pedido.items.map((item) => (
                        <div key={item.id} className="historial-item">
                          <img
                            src={item.producto?.imagenUrl}
                            alt={item.producto?.nombre}
                            className="historial-item-img"
                          />
                          <span className="historial-item-nombre">{item.producto?.nombre}</span>
                          <span className="historial-item-cant">x{item.cantidad}</span>
                          <span className="historial-item-precio">
                            S/ {item.precioUnitario?.toFixed(2)}
                          </span>
                        </div>
                      ))}
                    </div>
                  )}

                  <div className="historial-pedido-footer">
                    <span> {pedido.metodoPago}</span>
                    <span> {pedido.direccionEnvio}</span>
                    {pedido.cuponAplicado && (
                      <span>🎟 Cupón: {pedido.cuponAplicado} (−S/ {pedido.descuentoAplicado?.toFixed(2)})</span>
                    )}
                  </div>
                </div>
              ))}
            </div>

          </div>
        </div>
      )}
    </div>
  );
}