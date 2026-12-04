# Documento de Diseño: Waystone Rework (Necesse 1.4.0)

- **Nombre del mod:** Waystone Rework
- **Autor:** MaxAuric
- **Versión objetivo del juego:** Necesse `1.4.0`
- **Estado:** Diseño cerrado (listo para implementación)

---

## 1. Concepto General

**Waystone Rework** renueva el sistema de teletransporte de **Necesse 1.4.0** en **3 niveles complementarios** para que cada objeto tenga un propósito real (sin volver obsoleto a ningún otro), añade crafteo para las piedras nativas, ofrece **dos estilos elegibles por el administrador** para el teletransporte global (**Portal estilo Valheim** o **Globalstone estilo Necesse**) e incorpora un **Libro de notas estilo Minecraft** para anotar nombres de portales dentro del juego.

### Resumen de los 3 niveles de teletransporte + Libro
1. **Waystone (Local):** Teletransporte rápido dentro de un mismo asentamiento (ahora con mini-menú hacia la Homestone y el resto de Waystones locales).
2. **Homestone (Entre bases):** Teletransporte directo entre los distintos asentamientos del mundo (1 Homestone por asentamiento, heredando su nombre automáticamente).
3. **Teletransporte Global (Emparejamiento 1 a 1 por nombre):** Elegible por el admin del servidor entre **Portal estilo Valheim** (caminar a través con vórtice por proximidad) o **Globalstone estilo Necesse** (interfaz con botón de teletransporte). No funciona en Incursiones ni para conectar dos portales dentro del mismo asentamiento.
4. **Libro de notas:** Ítem usable estilo Minecraft fabricado desde el `Libro` base para anotar nombres de portales y notas dentro del juego.

### Soporte Multi-idioma desde `v1.0`
- Todos los textos, menús, tooltips y avisos de chat estarán localizados nativamente en **4 idiomas**: **Español (`es.lang`)**, **Inglés (`en.lang`)**, **Ruso (`ru.lang`)** y **Chino Simplificado (`zh-CN.lang`)**.

---

## 2. Desglose por Funcionalidad

### 2.1. Waystone (Piedra guía — Teletransporte local)
- **Propósito:** Movilidad rápida entre zonas de una misma base/asentamiento.
- **Obtención:**
  - Se mantienen intactas la compra al Mago y recompensas nativas del juego.
  - **Nueva receta de crafteo (Estación de trabajo demoníaca):** `25 Piedras + 5 Barras de Hierro + 2 Barras de Oro`.
  - **Recuperable al minar:** Devuelve su ítem al picarla (en lugar de destruirse como en vanilla).
- **Ranuras mínimas en Homestone:** Mínimo **2 ranuras** disponibles desde el inicio; a partir del jefe del desierto (progresión nativa tras el pantano) continúa aumentando de forma nativa hasta el máximo de 10.
- **Interfaz (Click derecho):**
  - Abre un mini-menú vertical compacto:
    1. **Primera opción (siempre arriba):** la **Homestone** del asentamiento (con el nombre del asentamiento).
    2. **Debajo:** lista del resto de **Waystones** vinculadas a ese mismo asentamiento, permitiendo viajar directamente *Waystone ↔ Waystone* dentro de la base.

---

### 2.2. Homestone (Piedra de hogar — Teletransporte entre asentamientos)
- **Propósito:** Conectar y viajar directamente entre distintas bases/asentamientos del mundo.
- **Reglas:**
  - **Máximo 1 Homestone por asentamiento.**
  - **Hereda automáticamente el nombre del asentamiento** donde se coloca (si renombras tu asentamiento, la Homestone refleja el nuevo nombre sin edición manual).
  - **Permisos en multijugador:** Por defecto, solo puedes ver y viajar a las Homestones de tus propios asentamientos o de jugadores de tu **mismo equipo (`PlayerTeam`)**.
- **Obtención:**
  - Se mantienen intactos el regalo del Anciano al derrotar al jefe y la compra al Mago.
  - **Nueva receta de crafteo (Estación de trabajo demoníaca):** `50 Piedras + 10 Barras de Hierro + 5 Barras de Oro`.
  - **Recuperable al minar:** Devuelve su ítem al picarla.
- **Interfaz (Click derecho):**
  - Ventana dividida **verticalmente en dos mitades** (para que los textos nunca se recorten):
    - **Mitad superior:** formato nativo de las **Waystones locales** de ese asentamiento.
    - **Mitad inferior:** lista scrolleable de **otros asentamientos** del mundo que tengan una Homestone colocada, con botón para teletransportarse directamente.

---

### 2.3. Teletransporte Global: Variante Valheim vs. Variante Necesse

Ambas variantes comparten exactamente la **misma red lógica** (emparejamiento 1 a 1 por nombre, prohibido en Incursiones y sin conectar dos dentro del mismo asentamiento), cambiando el **diseño visual, la receta y la forma de activación**. El **administrador del servidor** decide qué variante usa el mundo.

| Aspecto | Variante A: **Portal (estilo Valheim)** | Variante B: **Globalstone (estilo Necesse)** |
|---|---|---|
| **Estética** | Anillo rúnico de piedra con raíces y 7 amatistas (`Boceto_portal.jpg`), versión pixel art simplificada estilo Necesse en **4 frames**. | Pilar/monolito de mármol/cuarzo con anillos metálicos y runas doradas centrales (`Boceto_globalstone.jpg`), versión pixel art estilo Necesse en **4 frames**. |
| **Tamaño y colisión** | **4 bloques de ancho (`4x1`):** los 2 bloques laterales tienen colisión sólida; los **2 bloques centrales son transitables**. | **2 bloques de ancho (`2x1`)** con colisión sólida en su base, y visualmente alto (**~4 bloques de alto**, `64x128` px por frame). |
| **Receta de crafteo** | `100 Piedras + 7 Amatistas` (exige llegar al primer desierto). | `100 Piedras + 10 Cobre + 10 Hierro + 10 Oro + 10 Demoníaco + 30 Cuarzo`. |
| **Reactividad visual (≤ 4 bloques)** | **4 frames reactivos:** si está conectado (1 a 1) y te acercas a **≤ 4 bloques**, se encienden las amatistas y la estela/vórtice; al alejarte se apaga. Si no está conectado, permanece apagado. | **4 frames reactivos:** si está conectada (1 a 1) y te acercas a **≤ 4 bloques**, se encienden/animan las runas doradas del pilar; al alejarte se apagan. Además, en su UI el botón **Teletransportar** aparece habilitado o deshabilitado según la conexión. |
| **Tooltip al pasar cursor** | Muestra únicamente el **nombre del portal** (visible a distancia). | Muestra únicamente el **nombre de la Globalstone** (visible a distancia). |
| **Cómo viajar** | **Caminando hacia los 2 bloques centrales** cuando la estela está encendida. | Haciendo **Click derecho** → botón **Teletransportar** debajo del campo de nombre. |
| **Interfaz (Click derecho)** | Cuadro mínimo y limpio únicamente para escribir/cambiar el nombre. | Cuadro simple para escribir/cambiar el nombre + botón **Teletransportar** debajo. |

#### Reglas comunes de la Red Global
- **Emparejamiento 1 a 1 exacto:** Si 2 portales/globalstones comparten el mismo nombre, se conectan entre sí. Si se coloca un **3.º** con el mismo nombre, queda desconectado hasta que se cambie el nombre de uno de los otros dos.
- **Restricción de Incursiones:** No se puede colocar ni activar dentro de `level.isIncursionLevel`.
- **Restricción de Asentamientos:** No se pueden conectar dos portales dentro del mismo asentamiento (máximo 1 portal en base para salir hacia el mundo exterior, protegiendo la utilidad de las Waystones locales).
- **Metadatos guardados en cada portal:** `ownerAuth` (creador), `ownerName`, `teamID` (equipo del creador al colocarlo) y `portalName`.

---

### 2.4. Permisos Multijugador y Comandos (Admin vs. Usuario)

Como Necesse no incluye un menú nativo en pantalla para configurar mods de terceros, los ajustes se dividen de forma limpia entre **Admin del servidor** y **Usuario promedio**:

#### Comandos de Administrador (`PermissionLevel.ADMIN`)
1. **`/portalstyle <valheim|necesse>`** — El admin define si el mundo utiliza **Portales estilo Valheim** o **Globalstones estilo Necesse** (guardado en el mundo/servidor).
2. **`/portalmode <global|team|personal>`** — El admin define la política de acceso de los portales en el servidor:
   - **`global` (por defecto):** Todos los portales comparten nombres y están habilitados para todos los jugadores.
   - **`team`:** Cada portal recuerda el **equipo (`teamID`)** con el que fue creado; solo se empareja y puede ser usado por miembros de ese mismo equipo.
   - **`personal`:** Cada jugador controla con su comando personal si otros jugadores pueden usar los portales creados por él.

#### Comando de Usuario (`PermissionLevel.USER`, sin trucos)
- **`/portal`** — Disponible cuando el servidor está en modo `personal` (o siempre accesible para consultar el estado): permite al jugador activar o desactivar si **otros jugadores pueden usar los portales creados por él**.

---

### 2.5. Libro de notas (estilo Minecraft)
- **Propósito:** Permitir a los jugadores anotar nombres de portales, ubicaciones o notas dentro del propio juego sin usar bloc de notas externo.
- **Obtención:** Crafteado simplemente a partir de **1 Libro (`book`)** base en la **Mesa de trabajo básica (`WORKSTATION`)**.
- **Sprite:** Editado a partir del sprite nativo de `book` (recoloreado o versión libro abierto).
- **Uso e interacción:** Reutiliza el sistema nativo de uso de objetos de Necesse (igual que invocadores/consumibles con **Click izquierdo**), abriendo directamente la interfaz de edición del libro sin interferir jamás con el Click derecho en el mundo (puertas, cofres, tumbas o portales).
- **Contenido:** Título editable + múltiples páginas guardadas dentro del `GNDData` del `InventoryItem`, por lo que se conserva al moverlo a cofres o dárselo a otro jugador.

---

## 3. Posibles Errores y Casos Borde (separados por funcionalidad)

### 3.1. Errores de Waystones y Homestones
- **Renombrado de asentamiento:** Si el jugador renombra su aldea después de poner la Homestone, la lista de Homestones debe leer siempre el nombre actual del asentamiento (`ServerSettlementData.getSettlementName()`) y no una copia vieja congelada.
- **Homestone o Waystone destruida:** Si una Homestone se mina o se destruye su asentamiento, debe eliminarse inmediatamente del registro global `WorldData` (y auto-limpiarse si algún jugador intenta viajar a una Homestone que ya no existe).
- **Límite de 1 Homestone por asentamiento:** Al intentar colocar una segunda Homestone dentro del mismo asentamiento, bloquear la colocación con un aviso localizado claro (y no consumir el ítem).
- **Viaje a chunks/niveles descargados:** Cargar y validar el nivel destino con `ServerClient.changeLevel(...)` antes de mover al jugador, buscando un tile seguro adyacente para evitar quedar atrapado en paredes.
- **Multijugador en Homestones:** Filtrar siempre la mitad inferior para mostrar solo las Homestones del mismo jugador o miembros del **mismo equipo (`PlayerTeam`)**, y validar ese mismo permiso en el servidor al ejecutar el teletransporte.
- **Límite vanilla de ranuras de Waystone antes de matar jefes:** Asegurar un mínimo de **2 ranuras** desde el inicio (`Math.max(2, vanillaSlots)`) y dejar que a partir del jefe del desierto siga escalando de forma nativa hasta el máximo de 10.
- **Recuperación al minar (`onDestroyed` / loot):** Todas las piedras/portales (**Waystone**, **Homestone**, **Globalstone** y **Portal Valheim**) devuelven su ítem al picarse con pico.

### 3.2. Errores del Portal estilo Valheim (`4x1`, proximidad y caminar)
- **Multi-tile `4x1` (colisión parcial):** Los 2 bloques exteriores deben bloquear el paso y los 2 centrales deben permitir caminar a través sin trabar al jugador ni a mobs. Además, picar cualquiera de los 4 tiles debe destruir el portal completo y soltar **un solo ítem** (nunca duplicar 4 portales).
- **Rebote infinito al teletransportarse:** Al caminar al centro del portal A y aparecer en los 2 bloques centrales del portal B, el jugador podría rebotar de vuelta a A en el siguiente tick.
  - *Prevención:* **Cooldown de teletransporte por jugador (~2.5–3 s)** al cruzar un portal + aparecer ligeramente frente a la salida segura del portal destino.
- **Desincronización de la estela por proximidad (≤ 4 bloques):** En multijugador, si Jugador 1 está cerca (≤ 4 bloques) y Jugador 2 está lejos, la estela debe verse encendida para ambos (evaluada respecto al jugador más cercano) y solo si el portal está realmente conectado (`isPaired` sincronizado desde el servidor).
- **Entrada en construcción / portal sin espacio alrededor:** Si alguien coloca un portal pegado a un muro o agua, verificar que los tiles de salida frente al centro sean transitables (o usar las propias coordenadas centrales transitables del portal destino como punto seguro).

### 3.3. Errores de Globalstone y cambio de estilo (`/portalstyle`)
- **Cambio de estilo en un mundo ya empezado (`valheim` ↔ `necesse`):**
  - *Problema:* Si el admin cambia `/portalstyle` de `valheim` a `necesse` cuando ya existen Portales Valheim colocados en el mundo, no debe crashear ni borrar portales existentes.
  - *Prevención:* Mantener ambos objetos registrados siempre en el juego, compartiendo el mismo registro de nombres en `WorldData` (o separando únicamente qué receta aparece habilitada/bloqueada al craftear).
- **Estado desactualizado del botón "Teletransportar" en Globalstone:** Si mientras el jugador tiene abierta la ventana de la Globalstone alguien cambia el nombre del otro portal o lo rompe, el servidor debe revalidar la conexión al pulsar el botón (no confiar solo en el cliente).

### 3.4. Errores de Permisos Multijugador y Equipos (`/portalmode` y `/portal`)
- **Jugador sin equipo en modo `team`:** Si el servidor está en modo `team` y un jugador no pertenece a ningún equipo (`teamID == -1`), sus portales solo deben conectarse con sus propios portales (por `ownerAuth`), no mezclarse con los de otros jugadores sin equipo.
- **Jugador que cambia de equipo después de crear un portal:** Como el portal guarda el `teamID` con el que fue creado, decidir si sigue perteneciendo a ese equipo (útil para bases de clan) o si se actualiza al equipo del dueño. *(Dejarlo ligado al `teamID` de creación en modo `team` es lo más predecible y evita robos de portales de clan).*
- **3.º portal con el mismo nombre en modo `team`:** En modo `team`, dos equipos diferentes deberían poder usar el mismo nombre `"Base"` sin bloquearse entre sí (el emparejamiento 1 a 1 se evalúa **dentro del mismo equipo** en modo `team`, y globalmente en modo `global`/`personal`).
- **Asentamiento creado o expandido después:** Validar la restricción de "no conectar dos portales dentro del mismo asentamiento" tanto al colocar como al emparejar/viajar.
- **Incursiones:** Bloquear colocación y activación dentro de `level.isIncursionLevel`.

### 3.5. Errores del Libro de notas
- **Límite de tamaño de paquete de red:** Si un jugador pega demasiado texto, podría superar el límite de paquetes de Necesse.
  - *Prevención:* Limitar a **máx. 15 páginas**, **~600 caracteres por página** y **título máx. 40 caracteres** (validado en cliente y servidor).
- **Tirar, mover o morir con el libro abierto:** Antes de guardar cambios en el servidor, verificar que el slot del jugador sigue conteniendo el mismo libro (mediante un ID único en `GNDData`) para nunca sobrescribir otro ítem.
- **Acentos y caracteres especiales (ES / RU / ZH-CN):** Asegurar codificación UTF-8 en `PacketWriter`/`PacketReader` y `SaveData` para que el libro soporte español, cirílico y chino sin corromper texto.

---

## 4. Cosas del juego a reutilizar y elementos nuevos

### A reutilizar de Necesse `1.4.0`
- **Homestone y Waystone nativos:** `HomestoneObject`, `HomestoneObjectEntity`, `HomestoneContainer`, `HomestoneContainerForm`, `WaystoneObject`, `Waystone`.
- **Sistema nativo de uso de objetos:** Flujo estándar de `Item` usable (como invocadores/consumibles) para abrir el Libro de notas.
- **Persistencia global y por ítem:** `WorldData` (registro global de Homestones, Portales/Globalstones y configuración del mundo) y `GNDData` (título y páginas del Libro).
- **Teletransporte, asentamientos y equipos:** `ServerClient.changeLevel(...)`, `SettlementsWorldData`, `ServerSettlementData`, `PlayerTeam` y `level.isIncursionLevel`.
- **Localización nativa:** `en.lang`, `es.lang`, `ru.lang`, `zh-CN.lang`.

### Elementos nuevos a crear
- **Portal estilo Valheim (`4x1` multi-tile):** `GameObject` multi-tile (2 laterales sólidos + 2 centrales transitables), `ObjectEntity` con detección de proximidad ≤ 4 tiles y teletransporte al caminar, spritesheet pixel art de 4–5 frames basado en `Boceto_portal.jpg`, y contenedor mínimo de nombre.
- **Globalstone estilo Necesse:** `GameObject` monolito estilo Necesse, `ObjectEntity`, sprite nativo-retrabajado y contenedor simple con campo de nombre + botón **Teletransportar** habilitado/deshabilitado.
- **Libro de notas:** `Item` crafteado desde `book`, sprite editado del libro base, `Container` y `ContainerForm` multipágina editable.
- **Interfaces actualizadas:** `HomestoneContainerForm` dividida verticalmente (Waystones arriba / Homestones abajo) y `WaystoneContainer` + `WaystoneContainerForm` (Homestone arriba + Waystones locales abajo).
- **Comandos:** `/portalmode <global|team|personal>` (Admin), `/portalstyle <valheim|necesse>` (Admin) y `/portal` (Usuario).
