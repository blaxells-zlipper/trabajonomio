import { useState, useEffect, useRef } from "react";
import { ShoppingCart, Heart, User, Search, Package, Settings } from "lucide-react";
import "../styles/Header.css";

function Header({
  abrirLogin,
  usuario,
  cerrarSesion,
  abrirCarrito,
  abrirFavoritos,
  abrirPedidos,
  abrirPerfil,
  totalItems,
  abrirDetalleProducto
}) {
  const [scrolled, setScrolled] = useState(false);
  const [menuAbierto, setMenuAbierto] = useState(false);

  const [query, setQuery] = useState("");
  const [sugerencias, setSugerencias] = useState([]);
  const [cargando, setCargando] = useState(false);
  const [mostrar, setMostrar] = useState(false);
  const timerRef = useRef(null);
  const menuRef = useRef(null);

  useEffect(() => {
    const handleScroll = () => setScrolled(window.scrollY > 10);
    window.addEventListener("scroll", handleScroll);
    return () => window.removeEventListener("scroll", handleScroll);
  }, []);

  useEffect(() => {
    const handleClickFuera = (e) => {
      if (menuRef.current && !menuRef.current.contains(e.target)) {
        setMenuAbierto(false);
      }
    };
    document.addEventListener("mousedown", handleClickFuera);
    return () => document.removeEventListener("mousedown", handleClickFuera);
  }, []);

  useEffect(() => {
    if (query.trim().length < 2) {
      setSugerencias([]);
      setMostrar(false);
      return;
    }
    clearTimeout(timerRef.current);
    timerRef.current = setTimeout(() => {
      setCargando(true);
      fetch(`http://localhost:8081/busqueda?q=${encodeURIComponent(query)}`)
        .then((res) => res.json())
        .then((data) => {
          setSugerencias(data.slice(0, 6));
          setMostrar(true);
          setCargando(false);
        })
        .catch(() => setCargando(false));
    }, 300);
    return () => clearTimeout(timerRef.current);
  }, [query]);

  const handleLimpiar = () => {
    setQuery("");
    setSugerencias([]);
    setMostrar(false);
  };

  const handleClickCuenta = () => {
    if (usuario) {
      setMenuAbierto((prev) => !prev);
    } else {
      abrirLogin();
    }
  };

  const handleCerrarSesion = () => {
    setMenuAbierto(false);
    cerrarSesion();
  };

  const handleAbrirPerfil = () => {
    setMenuAbierto(false);
    abrirPerfil();
  };

  const handleAbrirPedidos = () => {
    setMenuAbierto(false);
    abrirPedidos();
  };

  return (
    <header className={`header ${scrolled ? "header--scrolled" : ""}`}>
      <div className="header__inner">

        <div className="header__logo-contenedor">
          <img
            src="./images/technova-logo.png"
            alt="TechNova AI Logo"
            className="header__logo-imagen"
          />
          <h1 className="header__logo-texto">
            TechNova <span>AI</span>
          </h1>
        </div>


        <div className="header__buscador">
          <div className="header__buscador-campo">
            <input
              className="header__buscador-input"
              type="text"
              placeholder="Buscar productos..."
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              onFocus={() => sugerencias.length > 0 && setMostrar(true)}
            />
            {query && (
              <button className="header__buscador-limpiar" onClick={handleLimpiar}>✕</button>
            )}
            <span className="header__buscador-lupa">
              {cargando ? "⏳" : <Search size={18} color="white" />}
            </span>
          </div>

          {mostrar && sugerencias.length > 0 && (
            <div className="header__sugerencias">

              <div className="header__sugerencias-left">
                <p className="header__sugerencias-titulo">
                  Productos encontrados
                </p>

                {sugerencias.map((p) => (
                  <div
                    key={`left-${p.id}`}
                    className="header__resultado-simple"
                    onClick={() => {
                      setQuery(p.nombre);
                      setMostrar(false);
                      abrirDetalleProducto(p);
                    }}
                  >
                    <span>{p.nombre}</span>
                  </div>
                ))}
              </div>

              <div className="header__sugerencias-right">
                <p className="header__sugerencias-titulo">
                  Productos para "{query}"
                </p>

                <div className="header__productos-grid">
                  {sugerencias.slice(0, 3).map((p) => (
                    <div
                      key={p.id}
                      className="header__producto-card"
                      onClick={() => {
                        setQuery(p.nombre);
                        setMostrar(false);
                        abrirDetalleProducto(p);
                      }}
                    >
                      <img
                        src={p.imagenUrl}
                        alt={p.nombre}
                        className="header__producto-img"
                      />

                      <div className="header__producto-info">
                        <p className="header__producto-nombre">
                          {p.nombre}
                        </p>

                        <p className="header__producto-precio">
                          S/. {p.precio}
                        </p>

                        {p.descuento > 0 && (
                          <span className="header__producto-descuento">
                            -{p.descuento}% DSCTO
                          </span>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              </div>

            </div>
          )}


          {mostrar && sugerencias.length === 0 && !cargando && query.length >= 2 && (
            <div className="header__sugerencias-vacio">
              No se encontraron productos para "{query}"
            </div>
          )}
        </div>

        <div className="header__acciones">
          {usuario && (
            <span className="header__bienvenida">Hola, {usuario.nombre}</span>
          )}

          <div className="header__cuenta" ref={menuRef}>
            <div
              className={`header__icono ${menuAbierto ? "header__icono--activo" : ""}`}
              onClick={handleClickCuenta}
              title={usuario ? "Mi cuenta" : "Iniciar sesión"}
            >
              <User size={26} color="white" />
            </div>

            {menuAbierto && usuario && (
              <div className="header__menu-cuenta">
                <div className="header__menu-header">
                  <div className="header__menu-avatar">
                    {usuario.fotoPerfil
                      ? <img src={usuario.fotoPerfil} alt={usuario.nombre} className="header__menu-avatar-img" />
                      : usuario.nombre?.charAt(0).toUpperCase()
                    }
                  </div>
                  <div>
                    <span className="header__menu-nombre">{usuario.nombre}</span>
                    <span className="header__menu-correo">{usuario.correo}</span>
                  </div>
                </div>

                <hr className="header__menu-divider" />

                <button className="header__menu-opcion" onClick={handleAbrirPerfil}>
                  <Settings size={15} />
                  Mi perfil
                </button>

                <button className="header__menu-opcion" onClick={handleAbrirPedidos}>
                  <Package size={15} />
                  Mis pedidos
                </button>

                <hr className="header__menu-divider" />

                <button
                  className="header__menu-opcion header__menu-opcion--danger"
                  onClick={handleCerrarSesion}
                >
                  Cerrar sesión
                </button>
              </div>
            )}
          </div>

          <div className="header__icono" onClick={abrirFavoritos} title="Favoritos">
            <Heart size={26} color="white" />
          </div>

          <div className="header__icono header__carrito" onClick={abrirCarrito} title="Carrito">
            <ShoppingCart size={28} color="white" />
            {totalItems > 0 && (
              <span className="header__badge">{totalItems}</span>
            )}
          </div>
        </div>

      </div>
    </header>
  );
}

export default Header;