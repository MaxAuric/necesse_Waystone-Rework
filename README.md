# Waystone Rework (En desarrollo)

Mod para **Necesse 1.4.0** que renueva el sistema de teletransporte en 3 niveles (**Waystones** locales, **Homestones** entre bases y **Portales Globales** emparejados por nombre al estilo *Valheim*), e incluye **Libros de notas** editables estilo *Minecraft* para anotar nombres de portales dentro del juego.

## Características planeadas
- **Waystone (Local):** Mantiene el teletransporte rápido dentro de cada asentamiento.
- **Homestone (Entre bases):** Permite teletransportarse directamente entre las Homestones de tus distintos asentamientos.
- **Portal Global (estilo Valheim):** Nuevo portal que se enlaza automáticamente con otro que comparta el mismo nombre (no usable en incursiones ni para conectar dos portales dentro de la misma base).
- **Libros de notas (estilo Minecraft):** Nuevo ítem editable multipágina para guardar nombres de portales y notas dentro del juego.
- **Multi-idioma:** Soporte nativo para Español, Inglés, Ruso y Chino Simplificado.

## Documentación
- Documento de diseño y refinamiento: [`IDEA_WAYSTONES.md`](IDEA_WAYSTONES.md)

## Instalación

### Opción 1: Steam Workshop (Próximamente)
1. Suscríbete a **Waystone Rework** en la Steam Workshop de Necesse.
2. Abre el juego, entra al menú **Mods** y asegúrate de que esté activado.

### Opción 2: Instalación manual (`.jar`)
1. Descarga el archivo `.jar` desde la sección **Releases** de este repositorio cuando esté publicado.
2. Copia el archivo `.jar` dentro de la carpeta de mods de Necesse según tu sistema operativo:
   - **Windows:** `%APPDATA%\Necesse\mods\` *(es decir, `C:\Users\<TuUsuario>\AppData\Roaming\Necesse\mods\`)*
   - **macOS:** `~/Library/Application Support/Necesse/mods/`
   - **Linux:** `~/.config/Necesse/mods/`
3. Abre **Necesse**, entra al menú **Mods**, activa **Waystone Rework** y guarda los cambios.

> **Multijugador:** Debe estar instalado tanto en el **servidor/host** como en todos los **clientes** que se conecten.

## Compilación (solo para desarrolladores)

> **¿Solo quieres jugar con el mod?** No necesitas hacer nada de esta sección; sigue directamente los pasos de **Instalación** arriba.

Esta sección es únicamente para quienes quieran clonar o hacer un *fork* del repositorio para modificar el código, probar cambios, corregir algún error o actualizar el mod a una versión futura del juego.

### Requisitos
- **Java Development Kit (JDK 17)** instalado (por ejemplo, Eclipse Temurin 17).
- **Necesse `1.4.0`** instalado en Steam.

### Comandos
- **Generar el `.jar` del mod:**
  ```powershell
  .\gradlew.bat buildModJar
  ```
- **Probar el mod en modo desarrollo:**
  ```powershell
  .\gradlew.bat runDevClient
  ```
