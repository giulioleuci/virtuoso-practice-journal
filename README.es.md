# Virtuoso Practice Journal

> **Obsoleto:** esta rama contiene la versión React Native de Virtuoso. Fue sustituida por la app nativa en Kotlin de la rama [`main`](https://github.com/giulioleuci/virtuoso-practice-journal/tree/main), la única que sigue en desarrollo. Para trasladar tu diario, exporta aquí una copia de seguridad (Ajustes → Exportar copia de seguridad de los datos) e impórtala en la app Kotlin. Este código se conserva como referencia.

Virtuoso es un diario de estudio local para músicos. Ayuda a planificar el trabajo diario, registrar lo que pasó en cada sesión y mantener las notas de clase cerca del material que estás estudiando.

## Leer en otros idiomas

- [English](README.md)
- [Italiano](README.it.md)
- [Deutsch](README.de.md)

## Capturas

Diseño de teléfono con datos de ejemplo en inglés.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/today.png" alt="Diario de hoy" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/library.png" alt="Biblioteca" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/routine.png" alt="Editor de rutinas" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/practice.png" alt="Modo práctica" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/metronome.png" alt="Metrónomo" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Diario de hoy</sub></td>
    <td align="center"><sub>Biblioteca</sub></td>
    <td align="center"><sub>Editor de rutinas</sub></td>
    <td align="center"><sub>Modo práctica</sub></td>
    <td align="center"><sub>Metrónomo</sub></td>
  </tr>
</table>

Métodos de estudio y unión de subtareas.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/methods-hint.png" alt="Diario de hoy que propone por defecto los métodos de la última vez" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/methods-practice.png" alt="Modo de práctica con métodos de estudio y elección con/sin" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/recent-sessions.png" alt="Últimas tres sesiones de una sección" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/merge-hint.png" alt="Propuesta de estudiar juntas las secciones que alcanzaron el objetivo" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/merge-done.png" alt="Secciones estudiadas como una sola subtarea" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Métodos de la última vez</sub></td>
    <td align="center"><sub>Métodos en práctica</sub></td>
    <td align="center"><sub>Últimas sesiones de una sección</sub></td>
    <td align="center"><sub>Propuesta de unión</sub></td>
    <td align="center"><sub>Secciones unidas</sub></td>
  </tr>
</table>

Biblioteca, preguntas al maestro, repertorio y eventos.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/library-editor.png" alt="Editor de un elemento de la biblioteca con sus secciones" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/teacher-questions.png" alt="Hoja de preguntas al maestro para una pieza" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/teacher-answers.png" alt="Respuestas del maestro registradas para una pieza" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/repertoire.png" alt="Lista del repertorio" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/events.png" alt="Lista de eventos" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Editor de biblioteca</sub></td>
    <td align="center"><sub>Preguntas al maestro</sub></td>
    <td align="center"><sub>Respuestas del maestro</sub></td>
    <td align="center"><sub>Repertorio</sub></td>
    <td align="center"><sub>Eventos</sub></td>
  </tr>
</table>

## Qué hace la aplicación

- **Diario y tareas diarias.** Planifica tareas de estudio para un día concreto, agrúpalas por materia, reordénalas, traslada el trabajo pendiente y marca lo completado. Las tareas pueden ser texto libre o estar vinculadas a material de la biblioteca y a secciones específicas.
- **Modo de práctica.** Ejecuta una sesión con metrónomo integrado, registra BPM, valor de nota, valoraciones, notas y resultados por sección. También se pueden registrar sesiones sin una tarea.
- **Métodos de estudio.** Marca las ayudas que usas (manos separadas, variaciones rítmicas, acentos…) mientras practicas, planifícalas en tareas, rutinas y recurrencias y registra si cada resultado se tocó con o sin ellas. La preparación solo cuenta los resultados sin métodos. Los métodos añadidos sobre la marcha se proponen por defecto la próxima vez, y el chip del último tempo abre las tres últimas sesiones de esa sección.
- **Biblioteca.** Guarda piezas, estudios, trabajo técnico, ejercicios y material teórico en un solo lugar. Cada elemento puede tener secciones, tempo objetivo, etiquetas, técnicas, favoritos y estado de repertorio.
- **Colecciones y repertorio.** Organiza el material en colecciones y marca los elementos interpretables como parte de tu repertorio.
- **Clases.** Programa clases recurrentes, registra notas, usa la vista de clase en vivo, prepara el resumen para el profesor y convierte las tareas asignadas en tareas de estudio.
- **Herramientas.** Incluye afinador, una página de metrónomo independiente, historial de sesiones, analíticas y un resumen semanal imprimible.
- **Copia de seguridad y portabilidad.** Exporta e importa copias de seguridad JSON. La aplicación también admite exportación CSV y los flujos de archivos locales usados por el proyecto.
- **Local por defecto.** Los datos se guardan en el dispositivo (Dexie, conservados en SQLite). En este repositorio no hay cuentas ni base de datos en servidor.
- **Android.** Una app React Native creada con Expo, para teléfonos y tabletas.

## Idiomas disponibles

La interfaz está disponible en inglés, italiano, español y alemán.

## Stack técnico

- React Native (Expo) y TypeScript, con los componentes propios de React Native y `StyleSheet`
- Dexie para los datos y las consultas en vivo, guardados en SQLite (`expo-sqlite`)
- React Router
- Vitest y Testing Library
- Material Symbols de Google para los iconos

## Desarrollo local

Requisitos: Node.js, npm, JDK 21 y el SDK de Android, con un emulador o un teléfono conectado.

```bash
# Instalar dependencias
npm install

# Compilar, instalar e iniciar la app con recarga automática
npm run android

# Ejecutar pruebas
npm run test

# Lint
npm run lint

# Comprobar la cobertura de claves de traducción
npm run i18n:check

# APK de versión (android/app/build/outputs/apk/release)
npm run apk
```

Comandos útiles del proyecto:

```bash
# Comprobación CI local completa
npm run ci
```

## Versiones y actualizaciones de Android

- La versión está en `package.json`. Para publicar: `npm version minor`, luego `git push --follow-tags`. La etiqueta `v*` hace que GitHub Actions compile el APK de Android y lo publique como GitHub Release (`virtuoso.apk`).
- La app Android comprueba la última versión al iniciar y muestra un aviso de «actualización disponible» con el enlace de descarga. La instalación es manual.
- **Limitación de la firma:** los APK de versión se firman con la clave de depuración para instalarse sobre una build de depuración existente sin desinstalar (desinstalar borra los datos locales). El repositorio necesita el secreto `DEBUG_KEYSTORE_B64` con el mismo `~/.android/debug.keystore`. La clave de depuración tiene una contraseña públicamente conocida y la comparten todas las builds de depuración del equipo: sirve para uso personal, no para una distribución más amplia ni para Play Store. Exporta una copia de seguridad antes de pasar a una clave propia, que exige reinstalar una vez.

**Publicar una nueva versión** (el resto es automático):

1. Haz commit y push de tu trabajo a `react-native`.
2. `npm version patch` (o `minor` / `major`): actualiza `package.json`, crea el commit y la etiqueta.
3. `git push --follow-tags`: GitHub Actions compila el APK y publica la versión.
4. Los teléfonos con la app instalada muestran «actualización disponible» en el siguiente inicio; toca el aviso e instala el APK sobre la app existente.

## Notas del proyecto

- Los datos de estudio permanecen en el dispositivo a menos que los exportes.

## Licencia

Copyright (C) 2026 Giulio Leuci

Este proyecto está licenciado bajo la GNU General Public License v3.0. Consulta [LICENSE](LICENSE) para ver el texto completo.
