# Documento de Diseño: Waystone Rework (Necesse 1.4.0)

- **Nombre del mod:** Waystone Rework
- **Autor:** MaxAuric
- **Versión objetivo del juego:** Necesse `1.4.0`
- **Estado:** Diseño inicial (en refinamiento previo a programación)

---

## 1. Concepto

**Waystone Rework** renueva por completo el sistema de teletransporte de **Necesse 1.4.0** dividiéndolo en **3 niveles claramente diferenciados** (para que cada objeto tenga un propósito real y ninguno vuelva inútil a los demás), e incorpora un **sistema de libros editables estilo Minecraft** para que los jugadores anoten nombres de portales y notas dentro del propio juego.

### Los 3 niveles de teletransporte + Libros de notas
1. **Waystone (Piedra guía) — Teletransporte local:**
   - Conserva su propósito de movilidad rápida **dentro del asentamiento/base** (conectada a la Homestone local para moverse entre almacenes, granjas, defensas o zonas de la base).
2. **Homestone (Piedra de hogar) — Teletransporte entre bases:**
   - Evoluciona para permitir viajar directamente entre las **Homestones de tus distintos asentamientos** a lo largo del mundo, dando verdadero valor a crear bases en varios biomas.
3. **Portal Global (estilo Valheim) — Emparejamiento por nombre:**
   - **Nuevo objeto** de teletransporte global: dos portales se conectan automáticamente si tienen exactamente el **mismo nombre/etiqueta**.
   - **Restricciones de equilibrio:**
     - **No funciona dentro de Incursiones** (respeta la progresión y cierre de incursiones).
     - **Sin portales duplicados en la misma base:** puedes tener **1 portal en tu asentamiento** para salir hacia otros portales del mundo exterior, pero **no** puedes conectar dos portales dentro del mismo asentamiento (manteniendo así la utilidad de las Waystones locales).
4. **Libros de notas (estilo Minecraft):**
   - **Nuevo ítem** donde los jugadores pueden escribir, editar y guardar notas/páginas directamente dentro del juego (ideal para anotar los nombres de sus portales, coordenadas o recordatorios, e incluso compartir el libro con amigos en multijugador).

### Decisiones confirmadas
- **Homestone entre asentamientos:** Cada asentamiento tiene **máximo 1 Homestone**; desde ella se puede viajar a las Homestones de los demás asentamientos.
- **Emparejamiento 1 a 1 estilo Valheim:** Dos Portales Globales con el mismo nombre se conectan entre sí; si se coloca un **3.º portal** con el mismo nombre, permanece desconectado hasta renombrar uno de los otros dos.
- **Libro de notas:** Se fabrica de forma sencilla a partir de **1 libro base** (`book`, material nativo de Necesse), con sprite editado a partir del libro original (recoloreado o versión libro abierto).
- **Sprites del Portal Global:** Spritesheet pixel art de **4 a 5 frames** (1 estado base apagado + animación de apertura/portal activo/cierre).
- **Multi-idioma desde `v1.0`:** Soporte nativo para **Español (`es.lang`)**, **Inglés (`en.lang`)**, **Ruso (`ru.lang`)** y **Chino Simplificado (`zh-CN.lang`)**.

### Preguntas abiertas para cerrar el diseño
1. **Receta del Portal Global:** ¿Cómo y en qué momento del juego se craftea o consigue el Portal Global (ej. madera + piedra + polvo de vacío/cristales, o comprado al Mago)?
2. **Portales Globales en Multijugador:** ¿Nombres 100% globales compartidos en todo el servidor (como Valheim) o añadir un checkbox opcional *"Solo mi equipo"* en cada portal?
3. **Nueva interfaz de `Homestone`:** Pestañas/secciones separadas: **[Waystones locales]** y **[Otros asentamientos (Homestones)]**.
4. **Nueva interfaz de `Waystone`:** ¿Click derecho vuelve directo a la Homestone (1 clic), o abre una mini-interfaz para viajar tanto a la Homestone como a **otras Waystones del mismo asentamiento**?
5. **Interacción con el `Portal Global`:** ¿Click derecho abre su mini-ventana (campo de nombre + estado de conexión + botón *Viajar*), o click derecho viaja directo si está conectado y otra acción lo renombra?

---

## 2. Funcionamiento

### 2.1. Waystone (Local)
- Mantiene la mecánica nativa de Necesse dentro del asentamiento (y podremos evaluar mejoras de comodidad si decides, como si se destruye o no al minarla).

### 2.2. Homestone (Entre bases)
- Al abrir una Homestone, además de la lista de Waystones locales de ese asentamiento, se muestra una sección/pestaña de **Otras Bases (Homestones)** registradas en el mundo.
- Al elegir otra Homestone, el servidor teletransporta al jugador directamente a esa base (incluso si está en otra isla/región del mapa), cargando el destino de forma segura.

### 2.3. Portal Global (estilo Valheim)
1. El jugador coloca un **Portal Global** en el mundo (fuera de incursiones y respetando el límite de asentamiento).
2. Al interactuar (click derecho) o abrir su panel, puede **asignar o cambiar su nombre/etiqueta** (insensible a mayúsculas/minúsculas o exacto, a definir).
3. El servidor mantiene un **registro global persistente (`WorldData`)** de todos los Portales Globales del mundo con sus coordenadas `(levelIdentifier, tileX, tileY)` y su nombre.
4. Si existe **exactamente otro portal** con el mismo nombre:
   - Ambos portales pasan a estado **Conectado** (con efecto visual/luz o indicador en tooltip).
   - Al interactuar/entrar al portal, el jugador es teletransportado al portal emparejado (con un breve *cooldown* de ~2 s para no rebotar de vuelta al instante).
5. Si no hay pareja (0) o hay más de 2 con el mismo nombre (3+):
   - El portal permanece **Desconectado** y su tooltip/UI indica claramente el motivo (*"Sin conexión"* o *"Nombre duplicado en más de 2 portales"*).

### 2.4. Libros de notas (estilo Minecraft)
1. El jugador usa (click derecho) el ítem **Libro de notas** desde su hotbar/inventario.
2. Se abre una interfaz limpia de libro/cuaderno donde puede:
   - Poner un **título** al libro.
   - Escribir/editar texto en **múltiples páginas** (con botones *Página anterior / Página siguiente*).
   - Guardar cambios directamente dentro del `GNDData` del propio ítem (`InventoryItem`).
3. Al estar guardado dentro del ítem, el libro conserva sus notas al moverlo a cofres, al cambiar de mundo/servidor o al dárselo a otro jugador.

---

## 3. Posibles errores y casos borde (Edge Cases)

- **Teletransporte a una región/nivel descargado (Chunk/Level no cargado):**
  - *Problema:* Si el portal destino o la otra Homestone está a miles de tiles o en una cueva/nivel que no está cargado en memoria, teletransportar sin validar puede dejar al jugador atrapado en un bloque o fallar si el portal fue destruido mientras el chunk estaba descargado.
  - *Prevención:* Usar el sistema nativo de teletransporte entre niveles de Necesse (`ServerClient.changeLevel(...)` + `LevelPosition`), cargar/validar que el objeto destino siga existiendo antes de teletransportar y buscar un tile seguro adyacente al portal/Homestone.
- **Portales destruidos, explotados o movidos (Registros fantasma en `WorldData`):**
  - *Problema:* Si un portal es picado, destruido por una explosión o eliminado con comandos, podría quedar registrado en `WorldData` bloqueando el nombre para siempre.
  - *Prevención:* Limpiar la entrada en `WorldData` en `ObjectEntity.remove()` / `GameObject.onDestroyed(...)` **y** validar la existencia real del portal al intentar emparejar/viajar (auto-limpieza de entradas huérfanas).
- **Bucle infinito / Rebote instantáneo al cruzar un portal:**
  - *Problema:* Si el portal teletransporta al tocarlo, al aparecer en el portal destino podrías volver a cruzar inmediatamente al origen.
  - *Prevención:* Activar mediante **click derecho** (o añadir un *cooldown* de teletransporte por jugador de ~2–3 segundos y aparecer en el tile frontal libre).
- **Límite de asentamiento cuando un asentamiento se crea o expande DESPUÉS:**
  - *Problema:* Un jugador coloca 2 Portales Globales en campo abierto y *después* funda o expande un asentamiento que los engloba.
  - *Prevención:* Validar la regla de asentamiento tanto al **colocar** como al **intentar conectar/usar** el portal (si dos portales enlazados terminan dentro del mismo asentamiento, bloquear la conexión y avisar al jugador).
- **Incursiones y niveles temporales:**
  - Bloquear la colocación/activación de Portales Globales dentro de `level.isIncursionLevel` (y limpiar registros si un nivel se elimina).
- **Tamaño de texto y paquetes de red en el Libro de notas:**
  - *Problema:* Si un jugador pega 100.000 caracteres en un libro, podría exceder el tamaño máximo de paquete de red de Necesse o corromper el guardado.
  - *Prevención:* Establecer límites sanos y claros (por ejemplo, **máx. 10–20 páginas**, **~500–800 caracteres por página** y título de máx. 40 caracteres), validados tanto en cliente como en servidor.
- **Edición simultánea o pérdida de libro abierto en multijugador:**
  - *Problema:* Si el jugador tira el libro al suelo o muere mientras tiene la interfaz del libro abierta y luego pulsa "Guardar", podría escribir sobre el slot equivocado.
  - *Prevención:* Verificar en el servidor que el ítem en el slot siga siendo el mismo libro (por ID único en `GNDData`) antes de aplicar los cambios.
- **Multijugador y permisos de equipo:**
  - Garantizar que los paquetes de red (`Packet`) validen permisos en el servidor para evitar teletransportes no autorizados o edición remota de portales ajenos.

---

## 4. Cosas del juego a reutilizar y elementos nuevos

### A reutilizar de Necesse `1.4.0`
- **Sistema nativo de Homestone y Waystone:** `HomestoneObject`, `HomestoneObjectEntity`, `HomestoneContainer`, `HomestoneContainerForm`, `WaystoneObject`, `Waystone`.
- **Persistencia global del mundo:** `WorldData` (para el registro global de Homestones y Portales Globales).
- **Teletransporte seguro entre niveles/regiones:** `ServerClient.changeLevel(...)` y efectos/sonidos nativos de teletransporte (`TeleportEvent` / partículas nativas).
- **Detección de asentamientos e incursiones:** `SettlementsWorldData` / `ServerSettlementData` y `level.isIncursionLevel`.
- **Persistencia por ítem (`GNDData`):** Guardar título y páginas del Libro de notas directamente en el `InventoryItem`.
- **Localización nativa (`.lang`):** `en.lang`, `es.lang`, `ru.lang`, `zh-CN.lang`.

### Elementos nuevos a crear
- **Objeto + Entidad de Portal Global:** Nuevo `GameObject`, `ObjectEntity`, `Container` y `ContainerForm` para renombrar, ver estado de conexión y viajar.
- **Ítem Libro de notas:** Nuevo `Item`, `Container` y `ContainerForm` con campo de título, área de texto editable (`FormTextBox`) y paginación.
- **Sprites `.png`:** Sprites para el Portal Global (apagado/encendido) y el Libro de notas (propios o placeholder inicial hasta tener los definitivos).
