import { useEffect, useState } from "react";
import "../../styles/admin/AdminRecomendaciones.css";

function AdminRecomendaciones() {
  const [config, setConfig]       = useState(null);
  const [cargando, setCargando]   = useState(true);
  const [guardando, setGuardando] = useState(false);
  const [mensaje, setMensaje]     = useState(null); // { tipo: 'ok'|'error', texto }

  const totalPesos = config
    ? (config.pesoPedidos   || 0)
    + (config.pesoFavoritos || 0)
    + (config.pesoVisitas   || 0)
    + (config.pesoResenas   || 0)
    : 0;

  useEffect(() => {
    fetch("http://localhost:8081/recomendaciones/config")
      .then((r) => r.json())
      .then((data) => { setConfig(data); setCargando(false); })
      .catch(() => { setCargando(false); setMensaje({ tipo: "error", texto: "No se pudo cargar la configuración." }); });
  }, []);

  const handleChange = (campo, valor) => {
    setConfig((prev) => ({ ...prev, [campo]: valor }));
  };

  const handleGuardar = async () => {
    if (totalPesos === 0) {
      setMensaje({ tipo: "error", texto: "La suma de pesos no puede ser 0." });
      return;
    }
    if (config.cantidadResultados < 5) {
      setMensaje({ tipo: "error", texto: "La cantidad de resultados debe ser al menos 5." });
      return;
    }

    setGuardando(true);
    setMensaje(null);

    try {
      const res = await fetch("http://localhost:8081/recomendaciones/config", {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(config),
      });
      const data = await res.json();
      if (res.ok) {
        setConfig(data);
        setMensaje({ tipo: "ok", texto: "✅ Configuración guardada. Los cambios ya están activos." });
      } else {
        setMensaje({ tipo: "error", texto: data.error || "Error al guardar." });
      }
    } catch {
      setMensaje({ tipo: "error", texto: "Error de conexión." });
    } finally {
      setGuardando(false);
    }
  };

  const handleRestaurar = () => {
    setConfig({
      id: 1,
      pesoPedidos: 40,
      pesoFavoritos: 30,
      pesoVisitas: 20,
      pesoResenas: 10,
      forzarDestacados: false,
      forzarPromociones: false,
      cantidadResultados: 8,
    });
    setMensaje({ tipo: "info", texto: "Valores restaurados. Guarda para aplicar." });
  };

  if (cargando) {
    return (
      <div className="admin-rec">
        <p className="admin-rec__cargando">Cargando configuración...</p>
      </div>
    );
  }

  if (!config) return null;

  // Porcentaje visual de cada peso
  const porcentaje = (peso) =>
    totalPesos > 0 ? Math.round((peso / totalPesos) * 100) : 0;

  return (
    <div className="admin-rec">
      <div className="admin-rec__header">
        <div>
          <h2 className="admin-rec__titulo">Motor de Recomendaciones</h2>
          <p className="admin-rec__subtitulo">
            Ajusta cómo se personalizan las recomendaciones para los usuarios.
            Los cambios se aplican de inmediato, sin reiniciar el sistema.
          </p>
        </div>
      </div>

      {mensaje && (
        <div className={`admin-rec__mensaje admin-rec__mensaje--${mensaje.tipo}`}>
          {mensaje.texto}
        </div>
      )}

      <div className="admin-rec__body">

        <div className="admin-rec__card">
          <h3 className="admin-rec__card-titulo">
            Peso de señales
            <span className="admin-rec__total-pesos" data-ok={totalPesos > 0}>
              Suma: {totalPesos}
            </span>
          </h3>
          <p className="admin-rec__card-desc">
            Define cuánto influye cada fuente de datos en las recomendaciones.
            No es necesario que sumen 100; el sistema normaliza internamente.
          </p>

          <div className="admin-rec__pesos-grid">
            {[
              { campo: "pesoPedidos",   label: "Historial de compras",   desc: "Categorías de productos comprados anteriormente." },
              { campo: "pesoFavoritos", label: "Favoritos",              desc: "Productos que el usuario marcó como favorito." },
              { campo: "pesoVisitas",   label: "Visitas a productos",   desc: "Detalle de productos que el usuario visitó." },
              { campo: "pesoResenas",   label: "Reseñas positivas (≥4)", desc: "Categorías de productos que el usuario calificó con 4 o 5 estrellas." },
            ].map(({ campo, label, desc }) => (
              <div key={campo} className="admin-rec__peso-item">
                <div className="admin-rec__peso-header">
                  <label className="admin-rec__peso-label">{label}</label>
                  <span className="admin-rec__peso-pct">
                    {porcentaje(config[campo])}%
                  </span>
                </div>
                <p className="admin-rec__peso-desc">{desc}</p>
                <div className="admin-rec__peso-control">
                  <input
                    type="range"
                    min={0}
                    max={100}
                    value={config[campo] || 0}
                    onChange={(e) => handleChange(campo, Number(e.target.value))}
                    className="admin-rec__slider"
                  />
                  <input
                    type="number"
                    min={0}
                    max={100}
                    value={config[campo] || 0}
                    onChange={(e) => handleChange(campo, Math.max(0, Math.min(100, Number(e.target.value))))}
                    className="admin-rec__numero"
                  />
                </div>
                {/* Barra de progreso visual */}
                <div className="admin-rec__barra-bg">
                  <div
                    className="admin-rec__barra-fill"
                    style={{ width: `${porcentaje(config[campo])}%` }}
                  />
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="admin-rec__card">
          <h3 className="admin-rec__card-titulo">Priorización estratégica</h3>
          <p className="admin-rec__card-desc">
            Fuerza la aparición de ciertos productos al inicio de las recomendaciones,
            independientemente del perfil del usuario.
          </p>

          <div className="admin-rec__toggles">
            <label className="admin-rec__toggle-row">
              <div className="admin-rec__toggle-info">
                <span className="admin-rec__toggle-label">Forzar productos destacados</span>
                <span className="admin-rec__toggle-desc">
                  Los productos marcados como "Destacado" aparecen primero en las recomendaciones.
                </span>
              </div>
              <div
                className={`admin-rec__toggle-switch ${config.forzarDestacados ? "admin-rec__toggle-switch--on" : ""}`}
                onClick={() => handleChange("forzarDestacados", !config.forzarDestacados)}
              >
                <div className="admin-rec__toggle-thumb" />
              </div>
            </label>

            <label className="admin-rec__toggle-row">
              <div className="admin-rec__toggle-info">
                <span className="admin-rec__toggle-label">Forzar productos en promoción</span>
                <span className="admin-rec__toggle-desc">
                  Los productos con descuento activo aparecen al inicio para impulsar su venta.
                </span>
              </div>
              <div
                className={`admin-rec__toggle-switch ${config.forzarPromociones ? "admin-rec__toggle-switch--on" : ""}`}
                onClick={() => handleChange("forzarPromociones", !config.forzarPromociones)}
              >
                <div className="admin-rec__toggle-thumb" />
              </div>
            </label>
          </div>
        </div>

        {/* ── Cantidad de resultados ──────────────────────────────────────── */}
        <div className="admin-rec__card">
          <h3 className="admin-rec__card-titulo">Cantidad de resultados</h3>
          <p className="admin-rec__card-desc">
            Cuántos productos se muestran en la sección de recomendaciones (mínimo 5).
          </p>
          <div className="admin-rec__cantidad-wrap">
            <input
              type="number"
              min={5}
              max={20}
              value={config.cantidadResultados || 5}
              onChange={(e) =>
                handleChange("cantidadResultados", Math.max(5, Math.min(20, Number(e.target.value))))
              }
              className="admin-rec__cantidad-input"
            />
            <span className="admin-rec__cantidad-hint">productos (entre 5 y 20)</span>
          </div>
        </div>

        <div className="admin-rec__acciones">
          <button
            className="admin-rec__btn-restaurar"
            onClick={handleRestaurar}
            disabled={guardando}
          >
            Restaurar valores por defecto
          </button>
          <button
            className="admin-rec__btn-guardar"
            onClick={handleGuardar}
            disabled={guardando || totalPesos === 0}
          >
            {guardando ? "Guardando..." : "Guardar configuración"}
          </button>
        </div>

      </div>
    </div>
  );
}

export default AdminRecomendaciones;