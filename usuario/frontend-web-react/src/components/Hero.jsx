import "../styles/Hero.css";

function Hero() {
  return (
    <section className="hero">
      <div className="hero__overlay">
        <div className="hero__contenido">
          <h2 className="hero__subtitulo">Bienvenido a TechNova AI!</h2>
          <h1 className="hero__titulo">TECNOLOGÍA EN TUS MANOS</h1>
          <button  className="hero__btn"><a href="#catalogo-seccion">VER PRODUCTOS</a> </button>
        </div>
      </div>
    </section>
  );
}

export default Hero;