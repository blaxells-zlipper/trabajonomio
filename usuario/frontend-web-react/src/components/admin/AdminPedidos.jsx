import { useState, useEffect } from "react";
import "../../styles/admin/AdminPedidos.css";

const DJANGO_URL = "http://localhost:8000";
const ESTADOS    = ["TODOS", "PENDIENTE", "ENVIADO", "ENTREGADO", "CANCELADO"];

export default function AdminPedidos() {
  const [pedidos,         setPedidos]         = useState([]);
  const [loading,         setLoading]         = useState(true);
  const [error,           setError]           = useState("");
  const [toast,           setToast]           = useState("");
  const [filtroEstado,    setFiltroEstado]    = useState("TODOS");
  const [actualizando,    setActualizando]    = useState(null);

  const token = localStorage.getItem("adminToken");

  const mostrarToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(""), 3000);
  };

  const cargarPedidos = async (estado) => {
    setLoading(true);
    setError("");
    try {
      let url = `${DJANGO_URL}/api/admin/pedidos/`;
      if (estado && estado !== "TODOS") url += `?estado=${estado}`;

      const res  = await fetch(url, {
        headers: { Authorization: `Bearer ${token}` },
      });
      const data = await res.json();
      if (!res.ok) { setError(data.error || "Error al cargar pedidos"); return; }
      setPedidos(data);
    } catch {
      setError("No se pudo conectar con el servidor");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { cargarPedidos(filtroEstado); }, [filtroEstado]);

  const actualizarEstado = async (pedidoId, nuevoEstado) => {
    setActualizando(pedidoId);
    try {
      const res = await fetch(`${DJANGO_URL}/api/admin/pedidos/${pedidoId}/estado/`, {
        method:  "PATCH",
        headers: {
          "Content-Type": "application/json",
          Authorization:  `Bearer ${token}`,
        },
        body: JSON.stringify({ estado: nuevoEstado }),
      });
      const data = await res.json();
      if (!res.ok) { mostrarToast(`❌ ${data.error || "Error al actualizar"}`); return; }
      mostrarToast("✅ Estado actualizado — se notificó al usuario por correo");
      cargarPedidos(filtroEstado);
    } catch {
      mostrarToast("❌ Error de conexión");
    } finally {
      setActualizando(null);
    }
  };

  const colorEstado = {
    PENDIENTE:  "#f59e0b",
    ENVIADO:    "#3b82f6",
    ENTREGADO:  "#10b981",
    CANCELADO:  "#ef4444",
  };

  return (
    <div className="admin-pedidos">
      <h1 className="admin-page-title">Gestión de pedidos</h1>

      <div className="pedidos-filtros">
        {ESTADOS.map((e) => (
          <button
            key={e}
            onClick={() => setFiltroEstado(e)}
            className={`pedidos-filtro-btn ${filtroEstado === e ? "active" : ""}`}
          >
            {e}
          </button>
        ))}
      </div>

      {toast   && <div className="admin-toast">{toast}</div>}
      {loading && <div className="admin-loading">Cargando pedidos...</div>}
      {error   && <div className="admin-error">{error}</div>}

      {!loading && pedidos.length === 0 && (
        <div className="admin-empty">No hay pedidos con ese estado</div>
      )}

      {!loading && pedidos.map((pedido) => (
        <div key={pedido.id} className="pedido-card">
          <div className="pedido-card-header">
            <div>
              <span className="pedido-orden">{pedido.numeroOrden}</span>
              <span className="pedido-fecha">
                {new Date(pedido.fecha).toLocaleDateString("es-PE", {
                  day: "2-digit", month: "short", year: "numeric",
                  hour: "2-digit", minute: "2-digit",
                })}
              </span>
            </div>
            <span
              className="pedido-estado-badge"
              style={{ backgroundColor: colorEstado[pedido.estado] || "#6b7280" }}
            >
              {pedido.estado}
            </span>
          </div>

          <div className="pedido-card-body">
            <div className="pedido-info">
              <span>Usuario ID: {pedido.usuarioId}</span>
              <span>{pedido.direccionEnvio}</span>
              <span>{pedido.metodoPago}</span>
              <span className="pedido-total">S/ {pedido.total?.toFixed(2)}</span>
            </div>

            {pedido.items && pedido.items.length > 0 && (
              <div className="pedido-items">
                {pedido.items.map((item) => (
                  <div key={item.id} className="pedido-item">
                    <img src={item.producto?.imagenUrl} alt={item.producto?.nombre} />
                    <span>{item.producto?.nombre}</span>
                    <span>x{item.cantidad}</span>
                    <span>S/ {item.precioUnitario?.toFixed(2)}</span>
                  </div>
                ))}
              </div>
            )}

            <div className="pedido-cambiar-estado">
              <label>Cambiar estado:</label>
              <select
                defaultValue=""
                onChange={(e) => {
                  if (e.target.value) actualizarEstado(pedido.id, e.target.value);
                }}
                disabled={actualizando === pedido.id}
              >
                <option value="" disabled>Seleccionar...</option>
                {["PENDIENTE", "ENVIADO", "ENTREGADO", "CANCELADO"]
                  .filter((e) => e !== pedido.estado)
                  .map((e) => (
                    <option key={e} value={e}>{e}</option>
                  ))}
              </select>
              {actualizando === pedido.id && <span className="pedido-actualizando">Actualizando...</span>}
            </div>
          </div>
        </div>
      ))}
    </div>
  );
}