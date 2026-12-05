# Plan de Implementación — Waystone Rework (Necesse 1.4.0)

Checklist vivo de desarrollo por fases. Al completar cada fase se compila, se prueba in-game con `runDevClient` y se hace commit a GitHub.

---

## Fase 1 — Proyecto base Gradle (`1.4.0`) + 4 idiomas + Recetas base y Recuperación
- [x] Crear estructura Gradle (`gradlew`, `settings.gradle`, `build.gradle`) en `Waystone-Rework/` apuntando a Necesse `1.4.0`.
- [x] Configurar metadatos del mod (`maxauric.waystonerework`, `Waystone Rework`, autor `MaxAuric`, `clientside = false`) y preparar `src/main/resources/preview.png`.
- [x] Crear clase principal `@ModEntry` (`WaystoneReworkMod`) y los 4 archivos de localización (`en.lang`, `es.lang`, `ru.lang`, `zh-CN.lang`).
- [x] Añadir recetas de crafteo en **Estación de trabajo demoníaca** para `Waystone` (`25 Piedras + 5 Hierro + 2 Oro`) y `Homestone` (`50 Piedras + 10 Hierro + 5 Oro`), manteniendo compra al Mago y regalo del Anciano.
- [x] Hacer que `Waystone` y `Homestone` devuelvan su ítem al picarlas.
- [x] Garantizar un **mínimo de 2 ranuras** de Waystone desde el inicio (`Math.max(2, vanillaSlots)`), escalando nativamente tras el pantano/desierto hasta 10.
- [x] **Prueba in-game:** Confirmar carga del mod en Mods, crafteo de Waystone/Homestone, mínimo 2 ranuras y recuperación al picarlas (+ fix de vinculación automática al asentamiento en Waystones crafteadas).

---

## Fase 2 — Arte Pixel Art y Objetos/Ítems nuevos (Estética y colocación sin lógica de teletransporte aún)
- [x] Diseñar y crear los sprites pixel art estilo Necesse (versión detallada 4 frames en mundo + versión simplificada `32x32` para inventario):
  - [x] **Portal estilo Valheim (`4` frames):** `objects/valheimportal.png` (`4x1` bloques, 2 laterales sólidos + 2 centrales transitables, 7 amatistas + vórtice) + ícono `items/valheimportal.png` (`32x32`).
  - [x] **Globalstone estilo Necesse (`4` frames):** `objects/globalstone.png` (`2x1` base, ~4 bloques de alto `64x128`, pilar de cuarzo + anillos + runas doradas) + ícono `items/globalstone.png` (`32x32`).
  - [x] **Libro de notas:** ícono `items/waystonenotebook.png` (`32x32`, tapa cuero + emblema dorado + marcapáginas + pluma).
- [x] Registrar los 3 objetos/ítems nuevos con sus recetas de crafteo:
  - [x] **Portal estilo Valheim** (`DEMONIC_WORKSTATION`: `100 Piedras + 7 Amatistas`, devolviendo 1 solo ítem al suelo al picar cualquiera de sus 4 tiles).
  - [x] **Globalstone** (`DEMONIC_WORKSTATION`: `100 Piedras + 10 Cobre + 10 Hierro + 10 Oro + 10 Demoníaco + 30 Cuarzo`, devolviendo 1 solo ítem al suelo al picar).
  - [x] **Libro de notas** (`WORKSTATION`: `1 Libro`).
- [x] **Prueba in-game:** Craftear, colocar y picar los 3 nuevos objetos/ítems; verificar proporciones, colisiones (`4x1` con centro transitable y `2x1` alto), estética, íconos `32x32` en inventario y colocación de Waystones crafteadas.

---

## Fase 3 — Rework de Homestone (Entre asentamientos) y Waystone (Mini-menú local)
- [x] Implementar registro global persistente en `WorldData` de Homestones (máx. 1 por asentamiento, heredando dinámicamente el nombre del asentamiento y limpiando registros al destruir).
- [x] Rediseñar la interfaz de **Homestone** dividida verticalmente en dos mitades:
  - [x] **Arriba:** Waystones locales (formato nativo).
  - [x] **Abajo:** Lista de Homestones de otros asentamientos del mismo jugador/equipo (`PlayerTeam`) con teletransporte seguro entre niveles/regiones.
- [x] Implementar la nueva interfaz de **Waystone** (Opción B):
  - [x] **Primera opción arriba:** la Homestone del asentamiento.
  - [x] **Debajo:** el resto de Waystones locales del asentamiento para viajar *Waystone ↔ Waystone*.
- [x] **Prueba in-game:** Probar viaje entre 2 asentamientos por Homestone, renombrar asentamiento y comprobar actualización automática, y probar viaje *Waystone ↔ Waystone* dentro de una base.

---

## Fase 4 — Red Global de Portales (Valheim + Globalstone), Proximidad y Comandos Admin/Usuario
- [x] Implementar registro global persistente de portales en `WorldData` guardando `ownerAuth`, `ownerName`, `teamID` y `portalName`.
- [x] Implementar emparejamiento **1 a 1 exacto** (un 3.º con el mismo nombre queda desconectado), bloqueo en **Incursiones** y bloqueo de conectar dos portales dentro del **mismo asentamiento**.
- [x] Implementar **reactividad visual de 4 frames por proximidad (≤ 4 bloques)** en **ambas variantes** cuando están conectadas (encendido al acercarse, apagado al alejarse).
- [x] Implementar viaje:
  - [x] **Portal Valheim:** caminar por los 2 bloques centrales cuando está encendido (con cooldown anti-rebote ~2.5 s) + click derecho abre cuadro simple de nombre.
  - [x] **Globalstone:** click derecho abre cuadro de nombre + botón **Teletransportar** habilitado/deshabilitado debajo.
  - [x] Tooltip a distancia mostrando únicamente el nombre del portal.
- [x] Implementar comandos:
  - [x] `/portalstyle <valheim|necesse>` (Admin) — alterna la variante activa para craftear sin romper portales existentes.
  - [x] `/portalmode <global|team|personal>` (Admin) — política de acceso en servidor.
  - [x] `/portal` (Usuario) — en modo `personal`, activa/desactiva si otros jugadores pueden usar sus portales.
- [x] **Prueba in-game:** Probar emparejamiento 1 a 1, 3.º duplicado, proximidad ≤ 4 bloques, caminar por Portal Valheim, botón de Globalstone, bloqueo en incursión/asentamiento y comandos.

---

## Fase 5 — Libro de notas editable (estilo Minecraft)
- [x] Implementar `NotebookContainer` y `NotebookContainerForm` abiertos con el sistema nativo de uso de objetos de Necesse (sin interferir con click derecho en puertas/cofres/tumbas/portales).
- [x] Añadir campo de título (máx. 20 chars) y paginación multipágina (`FormTextBox`, máx. 10 páginas, ~600 chars/página, formato enriquecido + modal `?`) guardados en `GNDData` del `InventoryItem` con soporte UTF-8 (ES/EN/RU/ZH-CN).
- [x] Validación en servidor por ID único de libro para evitar sobrescribir slots si se mueve/tira el libro abierto.
- [x] **Prueba in-game:** Escribir nombres de portales en varias páginas, guardar, mover el libro a un cofre, dárselo a otro jugador y verificar que conserva todo tras reiniciar el mundo.

---

## Fase 6 — Pruebas Multijugador (LAN), Validación de 4 idiomas y Empaquetado `v1.0`
- [x] Probar en LAN (`Auth 1` + `Auth 2`): Homestones filtradas por equipo y público/privado, `/portalmode` (`global`, `team`, `personal` por defecto), `/portal` y libros compartidos.
- [x] Validar todos los textos en **Español, Inglés, Ruso y Chino Simplificado** (49/49 claves exactas en los 4 archivos).
- [x] Optimizar `preview.png` (`512x512`, `< 1 MB`), actualizar versión a `1.0`, añadir 2 frames de giro circular del vórtice al Portal Valheim (6 frames totales) y separar redes (Portal ↔ Portal / Globalstone ↔ Globalstone).
- [x] Compilar `WaystoneRework-1.4.0-1.0.jar`, crear tag `v1.0` en GitHub y preparar descripción BBCode para **Steam Workshop**.
