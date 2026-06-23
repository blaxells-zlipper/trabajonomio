import { useState, useEffect } from "react";
import "../styles/Checkout.css";

const API = "http://localhost:8081";

function Checkout({ usuario, cerrar, onPedidoConfirmado }) {
  const [paso, setPaso]         = useState(1);
  const [form, setForm]         = useState({
    direccionEnvio: "",
    metodoPago: "TARJETA",
    numeroTarjeta: "",
    nombreTarjeta: "",
  });
  const [orden, setOrden]       = useState(null);
  const [cargando, setCargando] = useState(false);
  const [error, setError]       = useState("");

  const [direcciones, setDirecciones]         = useState([]);
  const [dirSeleccionada, setDirSeleccionada] = useState(null);
  const [cargandoDirs, setCargandoDirs]       = useState(false);

  // HU-17: estado del cupón
  const [codigoCupon, setCodigoCupon]         = useState("");
  const [cuponAplicado, setCuponAplicado]     = useState(null); // { codigo, porcentaje }
  const [cuponError, setCuponError]           = useState("");
  const [validandoCupon, setValidandoCupon]   = useState(false);
  const [totalBase, setTotalBase]             = useState(null); // total sin descuento del carrito

  useEffect(() => {
    if (!usuario) return;
    setCargandoDirs(true);
    fetch(`${API}/usuarios/${usuario.id}/direcciones`)
      .then(r => r.ok ? r.json() : [])
      .then(data => {
        const lista = Array.isArray(data) ? data : [];
        setDirecciones(lista);
        const principal = lista.find(d => d.principal) || lista[0];
        if (principal) {
          setDirSeleccionada(principal.id);
          setForm(f => ({ ...f, direccionEnvio: buildDireccionTexto(principal) }));
        }
      })
      .catch(() => setDirecciones([]))
      .finally(() => setCargandoDirs(false));

    // Calcular total base del carrito para mostrar descuento
    fetch(`${API}/carrito/${usuario.id}`)
      .then(r => r.ok ? r.json() : [])
      .then(items => {
        const total = items.reduce((acc, item) =>
          acc + (item.producto?.precio || 0) * item.cantidad, 0);
        setTotalBase(total);
      })
      .catch(() => {});
  }, [usuario]);

  const buildDireccionTexto = (d) => {
    if (!d) return "";
    let txt = d.direccion || "";
    if (d.distrito)     txt += `, ${d.distrito}`;
    if (d.provincia)    txt += `, ${d.provincia}`;
    if (d.departamento) txt += ` — ${d.departamento}`;
    if (d.referencia)   txt += `. Ref: ${d.referencia}`;
    return txt;
  };

  const elegirDireccion = (dir) => {
    setDirSeleccionada(dir.id);
    setForm(f => ({ ...f, direccionEnvio: buildDireccionTexto(dir) }));
  };

  const handleChange = (e) =>
    setForm({ ...form, [e.target.name]: e.target.value });

  // HU-17: validar cupón llamando al backend
  const aplicarCupon = async () => {
    const codigo = codigoCupon.trim().toUpperCase();
    if (!codigo) {
      setCuponError("Ingresa un código de cupón.");
      return;
    }
    setValidandoCupon(true);
    setCuponError("");
    try {
      const res  = await fetch(`${API}/cupones/validar`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ codigo }),
      });
      const data = await res.json();
      if (!res.ok) {
        setCuponError(data.error || "Cupón no válido.");
        setCuponAplicado(null);
      } else {
        setCuponAplicado({ codigo: data.codigo, porcentaje: data.porcentaje });
        setCuponError("");
      }
    } catch {
      setCuponError("Error de conexión al validar el cupón.");
    }
    setValidandoCupon(false);
  };

  const quitarCupon = () => {
    setCuponAplicado(null);
    setCodigoCupon("");
    setCuponError("");
  };

  // HU-17: calcular totales con descuento
  const descuento    = cuponAplicado && totalBase != null
    ? (totalBase * cuponAplicado.porcentaje / 100)
    : 0;
  const totalFinal   = totalBase != null ? totalBase - descuento : null;

  const confirmarPedido = async () => {
    if (!usuario) {
      setError("Debes iniciar sesión para completar tu compra");
      return;
    }
    if (!form.direccionEnvio.trim()) {
      setError("Ingresa o selecciona una dirección de envío");
      return;
    }
    if (form.metodoPago === "TARJETA" && !form.numeroTarjeta) {
      setError("Ingresa los datos de tarjeta");
      return;
    }

    setCargando(true);
    setError("");

    try {
      const body = {
        usuarioId:      usuario.id,
        direccionEnvio: form.direccionEnvio,
        metodoPago:     form.metodoPago,
      };
      // HU-17: incluir cupón solo si fue validado
      if (cuponAplicado) {
        body.codigoCupon = cuponAplicado.codigo;
      }

      const res  = await fetch(`${API}/pedidos/checkout`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
      });
      const data = await res.json();

      if (!res.ok) {
        setError(data.error || "Error al procesar el pedido");
        return;
      }

      setOrden(data);
      setPaso(3);
      onPedidoConfirmado();
    } catch {
      setError("No se pudo conectar con el servidor");
    } finally {
      setCargando(false);
    }
  };

  return (
    <div className="checkout__overlay" onClick={cerrar}>
      <div className="checkout__panel" onClick={(e) => e.stopPropagation()}>

        <div className="checkout__header">
          <h2>Finalizar compra</h2>
          <button className="checkout__cerrar" onClick={cerrar}>✕</button>
        </div>

        <div className="checkout__pasos">
          {["Envío", "Pago", "Confirmación"].map((label, i) => (
            <div key={i} className={`checkout__paso ${paso >= i + 1 ? "activo" : ""}`}>
              <span className="checkout__paso-num">{i + 1}</span>
              <span className="checkout__paso-label">{label}</span>
            </div>
          ))}
        </div>

        <div className="checkout__contenido">

          {/* ── PASO 1: Envío ────────────────────────────────────────────── */}
          {paso === 1 && (
            <div>
              <h3>Dirección de envío</h3>

              {cargandoDirs && (
                <p className="checkout__cargando-dirs">Cargando tus direcciones...</p>
              )}

              {!cargandoDirs && direcciones.length > 0 && (
                <div className="checkout__dirs-lista">
                  {direcciones.map(dir => (
                    <div
                      key={dir.id}
                      className={`checkout__dir-card ${dirSeleccionada === dir.id ? "seleccionada" : ""}`}
                      onClick={() => elegirDireccion(dir)}
                    >
                      <div className="checkout__dir-card-top">
                        <div className="checkout__dir-radio" />
                        <span className="checkout__dir-alias">{dir.alias || "Dirección"}</span>
                        {dir.principal && (
                          <span className="checkout__dir-badge">Principal</span>
                        )}
                      </div>
                      <p className="checkout__dir-texto">{dir.direccion}</p>
                      <p className="checkout__dir-sub">
                        {dir.distrito}{dir.provincia ? `, ${dir.provincia}` : ""}
                      </p>
                      {dir.referencia && (
                        <p className="checkout__dir-ref">{dir.referencia}</p>
                      )}
                    </div>
                  ))}
                </div>
              )}

              {!cargandoDirs && direcciones.length > 0 && (
                <div className="checkout__separador">
                  <span>o ingresa una dirección diferente</span>
                </div>
              )}

              <textarea
                name="direccionEnvio"
                placeholder="Ej: Av. Javier Prado 1234, San Isidro, Lima"
                value={dirSeleccionada ? "" : form.direccionEnvio}
                onChange={(e) => {
                  setDirSeleccionada(null);
                  setForm({ ...form, direccionEnvio: e.target.value });
                }}
                className="checkout__textarea"
                rows={3}
              />

              {dirSeleccionada && (
                <div className="checkout__dir-elegida">
                  <div className="checkout__dir-elegida-check">✓</div>
                  <strong>{form.direccionEnvio}</strong>
                </div>
              )}

              {error && <p className="checkout__error">{error}</p>}

              <button
                className="checkout__btn-primary"
                onClick={() => {
                  if (!form.direccionEnvio.trim()) {
                    setError("Selecciona o ingresa una dirección");
                    return;
                  }
                  setError("");
                  setPaso(2);
                }}
              >
                Continuar
              </button>
            </div>
          )}

          {/* ── PASO 2: Pago ─────────────────────────────────────────────── */}
          {paso === 2 && (
            <div>
              <h3>Método de pago</h3>

              <div className="checkout__metodos">
                {[
                  { key: "TARJETA",  clase: "checkout__metodo--tarjeta",  label: "Tarjeta" },
                  { key: "YAPE",     clase: "checkout__metodo--yape",     label: "Yape" },
                  { key: "EFECTIVO", clase: "checkout__metodo--efectivo", label: "Efectivo" },
                ].map(({ key, clase, label }) => (
                  <button key={key}
                    className={`checkout__metodo ${clase} ${form.metodoPago === key ? "seleccionado" : ""}`}
                    onClick={() => setForm({ ...form, metodoPago: key })}>
                    <span className="checkout__metodo-label">{label}</span>
                  </button>
                ))}
              </div>

              {form.metodoPago === "TARJETA" && (
                <>
                  <input className="checkout__input"
                    name="numeroTarjeta" placeholder="Número de tarjeta"
                    value={form.numeroTarjeta} onChange={handleChange}
                    maxLength={16} />
                  <input className="checkout__input"
                    name="nombreTarjeta" placeholder="Nombre en la tarjeta"
                    value={form.nombreTarjeta} onChange={handleChange} />
                </>
              )}

              {/* ── HU-17: Sección de cupón ──────────────────────────────── */}
              <div className="checkout__cupon-seccion">
                <p className="checkout__cupon-titulo">¿Tienes un cupón de descuento?</p>

                {!cuponAplicado ? (
                  <>
                    <div className="checkout__cupon-fila">
                      <input
                        className="checkout__input checkout__cupon-input"
                        placeholder="Ej: TECHNO20"
                        value={codigoCupon}
                        onChange={e => {
                          setCodigoCupon(e.target.value.toUpperCase());
                          setCuponError("");
                        }}
                        onKeyDown={e => e.key === "Enter" && aplicarCupon()}
                        maxLength={50}
                        disabled={validandoCupon}
                      />
                      <button
                        className="checkout__cupon-btn"
                        onClick={aplicarCupon}
                        disabled={validandoCupon || !codigoCupon.trim()}
                      >
                        {validandoCupon ? (
                          <span className="checkout__cupon-spinner" />
                        ) : "Aplicar"}
                      </button>
                    </div>
                    {cuponError && (
                      <p className="checkout__cupon-error">⚠️ {cuponError}</p>
                    )}
                  </>
                ) : (
                  /* Cupón aplicado con éxito */
                  <div className="checkout__cupon-aplicado">
                    <div className="checkout__cupon-aplicado-left">
                      <span className="checkout__cupon-check">✓</span>
                      <div>
                        <p className="checkout__cupon-codigo">{cuponAplicado.codigo}</p>
                        <p className="checkout__cupon-desc">{cuponAplicado.porcentaje}% de descuento aplicado</p>
                      </div>
                    </div>
                    <button className="checkout__cupon-quitar" onClick={quitarCupon}>
                      Quitar
                    </button>
                  </div>
                )}
              </div>
              {/* ── Fin sección cupón ─────────────────────────────────────── */}

              {/* Resumen del pedido */}
              <div className="checkout__resumen">
                <h4>Resumen del pedido</h4>
                <div className="checkout__resumen-row">
                  <span className="checkout__resumen-label">Envío a</span>
                  <span className="checkout__resumen-valor">{form.direccionEnvio}</span>
                </div>
                <div className="checkout__resumen-row">
                  <span className="checkout__resumen-label">Pago</span>
                  <span className="checkout__resumen-valor">{form.metodoPago}</span>
                </div>

                {/* HU-17: desglose de descuento si hay cupón */}
                {totalBase != null && (
                  <>
                    <div className="checkout__resumen-row">
                      <span className="checkout__resumen-label">Subtotal</span>
                      <span className="checkout__resumen-valor">S/. {totalBase.toFixed(2)}</span>
                    </div>
                    {cuponAplicado && (
                      <div className="checkout__resumen-row checkout__resumen-row--descuento">
                        <span className="checkout__resumen-label">Descuento ({cuponAplicado.porcentaje}%)</span>
                        <span className="checkout__resumen-valor checkout__resumen-valor--descuento">
                          − S/. {descuento.toFixed(2)}
                        </span>
                      </div>
                    )}
                    <div className="checkout__resumen-row checkout__resumen-row--total">
                      <span className="checkout__resumen-label">Total</span>
                      <span className="checkout__resumen-valor checkout__resumen-valor--total">
                        S/. {(totalFinal ?? totalBase).toFixed(2)}
                      </span>
                    </div>
                  </>
                )}
              </div>

              {error && <p className="checkout__error">{error}</p>}

              <div className="checkout__botones">
                <button className="checkout__btn-secondary" onClick={() => setPaso(1)}>
                  Volver
                </button>
                <button className="checkout__btn-primary"
                  onClick={confirmarPedido} disabled={cargando}>
                  {cargando ? "Procesando..." : "Confirmar pedido"}
                </button>
              </div>
            </div>
          )}

          {/* ── PASO 3: Confirmación ─────────────────────────────────────── */}
          {paso === 3 && orden && (
            <div className="checkout__confirmacion">
              <div className="checkout__check-circle">
                <svg viewBox="0 0 24 24">
                  <polyline points="20 6 9 17 4 12" />
                </svg>
              </div>
              <h3>¡Pedido confirmado!</h3>
              <p className="checkout__orden-num">
                Número de orden: <strong>{orden.numeroOrden}</strong>
              </p>

              {/* HU-17: mostrar desglose si hubo cupón */}
              {orden.cuponAplicado ? (
                <div className="checkout__confirmacion-desglose">
                  <div className="checkout__confirmacion-fila">
                    <span>Subtotal</span>
                    <span>S/. {orden.totalBase?.toFixed(2)}</span>
                  </div>
                  <div className="checkout__confirmacion-fila checkout__confirmacion-fila--descuento">
                    <span>Cupón {orden.cuponAplicado}</span>
                    <span>− S/. {orden.descuentoAplicado?.toFixed(2)}</span>
                  </div>
                  <div className="checkout__confirmacion-fila checkout__confirmacion-fila--total">
                    <span>Total pagado</span>
                    <span>S/. {orden.total?.toFixed(2)}</span>
                  </div>
                </div>
              ) : (
                <p className="checkout__total">S/. {orden.total?.toFixed(2)}</p>
              )}

              <p className="checkout__confirmacion-hint">
                Recibirás tu pedido en la dirección indicada.
              </p>
              <button className="checkout__btn-primary" onClick={cerrar}>
                Volver a la tienda
              </button>
            </div>
          )}

        </div>
      </div>
    </div>
  );
}

export default Checkout;