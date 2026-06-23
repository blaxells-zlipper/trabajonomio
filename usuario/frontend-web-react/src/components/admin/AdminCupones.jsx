import { useState, useEffect } from "react";
import "../../styles/admin/AdminCupones.css";

const API = "http://localhost:8081";

const CUPON_VACIO = {
  codigo:          "",
  porcentaje:      "",
  fechaInicio:     "",
  fechaExpiracion: "",
  descripcion:     "",
  limiteUsos:      "",
};

function formatFecha(iso) {
  if (!iso) return "—";
  return new Date(iso).toLocaleDateString("es-PE", {
    day: "2-digit", month: "short", year: "numeric",
  });
}

function estadoCupon(cupon) {
  const ahora = new Date();
  if (!cupon.activo)                              return { label: "Inactivo",  color: "#6b7280" };
  if (new Date(cupon.fechaExpiracion) < ahora)    return { label: "Vencido",   color: "#ef4444" };
  if (new Date(cupon.fechaInicio) > ahora)        return { label: "Pendiente", color: "#f59e0b" };
  return                                                 { label: "Activo",    color: "#10b981" };
}

export default function AdminCupones() {
  const [cupones,       setCupones]       = useState([]);
  const [loading,       setLoading]       = useState(true);
  const [error,         setError]         = useState("");
  const [toast,         setToast]         = useState("");
  const [modalAbierto,  setModalAbierto]  = useState(false); // "crear" | "editar" | false
  const [cuponEditando, setCuponEditando] = useState(null);  // cupón completo al editar
  const [form,          setForm]          = useState(CUPON_VACIO);
  const [guardando,     setGuardando]     = useState(false);
  const [formError,     setFormError]     = useState("");
  const [toggling,      setToggling]      = useState(null);  // id del cupón siendo toggled

  const mostrarToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(""), 3500);
  };

  const cargarCupones = async () => {
    setLoading(true);
    setError("");
    try {
      const res  = await fetch(`${API}/cupones/admin`);
      const data = await res.json();
      if (!res.ok) { setError(data.error || "Error al cargar cupones"); return; }
      setCupones(Array.isArray(data) ? data : []);
    } catch {
      setError("No se pudo conectar con el servidor");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { cargarCupones(); }, []);

  const abrirCrear = () => {
    setForm(CUPON_VACIO);
    setCuponEditando(null);
    setFormError("");
    setModalAbierto("crear");
  };

  const abrirEditar = (cupon) => {
    setCuponEditando(cupon);
    setForm({
      codigo:          cupon.codigo,
      porcentaje:      cupon.porcentaje.toString(),
      fechaInicio:     cupon.fechaInicio?.slice(0, 16),     // "yyyy-MM-ddTHH:mm"
      fechaExpiracion: cupon.fechaExpiracion?.slice(0, 16),
      descripcion:     cupon.descripcion || "",
      limiteUsos:      cupon.limiteUsos != null ? cupon.limiteUsos.toString() : "",
    });
    setFormError("");
    setModalAbierto("editar");
  };

  const cerrarModal = () => {
    setModalAbierto(false);
    setCuponEditando(null);
    setFormError("");
  };

  const handleChange = (e) =>
    setForm(f => ({ ...f, [e.target.name]: e.target.value }));

  const validarForm = () => {
    if (!form.codigo.trim())          return "El código es obligatorio.";
    if (!form.porcentaje)             return "El porcentaje es obligatorio.";
    const p = Number(form.porcentaje);
    if (isNaN(p) || p < 1 || p > 100) return "El porcentaje debe estar entre 1 y 100.";
    if (!form.fechaInicio)            return "La fecha de inicio es obligatoria.";
    if (!form.fechaExpiracion)        return "La fecha de expiración es obligatoria.";
    if (new Date(form.fechaExpiracion) <= new Date(form.fechaInicio))
      return "La fecha de expiración debe ser posterior a la de inicio.";
    return null;
  };

  const guardar = async () => {
    const err = validarForm();
    if (err) { setFormError(err); return; }

    setGuardando(true);
    setFormError("");

    const body = {
      codigo:          form.codigo.toUpperCase().trim(),
      porcentaje:      parseInt(form.porcentaje),
      fechaInicio:     form.fechaInicio + ":00",     // añadir segundos para LocalDateTime
      fechaExpiracion: form.fechaExpiracion + ":00",
      descripcion:     form.descripcion.trim() || null,
      limiteUsos:      form.limiteUsos ? parseInt(form.limiteUsos) : null,
    };

    try {
      const url    = modalAbierto === "editar"
        ? `${API}/cupones/admin/${cuponEditando.id}`
        : `${API}/cupones/admin`;
      const method = modalAbierto === "editar" ? "PUT" : "POST";

      const res  = await fetch(url, {
        method,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
      });
      const data = await res.json();

      if (!res.ok) {
        setFormError(data.error || "Error al guardar el cupón.");
        return;
      }

      mostrarToast(modalAbierto === "editar"
        ? `✅ Cupón "${data.codigo}" actualizado`
        : `✅ Cupón "${data.codigo}" creado correctamente`
      );
      cerrarModal();
      cargarCupones();
    } catch {
      setFormError("Error de conexión. Intenta nuevamente.");
    } finally {
      setGuardando(false);
    }
  };

  const toggleActivo = async (cupon) => {
    setToggling(cupon.id);
    try {
      const res  = await fetch(`${API}/cupones/admin/${cupon.id}/toggle`, { method: "PATCH" });
      const data = await res.json();
      if (!res.ok) { mostrarToast(`❌ ${data.error || "Error al cambiar estado"}`); return; }
      mostrarToast(data.activo ? `✅ Cupón activado` : `⏸ Cupón desactivado`);
      cargarCupones();
    } catch {
      mostrarToast("❌ Error de conexión");
    } finally {
      setToggling(null);
    }
  };

  const eliminar = async (cupon) => {
    if (!window.confirm(`¿Eliminar el cupón "${cupon.codigo}"? Esta acción no se puede deshacer.`)) return;
    try {
      const res  = await fetch(`${API}/cupones/admin/${cupon.id}`, { method: "DELETE" });
      const data = await res.json();
      if (!res.ok) { mostrarToast(`❌ ${data.error || "Error al eliminar"}`); return; }
      mostrarToast(`🗑 Cupón "${cupon.codigo}" eliminado`);
      cargarCupones();
    } catch {
      mostrarToast("❌ Error de conexión");
    }
  };

  return (
    <div className="admin-cupones">
      <div className="cupones-page-header">
        <h1 className="admin-page-title">Gestión de cupones</h1>
        <button className="cupones-btn-crear" onClick={abrirCrear}>
          + Nuevo cupón
        </button>
      </div>

      {toast   && <div className="admin-toast">{toast}</div>}
      {loading && <div className="admin-loading">Cargando cupones...</div>}
      {error   && <div className="admin-error">{error}</div>}

      {!loading && !error && cupones.length === 0 && (
        <div className="admin-empty">
          No hay cupones creados aún. ¡Crea el primero!
        </div>
      )}

      {!loading && cupones.length > 0 && (
        <div className="cupones-tabla-wrap">
          <table className="cupones-tabla">
            <thead>
              <tr>
                <th>Código</th>
                <th>Descuento</th>
                <th>Vigencia</th>
                <th>Usos</th>
                <th>Descripción</th>
                <th>Estado</th>
                <th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              {cupones.map(cupon => {
                const est = estadoCupon(cupon);
                return (
                  <tr key={cupon.id}>
                    <td>
                      <span className="cupon-codigo-chip">{cupon.codigo}</span>
                    </td>
                    <td className="cupon-porcentaje">{cupon.porcentaje}%</td>
                    <td className="cupon-vigencia">
                      <span>{formatFecha(cupon.fechaInicio)}</span>
                      <span className="cupon-vigencia-sep">→</span>
                      <span>{formatFecha(cupon.fechaExpiracion)}</span>
                    </td>
                    <td className="cupon-usos">
                      {cupon.vecesUsado}
                      {cupon.limiteUsos != null && (
                        <span className="cupon-limite"> / {cupon.limiteUsos}</span>
                      )}
                    </td>
                    <td className="cupon-descripcion">
                      {cupon.descripcion || <span className="cupon-sin-desc">—</span>}
                    </td>
                    <td>
                      <span className="cupon-estado-badge"
                        style={{ background: est.color + "22", color: est.color, border: `1px solid ${est.color}55` }}>
                        {est.label}
                      </span>
                    </td>
                    <td>
                      <div className="cupon-acciones">
                        {/* Toggle activo/inactivo */}
                        <button
                          className={`cupon-btn-toggle ${cupon.activo ? "cupon-btn-toggle--off" : "cupon-btn-toggle--on"}`}
                          onClick={() => toggleActivo(cupon)}
                          disabled={toggling === cupon.id}
                          title={cupon.activo ? "Desactivar" : "Activar"}
                        >
                          {toggling === cupon.id ? "..." : cupon.activo ? "⏸" : "▶"}
                        </button>
                        {/* Editar */}
                        <button
                          className="cupon-btn-editar"
                          onClick={() => abrirEditar(cupon)}
                          title="Editar cupón"
                        >
                          ✏️
                        </button>
                        {/* Eliminar */}
                        <button
                          className="cupon-btn-eliminar"
                          onClick={() => eliminar(cupon)}
                          title="Eliminar cupón"
                        >
                          🗑
                        </button>
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      {/* ── Modal crear / editar ──────────────────────────────────────────── */}
      {modalAbierto && (
        <div className="cupon-modal-overlay" onClick={e => e.target === e.currentTarget && cerrarModal()}>
          <div className="cupon-modal">

            <div className="cupon-modal-header">
              <h2>{modalAbierto === "editar" ? "Editar cupón" : "Nuevo cupón"}</h2>
              <button className="cupon-modal-cerrar" onClick={cerrarModal}>✕</button>
            </div>

            <div className="cupon-modal-body">

              <div className="cupon-form-fila">
                <div className="cupon-form-campo">
                  <label>Código <span className="req">*</span></label>
                  <input
                    name="codigo"
                    value={form.codigo}
                    onChange={handleChange}
                    placeholder="Ej: TECHNO20"
                    maxLength={50}
                    style={{ textTransform: "uppercase" }}
                    disabled={modalAbierto === "editar"} // no se cambia el código al editar
                  />
                  {modalAbierto === "editar" && (
                    <small className="cupon-hint">El código no puede modificarse.</small>
                  )}
                </div>
                <div className="cupon-form-campo cupon-form-campo--sm">
                  <label>Descuento (%) <span className="req">*</span></label>
                  <input
                    name="porcentaje"
                    type="number"
                    min={1} max={100}
                    value={form.porcentaje}
                    onChange={handleChange}
                    placeholder="Ej: 20"
                  />
                </div>
              </div>

              <div className="cupon-form-fila">
                <div className="cupon-form-campo">
                  <label>Fecha de inicio <span className="req">*</span></label>
                  <input
                    name="fechaInicio"
                    type="datetime-local"
                    value={form.fechaInicio}
                    onChange={handleChange}
                  />
                </div>
                <div className="cupon-form-campo">
                  <label>Fecha de expiración <span className="req">*</span></label>
                  <input
                    name="fechaExpiracion"
                    type="datetime-local"
                    value={form.fechaExpiracion}
                    onChange={handleChange}
                  />
                </div>
              </div>

              <div className="cupon-form-campo">
                <label>Límite de usos <span className="cupon-opcional">(opcional — vacío = sin límite)</span></label>
                <input
                  name="limiteUsos"
                  type="number"
                  min={1}
                  value={form.limiteUsos}
                  onChange={handleChange}
                  placeholder="Ej: 100"
                />
              </div>

              <div className="cupon-form-campo">
                <label>Descripción interna <span className="cupon-opcional">(opcional)</span></label>
                <input
                  name="descripcion"
                  value={form.descripcion}
                  onChange={handleChange}
                  placeholder="Ej: Campaña de lanzamiento Julio 2025"
                  maxLength={200}
                />
              </div>

              {formError && (
                <div className="cupon-form-error">⚠️ {formError}</div>
              )}
            </div>

            <div className="cupon-modal-footer">
              <button className="cupon-btn-cancelar" onClick={cerrarModal}>
                Cancelar
              </button>
              <button className="cupon-btn-guardar" onClick={guardar} disabled={guardando}>
                {guardando
                  ? "Guardando..."
                  : modalAbierto === "editar" ? "Guardar cambios" : "Crear cupón"}
              </button>
            </div>

          </div>
        </div>
      )}
    </div>
  );
}