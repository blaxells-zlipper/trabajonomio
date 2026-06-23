import { useState, useEffect, useRef } from "react";
import "../styles/Perfil.css";

const API = "http://localhost:8081";

export default function Perfil({ usuario, onCerrar, onUsuarioActualizado }) {
  const [seccion, setSeccion] = useState("datos");

  const [form, setForm] = useState({
    nombre: "", apellidos: "", correo: "",
    telefono: "", dni: "", fechaNacimiento: "", fotoPerfil: "",
  });
  const [guardandoDatos, setGuardandoDatos] = useState(false);
  const [mensajeDatos, setMensajeDatos]     = useState(null);

  const fileInputRef = useRef(null);

  const [passForm, setPassForm] = useState({
    passwordActual: "", passwordNueva: "", passwordConfirm: "",
  });
  const [guardandoPass, setGuardandoPass] = useState(false);
  const [mensajePass, setMensajePass]     = useState(null);

  const [direcciones, setDirecciones]   = useState([]);
  const [formDir, setFormDir]           = useState(null);
  const [guardandoDir, setGuardandoDir] = useState(false);
  const [mensajeDir, setMensajeDir]     = useState(null);

  useEffect(() => {
    fetch(`${API}/usuarios/${usuario.id}/perfil`)
      .then(r => r.ok ? r.json() : Promise.reject())
      .then(data => setForm({
        nombre:          data.nombre          || "",
        apellidos:       data.apellidos       || "",
        correo:          data.correo          || "",
        telefono:        data.telefono        || "",
        dni:             data.dni             || "",
        fechaNacimiento: data.fechaNacimiento || "",
        fotoPerfil:      data.fotoPerfil      || "",
      }))
      .catch(() => {});
  }, [usuario.id]);

  useEffect(() => {
    if (seccion === "direcciones") cargarDirecciones();
  }, [seccion]);

  const cargarDirecciones = () => {
    fetch(`${API}/usuarios/${usuario.id}/direcciones`)
      .then(r => r.json())
      .then(data => setDirecciones(Array.isArray(data) ? data : []))
      .catch(() => setDirecciones([]));
  };

  const handleFotoChange = (e) => {
    const file = e.target.files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = (ev) => setForm(f => ({ ...f, fotoPerfil: ev.target.result }));
    reader.readAsDataURL(file);
  };

  const guardarDatos = async () => {
    setGuardandoDatos(true);
    setMensajeDatos(null);
    try {
      const res = await fetch(`${API}/usuarios/${usuario.id}/perfil`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(form),
      });
      const data = await res.json();
      if (res.ok) {
        setMensajeDatos({ tipo: "ok", texto: "✅ Perfil actualizado correctamente" });
        onUsuarioActualizado({ ...usuario, nombre: form.nombre, correo: form.correo, fotoPerfil: form.fotoPerfil });
      } else {
        setMensajeDatos({ tipo: "error", texto: data.error || "Error al guardar" });
      }
    } catch {
      setMensajeDatos({ tipo: "error", texto: "Error de conexión con el servidor" });
    }
    setGuardandoDatos(false);
  };

  const cambiarPassword = async () => {
    setMensajePass(null);
    if (passForm.passwordNueva !== passForm.passwordConfirm) {
      setMensajePass({ tipo: "error", texto: "Las contraseñas nuevas no coinciden" });
      return;
    }
    if (passForm.passwordNueva.length < 6) {
      setMensajePass({ tipo: "error", texto: "La contraseña debe tener al menos 6 caracteres" });
      return;
    }
    setGuardandoPass(true);
    try {
      const res = await fetch(`${API}/usuarios/${usuario.id}/cambiar-password`, {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          passwordActual: passForm.passwordActual,
          passwordNueva:  passForm.passwordNueva,
        }),
      });
      const data = await res.json();
      if (res.ok) {
        setMensajePass({ tipo: "ok", texto: "✅ Contraseña actualizada correctamente" });
        setPassForm({ passwordActual: "", passwordNueva: "", passwordConfirm: "" });
      } else {
        setMensajePass({ tipo: "error", texto: data.error || "Error al cambiar contraseña" });
      }
    } catch {
      setMensajePass({ tipo: "error", texto: "Error de conexión con el servidor" });
    }
    setGuardandoPass(false);
  };

  const guardarDireccion = async () => {
    if (!formDir.direccion || !formDir.distrito) {
      setMensajeDir({ tipo: "error", texto: "La dirección y el distrito son obligatorios" });
      return;
    }
    setGuardandoDir(true);
    setMensajeDir(null);
    const esNueva = !formDir.id;
    const url = esNueva
      ? `${API}/usuarios/${usuario.id}/direcciones`
      : `${API}/usuarios/${usuario.id}/direcciones/${formDir.id}`;
    try {
      const res = await fetch(url, {
        method: esNueva ? "POST" : "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(formDir),
      });
      if (res.ok) {
        setMensajeDir({ tipo: "ok", texto: esNueva ? "✅ Dirección agregada" : "✅ Dirección actualizada" });
        setFormDir(null);
        cargarDirecciones();
      } else {
        const d = await res.json();
        setMensajeDir({ tipo: "error", texto: d.error || "Error al guardar" });
      }
    } catch {
      setMensajeDir({ tipo: "error", texto: "Error de conexión con el servidor" });
    }
    setGuardandoDir(false);
  };

  const eliminarDireccion = async (id) => {
    if (!confirm("¿Eliminar esta dirección?")) return;
    await fetch(`${API}/usuarios/${usuario.id}/direcciones/${id}`, { method: "DELETE" });
    cargarDirecciones();
  };

  const marcarPrincipal = async (id) => {
    await fetch(`${API}/usuarios/${usuario.id}/direcciones/${id}/principal`, { method: "PATCH" });
    cargarDirecciones();
  };

  const dirFormVacio = {
    alias: "", direccion: "", distrito: "", provincia: "Lima",
    departamento: "Lima", codigoPostal: "", referencia: "", principal: false,
  };

  const avatarSrc = form.fotoPerfil || usuario.fotoPerfil || null;
  const inicial   = (form.nombre || usuario.nombre || "?").charAt(0).toUpperCase();

  return (
    <div className="perfil-overlay" onClick={e => e.target === e.currentTarget && onCerrar()}>
      <div className="perfil-panel">

        <div className="perfil-header">
          <div className="perfil-avatar-wrap">
            {avatarSrc
              ? <img src={avatarSrc} alt="Foto de perfil" className="perfil-avatar-img" />
              : <div className="perfil-avatar">{inicial}</div>
            }
          </div>
          <div className="perfil-header-info">
            <h2 className="perfil-titulo">Mi Perfil</h2>
            <p className="perfil-subtitulo">{form.nombre || usuario.nombre} {form.apellidos}</p>
          </div>
          <button className="perfil-cerrar" onClick={onCerrar}>✕</button>
        </div>

        <div className="perfil-tabs">
          {[
            { id: "datos",       label: "Datos personales" },
            { id: "password",    label: "Contraseña" },
            { id: "direcciones", label: "Mis direcciones" },
          ].map(tab => (
            <button
              key={tab.id}
              className={`perfil-tab ${seccion === tab.id ? "perfil-tab--activo" : ""}`}
              onClick={() => { setSeccion(tab.id); setMensajeDatos(null); setMensajePass(null); setMensajeDir(null); }}
            >
              {tab.label}
            </button>
          ))}
        </div>

        <div className="perfil-contenido">

          {seccion === "datos" && (
            <div className="perfil-seccion">

              <div className="perfil-foto-seccion">
                <div className="perfil-foto-preview">
                  {avatarSrc
                    ? <img src={avatarSrc} alt="Foto" className="perfil-foto-circle" />
                    : <div className="perfil-foto-circle perfil-foto-placeholder">{inicial}</div>
                  }
                  <button
                    className="perfil-foto-btn"
                    onClick={() => fileInputRef.current?.click()}
                    title="Cambiar foto de perfil"
                  >
                    📷
                  </button>
                </div>
                <div className="perfil-foto-info">
                  <p className="perfil-foto-label">Foto de perfil</p>
                  <p className="perfil-foto-hint">JPG, PNG o GIF · Máx. 2 MB</p>
                  <button
                    className="perfil-foto-cambiar"
                    onClick={() => fileInputRef.current?.click()}
                  >
                    Cambiar foto
                  </button>
                  {form.fotoPerfil && (
                    <button
                      className="perfil-foto-quitar"
                      onClick={() => setForm(f => ({ ...f, fotoPerfil: "" }))}
                    >
                      Quitar foto
                    </button>
                  )}
                </div>
                <input
                  ref={fileInputRef}
                  type="file"
                  accept="image/*"
                  style={{ display: "none" }}
                  onChange={handleFotoChange}
                />
              </div>

              <div className="perfil-grid">
                <div className="perfil-campo">
                  <label>Nombre</label>
                  <input value={form.nombre} onChange={e => setForm({...form, nombre: e.target.value})} placeholder="Tu nombre" />
                </div>
                <div className="perfil-campo">
                  <label>Apellidos</label>
                  <input value={form.apellidos} onChange={e => setForm({...form, apellidos: e.target.value})} placeholder="Tus apellidos" />
                </div>
                <div className="perfil-campo perfil-campo--full">
                  <label>Correo electrónico</label>
                  <input type="email" value={form.correo} onChange={e => setForm({...form, correo: e.target.value})} placeholder="correo@ejemplo.com" />
                </div>
                <div className="perfil-campo">
                  <label>Teléfono</label>
                  <input value={form.telefono} onChange={e => setForm({...form, telefono: e.target.value})} placeholder="9XXXXXXXX" />
                </div>
                <div className="perfil-campo">
                  <label>DNI</label>
                  <input value={form.dni} onChange={e => setForm({...form, dni: e.target.value})} placeholder="12345678" />
                </div>
                <div className="perfil-campo perfil-campo--full">
                  <label>Fecha de nacimiento</label>
                  <input
                    type="date"
                    value={form.fechaNacimiento ? form.fechaNacimiento.substring(0, 10) : ""}
                    onChange={e => setForm({...form, fechaNacimiento: e.target.value})}
                  />
                </div>
              </div>

              {mensajeDatos && (
                <div className={`perfil-mensaje perfil-mensaje--${mensajeDatos.tipo}`}>
                  {mensajeDatos.texto}
                </div>
              )}

              <button className="perfil-btn-guardar" onClick={guardarDatos} disabled={guardandoDatos}>
                {guardandoDatos ? "Guardando..." : "Guardar cambios"}
              </button>
            </div>
          )}

          {seccion === "password" && (
            <div className="perfil-seccion">
              <div className="perfil-grid perfil-grid--1col">
                <div className="perfil-campo">
                  <label>Contraseña actual</label>
                  <input type="password" value={passForm.passwordActual}
                    onChange={e => setPassForm({...passForm, passwordActual: e.target.value})}
                    placeholder="Ingresa tu contraseña actual" />
                </div>
                <div className="perfil-campo">
                  <label>Nueva contraseña</label>
                  <input type="password" value={passForm.passwordNueva}
                    onChange={e => setPassForm({...passForm, passwordNueva: e.target.value})}
                    placeholder="Mínimo 6 caracteres" />
                </div>
                <div className="perfil-campo">
                  <label>Confirmar nueva contraseña</label>
                  <input type="password" value={passForm.passwordConfirm}
                    onChange={e => setPassForm({...passForm, passwordConfirm: e.target.value})}
                    placeholder="Repite la nueva contraseña" />
                </div>
              </div>

              {mensajePass && (
                <div className={`perfil-mensaje perfil-mensaje--${mensajePass.tipo}`}>
                  {mensajePass.texto}
                </div>
              )}

              <button className="perfil-btn-guardar" onClick={cambiarPassword} disabled={guardandoPass}>
                {guardandoPass ? "Cambiando..." : "Cambiar contraseña"}
              </button>
            </div>
          )}

          {seccion === "direcciones" && (
            <div className="perfil-seccion">
              {mensajeDir && (
                <div className={`perfil-mensaje perfil-mensaje--${mensajeDir.tipo}`}>
                  {mensajeDir.texto}
                </div>
              )}

              {!formDir && (
                <>
                  <div className="dir-lista">
                    {direcciones.length === 0 && (
                      <p className="dir-vacio">No tienes direcciones guardadas aún.</p>
                    )}
                    {direcciones.map(dir => (
                      <div key={dir.id} className={`dir-card ${dir.principal ? "dir-card--principal" : ""}`}>
                        <div className="dir-card-top">
                          <span className="dir-alias">{dir.alias || "Sin alias"}</span>
                          {dir.principal && <span className="dir-badge-principal">Principal</span>}
                        </div>
                        <p className="dir-texto">{dir.direccion}</p>
                        <p className="dir-texto dir-texto--sub">
                          {dir.distrito}{dir.provincia ? `, ${dir.provincia}` : ""}{dir.departamento ? ` — ${dir.departamento}` : ""}
                        </p>
                        {dir.referencia && <p className="dir-referencia">{dir.referencia}</p>}
                        <div className="dir-acciones">
                          {!dir.principal && (
                            <button className="dir-btn dir-btn--principal" onClick={() => marcarPrincipal(dir.id)}>
                              Marcar principal
                            </button>
                          )}
                          <button className="dir-btn" onClick={() => { setFormDir({...dir}); setMensajeDir(null); }}>
                            Editar
                          </button>
                          <button className="dir-btn dir-btn--eliminar" onClick={() => eliminarDireccion(dir.id)}>
                            Eliminar
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>

                  <button className="perfil-btn-guardar" onClick={() => { setFormDir({...dirFormVacio}); setMensajeDir(null); }}>
                    + Agregar dirección
                  </button>
                </>
              )}

              {formDir && (
                <div className="dir-form">
                  <h3 className="dir-form-titulo">{formDir.id ? "Editar dirección" : "Nueva dirección"}</h3>
                  <div className="perfil-grid">
                    <div className="perfil-campo perfil-campo--full">
                      <label>Alias <span className="perfil-opcional">(ej: Casa, Trabajo)</span></label>
                      <input value={formDir.alias} onChange={e => setFormDir({...formDir, alias: e.target.value})} placeholder="Casa" />
                    </div>
                    <div className="perfil-campo perfil-campo--full">
                      <label>Dirección <span className="perfil-requerido">*</span></label>
                      <input value={formDir.direccion} onChange={e => setFormDir({...formDir, direccion: e.target.value})} placeholder="Av. Ejemplo 123" />
                    </div>
                    <div className="perfil-campo">
                      <label>Distrito <span className="perfil-requerido">*</span></label>
                      <input value={formDir.distrito} onChange={e => setFormDir({...formDir, distrito: e.target.value})} placeholder="Miraflores" />
                    </div>
                    <div className="perfil-campo">
                      <label>Provincia</label>
                      <input value={formDir.provincia} onChange={e => setFormDir({...formDir, provincia: e.target.value})} />
                    </div>
                    <div className="perfil-campo">
                      <label>Departamento</label>
                      <input value={formDir.departamento} onChange={e => setFormDir({...formDir, departamento: e.target.value})} />
                    </div>
                    <div className="perfil-campo">
                      <label>Código postal</label>
                      <input value={formDir.codigoPostal} onChange={e => setFormDir({...formDir, codigoPostal: e.target.value})} placeholder="15001" />
                    </div>
                    <div className="perfil-campo perfil-campo--full">
                      <label>Referencia</label>
                      <input value={formDir.referencia} onChange={e => setFormDir({...formDir, referencia: e.target.value})} placeholder="Frente al parque, edificio azul..." />
                    </div>
                    <div className="perfil-campo perfil-campo--full">
                      <label className="dir-label-check">
                        <input type="checkbox" checked={formDir.principal}
                          onChange={e => setFormDir({...formDir, principal: e.target.checked})} />
                        Usar como dirección principal
                      </label>
                    </div>
                  </div>

                  <div className="dir-form-botones">
                    <button className="dir-btn dir-btn--cancelar" onClick={() => { setFormDir(null); setMensajeDir(null); }}>
                      Cancelar
                    </button>
                    <button className="perfil-btn-guardar" onClick={guardarDireccion} disabled={guardandoDir}>
                      {guardandoDir ? "Guardando..." : formDir.id ? "Guardar cambios" : "Agregar dirección"}
                    </button>
                  </div>
                </div>
              )}
            </div>
          )}

        </div>
      </div>
    </div>
  );
}