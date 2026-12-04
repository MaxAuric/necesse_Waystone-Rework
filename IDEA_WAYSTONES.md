# Documento de Diseño: Waystone Rework (Necesse 1.4.0)

- **Nombre del mod:** Waystone Rework
- **Autor:** MaxAuric
- **Versión objetivo del juego:** Necesse `1.4.0`
- **Estado:** Diseño en refinamiento (previo a programación)

---

## 1. Concepto

**Waystone Rework** renueva por completo el sistema de teletransporte de **Necesse 1.4.0** dividiéndolo en **3 niveles claramente diferenciados** (para que cada objeto tenga un propósito real y ninguno vuelva inútil a los demás), hace crafteables las Homestones y Waystones sin perder sus formas nativas de obtención, e incorpora un **sistema de libros editables estilo Minecraft** para que los jugadores anoten nombres de portales dentro del propio juego.

### Los 3 niveles de teletransporte + Libros de notas
1. **Waystone (Piedra guía) — Teletransporte local (dentro de la base):**
   - Mantiene su rol de viaje rápido **dentro del asentamiento**.
   - Al interactuar (Opción B), abre un mini-menú local con la **Homestone siempre como primera opción** y debajo el resto de **Waystones del mismo asentamiento**.
   - Se mantiene la compra al Mago y la recompensa nativa, **más una nueva receta de crafteo**.
2. **Homestone (Piedra de hogar) — Teletransporte entre asentamientos (1 por base):**
   - Cada asentamiento puede tener **máximo 1 Homestone**, la cual **hereda automáticamente el nombre del asentamiento** (no requiere renombrado manual).
   - Su interfaz se divide **verticalmente en dos mitades** (evitando recortar textos):
     - **Mitad superior:** formato nativo de las **Waystones locales** de esa base.
     - **Mitad inferior:** lista de los **otros asentamientos** del mundo que poseen una Homestone para viajar directamente entre bases.
   - Se mantiene la recompensa nativa del Anciano y compra al Mago, **más una nueva receta de crafteo**.
3. **Portal Global (estilo Valheim) — Emparejamiento 1 a 1 por nombre:**
   - **Nuevo objeto multi-tile** inspirado en `Boceto_portal.jpg`: anillo de piedra rúnica con raíces y **7 amatistas** incrustadas que encienden un vórtice púrpura-azul.
   - **Receta:** **100 Piedras + 7 Amatistas** (exige progresar al menos hasta el primer desierto).
   - **Emparejamiento 1 a 1 exacto:** dos portales con el mismo nombre se conectan entre sí; un **3.º portal** con el mismo nombre queda desconectado hasta renombrar uno de los otros dos.
   - **Señal visual única de estado (simple y limpia):**
     - Si el portal está **conectado** y el jugador se acerca a **≤ 4 bloques (tiles)** → **se enciende la estela/vórtice de color** (animación de apertura/activo en 4–5 frames).
     - Al alejarse (> 4 bloques) → **se apaga la estela** (vuelve al frame base apagado).
     - Si **NO está conectado** → la estela nunca se enciende aunque te acerques.
   - **Tooltip e interfaz mínima:** al pasar el cursor (incluso a distancia) solo muestra el **nombre del portal**; su interfaz es mínima únicamente para escribir/editar el nombre.
   - **Restricciones de equilibrio:** no funciona dentro de **Incursiones** ni para conectar dos portales dentro del **mismo asentamiento** (máx. 1 portal activo en base hacia el mundo exterior).
4. **Libros de notas (estilo Minecraft):**
   - **Nuevo ítem usable** fabricado a partir de **1 libro base (`book`)** de Necesse, con sprite editado a partir del original.
   - Permite escribir título y páginas de notas guardadas dentro del propio ítem (`GNDData`) para anotar nombres de portales y compartirlos en multijugador.
   - **Prioridad de interacción segura:** se abre con **Click izquierdo** (como consumibles/mapas en Necesse) o desde el inventario, para **nunca bloquear ni interferir con el Click derecho** sobre puertas, cofres, tumbas o portales.

### Multi-idioma desde `v1.0`
- Soporte nativo mediante archivos `.lang` en **Español (`es.lang`)**, **Inglés (`en.lang`)**, **Ruso (`ru.lang`)** y **Chino Simplificado (`zh-CN.lang`)**.

### Últimos detalles por confirmar antes de cerrar el diseño
1. **Recetas exactas de crafteo para `Waystone` y `Homestone`** (para evitar tener que esperar al jefe si el jugador prefiere craftearlas):
   - *Propuesta inicial:*
     - **Waystone:** `25 Piedras + 5 Barras de Hierro + 2 Barras de Oro` (en Yunque).
     - **Homestone:** `50 Piedras + 10 Barras de Hierro + 5 Barras de Oro` (en Yunque).
2. **Cómo cruzar el Portal Global activo:**
   - ¿Caminar directamente hacia el centro del portal encendido (como en Valheim) para teletransportarte, y usar **Click derecho / `[E]`** únicamente para abrir el cuadro simple de renombrar? *(O botón viajar dentro del cuadrito de renombrar).*
3. **Permisos Multijugador de Portales Globales:**
   - Necesse no tiene un menú nativo de configuración de mods en pantalla, pero podemos ofrecer:
     - **Política de servidor (Admin):** comando `/portalmode <global|team|personal>` guardado en el servidor (`global` = estilo Valheim libre para todos; `team` = emparejamiento y uso por Equipos nativos de Necesse; `personal` = cada jugador decide con `/portal` si otros pueden usar sus portales).

---

## 2. Funcionamiento

### 2.1. Waystone (Local)
- Click derecho abre un mini-menú vertical compacto:
  1. **Homestone del asentamiento** (siempre primera opción, con el nombre del asentamiento).
  2. Lista del resto de **Waystones locales** del mismo asentamiento para viajar directo entre zonas de la base.

### 2.2. Homestone (Entre bases)
- Limitada a **1 Homestone por asentamiento**; hereda automáticamente el nombre del asentamiento.
- Click derecho abre la interfaz dividida en dos bloques verticales:
  - **Arriba:** Waystones locales (formato nativo de Necesse).
  - **Abajo:** Lista de **otros asentamientos** con Homestone registrada para teletransportarse directamente entre bases.

### 2.3. Portal Global (estilo Valheim)
1. Se craftea con **100 Piedras + 7 Amatistas** y se coloca fuera de incursiones (máximo 1 en un asentamiento).
2. Click derecho abre el cuadro simple para escribir/cambiar el nombre del portal.
3. El servidor mantiene el registro global persistente en `WorldData`.
4. Si existe **exactamente otro portal** con el mismo nombre (y no están ambos en el mismo asentamiento):
   - Al acercarse un jugador a **≤ 4 bloques**, la estela/vórtice púrpura-azul se enciende con animación; al alejarse, se apaga.
   - Al entrar/activar el portal encendido, el jugador viaja al portal emparejado (con breve *cooldown* anti-rebote de ~2.5 s).
5. Si hay 0 parejas o 3+ portales con el mismo nombre, la estela permanece apagada.

### 2.4. Libros de notas (estilo Minecraft)
1. Crafteado con **1 libro base (`book`)**.
2. Se abre con **Click izquierdo** en mano (sin interferir jamás con Click derecho en puertas/cofres/tumbas/portales) o desde el inventario.
3. Permite editar título y múltiples páginas guardadas en el `GNDData` del `InventoryItem` (con límites seguros de páginas/caracteres).

---

## 3. Posibles errores y casos borde (Edge Cases)

- **Prioridad de interacción del Libro de notas:**
  - *Prevención:* Usar **Click izquierdo** (`onAttack`) para abrir el libro (nunca interceptar `interact` / Click derecho en el mundo), evitando conflictos con tumbas (*Graveyard Recovery*), puertas, cofres o portales.
- **Teletransporte a una región/nivel descargado (Chunk/Level no cargado):**
  - *Prevención:* Usar `ServerClient.changeLevel(...)` + validación real del objeto destino antes de teletransportar y colocación en un tile seguro adyacente.
- **Portales u Homestones destruidos (Registros fantasma en `WorldData`):**
  - *Prevención:* Limpiar en `ObjectEntity.remove()` / `onDestroyed(...)` y auto-limpiar entradas huérfanas al emparejar o listar destinos.
- **Rebote infinito al cruzar un Portal Global:**
  - *Prevención:* *Cooldown* de teletransporte por jugador (~2.5 s) tras cruzar un portal y aparición en el tile frontal seguro.
- **Asentamiento creado o expandido después de colocar portales:**
  - *Prevención:* Validar la regla de asentamiento tanto al colocar como al emparejar/activar la estela.
- **Incursiones y niveles temporales:**
  - Bloquear la colocación/activación de Portales Globales en `level.isIncursionLevel`.
- **Renombrado del asentamiento:**
  - Como la Homestone hereda dinámicamente el nombre del asentamiento (`ServerSettlementData.getSettlementName()`), siempre reflejará el nombre actualizado si el jugador renombra su aldea.
- **Tamaño de texto y pérdida del libro abierto en multijugador:**
  - Límites seguros (ej. máx. 15 páginas, ~600 caracteres/página, título máx. 40 caracteres) y verificación de ID único del libro en el servidor al guardar.

---

## 4. Cosas del juego a reutilizar y elementos nuevos

### A reutilizar de Necesse `1.4.0`
- **Homestone y Waystone nativos:** `HomestoneObject`, `HomestoneObjectEntity`, `HomestoneContainer`, `HomestoneContainerForm`, `WaystoneObject`, `Waystone`.
- **Persistencia global:** `WorldData` para registrar Homestones y Portales Globales.
- **Teletransporte y detección de zonas:** `ServerClient.changeLevel(...)`, `SettlementsWorldData`, `ServerSettlementData`, `PlayerTeam` y `level.isIncursionLevel`.
- **Persistencia en ítem:** `GNDData` en `InventoryItem` para título y páginas del Libro de notas.
- **Localización nativa:** `en.lang`, `es.lang`, `ru.lang`, `zh-CN.lang`.

### Elementos nuevos a crear
- **Portal Global (Multi-tile + Animación 4–5 frames):** Nuevo `GameObject` multi-tile basado en `Boceto_portal.jpg` (anillo rúnico de piedra + 7 amatistas + vórtice púrpura-azul activado por proximidad ≤ 4 bloques), `ObjectEntity`, `Container` simple de nombre y registro en `WorldData`.
- **Ítem Libro de notas:** Nuevo `Item` crafteado desde `book`, `Container` y `ContainerForm` multipágina con `FormTextBox`.
- **Nuevas interfaces:** Extensión vertical de `HomestoneContainerForm` (Waystones arriba / Homestones abajo) y nueva `WaystoneContainer` + `WaystoneContainerForm` (Homestone primero + resto de Waystones locales).
- **Nuevas recetas de crafteo:** Recetas para `Waystone`, `Homestone`, `Portal Global` (100 Piedras + 7 Amatistas) y `Libro de notas` (1 Libro).
