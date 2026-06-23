import { useEffect, useState } from "react";
import { Outlet, NavLink, useNavigate } from "react-router-dom";
import "../../styles/admin/AdminLayout.css";

export default function AdminLayout() {
  const navigate  = useNavigate();
  const [usuario, setUsuario] = useState(null);

  useEffect(() => {
    const token = localStorage.getItem("adminToken");
    const user  = localStorage.getItem("adminUsuario");
    if (!token || !user) { navigate("/admin/login"); return; }
    const parsed = JSON.parse(user);
    if (parsed.rol !== "ADMIN") { navigate("/"); return; }
    setUsuario(parsed);
  }, []);

  const cerrarSesion = () => {
    localStorage.removeItem("adminToken");
    localStorage.removeItem("adminUsuario");
    navigate("/");
  };

  if (!usuario) return null;

  return (
    <div className="admin-layout">
      <aside className="admin-sidebar">
        <div className="admin-logo">
          <img
            src="../images/technova-logo.png"
            alt="TechNova AI Logo"
            className="header__logo-imagen"
          />
          <span>TechNova</span>
          <small>Panel Admin</small>
        </div>

        <nav className="admin-nav">
          <NavLink to="/admin/estadisticas" className={({ isActive }) => isActive ? "admin-nav-link active" : "admin-nav-link"}>
            Estadísticas
          </NavLink>
          <NavLink to="/admin/productos" className={({ isActive }) => isActive ? "admin-nav-link active" : "admin-nav-link"}>
           Productos
          </NavLink>
          <NavLink to="/admin/pedidos" className={({ isActive }) => isActive ? "admin-nav-link active" : "admin-nav-link"}>
            Pedidos
          </NavLink>
          <NavLink to="/admin/devoluciones" className={({ isActive }) => isActive ? "admin-nav-link active" : "admin-nav-link"}>
            Devoluciones
          </NavLink>
          <NavLink to="/admin/cupones" className={({ isActive }) => isActive ? "admin-nav-link active" : "admin-nav-link"}>
            Cupones
          </NavLink>
          {/* HU-18 */}
          <NavLink to="/admin/usuarios" className={({ isActive }) => isActive ? "admin-nav-link active" : "admin-nav-link"}>
            Usuarios
          </NavLink>
          {/* HU-19 */}
          <NavLink to="/admin/recomendaciones" className={({ isActive }) => isActive ? "admin-nav-link active" : "admin-nav-link"}>
            Recomendaciones
          </NavLink>
        </nav>

        <div className="admin-user-info">
          <span>{usuario.nombre}</span>
          <button onClick={cerrarSesion} className="admin-logout-btn">Cerrar sesión</button>
        </div>
      </aside>

      <main className="admin-main">
        <Outlet />
      </main>
    </div>
  );
}