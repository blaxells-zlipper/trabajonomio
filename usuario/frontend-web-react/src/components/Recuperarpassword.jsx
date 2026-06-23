import { useState } from "react";
import "../styles/Modal.css";

function RecuperarPassword({ cerrar, abrirLogin }) {
  const [correo, setCorreo]       = useState("");
  const [estado, setEstado]       = useState(null); // { tipo: "ok"|"error", texto }
  const [cargando, setCargando]   = useState(false);

  const handleEnviar = async () => {
    if (!correo.trim()) {
      setEstado({ tipo: "error", texto: "Ingresa tu correo electrónico." });
      return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correo.trim())) {
      setEstado({ tipo: "error", texto: "El formato del correo no es válido." });
      return;
    }

    setCargando(true);
    setEstado(null);

    try {
      const res  = await fetch("http://localhost:8081/usuarios/recuperar-password", {
        method:  "POST",
        headers: { "Content-Type": "application/json" },
        body:    JSON.stringify({ correo: correo.trim().toLowerCase() }),
      });
      const data = await res.json();

      if (!res.ok) {
        setEstado({ tipo: "error", texto: data.error || "Ocurrió un error. Intenta de nuevo." });
      } else {
        setEstado({
          tipo: "ok",
          texto: data.mensaje || "Si el correo está registrado, recibirás un enlace en breve.",
        });
      }
    } catch {
      setEstado({ tipo: "error", texto: "No se pudo conectar con el servidor." });
    } finally {
      setCargando(false);
    }
  };

  return (
    <div className="modal__overlay">
      <div className="modal__caja">
        <h2 className="modal__titulo">Recuperar contraseña</h2>

        <p style={{ fontSize: "14px", color: "#666", marginBottom: "16px", lineHeight: 1.5 }}>
          Ingresa tu correo y te enviaremos un enlace para restablecer tu contraseña.
          El enlace expirará en <strong>30 minutos</strong>.
        </p>

        <input
          className="modal__input"
          type="email"
          placeholder="Tu correo electrónico"
          value={correo}
          onChange={(e) => setCorreo(e.target.value)}
          onKeyDown={(e) => e.key === "Enter" && handleEnviar()}
          disabled={estado?.tipo === "ok"}
        />

        {estado && (
          <p className={estado.tipo === "ok" ? "modal__exito" : "modal__error"}>
            {estado.texto}
          </p>
        )}

        {estado?.tipo !== "ok" && (
          <button
            className="modal__btn-primary"
            onClick={handleEnviar}
            disabled={cargando}
          >
            {cargando ? "Enviando..." : "Enviar enlace"}
          </button>
        )}

        <p className="modal__texto">
          ¿Ya lo recuerdas?{" "}
          <span className="modal__link" onClick={abrirLogin}>
            Volver al inicio de sesión
          </span>
        </p>

        <button className="modal__btn-secondary" onClick={cerrar}>Cerrar</button>
      </div>
    </div>
  );
}

export default RecuperarPassword;