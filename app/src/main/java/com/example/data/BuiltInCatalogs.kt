package com.example.data

import com.example.model.BuiltInIconPreset
import com.example.model.CodeSnippet
import com.example.model.IconSymbolType
import com.example.model.ReadyTemplate

/**
 * Catálogos integrados sin conexión:
 *  - 12 iconos vectoriales (pantalla 12)
 *  - 6 fragmentos de código HTML/CSS/JS en español y comentados (pantalla 9)
 *  - 6 plantillas listas para usar (pantalla 6)
 *  - Proyecto de ejemplo comentado «Hola App» y preguntas frecuentes (Ayuda)
 */
object BuiltInCatalogs {

    val ICON_PRESETS: List<BuiltInIconPreset> = listOf(
        BuiltInIconPreset("cart", "Carrito", 0xFF10B981.toInt(), IconSymbolType.CART),
        BuiltInIconPreset("music", "Música", 0xFF7C3AED.toInt(), IconSymbolType.MUSIC),
        BuiltInIconPreset("heart", "Corazón", 0xFFEC4899.toInt(), IconSymbolType.HEART),
        BuiltInIconPreset("star", "Estrella", 0xFFEAB308.toInt(), IconSymbolType.STAR),
        BuiltInIconPreset("camera", "Cámara", 0xFF0EA5E9.toInt(), IconSymbolType.CAMERA),
        BuiltInIconPreset("food", "Comida", 0xFFD97706.toInt(), IconSymbolType.FOOD),
        BuiltInIconPreset("car", "Carro", 0xFF2563EB.toInt(), IconSymbolType.CAR),
        BuiltInIconPreset("home", "Casa", 0xFF16A34A.toInt(), IconSymbolType.HOME),
        BuiltInIconPreset("chat", "Chat", 0xFF0284C7.toInt(), IconSymbolType.CHAT),
        BuiltInIconPreset("book", "Libro", 0xFF78553A.toInt(), IconSymbolType.BOOK),
        BuiltInIconPreset("games", "Juegos", 0xFF6366F1.toInt(), IconSymbolType.GAMES),
        BuiltInIconPreset("code", "Código </>", 0xFFFF5A1F.toInt(), IconSymbolType.CODE)
    )

    val CODE_SNIPPETS: List<CodeSnippet> = listOf(
        CodeSnippet(
            id = "whatsapp",
            title = "Botón de WhatsApp",
            description = "Botón flotante o integrado con enlace directo wa.me listo.",
            accentColorHex = 0xFF22C55E,
            requiresPhoneInput = true,
            previewAssetPath = "previews/frag_whatsapp.jpg",
            htmlCode = """
<!-- Fragmento: Botón de WhatsApp directo -->
<style>
  .btn-whatsapp-rd {
    display: inline-flex; align-items: center; gap: 10px;
    background: #25D366; color: #ffffff; text-decoration: none;
    padding: 14px 22px; border-radius: 50px; font-weight: 700;
    font-family: system-ui, sans-serif; box-shadow: 0 6px 18px rgba(37,211,102,0.35);
  }
</style>
<a class="btn-whatsapp-rd" href="https://wa.me/{{PHONE}}?text=Hola%2C%20quiero%20m%C3%A1s%20informaci%C3%B3n">
  💬 Escribir por WhatsApp
</a>
            """.trimIndent()
        ),
        CodeSnippet(
            id = "contact_form",
            title = "Formulario de Contacto",
            description = "Formulario moderno con validación local en JavaScript.",
            accentColorHex = 0xFF3B82F6,
            previewAssetPath = "previews/frag_contact_form.jpg",
            htmlCode = """
<!-- Fragmento: Formulario de Contacto con validación -->
<section style="background:#171a21;padding:20px;border-radius:16px;color:#f8fafc;max-width:420px;margin:16px auto;">
  <h3 style="margin-top:0;color:#ff5a1f;">Contáctanos</h3>
  <form onsubmit="event.preventDefault(); alert('¡Mensaje enviado! Gracias por escribirnos, ' + this.nombre.value);">
    <!-- Campo nombre -->
    <input name="nombre" type="text" required placeholder="Tu nombre" style="width:100%;padding:12px;margin-bottom:10px;border-radius:10px;border:1px solid #2d3340;background:#0e1015;color:#fff;box-sizing:border-box;">
    <!-- Campo teléfono o correo -->
    <input name="contacto" type="text" required placeholder="Teléfono o correo" style="width:100%;padding:12px;margin-bottom:10px;border-radius:10px;border:1px solid #2d3340;background:#0e1015;color:#fff;box-sizing:border-box;">
    <!-- Mensaje -->
    <textarea name="mensaje" rows="3" required placeholder="¿En qué te podemos ayudar?" style="width:100%;padding:12px;margin-bottom:12px;border-radius:10px;border:1px solid #2d3340;background:#0e1015;color:#fff;box-sizing:border-box;"></textarea>
    <button type="submit" style="width:100%;padding:13px;border:none;border-radius:12px;background:#ff5a1f;color:#fff;font-weight:700;cursor:pointer;">Enviar mensaje</button>
  </form>
</section>
            """.trimIndent()
        ),
        CodeSnippet(
            id = "photo_gallery",
            title = "Galería de Fotos",
            description = "Cuadrícula adaptable con vista ampliada al tocar cada tarjeta.",
            accentColorHex = 0xFFA855F7,
            previewAssetPath = "previews/frag_photo_gallery.jpg",
            htmlCode = """
<!-- Fragmento: Galería de Fotos adaptable (sin conexión) -->
<style>
  .galeria-rd { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; margin: 16px 0; }
  .galeria-card { background: #1e222b; border-radius: 14px; padding: 12px; text-align: center; cursor: pointer; border: 1px solid #2d3340; }
  .galeria-thumb { height: 96px; border-radius: 10px; display:flex; align-items:center; justify-content:center; font-size:32px; background: linear-gradient(135deg,#ff5a1f,#ff8a4c); color:#fff; }
</style>
<div class="galeria-rd">
  <div class="galeria-card" onclick="alert('Foto 1: Producto destacado')">
    <div class="galeria-thumb">📷</div>
    <p style="margin:8px 0 0;color:#f8fafc;font-size:14px;">Foto 1</p>
  </div>
  <div class="galeria-card" onclick="alert('Foto 2: Nueva colección')">
    <div class="galeria-thumb" style="background:linear-gradient(135deg,#0ea5e9,#2563eb);">🖼️</div>
    <p style="margin:8px 0 0;color:#f8fafc;font-size:14px;">Foto 2</p>
  </div>
</div>
            """.trimIndent()
        ),
        CodeSnippet(
            id = "music_player",
            title = "Reproductor de Música",
            description = "Reproductor HTML5 con controles y barra de progreso.",
            accentColorHex = 0xFFFF5A1F,
            previewAssetPath = "previews/frag_music_player.jpg",
            htmlCode = """
<!-- Fragmento: Reproductor de Música HTML5 -->
<div style="background:#171a21;border:1px solid #2d3340;border-radius:16px;padding:18px;color:#f8fafc;max-width:420px;margin:16px auto;">
  <div style="display:flex;align-items:center;gap:12px;margin-bottom:12px;">
    <div style="width:48px;height:48px;border-radius:12px;background:#ff5a1f;display:flex;align-items:center;justify-content:center;font-size:22px;">🎵</div>
    <div>
      <strong style="display:block;">Pista de Audio</strong>
      <small style="color:#94a3b8;">Cambia el src por tu archivo .mp3</small>
    </div>
  </div>
  <!-- Coloca tu archivo audio.mp3 en la carpeta del proyecto -->
  <audio controls style="width:100%;">
    <source src="audio.mp3" type="audio/mpeg">
    Tu dispositivo no soporta el elemento de audio.
  </audio>
</div>
            """.trimIndent()
        ),
        CodeSnippet(
            id = "location_map",
            title = "Mapa de Ubicación",
            description = "Marco iframe listo para mostrar tu negocio en el mapa.",
            accentColorHex = 0xFF06B6D4,
            previewAssetPath = "previews/frag_location_map.jpg",
            htmlCode = """
<!-- Fragmento: Mapa de Ubicación (iframe) -->
<div style="border-radius:16px;overflow:hidden;border:1px solid #2d3340;margin:16px 0;background:#171a21;">
  <div style="padding:12px 16px;color:#f8fafc;font-weight:700;">📍 Nuestra Ubicación</div>
  <!-- Reemplaza las coordenadas o el enlace por tu ubicación exacta -->
  <iframe
    title="Mapa de ubicación"
    width="100%"
    height="240"
    style="border:0;display:block;"
    loading="lazy"
    src="https://www.openstreetmap.org/export/embed.html?bbox=-69.98%2C18.45%2C-69.88%2C18.51&layer=mapnik">
  </iframe>
</div>
            """.trimIndent()
        ),
        CodeSnippet(
            id = "nav_menu",
            title = "Menú de Navegación",
            description = "Barra superior con menú desplegable adaptable para móviles.",
            accentColorHex = 0xFF14B8A6,
            previewAssetPath = "previews/frag_nav_menu.jpg",
            htmlCode = """
<!-- Fragmento: Menú de Navegación móvil -->
<style>
  .nav-rd { display:flex; justify-content:space-between; align-items:center; background:#171a21; padding:12px 16px; border-radius:14px; border:1px solid #2d3340; }
  .nav-links-rd { display:none; flex-direction:column; gap:8px; margin-top:10px; background:#1e222b; padding:12px; border-radius:12px; }
  .nav-links-rd a { color:#f8fafc; text-decoration:none; padding:8px; border-radius:8px; }
  .nav-links-rd.abierto { display:flex; }
</style>
<header>
  <div class="nav-rd">
    <strong style="color:#ff5a1f;">Mi Negocio</strong>
    <button onclick="document.getElementById('menuRd').classList.toggle('abierto')" style="background:#262b36;color:#fff;border:none;padding:8px 12px;border-radius:8px;">☰ Menú</button>
  </div>
  <nav id="menuRd" class="nav-links-rd">
    <a href="#inicio">Inicio</a>
    <a href="#servicios">Servicios</a>
    <a href="#contacto">Contacto</a>
  </nav>
</header>
            """.trimIndent()
        )
    )

    val READY_TEMPLATES: List<ReadyTemplate> = listOf(
        ReadyTemplate(
            id = "negocio",
            title = "Página de Negocio",
            subtitle = "Presentación, servicios y contacto",
            accentColorHex = 0xFFFF5A1F,
            previewAssetPath = "previews/tpl_negocio.jpg",
            htmlCode = """
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Mi Negocio RD</title>
  <style>
    body{margin:0;font-family:system-ui,sans-serif;background:#0e1015;color:#f8fafc;padding:20px;}
    .hero{background:linear-gradient(135deg,#ff5a1f,#d93d07);padding:26px;border-radius:20px;margin-bottom:18px;}
    .card{background:#171a21;border:1px solid #2d3340;border-radius:16px;padding:18px;margin-bottom:14px;}
    .btn{display:inline-block;background:#fff;color:#0e1015;padding:12px 18px;border-radius:12px;text-decoration:none;font-weight:700;margin-top:8px;}
  </style>
</head>
<body>
  <div class="hero">
    <h1 style="margin:0 0 8px;">Mi Negocio</h1>
    <p style="margin:0;opacity:.92;">Calidad, rapidez y atención personalizada.</p>
    <a class="btn" href="#servicios">Ver servicios</a>
  </div>
  <div id="servicios" class="card">
    <h3 style="margin-top:0;color:#ff5a1f;">Nuestros Servicios</h3>
    <p>✔ Atención inmediata · ✔ Precios claros · ✔ Entregas puntuales</p>
  </div>
</body>
</html>
            """.trimIndent()
        ),
        ReadyTemplate(
            id = "colmado",
            title = "Menú de Colmado",
            subtitle = "Lista de precios y pedidos rápidos",
            accentColorHex = 0xFF22C55E,
            previewAssetPath = "previews/tpl_colmado.jpg",
            htmlCode = """
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Colmado La Esquina</title>
  <style>
    body{margin:0;font-family:system-ui,sans-serif;background:#0e1015;color:#f8fafc;padding:18px;}
    .item{display:flex;justify-content:space-between;align-items:center;background:#171a21;padding:14px;border-radius:14px;margin-bottom:10px;border:1px solid #2d3340;}
    .precio{color:#22c55e;font-weight:700;}
  </style>
</head>
<body>
  <h1 style="color:#ff5a1f;">🛒 Colmado La Esquina</h1>
  <p style="color:#94a3b8;">Toca un producto para agregarlo al pedido:</p>
  <div class="item"><span>Arroz Selecto 5 lb</span><span class="precio">RD$ 210</span></div>
  <div class="item"><span>Aceite Vegetal</span><span class="precio">RD$ 175</span></div>
  <div class="item"><span>Jugo Natural 1L</span><span class="precio">RD$ 110</span></div>
</body>
</html>
            """.trimIndent()
        ),
        ReadyTemplate(
            id = "tarjeta",
            title = "Tarjeta Personal",
            subtitle = "Tu perfil profesional en un toque",
            accentColorHex = 0xFF38BDF8,
            previewAssetPath = "previews/tpl_tarjeta.jpg",
            htmlCode = """
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Tarjeta Personal</title>
  <style>
    body{margin:0;font-family:system-ui,sans-serif;background:#0e1015;color:#f8fafc;display:flex;align-items:center;justify-content:center;min-height:100vh;padding:20px;}
    .card{width:100%;max-width:360px;background:#171a21;border:1px solid #2d3340;border-radius:24px;padding:26px;text-align:center;}
    .avatar{width:80px;height:80px;border-radius:50%;background:#ff5a1f;margin:0 auto 14px;display:flex;align-items:center;justify-content:center;font-size:32px;font-weight:700;}
  </style>
</head>
<body>
  <div class="card">
    <div class="avatar">LM</div>
    <h2 style="margin:0;">Luis Martínez</h2>
    <p style="color:#94a3b8;margin:6px 0 18px;">Diseñador & Desarrollador Web</p>
    <a href="tel:+18095550100" style="display:block;background:#ff5a1f;color:#fff;padding:12px;border-radius:12px;text-decoration:none;font-weight:700;">Llamar ahora</a>
  </div>
</body>
</html>
            """.trimIndent()
        ),
        ReadyTemplate(
            id = "catalogo",
            title = "Catálogo de Productos",
            subtitle = "Vitrina con carrito simple offline",
            accentColorHex = 0xFFF59E0B,
            previewAssetPath = "previews/tpl_catalogo.jpg",
            htmlCode = """
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Catálogo Digital</title>
  <style>
    body{margin:0;font-family:system-ui,sans-serif;background:#0e1015;color:#f8fafc;padding:18px;}
    .grid{display:grid;grid-template-columns:repeat(2,1fr);gap:12px;}
    .prod{background:#171a21;border:1px solid #2d3340;border-radius:16px;padding:14px;}
    button{width:100%;padding:10px;border:none;border-radius:10px;background:#ff5a1f;color:#fff;font-weight:700;}
  </style>
</head>
<body>
  <h2>🛍️ Catálogo (<span id="count">0</span>)</h2>
  <div class="grid">
    <div class="prod"><h4>Gorra Urbana</h4><p>RD$ 650</p><button onclick="add()">Agregar</button></div>
    <div class="prod"><h4>Taza Térmica</h4><p>RD$ 480</p><button onclick="add()">Agregar</button></div>
  </div>
  <script>let n=0;function add(){n++;document.getElementById('count').textContent=n;}</script>
</body>
</html>
            """.trimIndent()
        ),
        ReadyTemplate(
            id = "evento",
            title = "Página de Evento",
            subtitle = "Fecha, lugar y confirmación rápida",
            accentColorHex = 0xFFEC4899,
            previewAssetPath = "previews/tpl_evento.jpg",
            htmlCode = """
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Gran Evento</title>
  <style>
    body{margin:0;font-family:system-ui,sans-serif;background:#0e1015;color:#f8fafc;padding:22px;text-align:center;}
    .box{background:#171a21;border:1px solid #2d3340;border-radius:20px;padding:24px;margin-top:20px;}
  </style>
</head>
<body>
  <h1 style="color:#ff5a1f;">🎉 Gran Inauguración</h1>
  <div class="box">
    <p><strong>Fecha:</strong> Sábado 15 · 7:00 PM</p>
    <p><strong>Lugar:</strong> Salón Principal</p>
    <button onclick="alert('¡Asistencia confirmada!')" style="background:#22c55e;color:#fff;border:none;padding:14px 22px;border-radius:12px;font-weight:700;">Confirmar asistencia</button>
  </div>
</body>
</html>
            """.trimIndent()
        ),
        ReadyTemplate(
            id = "portafolio",
            title = "Portafolio",
            subtitle = "Muestra tus trabajos realizados",
            accentColorHex = 0xFF8B5CF6,
            previewAssetPath = "previews/tpl_portafolio.jpg",
            htmlCode = """
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Mi Portafolio</title>
  <style>
    body{margin:0;font-family:system-ui,sans-serif;background:#0e1015;color:#f8fafc;padding:20px;}
    .work{background:#171a21;border-left:4px solid #ff5a1f;padding:16px;border-radius:12px;margin-bottom:12px;}
  </style>
</head>
<body>
  <h1>✨ Mis Trabajos</h1>
  <div class="work"><strong>Proyecto Web 01</strong><p style="color:#94a3b8;">Diseño completo y adaptable para móvil.</p></div>
  <div class="work"><strong>Identidad Visual 02</strong><p style="color:#94a3b8;">Logotipo, colores y catálogo offline.</p></div>
</body>
</html>
            """.trimIndent()
        )
    )

    val HOLA_APP_EXAMPLE_HTML = """
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <!-- Asegura que la app se adapte bien a pantallas de teléfonos -->
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <!-- Este título se sugiere automáticamente como nombre de tu aplicación -->
  <title>Hola App</title>
  <style>
    /* Estilos oscuros modernos compatibles sin conexión */
    body {
      margin: 0;
      font-family: system-ui, -apple-system, sans-serif;
      background: #0e1015;
      color: #f8fafc;
      padding: 24px;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      min-height: 100vh;
      box-sizing: border-box;
      text-align: center;
    }
    .tarjeta {
      background: #171a21;
      border: 1px solid #2d3340;
      border-radius: 20px;
      padding: 24px;
      max-width: 360px;
      width: 100%;
    }
    h1 { color: #ff5a1f; margin-top: 0; }
    .contador { font-size: 36px; font-weight: 800; margin: 14px 0; color: #22c55e; }
    button {
      background: #ff5a1f;
      color: #ffffff;
      border: none;
      border-radius: 12px;
      padding: 14px 20px;
      font-size: 16px;
      font-weight: 700;
      width: 100%;
      cursor: pointer;
    }
  </style>
</head>
<body>
  <div class="tarjeta">
    <h1>¡Hola App!</h1>
    <p>Este proyecto de ejemplo incluye HTML, CSS y JavaScript funcionando 100% sin internet.</p>
    <!-- Contador interactivo guardado en memoria local -->
    <div id="numero" class="contador">0</div>
    <button onclick="sumarToque()">Tocar para contar</button>
  </div>

  <script>
    // Función JavaScript que responde al botón al instante
    let toques = Number(localStorage.getItem('hola_toques') || 0);
    document.getElementById('numero').textContent = toques;

    function sumarToque() {
      toques++;
      localStorage.setItem('hola_toques', toques);
      document.getElementById('numero').textContent = toques;
    }
  </script>
</body>
</html>
    """.trimIndent()

    data class FaqItem(val question: String, val answer: String)

    val FAQ_ITEMS: List<FaqItem> = listOf(
        FaqItem(
            question = "¿Por qué Android pide permiso para instalar aplicaciones desconocidas?",
            answer = "Android protege el teléfono bloqueando por defecto los archivos APK que no vienen de Google Play Store. Al guardar tu APK firmado y abrirlo desde Descargas o Archivos, el sistema te pedirá confirmar una sola vez que confías en esa fuente."
        ),
        FaqItem(
            question = "¿Qué es la clave de firma y por qué es importante?",
            answer = "Cada APK lleva una firma criptográfica única que certifica quién lo creó. HTML A APP RD genera tu propia clave privada la primera vez y la guarda en el teléfono: así, cuando reconviertas o actualices una app, Android te permitirá actualizarla encima sin borrar sus datos. Puedes respaldarla desde Ajustes."
        ),
        FaqItem(
            question = "¿Por qué algunas páginas web no se descargan completas para usarlas sin internet?",
            answer = "Los sitios muy dinámicos que cargan datos con JavaScript en tiempo real, requieren iniciar sesión o dependen de servidores externos no pueden replicarse por completo de forma estática. Para resultados perfectos sin conexión, edita el código localmente o importa un proyecto .zip con sus recursos."
        )
    )
}
