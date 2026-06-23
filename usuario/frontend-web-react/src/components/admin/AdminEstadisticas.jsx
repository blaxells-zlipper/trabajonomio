import { useState, useEffect } from "react";
import "../../styles/admin/AdminEstadisticas.css";

const DJANGO_URL = "http://localhost:8000";

export default function AdminEstadisticas() {
  const [stats,   setStats]   = useState(null);
  const [loading, setLoading] = useState(true);
  const [error,   setError]   = useState("");
  const [fechaInicio, setFechaInicio] = useState("");
  const [fechaFin,    setFechaFin]    = useState("");

  const token = localStorage.getItem("adminToken");

  const cargarStats = async () => {
    setLoading(true);
    setError("");
    try {
      let url = `${DJANGO_URL}/api/admin/stats/ventas/`;
      const params = [];
      if (fechaInicio) params.push(`fechaInicio=${fechaInicio}`);
      if (fechaFin)    params.push(`fechaFin=${fechaFin}`);
      if (params.length) url += "?" + params.join("&");

      const res  = await fetch(url, {
        headers: { Authorization: `Bearer ${token}` },
      });
      const data = await res.json();
      if (!res.ok) { setError(data.error || "Error al cargar estadísticas"); return; }
      setStats(data);
    } catch {
      setError("No se pudo conectar con el servidor");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { cargarStats(); }, []);

  const variacion = stats
    ? stats.totalPeriodoAnterior > 0
      ? (((stats.totalPeriodoActual - stats.totalPeriodoAnterior) / stats.totalPeriodoAnterior) * 100).toFixed(1)
      : null
    : null;

  return (
    <div className="admin-stats">
      <h1 className="admin-page-title">Estadísticas de ventas</h1>

      <div className="stats-filtros">
        <div className="stats-filtro-group">
          <label>Desde</label>
          <input type="date" value={fechaInicio} onChange={(e) => setFechaInicio(e.target.value)} />
        </div>
        <div className="stats-filtro-group">
          <label>Hasta</label>
          <input type="date" value={fechaFin} onChange={(e) => setFechaFin(e.target.value)} />
        </div>
        <button onClick={cargarStats} className="stats-filtro-btn">
          Aplicar filtro
        </button>
        <button onClick={() => { setFechaInicio(""); setFechaFin(""); setTimeout(cargarStats, 0); }} className="stats-filtro-btn secondary">
          Limpiar
        </button>
      </div>

      {loading && <div className="admin-loading">Cargando estadísticas...</div>}
      {error   && <div className="admin-error">{error}</div>}

      {stats && !loading && (
        <>
          <div className="stats-cards">
            <div className="stats-card">
              <div className="stats-card-label">Ventas período actual</div>
              <div className="stats-card-value">
                S/ {stats.totalPeriodoActual.toLocaleString("es-PE", { minimumFractionDigits: 2 })}
              </div>
              {variacion !== null && (
                <div className={`stats-card-variacion ${variacion >= 0 ? "positivo" : "negativo"}`}>
                  {variacion >= 0 ? "▲" : "▼"} {Math.abs(variacion)}% vs período anterior
                </div>
              )}
            </div>

            <div className="stats-card">
              <div className="stats-card-label">Ventas período anterior</div>
              <div className="stats-card-value">
                S/ {stats.totalPeriodoAnterior.toLocaleString("es-PE", { minimumFractionDigits: 2 })}
              </div>
            </div>

            <div className="stats-card">
              <div className="stats-card-label">Total de pedidos</div>
              <div className="stats-card-value">{stats.cantidadPedidos}</div>
            </div>
          </div>

          <div className="stats-top-productos">
            <h2>Top 5 productos más vendidos</h2>
            {stats.topProductosMasVendidos.length === 0 ? (
              <p className="stats-empty">Sin datos para este período</p>
            ) : (
              <table className="stats-tabla">
                <thead>
                  <tr>
                    <th>#</th>
                    <th>Producto</th>
                    <th>Unidades vendidas</th>
                  </tr>
                </thead>
                <tbody>
                  {stats.topProductosMasVendidos.map((p, i) => (
                    <tr key={p.productoId}>
                      <td><span className="stats-rank">{i + 1}</span></td>
                      <td>{p.nombre}</td>
                      <td><strong>{p.cantidadVendida}</strong></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </>
      )}
    </div>
  );
}