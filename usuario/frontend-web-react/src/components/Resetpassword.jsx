import { useState } from "react";
import { useParams, useNavigate } from "react-router-dom";
import "../styles/ResetPassword.css";

const REGLAS = [
  { id: "len",   texto: "Mínimo 8 caracteres",       test: (v) => v.length >= 8 },
  { id: "upper", texto: "Al menos una mayúscula",     test: (v) => /[A-Z]/.test(v) },
  { id: "num",   texto: "Al menos un número",         test: (v) => /[0-9]/.test(v) },
];

function ResetPassword() {
  const { token }   = useParams();
  const navigate    = useNavigate();

  const [password,  setPassword]  = useState("");
  const [confirmar, setConfirmar] = useState("");
  const [estado,    setEstado]    = useState(null); 
  const [cargando,  setCargando]  = useState(false);
  const [exito,     setExito]     = useState(false);

  const reglasOk   = REGLAS.every((r) => r.test(password));
  const coinciden  = password === confirmar;

  const handleSubmit = async () => {
    if (!reglasOk) {
      setEstado({ tipo: "error", texto: "La contraseña no cumple los requisitos mínimos." });
      return;
    }
    if (!coinciden) {
      setEstado({ tipo: "error", texto: "Las contraseñas no coinciden." });
      return;
    }

    setCargando(true);
    setEstado(null);

    try {
      const res  = await fetch("http://localhost:8081/usuarios/reset-password", {
        method:  "POST",
        headers: { "Content-Type": "application/json" },
        body:    JSON.stringify({ token, nuevaPassword: password }),
      });
      const data = await res.json();

      if (!res.ok) {
        setEstado({ tipo: "error", texto: data.error || "No se pudo actualizar la contraseña." });
      } else {
        setExito(true);
        setTimeout(() => navigate("/"), 3000);
      }
    } catch {
      setEstado({ tipo: "error", texto: "No se pudo conectar con el servidor." });
    } finally {
      setCargando(false);
    }
  };

  if (exito) {
    return (
      <div className="reset-page">
        <div className="reset-card reset-card--exito">
          <div className="reset-exito__icono">✅</div>
          <h2 className="reset-exito__titulo">¡Contraseña actualizada!</h2>
          <p className="reset-exito__texto">
            Tu contraseña fue cambiada correctamente. Serás redirigido al inicio en unos segundos.
          </p>
          <button className="reset-btn" onClick={() => navigate("/")}>
            Ir al inicio
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="reset-page">
      <div className="reset-card">
        <div className="reset-brand">
          <span className="reset-brand__logo">⚡</span>
          <span className="reset-brand__nombre">TechNova AI</span>
        </div>

        <h2 className="reset-titulo">Nueva contraseña</h2>
        <p className="reset-sub">Elige una contraseña segura para tu cuenta.</p>

        <label className="reset-label">Nueva contraseña</label>
        <input
          className="reset-input"
          type="password"
          placeholder="Mínimo 8 caracteres"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
        />

        <ul className="reset-reglas">
          {REGLAS.map((r) => {
            const ok = r.test(password);
            return (
              <li
                key={r.id}
                className={`reset-regla ${password.length > 0 ? (ok ? "reset-regla--ok" : "reset-regla--fail") : ""}`}
              >
                <span className="reset-regla__icono">{ok ? "✓" : "○"}</span>
                {r.texto}
              </li>
            );
          })}
        </ul>

        <label className="reset-label">Confirmar contraseña</label>
        <input
          className={`reset-input ${confirmar.length > 0 ? (coinciden ? "reset-input--ok" : "reset-input--error") : ""}`}
          type="password"
          placeholder="Repite la contraseña"
          value={confirmar}
          onChange={(e) => setConfirmar(e.target.value)}
          onKeyDown={(e) => e.key === "Enter" && handleSubmit()}
        />
        {confirmar.length > 0 && !coinciden && (
          <p className="reset-match-error">Las contraseñas no coinciden</p>
        )}

        {estado && (
          <p className={`reset-mensaje reset-mensaje--${estado.tipo}`}>
            {estado.texto}
          </p>
        )}

        <button
          className="reset-btn"
          onClick={handleSubmit}
          disabled={cargando || !reglasOk || !coinciden}
        >
          {cargando ? "Guardando..." : "Guardar contraseña"}
        </button>

        <p className="reset-volver">
          <span onClick={() => navigate("/")} style={{ cursor: "pointer", color: "#6c8fff" }}>
            ← Volver al inicio
          </span>
        </p>
      </div>
    </div>
  );
}

export default ResetPassword;