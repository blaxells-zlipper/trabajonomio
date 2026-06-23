import { useEffect, useState } from "react";
import "../styles/Catalogo.css";
import DetalleProducto from "./DetalleProducto";

function Catalogo({ onAgregarAlCarrito, onToggleFavorito, usuario, onComparar }) {

  const [productos, setProductos]   = useState([]);
  const [cargando, setCargando]     = useState(true);

  const [categoria, setCategoria]   = useState("");
  const [marca, setMarca]           = useState("");
  const [precioMin, setPrecioMin]   = useState("");
  const [precioMax, setPrecioMax]   = useState("");

  const [categorias, setCategorias] = useState([]);
  const [marcas, setMarcas]         = useState([]);

  const [productoSeleccionado, setProductoSeleccionado] = useState(null);
  const [productoDetalle, setProductoDetalle]           = useState(null);
  const [visible, setVisible]                           = useState(8);

  const [selComparar, setSelComparar] = useState(new Set());

  useEffect(() => {
    fetch("http://localhost:8081/productos")
      .then((res) => res.json())
      .then((data) => {
        const lista = Array.isArray(data) ? data : [];
        setProductos(lista);
        setCategorias([...new Set(lista.map((p) => p.categoria))].sort());
        setMarcas([...new Set(lista.map((p) => p.marca))].sort());
        setVisible(8);
        setCargando(false);
      })
      .catch(() => setCargando(false));
  }, []);

  useEffect(() => {
    const handleScroll = () => {
      if (window.innerHeight + window.scrollY >= document.body.offsetHeight - 300) {
        setVisible((prev) => prev + 8);
      }
    };
    window.addEventListener("scroll", handleScroll);
    return () => window.removeEventListener("scroll", handleScroll);
  }, []);

  const aplicarFiltros = () => {
    const params = new URLSearchParams();
    if (categoria) params.append("categoria", categoria);
    if (marca)     params.append("marca", marca);
    if (precioMin) params.append("precioMin", precioMin);
    if (precioMax) params.append("precioMax", precioMax);
    setCargando(true);
    fetch(`http://localhost:8081/productos/filtrar?${params}`)
      .then((res) => res.json())
      .then((data) => { setProductos(Array.isArray(data) ? data : []); setVisible(8); setCargando(false); })
      .catch(() => { setProductos([]); setCargando(false); });
  };

  const limpiarFiltros = () => {
    setCategoria(""); setMarca(""); setPrecioMin(""); setPrecioMax("");
    setProductoSeleccionado(null);
    setCargando(true);
    fetch("http://localhost:8081/productos")
      .then((res) => res.json())
      .then((data) => { setProductos(Array.isArray(data) ? data : []); setVisible(8); setCargando(false); })
      .catch(() => setCargando(false));
  };

  const handleBusqueda = (producto) => {
    if (!producto) { limpiarFiltros(); return; }
    setProductoSeleccionado(producto);
    setProductos([producto]);
    setVisible(8);
    setCargando(false);
  };

  const toggleComparar = (id) => {
    setSelComparar((prev) => {
      const next = new Set(prev);
      if (next.has(id)) {
        next.delete(id);
      } else {
        if (next.size >= 4) return prev; 
        next.add(id);
      }
      return next;
    });
  };

  const limpiarComparar = () => setSelComparar(new Set());

  const handleComparar = () => {
    if (selComparar.size < 2) return;
    onComparar([...selComparar]);
  };

  const productosAMostrar = productoSeleccionado ? [productoSeleccionado] : productos;

  return (
    <section id="catalogo-seccion">
      <div className="catalogo">
        <h2 className="catalogo__titulo">Nuestros Productos</h2>

        <div className="catalogo__filtros">
          <select className="catalogo__select" value={categoria} onChange={(e) => setCategoria(e.target.value)}>
            <option value="">Todas las categorías</option>
            {categorias.map((c) => <option key={c} value={c}>{c}</option>)}
          </select>

          <select className="catalogo__select" value={marca} onChange={(e) => setMarca(e.target.value)}>
            <option value="">Todas las marcas</option>
            {marcas.map((m) => <option key={m} value={m}>{m}</option>)}
          </select>

          <input className="catalogo__input" type="number" placeholder="Precio mín"
            value={precioMin} onChange={(e) => setPrecioMin(e.target.value)} />
          <input className="catalogo__input" type="number" placeholder="Precio máx"
            value={precioMax} onChange={(e) => setPrecioMax(e.target.value)} />

          <button className="catalogo__btn-filtrar" onClick={aplicarFiltros}>Filtrar</button>
          <button className="catalogo__btn-limpiar" onClick={limpiarFiltros}>Limpiar</button>
        </div>

        {cargando ? (
          <p>Cargando productos...</p>
        ) : productosAMostrar.length === 0 ? (
          <p className="catalogo__vacio">No se encontraron productos con esos filtros.</p>
        ) : (
          <div className="catalogo__grid">
            {productosAMostrar.slice(0, visible).map((producto) => {
              const enComparar = selComparar.has(producto.id);
              return (
                <div
                  key={producto.id}
                  className={`producto-card ${enComparar ? "producto-card--en-comparar" : ""}`}
                >
                  <img
                    className="producto-card__img producto-card__img--clickable"
                    src={producto.imagenUrl}
                    alt={producto.nombre}
                    loading="lazy"
                    onClick={() => setProductoDetalle(producto)}
                  />

                  <div className="producto-card__info">
                    <h3
                      className="producto-card__nombre producto-card__nombre--clickable"
                      onClick={() => setProductoDetalle(producto)}
                    >
                      {producto.nombre}
                    </h3>
                    <p className="producto-card__marca">{producto.marca}</p>
                    <p className="producto-card__precio">S/. {producto.precio}</p>
                    <p className="producto-card__stock">Stock: {producto.stock}</p>
                    {producto.descuento > 0 && (
                      <span className="producto-card__descuento">-{producto.descuento}%</span>
                    )}

                    <div className="producto-card__botones">
                      <button
                        className="producto-card__btn-carrito"
                        onClick={() => onAgregarAlCarrito(producto)}
                      >
                        Agregar
                      </button>
                      <button 
                        className="producto-card__btn-favorito"
                        onClick={() => onToggleFavorito(producto.id)}
                      >
                        ❤️
                      </button>
                    </div>

                    <button
                      className={`producto-card__btn-comparar ${enComparar ? "producto-card__btn-comparar--activo" : ""}`}
                      onClick={() => toggleComparar(producto.id)}
                      disabled={!enComparar && selComparar.size >= 4}
                      title={
                        enComparar
                          ? "Quitar del comparador"
                          : selComparar.size >= 4
                          ? "Máximo 4 productos"
                          : "Agregar al comparador"
                      }
                    >
                      {enComparar ? "✓ Comparando" : "Comparar"}
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {selComparar.size >= 1 && (
        <div className="comparar-barra">
          <span className="comparar-barra__texto">
            {selComparar.size === 1
              ? "Selecciona al menos 1 producto más para comparar"
              : `${selComparar.size} productos listos para comparar`}
          </span>
          <div className="comparar-barra__acciones">
            <button
              className="comparar-barra__btn-limpiar"
              onClick={limpiarComparar}
            >
              Limpiar
            </button>
            <button
              className="comparar-barra__btn-comparar"
              onClick={handleComparar}
              disabled={selComparar.size < 2}
            >
              Comparar ahora
            </button>
          </div>
        </div>
      )}

      {productoDetalle && (
        <DetalleProducto
          producto={productoDetalle}
          usuario={usuario}
          onCerrar={() => setProductoDetalle(null)}
          onAgregarAlCarrito={onAgregarAlCarrito}
        />
      )}
    </section>
  );
}

export default Catalogo;