# Waystone Rework (Necesse 1.4.0)

**Waystone Rework** es un mod para **Necesse 1.4.0** (por **MaxAuric**) que renueva el sistema de teletransporte en **3 niveles complementarios** + un **Libro de notas editable estilo Minecraft**, con soporte nativo en **4 idiomas** (`Español`, `English`, `Русский`, `简体中文`).

---

## Características Principales

### 1. Waystone (Teletransporte local dentro del asentamiento)
- **Crafteable** en la Estación de trabajo demoníaca (`25 Piedras + 5 Hierro + 2 Oro`), manteniendo compra al Mago y recompensas nativas.
- **Recuperable al picar:** devuelve su ítem al suelo.
- **Mínimo 2 ranuras** disponibles desde el inicio (escalando nativamente tras progresión hasta 10).
- **Nuevo mini-menú local:** click derecho abre un menú compacto con la **Homestone del asentamiento arriba** y el resto de **Waystones locales debajo** (*Waystone ↔ Waystone*).

### 2. Homestone (Teletransporte entre asentamientos)
- **Crafteable** en la Estación de trabajo demoníaca (`50 Piedras + 10 Hierro + 5 Oro`) y **recuperable al picar**.
- **Máximo 1 Homestone por asentamiento**, heredando dinámicamente el nombre actual del asentamiento (límite limpio de 20 caracteres con contador `0/20`).
- **Interfaz dividida verticalmente:**
  - **Arriba:** Waystones locales (viaje, orden, renombrado con contador `0/20`).
  - **Abajo:** Lista de Homestones de otros asentamientos del mundo (respeta asentamientos **Públicos** y **Privados** por dueño / `PlayerTeam`).

### 3. Red Global de Portales (Portal Rúnico Valheim y Globalstone Necesse)
- **Dos redes independientes a libre elección desde el inicio:** los jugadores pueden craftear y elegir libremente entre **Portal Rúnico** (solo conecta con Portales Rúnicos) o **Globalstone** (solo conecta con Globalstones).
- **Emparejamiento 1 a 1 exacto** (sensible a mayúsculas/minúsculas, alfanumérico `[A-Za-z0-9]`, máx. 20 caracteres; dos portales sin nombre también se conectan como en Valheim; un 3.º queda desconectado hasta renombrar o romper uno de los 2 primeros).
- **Reactividad visual por proximidad (≤ 4 bloques)** cuando el portal está conectado (con animación circular continua de vórtice en 6 frames para el Portal Rúnico y 4 frames de runas encendidas para la Globalstone).
- **Bloqueado en Incursiones** y **sin conectar 2 portales dentro del mismo asentamiento**.
- **Variantes disponibles:**
  - **Portal Rúnico (Valheim):** `4x1` (laterales sólidos, 2 bloques centrales transitables), `100 Piedras + 7 Amatistas` — caminas a través para teletransportarte (con cooldown anti-rebote).
  - **Globalstone (Necesse):** pilar `2x1` alto, `100 Piedras + 10 Cobre + 10 Hierro + 10 Oro + 10 Demoníaco + 30 Cuarzo` — interfaz con botón **Teletransportar**.

### 4. Libro de notas editable (estilo Minecraft)
- Crafteable con **1 Libro** en la Mesa de trabajo básica; se abre con **Click izquierdo** (sin interferir con click derecho en puertas, cofres, tumbas o portales).
- **Título editable (20 chars)** y **10 páginas** (`600 chars/página`, UTF-8 completo) guardadas en el propio ítem (`GNDData`), conservándose en cofres y al compartirlo con otros jugadores.
- **Formato enriquecido en vivo** con ventana modal de ayuda (`?`):
  - 10 colores: `<color=red>texto</color>` (`red`, `blue`, `green`, `yellow`, `orange`, `purple`, `pink`, `cyan`, `gray`, `white`).
  - Estilos y tamaños: `<b>negrita</b>`, `<i>cursiva</i>`, `<u>subrayado</u>`, `<s>tachado</s>`, `<h1>título</h1>`, `<h2>subtítulo</h2>`, `<big>grande</big>`, `<small>pequeño</small>`.

---

## Comandos
- `/portalmode <global|team|personal>` *(Admin)* — Define la política de acceso en servidor (por defecto: **`personal`**).
- `/portal` *(Usuario)* — En modo `personal`, activa o desactiva si otros jugadores pueden usar tus portales.

---

## Compilación
```powershell
.\gradlew.bat buildModJar
```
El JAR listo para instalar/subir se genera en `build/jar/WaystoneRework-1.4.0-1.0.jar`.
