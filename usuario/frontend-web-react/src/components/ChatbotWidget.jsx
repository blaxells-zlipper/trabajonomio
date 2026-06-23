import { useState, useRef, useEffect } from "react";
import "../styles/ChatbotWidget.css";

const BIENVENIDA = {
  rol: "assistant",
  texto:
    "¡Hola! Soy **TechNova AI**, tu asistente de recomendaciones tecnológicas.\n\nPara ayudarte mejor, necesito saber:\n1.  ¿Cuál es tu **presupuesto máximo** (en soles)?\n2. ¿Para qué usarás el producto? (gaming, trabajo, estudio, diseño, etc.)",
};

function MensajeAnimado({ texto, onDone }) {
  const [mostrado, setMostrado] = useState("");

  useEffect(() => {
    let i = 0;
    setMostrado("");
    const intervalo = setInterval(() => {
      i++;
      setMostrado(texto.slice(0, i));
      if (i >= texto.length) {
        clearInterval(intervalo);
        if (onDone) onDone();
      }
    }, 8); // velocidad: 8ms por caracter — ajusta a gusto
    return () => clearInterval(intervalo);
  }, [texto]);

  return <>{renderTexto(mostrado)}</>;
}

// Renderiza **negrita** básico
function renderTexto(texto) {
  const partes = texto.split(/(\*\*[^*]+\*\*)/g);
  return partes.map((parte, i) =>
    parte.startsWith("**") && parte.endsWith("**") ? (
      <strong key={i}>{parte.slice(2, -2)}</strong>
    ) : (
      <span key={i} style={{ whiteSpace: "pre-wrap" }}>{parte}</span>
    )
  );
}

export default function ChatbotWidget() {
  const [abierto, setAbierto] = useState(false);
  const [mensajes, setMensajes] = useState([BIENVENIDA]);
  const [input, setInput] = useState("");
  const [cargando, setCargando] = useState(false);
  // índice del último mensaje del assistant que debe animarse
  const [animandoIdx, setAnimandoIdx] = useState(null);
  const bottomRef = useRef(null);
  const mensajesRef = useRef(null);

  // Scroll suave solo cuando llega mensaje nuevo
  useEffect(() => {
    if (!abierto) return;
    const el = mensajesRef.current;
    if (!el) return;
    // Solo hace scroll si el usuario ya estaba cerca del fondo
    const distanciaFondo = el.scrollHeight - el.scrollTop - el.clientHeight;
    if (distanciaFondo < 120) {
      bottomRef.current?.scrollIntoView({ behavior: "smooth" });
    }
  }, [mensajes, abierto]);

  const enviar = async () => {
    const texto = input.trim();
    if (!texto || cargando) return;

    const nuevosMensajes = [...mensajes, { rol: "user", texto }];
    setMensajes(nuevosMensajes);
    setInput("");
    setCargando(true);

    try {
      const historialParaAPI = nuevosMensajes
        .slice(1)
        .slice(0, -1)
        .map((m) => ({ rol: m.rol, texto: m.texto }));

      const res = await fetch("http://localhost:8081/chat/mensaje", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ mensaje: texto, historial: historialParaAPI }),
      });

      const data = await res.json();
      const nuevoIdx = nuevosMensajes.length; // índice del mensaje que vamos a agregar
      setMensajes((prev) => [...prev, { rol: "assistant", texto: data.respuesta }]);
      setAnimandoIdx(nuevoIdx);
    } catch {
      setMensajes((prev) => [
        ...prev,
        { rol: "assistant", texto: "❌ No pude conectar con el servidor. Verifica que el backend esté corriendo." },
      ]);
    } finally {
      setCargando(false);
    }
  };

  const handleKeyDown = (e) => {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      enviar();
    }
  };

  const reiniciar = () => {
    setMensajes([BIENVENIDA]);
    setInput("");
    setAnimandoIdx(null);
  };

  return (
    <>
      {/* ── Botón flotante ── */}
      <button
        className={`chatbot-toggle ${abierto ? "chatbot-toggle" : ""}`}
        onClick={() => setAbierto((v) => !v)}
        aria-label="Abrir asistente"
      >
        {abierto ? (
          <svg className="chatbot-toggle__svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5">
            <line x1="18" y1="6" x2="6" y2="18"/>
            <line x1="6" y1="6" x2="18" y2="18"/>
          </svg>
        ) : (
          <>
            {/* Icono de chat con chispa IA */}
            <svg className="chatbot-toggle__svg" viewBox="0 0 24 24" fill="currentColor">
              <path d="M12 2C6.477 2 2 6.253 2 11.5c0 2.304.863 4.41 2.28 6.032L3 21l3.75-1.164A10.054 10.054 0 0012 21c5.523 0 10-4.253 10-9.5S17.523 2 12 2z"/>
              <path fill="white" d="M8 11h8M8 14h5" strokeWidth="1.5" stroke="white" strokeLinecap="round"/>
            </svg>
            <span className="chatbot-toggle__badge">IA</span>
          </>
        )}
      </button>

      {/* ── Ventana del chat ── */}
      {abierto && (
        <div className="chatbot-ventana">
          {/* Header */}
          <div className="chatbot-header">
            {/* Izquierda: botón reiniciar */}
            <button className="chatbot-header__reiniciar" onClick={reiniciar} title="Nueva conversación">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" width="16" height="16">
                <path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/>
                <path d="M3 3v5h5"/>
              </svg>
            </button>

            {/* Centro: nombre y estado */}
            <div className="chatbot-header__info">
              <p className="chatbot-header__nombre">TechNova AI</p>
              <p className="chatbot-header__estado">
                <span className="chatbot-header__dot"></span>
                Asistente de recomendaciones
              </p>
            </div>

            {/* Derecha: botón cerrar */}
            <button className="chatbot-header__cerrar" onClick={() => setAbierto(false)} title="Cerrar">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" width="16" height="16">
                <line x1="18" y1="6" x2="6" y2="18"/>
                <line x1="6" y1="6" x2="18" y2="18"/>
              </svg>
            </button>
          </div>

          {/* Mensajes */}
          <div className="chatbot-mensajes" ref={mensajesRef}>
            {mensajes.map((m, i) => (
              <div key={i} className={`chatbot-burbuja chatbot-burbuja--${m.rol}`}>
                {m.rol === "assistant" && (
                  <div className="chatbot-burbuja__avatar">
                    <svg viewBox="0 0 24 24" fill="currentColor" width="14" height="14">
                      <path d="M12 2C6.477 2 2 6.253 2 11.5c0 2.304.863 4.41 2.28 6.032L3 21l3.75-1.164A10.054 10.054 0 0012 21c5.523 0 10-4.253 10-9.5S17.523 2 12 2z"/>
                    </svg>
                  </div>
                )}
                <div className="chatbot-burbuja__texto">
                  {m.rol === "assistant" && i === animandoIdx ? (
                    <MensajeAnimado
                      texto={m.texto}
                      onDone={() => setAnimandoIdx(null)}
                    />
                  ) : (
                    renderTexto(m.texto)
                  )}
                </div>
              </div>
            ))}

            {cargando && (
              <div className="chatbot-burbuja chatbot-burbuja--assistant">
                <div className="chatbot-burbuja__avatar">
                  <svg viewBox="0 0 24 24" fill="currentColor" width="14" height="14">
                    <path d="M12 2C6.477 2 2 6.253 2 11.5c0 2.304.863 4.41 2.28 6.032L3 21l3.75-1.164A10.054 10.054 0 0012 21c5.523 0 10-4.253 10-9.5S17.523 2 12 2z"/>
                  </svg>
                </div>
                <div className="chatbot-burbuja__texto chatbot-burbuja__typing">
                  <span></span><span></span><span></span>
                </div>
              </div>
            )}

            <div ref={bottomRef} />
          </div>

          {/* Input */}
          <div className="chatbot-input-area">
            <textarea
              className="chatbot-input"
              placeholder="Escribe tu consulta... (Enter para enviar)"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              onKeyDown={handleKeyDown}
              rows={2}
              disabled={cargando}
            />
            <button
              className="chatbot-btn-enviar"
              onClick={enviar}
              disabled={cargando || !input.trim()}
            >
              <svg viewBox="0 0 24 24" fill="currentColor" width="18" height="18">
                <path d="M2.01 21L23 12 2.01 3 2 10l15 2-15 2z"/>
              </svg>
            </button>
          </div>
        </div>
      )}
    </>
  );
}