import { useState } from "react";
import { useNavigate } from "react-router-dom";
import "../../styles/admin/AdminLogin.css";

const DJANGO_URL = "http://localhost:8000";
const SPRING_URL = "http://localhost:8081";

export default function AdminLogin() {
  const navigate = useNavigate();
  const [correo,   setCorreo]   = useState("");
  const [password, setPassword] = useState("");
  const [error,    setError]    = useState("");
  const [loading,  setLoading]  = useState(false);

  const handleLogin = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);

    try {
      // 1. Login en Spring Boot para obtener token y rol
      const res  = await fetch(`${SPRING_URL}/usuarios/login`, {
        method:  "POST",
        headers: { "Content-Type": "application/json" },
        body:    JSON.stringify({ correo, password }),
      });
      const data = await res.json();

      if (!res.ok) {
        setError(data.error || "Credenciales incorrectas");
        return;
      }

      if (data.rol !== "ADMIN") {
        setError("No tienes permisos de administrador");
        return;
      }

      // 2. Guardar token y datos en localStorage
      localStorage.setItem("adminToken",   data.token);
      localStorage.setItem("adminUsuario", JSON.stringify(data));

      navigate("/admin/estadisticas");
    } catch {
      setError("Error al conectar con el servidor");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="admin-login-page">
      <div className="admin-login-card">
  <div className="admin-login-logo-contenedor">
    <img 
      src="../images/technova-logo.png" 
      alt="TechNova AI Admin Logo" 
      className="admin-login-logo-img" 
    />
    <h1 className="admin-login-logo">
      TechNova <span>AI</span>
    </h1>
  </div>
  <h2>Panel Administrativo</h2>


        <form onSubmit={handleLogin} className="admin-login-form">
          <div className="admin-input-group">
            <label>Correo</label>
            <input
              type="email"
              value={correo}
              onChange={(e) => setCorreo(e.target.value)}
              placeholder="admin@technova.com"
              required
            />
          </div>

          <div className="admin-input-group">
            <label>Contraseña</label>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              required
            />
          </div>

          {error && <div className="admin-login-error">{error}</div>}

          <button type="submit" className="admin-login-btn" disabled={loading}>
            {loading ? "Ingresando..." : "Ingresar"}
          </button>
        </form>
      </div>
    </div>
  );
}