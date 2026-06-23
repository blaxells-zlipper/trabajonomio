import { useState, useEffect } from "react";
import "../../styles/admin/AdminProductos.css";

const DJANGO_URL = "http://localhost:8000";

const PRODUCTO_VACIO = {
    nombre: "", marca: "", categoria: "", precio: "",
    stock: "", descripcion: "", imagenUrl: "",
    destacado: false, descuento: 0,
};

export default function AdminProductos() {
    const [productos, setProductos] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [toast, setToast] = useState("");

    const [modalAbierto, setModalAbierto] = useState(false);
    const [modoEditar, setModoEditar] = useState(false);
    const [productoActual, setProductoActual] = useState(PRODUCTO_VACIO);
    const [guardando, setGuardando] = useState(false);

    const token = localStorage.getItem("adminToken");

    const mostrarToast = (msg) => {
        setToast(msg);
        setTimeout(() => setToast(""), 3000);
    };

    const cargarProductos = async () => {
    setLoading(true);
    try {
        const res  = await fetch(`${DJANGO_URL}/api/admin/productos/`, {
            headers: { Authorization: `Bearer ${token}` },
        });
        const data = await res.json();

        // Verificar que sea un array antes de guardar
        if (Array.isArray(data)) {
            setProductos(data);
        } else {
            console.error("Respuesta inesperada:", data);
            setError(data.error || "Error al cargar los productos");
            setProductos([]);
        }
    } catch {
        setError("No se pudo cargar los productos");
        setProductos([]);
    } finally {
        setLoading(false);
    }
};

    useEffect(() => { cargarProductos(); }, []);

    const abrirCrear = () => {
        setProductoActual(PRODUCTO_VACIO);
        setModoEditar(false);
        setModalAbierto(true);
    };

    const abrirEditar = (producto) => {
        setProductoActual({ ...producto });
        setModoEditar(true);
        setModalAbierto(true);
    };

    const guardarProducto = async () => {
        setGuardando(true);
        try {
            const url = modoEditar
                ? `${DJANGO_URL}/api/admin/productos/${productoActual.id}/editar/`
                : `${DJANGO_URL}/api/admin/productos/crear/`;
            const method = modoEditar ? "PUT" : "POST";

            const res = await fetch(url, {
                method,
                headers: {
                    "Content-Type": "application/json",
                    Authorization: `Bearer ${token}`,
                },
                body: JSON.stringify({
                    ...productoActual,
                    precio: parseFloat(productoActual.precio),
                    stock: parseInt(productoActual.stock),
                    descuento: parseInt(productoActual.descuento) || 0,
                }),
            });

            if (!res.ok) { mostrarToast("❌ Error al guardar el producto"); return; }
            mostrarToast(modoEditar ? "✅ Producto actualizado" : "✅ Producto creado");
            setModalAbierto(false);
            cargarProductos();
        } catch {
            mostrarToast("❌ Error de conexión");
        } finally {
            setGuardando(false);
        }
    };

    const deshabilitar = async (id) => {
        if (!confirm("¿Deshabilitar este producto?")) return;
        try {
            await fetch(`${DJANGO_URL}/api/admin/productos/${id}/deshabilitar/`, {
                method: "PATCH",
                headers: { Authorization: `Bearer ${token}` },
            });
            mostrarToast("✅ Producto deshabilitado");
            cargarProductos();
        } catch {
            mostrarToast("❌ Error al deshabilitar");
        }
    };

    const habilitar = async (id) => {
        try {
            await fetch(`${DJANGO_URL}/api/admin/productos/${id}/habilitar/`, {
                method: "PATCH",
                headers: { Authorization: `Bearer ${token}` },
            });
            mostrarToast("✅ Producto habilitado");
            cargarProductos();
        } catch {
            mostrarToast("❌ Error al habilitar");
        }
    };

    return (
        <div className="admin-productos">
            <div className="admin-page-header">
                <h1 className="admin-page-title">Gestión de productos</h1>
                <button onClick={abrirCrear} className="admin-btn-primary">
                    + Agregar producto
                </button>
            </div>

            {toast && <div className="admin-toast">{toast}</div>}
            {loading && <div className="admin-loading">Cargando productos...</div>}
            {error && <div className="admin-error">{error}</div>}

            {!loading && (
                <table className="admin-tabla">
                    <thead>
                        <tr>
                            <th>Imagen</th>
                            <th>Nombre</th>
                            <th>Categoría</th>
                            <th>Precio</th>
                            <th>Stock</th>
                            <th>Estado</th>
                            <th>Acciones</th>
                        </tr>
                    </thead>
                    <tbody>
                        {productos.map((p) => (
                            <tr key={p.id} className={!p.disponible ? "fila-deshabilitada" : ""}>
                                <td>
                                    <img src={p.imagenUrl} alt={p.nombre} className="admin-producto-img" />
                                </td>
                                <td>{p.nombre}<br /><small>{p.marca}</small></td>
                                <td>{p.categoria}</td>
                                <td>S/ {p.precio?.toFixed(2)}</td>
                                <td>{p.stock}</td>
                                <td>
                                    <span className={`admin-badge ${p.disponible ? "disponible" : "deshabilitado"}`}>
                                        {p.disponible ? "Activo" : "Deshabilitado"}
                                    </span>
                                </td>
                                <td className="admin-acciones">
                                    <button onClick={() => abrirEditar(p)} className="admin-btn-editar">
                                        Editar
                                    </button>
                                    {p.disponible ? (
                                        <button onClick={() => deshabilitar(p.id)} className="admin-btn-deshabilitar">
                                            🚫 Deshabilitar
                                        </button>
                                    ) : (
                                        <button onClick={() => habilitar(p.id)} className="admin-btn-habilitar">
                                            ✅ Habilitar
                                        </button>
                                    )}
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            )}

            {modalAbierto && (
                <div className="admin-modal-overlay" onClick={() => setModalAbierto(false)}>
                    <div className="admin-modal" onClick={(e) => e.stopPropagation()}>
                        <h2>{modoEditar ? "Editar producto" : "Nuevo producto"}</h2>

                        <div className="admin-modal-grid">
                            {[
                                { label: "Nombre", key: "nombre", type: "text" },
                                { label: "Marca", key: "marca", type: "text" },
                                { label: "Categoría", key: "categoria", type: "text" },
                                { label: "Precio", key: "precio", type: "number" },
                                { label: "Stock", key: "stock", type: "number" },
                                { label: "Descuento %", key: "descuento", type: "number" },
                                { label: "URL Imagen", key: "imagenUrl", type: "text" },
                            ].map(({ label, key, type }) => (
                                <div key={key} className="admin-input-group">
                                    <label>{label}</label>
                                    <input
                                        type={type}
                                        value={productoActual[key] ?? ""}
                                        onChange={(e) => setProductoActual({ ...productoActual, [key]: e.target.value })}
                                    />
                                </div>
                            ))}

                            <div className="admin-input-group full-width">
                                <label>Descripción</label>
                                <textarea
                                    value={productoActual.descripcion ?? ""}
                                    onChange={(e) => setProductoActual({ ...productoActual, descripcion: e.target.value })}
                                    rows={3}
                                />
                            </div>

                            <div className="admin-input-group checkbox-group">
                                <label>
                                    <input
                                        type="checkbox"
                                        checked={productoActual.destacado ?? false}
                                        onChange={(e) => setProductoActual({ ...productoActual, destacado: e.target.checked })}
                                    />
                                    Producto destacado
                                </label>
                            </div>
                        </div>

                        <div className="admin-modal-actions">
                            <button onClick={() => setModalAbierto(false)} className="admin-btn-cancelar">
                                Cancelar
                            </button>
                            <button onClick={guardarProducto} className="admin-btn-primary" disabled={guardando}>
                                {guardando ? "Guardando..." : "Guardar"}
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}