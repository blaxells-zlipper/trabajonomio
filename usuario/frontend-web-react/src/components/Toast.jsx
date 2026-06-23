import "../styles/Toast.css";

function Toast({ mensaje }) {
  return (
    <div className="toast">
      {mensaje}
    </div>
  );
}

export default Toast;