import { useState, useEffect } from "react";
import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import Header from "./components/Header";
import Hero from "./components/Hero";
import Catalogo from "./components/Catalogo";
import LoginModal from "./components/LoginModal";
import RegisterModal from "./components/RegisterModal";
import Carrito from "./components/Carrito";
import Checkout from "./components/Checkout";
import Favoritos from "./components/Favoritos";
import Toast from "./components/Toast";
import Perfil from "./components/Perfil";
import MisPedidos from "./components/MisPedidos";
import DetalleProducto from "./components/DetalleProducto";
import AdminLayout from "./components/admin/AdminLayout";
import AdminProductos from "./components/admin/AdminProductos";
import AdminEstadisticas from "./components/admin/AdminEstadisticas";
import AdminPedidos from "./components/admin/AdminPedidos";
import AdminCupones from "./components/admin/AdminCupones";
import AdminDevoluciones from "./components/admin/AdminDevoluciones";
import AdminUsuarios from "./components/admin/AdminUsuarios";   // HU-18
import AdminLogin from "./components/admin/AdminLogin";
import ComparadorProductos from "./components/ComparadorProductos";
import RecuperarPassword from "./components/RecuperarPassword";
import ResetPassword from "./components/ResetPassword";
import ChatbotWidget from "./components/ChatbotWidget";
import Recomendaciones from "./components/Recomendaciones";
import AdminRecomendaciones from "./components/admin/AdminRecomendaciones";

function Home() {
  const [modalAbierto, setModalAbierto] = useState(null);
  const [usuario, setUsuario] = useState(null);
  const [token, setToken] = useState(null);

  const [carritoAbierto, setCarritoAbierto] = useState(false);
  const [checkoutAbierto, setCheckoutAbierto] = useState(false);
  const [favoritosAbierto, setFavoritosAbierto] = useState(false);
  const [pedidosAbierto, setPedidosAbierto] = useState(false);
  const [perfilAbierto, setPerfilAbierto] = useState(false);
  const [productoDetalle, setProductoDetalle] = useState(null);
  const [comparadorProductos, setComparadorProductos] = useState(null);

  const [refreshCarrito, setRefreshCarrito] = useState(0);
  const [totalItems, setTotalItems] = useState(0);
  const [toast, setToast] = useState(null);
  const [refreshRecomendaciones, setRefreshRecomendaciones] = useState(0);


  useEffect(() => { calcularTotalItems(); }, [refreshCarrito, usuario]);

  const calcularTotalItems = () => {
    if (usuario) {
      fetch(`http://localhost:8081/carrito/${usuario.id}`)
        .then(r => r.json())
        .then(data => setTotalItems(data.reduce((acc, item) => acc + item.cantidad, 0)))
        .catch(() => setTotalItems(0));
    } else {
      const local = JSON.parse(localStorage.getItem("carrito") || "[]");
      setTotalItems(local.reduce((acc, item) => acc + item.cantidad, 0));
    }
  };

  const mostrarToast = (mensaje) => { setToast(mensaje); setTimeout(() => setToast(null), 3000); };

  const agregarAlCarrito = (producto) => {
    if (usuario) {
      fetch("http://localhost:8081/carrito/agregar", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ usuarioId: usuario.id, productoId: producto.id }),
      }).then(() => { setRefreshCarrito(r => r + 1); mostrarToast(`✅ ${producto.nombre} agregado al carrito`); });
    } else {
      const local = JSON.parse(localStorage.getItem("carrito") || "[]");
      const existente = local.find(i => i.productoId === producto.id);
      if (existente) existente.cantidad += 1;
      else local.push({ productoId: producto.id, cantidad: 1, producto });
      localStorage.setItem("carrito", JSON.stringify(local));
      setRefreshCarrito(r => r + 1);
      mostrarToast(`✅ ${producto.nombre} agregado al carrito`);
    }
  };

  const toggleFavorito = (productoId) => {
    if (!usuario) { setModalAbierto("login"); return; }
    fetch("http://localhost:8081/favoritos/toggle", {
      method: "POST", headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ usuarioId: usuario.id, productoId }),
    });
  };

  const handleLoginExitoso = async (data) => {
    setUsuario(data); setToken(data.token); setModalAbierto(null);
    const local = JSON.parse(localStorage.getItem("carrito") || "[]");
    if (local.length > 0) {
      for (const item of local) {
        await fetch("http://localhost:8081/carrito/agregar", {
          method: "POST", headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ usuarioId: data.id, productoId: item.producto.id }),
        });
      }
      localStorage.removeItem("carrito");
      setRefreshCarrito(r => r + 1);
    }
  };

  const handleComparar = async (ids) => {
    try {
      const params = ids.map(id => `ids=${id}`).join("&");
      const res = await fetch(`http://localhost:8081/productos/comparar?${params}`);
      const data = await res.json();
      if (!res.ok) { mostrarToast(`⚠️ ${data.error || "No se pudo cargar el comparador"}`); return; }
      setComparadorProductos(data);
    } catch { mostrarToast("⚠️ Error al conectar con el servidor"); }
  };

  return (
    <div>
      <Header
        abrirLogin={() => setModalAbierto("login")}
        usuario={usuario}
        cerrarSesion={() => { setUsuario(null); setToken(null); }}
        abrirCarrito={() => setCarritoAbierto(true)}
        abrirFavoritos={() => setFavoritosAbierto(true)}
        abrirPedidos={() => setPedidosAbierto(true)}
        abrirPerfil={() => setPerfilAbierto(true)}
        totalItems={totalItems}
        abrirDetalleProducto={producto => setProductoDetalle(producto)}
      />
      <Hero />
      <Recomendaciones
        usuario={usuario}
        onAgregarAlCarrito={agregarAlCarrito}
        onToggleFavorito={toggleFavorito}
        onVerDetalle={producto => setProductoDetalle(producto)}
        refreshKey={refreshRecomendaciones}
      />
      <Catalogo onAgregarAlCarrito={agregarAlCarrito} onToggleFavorito={toggleFavorito} usuario={usuario} onComparar={handleComparar} />
      <ChatbotWidget />
      {toast && <Toast mensaje={toast} />}

      {modalAbierto === "login" && (
        <LoginModal cerrar={() => setModalAbierto(null)} abrirRegistro={() => setModalAbierto("registro")}
          abrirRecuperar={() => setModalAbierto("recuperar")} onLoginExitoso={handleLoginExitoso} />
      )}
      {modalAbierto === "registro" && (
        <RegisterModal cerrar={() => setModalAbierto(null)} abrirLogin={() => setModalAbierto("login")} />
      )}
      {modalAbierto === "recuperar" && (
        <RecuperarPassword cerrar={() => setModalAbierto(null)} abrirLogin={() => setModalAbierto("login")} />
      )}
      {perfilAbierto && usuario && (
        <Perfil usuario={usuario} onCerrar={() => setPerfilAbierto(false)}
          onUsuarioActualizado={u => setUsuario({ ...usuario, ...u })} />
      )}
      {pedidosAbierto && usuario && (
        <MisPedidos usuario={usuario} onCerrar={() => setPedidosAbierto(false)} />
      )}
      {carritoAbierto && (
        <Carrito usuario={usuario} cerrar={() => setCarritoAbierto(false)} key={refreshCarrito}
          onProcederCheckout={() => { setCarritoAbierto(false); setCheckoutAbierto(true); }} />
      )}
      {checkoutAbierto && (
        <Checkout usuario={usuario} cerrar={() => setCheckoutAbierto(false)}
          onPedidoConfirmado={() => {
            setRefreshCarrito(r => r + 1);
            setRefreshRecomendaciones(r => r + 1);
          }}
        />
      )}
      {favoritosAbierto && (
        <Favoritos usuario={usuario} cerrar={() => setFavoritosAbierto(false)} onAgregarAlCarrito={agregarAlCarrito} />
      )}
      {productoDetalle && (
        <DetalleProducto producto={productoDetalle} usuario={usuario}
          onCerrar={() => setProductoDetalle(null)} onAgregarAlCarrito={agregarAlCarrito} />
      )}
      {comparadorProductos && (
        <ComparadorProductos productos={comparadorProductos} onCerrar={() => setComparadorProductos(null)}
          onVerDetalle={p => { setComparadorProductos(null); setProductoDetalle(p); }}
          onAgregarAlCarrito={p => agregarAlCarrito(p)} />
      )}
    </div>
  );
}

function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<Home />} />
        <Route path="/reset-password/:token" element={<ResetPassword />} />
        <Route path="/admin/login" element={<AdminLogin />} />
        <Route path="/admin" element={<AdminLayout />}>
          <Route index element={<Navigate to="/admin/estadisticas" replace />} />
          <Route path="estadisticas" element={<AdminEstadisticas />} />
          <Route path="productos" element={<AdminProductos />} />
          <Route path="pedidos" element={<AdminPedidos />} />
          <Route path="devoluciones" element={<AdminDevoluciones />} />
          <Route path="cupones" element={<AdminCupones />} />
          <Route path="usuarios" element={<AdminUsuarios />} />
          <Route path="recomendaciones" element={<AdminRecomendaciones />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}
export default App;