# AETHER_PROGRESS.md

## Fase actual
Fase 9 — Idiomas: inglés completo, idioma por app y textos de "desconocido" traducibles (parte de "Temas e idiomas"). **Estado: implementada; compilación y pruebas de esta fase NO verificadas.**
Estado de verificación acumulado: Diego reportó compilación correcta hasta la Fase 7. Las fases 8 y 9 no tienen resultado de compilación reportado; ninguna fase tiene pruebas en dispositivo reportadas.

### Plan de la fase (protocolo, sección 1)
- Arquitectura revisada: textos en `strings.xml`; el único texto fijo visible en código era "Artista/Álbum desconocido" en `Song`.
- Dependencias: ninguna nueva (el selector de idioma usa los ajustes del sistema de Android 13+).
- Funciones afectadas: `Song.displayArtist/displayAlbum`, `AetherApp`, `SettingsScreen`, manifiesto.
- Archivos: ver "Archivos modificados en la Fase 9".
- Cómo se comprueba: compilación en CI; pruebas `UnknownLabelsTest`/`LibraryQueriesTest`; en el teléfono, cambiar el idioma del sistema o de la app y revisar pantallas.

## Fases completadas
Ninguna declarada como completada con compilación verificada. La Fase 1 se entrega como línea base documentada.

## Funcionalidades presentes en el código recibido (Aether-Player-main.zip, 74 archivos, ~5 200 líneas Kotlin)
Según lectura del código (no ejecutadas aquí):
- Biblioteca desde una carpeta SAF con permiso persistente, subcarpetas, caché en disco, estados vacío/permiso perdido/error.
- Metadatos vía MediaStore con respaldo de MediaMetadataRetriever; IDs estables SHA-256.
- Reproducción con Media3 en `MediaSessionService` (notificación y MediaSession), cola editable, shuffle, repeat, saltar pistas con error.
- Favoritos, historial (200 máx., sin duplicados), búsqueda, álbumes, artistas, temporizador de apagado.
- Restauración de última canción/cola/posición; ajustes (tema, acento, orden, recordar posición); onboarding.
- 5 pruebas unitarias; workflow de GitHub Actions (tests + APK debug).

## Archivos modificados en la Fase 9
Nuevos:
- `res/values-en/strings.xml`: las 179 cadenas traducidas al inglés (claves y marcadores `%1$s/%1$d` verificados contra el español con script). Traducción hecha por Claude, sin revisión de un hablante nativo.
- `res/xml/locales_config.xml`: idiomas admitidos (es, en) para el selector de idioma por app de Android 13+.
- `data/model/UnknownLabels.kt`: textos de "desconocido" tomados de los recursos según el idioma.
- `test/.../UnknownLabelsTest.kt` (3 casos).
Modificados:
- `AndroidManifest.xml`: `android:localeConfig`.
- `data/model/Song.kt`: `displayArtist`/`displayAlbum` ahora usan `UnknownLabels` (antes constantes en español).
- `AetherApp.kt`: carga los textos al iniciar y, si el idioma cambia con la app abierta, relanza un reescaneo para regenerar listas con los textos nuevos.
- `ui/screens/settings/SettingsScreen.kt`: fila "Idioma" (solo Android 13+) que abre los ajustes de idioma de la app del sistema.
- `res/values/strings.xml`: `settings_language`, `settings_language_hint`.
Decisiones y límites:
- Android 12 o inferior: la app sigue el idioma del sistema (es/en; otro idioma → español por defecto). No hay selector propio.
- Los textos de log y errores internos siguen en español (no son visibles al usuario).
- La notificación multimedia de una canción ya en cola conserva el texto de "desconocido" del idioma anterior hasta cambiar de canción.
- "1 canciones"/"1 songs" (sin plural) ya existía; pendiente usar `plurals`.
- NO probado: cambio de idioma con la app abierta, Android 13+ real, textos largos en inglés en pantallas pequeñas.

## Archivos modificados en la Fase 8
Nuevos:
- `data/model/Playlist.kt`: `Playlist` (id UUID, nombre, IDs de canciones, fechas) y `PlaylistView` (lista + canciones disponibles); límite de nombre 60 caracteres.
- `data/playlist/PlaylistCodec.kt`: formato de texto propio con escapes, sin dependencias de Android (probable en JVM).
- `data/repository/PlaylistRepository.kt`: única fuente de verdad; Mutex; cada cambio se escribe a `playlists.txt` (temporal + renombrado) ANTES de publicarse; carga diferida segura (si no se puede leer, no se publica un estado vacío para no sobrescribir); copia `.bak` si el archivo tiene contenido ilegible; `create/rename/delete/addSong/removeSong/clearAll`.
- `ui/components/PlaylistDialogs.kt`: `PlaylistNameDialog`, `AddToPlaylistDialog` y `LocalAddToPlaylist` (CompositionLocal que alimenta el menú de TODAS las filas de canciones sin cambiar sus pantallas).
- `ui/screens/playlists/PlaylistsScreen.kt` y `PlaylistDetailScreen.kt`.
- `test/.../PlaylistCodecTest.kt` (6 casos).
Modificados:
- `ui/components/SongItem.kt` y `SongList.kt`: opción "Añadir a lista" (si hay proveedor) y "Quitar de la lista" (solo en el detalle de una lista).
- `ui/navigation/AetherNavGraph.kt`: rutas `playlists` y `playlist/{playlistId}`; aloja el diálogo "Añadir a lista".
- `ui/screens/home/HomeScreen.kt`: botón de listas en la barra superior.
- `ui/viewmodel/MainViewModel.kt`: `playlistViews`, `createPlaylist/renamePlaylist/deletePlaylist/addToPlaylist/removeFromPlaylist`, `playList` (reutilizado por `playAll`), `resetSettings` borra también las listas.
- `AetherApp.kt`: crea e inicia `PlaylistRepository`.
- `res/values/strings.xml` (26 cadenas nuevas; texto de restablecer actualizado), `backup_rules.xml` y `data_extraction_rules.xml` (incluyen `playlists.txt`), README, docs.
Decisiones y límites:
- Las listas guardan IDs estables; las canciones que no estén en la biblioteca (SD desmontada, archivo movido/borrado) NO se eliminan de la lista, solo se ocultan y se indica "N canciones no disponibles ahora". Si un archivo se mueve, su ID cambia y deja de coincidir.
- Una canción no se repite dentro de una lista (avisa "Ya estaba en la lista").
- Listas ordenadas alfabéticamente; canciones en el orden en que se añadieron.
- NO implementado (pendiente): reordenar canciones dentro de una lista, duplicar lista, exportar/importar, portada propia.
- NO probado: rendimiento con listas muy grandes (se resuelve contra un mapa por ID en `Dispatchers.Default`), restauración desde copia de seguridad, botón atrás tras eliminar.

## Archivos modificados en la Fase 7
- `app/src/test/.../LibraryQueriesTest.kt` (nuevo, 9 casos): fallbacks de título/artista/álbum, 5 órdenes, álbumes, artistas, búsqueda.
- `app/build.gradle.kts`: añade `testImplementation("io.mockk:mockk:1.13.13")` (solo pruebas; necesario porque `Song` contiene `android.net.Uri`, que no existe en pruebas JVM).
- Ningún archivo de `src/main` modificado. Cierra parcialmente P2.
- Riesgo: si mockk no resuelve o falla con `Uri`, solo fallan las pruebas; `assembleDebug` no se ve afectado (el workflow lo ejecuta aunque fallen los tests).

## Archivos modificados en la Fase 6
Nuevos: `util/FolderList.kt` (lógica pura: migración, añadir, quitar), `test/.../FolderListTest.kt` (5 casos).
Modificados:
- `data/preferences/UserPreferences.kt`: `AppSettings.musicFolderUri` → `musicFolderUris: List<String>`; nueva clave `music_folder_uris` (conjunto); la clave antigua `music_folder_uri` se lee como migración y se borra en la primera escritura; `addMusicFolder`/`removeMusicFolder` atómicos; `completeOnboarding` escribe una sola carpeta.
- `data/media/TrackMetadata.kt`: `CachedTrack` incluye `treeUri`.
- `data/media/LibraryCache.kt` (reescrito): versión 2 con `treeUri` por pista; lee la versión 1 asignando su carpeta única (sin releer metadatos al actualizar).
- `data/repository/MusicRepository.kt` (reescrito): escanea varias carpetas, deduplica por `documentId` (gana la primera), reutiliza caché por fecha+tamaño, `LibraryState.folderUris` y `unavailableFolders`; si todas las carpetas pierden permiso → PERMISSION_LOST; si algunas fallan, la biblioteca sigue con el resto; `cachedSongs(folderUris)`; `releaseAccessExcept(Set<Uri>)`.
- `ui/viewmodel/MainViewModel.kt`: `onFolderPicked` AÑADE carpeta (antes reemplazaba); nuevo `removeFolder`.
- `ui/screens/settings/SettingsScreen.kt`: lista de carpetas con botón quitar, aviso "Sin acceso o no disponible", botón "Añadir carpeta", diálogo de confirmación.
- `ui/components/LibraryGate.kt`, `player/PlaybackCoordinator.kt`, `player/ResumptionProvider.kt`, `AetherApp.kt`: adaptados a lista de carpetas.
- `res/values/strings.xml`: textos en plural/“Añadir carpeta” y 7 cadenas nuevas.
Decisiones y riesgos:
- La poda de la cola guardada ahora solo ocurre si NINGUNA carpeta está no disponible (evita perder la cola si una SD está desmontada).
- Efecto de comportamiento: los botones "Cambiar carpeta" de las pantallas vacías pasan a "Añadir carpeta".
- El asistente inicial sigue eligiendo una sola carpeta (más se añaden luego en Ajustes).
- Quitar una carpeta libera su permiso SAF; las canciones de esa carpeta desaparecen de la biblioteca y favoritos/historial las ignoran (se conservan los IDs).
- NO probado: migración desde instalación previa con carpeta única, dos carpetas anidadas, quitar la última carpeta, SD extraíble.

## Archivos modificados en la Fase 5
- `.github/workflows/android.yml` (reescrito): guarda el log de pruebas y de compilación (`build-logs`, artefacto siempre), ejecuta la compilación aunque fallen las pruebas, y escribe en el resumen del run los errores de Kotlin (`e: ...`), tests fallidos y `BUILD SUCCESSFUL/FAILED`.
- `.gitignore`: añade `build-logs/`.
- Sin cambios en código de la app. YAML validado con parser; NO ejecutado en GitHub.

## Archivos modificados en la Fase 4a
- `data/repository/MusicRepository.kt`: nuevo `rescanIfStale()` (solo en READY/EMPTY/ERROR, no si ya escanea, y si el último escaneo terminó hace ≥2 min); registra `lastScanFinishedAt` al terminar.
- `MainActivity.kt`: `onStart` llama a `rescanIfStale()`.
- Efecto esperado: canciones nuevas/borradas aparecen al volver a la app sin pulsar "Escanear". El escaneo es incremental (caché por lastModified+size); sigue recorriendo el árbol SAF completo, por lo que en bibliotecas enormes puede costar batería: vigilar en pruebas de consumo.
- NO hecho (decisión consciente): multi-carpeta. La carpeta única aparece en 12 archivos (preferencias, repositorio, caché, ViewModel, onboarding, ajustes, 4 pantallas, reanudación). Se pospone hasta tener una compilación verificada de las fases 1–4a.

## Archivos modificados en la Fase 3
Nuevos:
- `player/ResumptionProvider.kt`: reconstruye cola/posición desde caché en disco (sin UI ni escaneo).
- `player/MediaItemFactory.kt`: único lugar que convierte `Song` → `MediaItem` (antes estaba privado en `PlayerController`).
- `util/QueuePlan.kt`: lógica pura y genérica de "qué cola y qué canción restaurar".
- `test/.../QueuePlanTest.kt`: 5 casos (cola guardada, IDs desaparecidos, fallback ordenado, todo desaparecido, canción ausente).
Modificados:
- `player/AetherMediaService.kt`: `MediaSession.Callback.onPlaybackResumption` (Media3 API inestable, con `@OptIn(UnstableApi)`), scope propio cancelado en `onDestroy`.
- `AetherApp.kt`: expone `resumptionProvider`.
- `data/repository/MusicRepository.kt`: nuevo `cachedSongs(folderUri)` (lee caché; vacío si no hay permiso SAF).
- `player/PlayerController.kt`: usa `MediaItemFactory`; se eliminó su `toMediaItem` privado.
- `player/PlaybackCoordinator.kt`: `restoreLastPlayback` usa `QueuePlan` (misma lógica, sin duplicar); `persistQueue` espera a que el controlador esté conectado.
- `README.md`, AETHER_*.md.
Bug corregido (P11, media): `persistQueue` podía escribir una cola vacía (borrando `last_queue.txt`) antes de conectar el controlador; ya existía en arranque en frío y habría anulado la reanudación por botón.

## Archivos modificados en la Fase 2
- `app/src/main/res/xml/backup_rules.xml` (reescrito): incluye `datastore/aether_prefs.preferences_pb`.
- `app/src/main/res/xml/data_extraction_rules.xml` (reescrito): idem en cloud-backup y device-transfer.
- Docs actualizados: AETHER_PROGRESS.md, AETHER_TESTS.md.
- Efecto esperado: favoritos, historial y ajustes sobreviven a una restauración. El permiso SAF no se restaura, así que la biblioteca pasa a PERMISSION_LOST (ya manejado por `MusicRepository`/`LibraryGate`) hasta elegir la carpeta otra vez. NO probado en dispositivo.

## Archivos modificados en la Fase 1
Solo documentación nueva: `AETHER_PROGRESS.md`, `AETHER_ARCHITECTURE.md`, `AETHER_TESTS.md`. Ningún archivo fuente modificado.
(Carpeta raíz renombrada a `AetherPlayer/` dentro del ZIP.)

## Problemas detectados (revisión estática, sin reproducir en dispositivo)
| ID | Severidad | Detalle |
|---|---|---|
| P1 | Media | No se pudo compilar ni ejecutar pruebas en el entorno de trabajo (sin SDK ni red). El estado de compilación real es desconocido. |
| P2 | Media | Cobertura de pruebas baja: solo utilidades puras; nada sobre coordinador, controlador, repositorio ni caché. |
| P3 | Baja (CORREGIDO en Fase 2, sin verificar en dispositivo) | `backup_rules.xml`/`data_extraction_rules.xml` solo incluyen `sharedpref`; DataStore (favoritos/historial/ajustes) vive en `files/datastore/`, así que no entra en copias de seguridad. |
| P4 | Baja | Orden duplicado: `MusicRepository.publish` y `MainViewModel.sortedSongs` ordenan la lista completa; trabajo extra en bibliotecas grandes. |
| P5 | Baja (IMPLEMENTADO en Fase 3, sin verificar en dispositivo) | Reanudación desde botón multimedia con la app cerrada. |
| P6 | Baja | Carátulas incrustadas no se leen; sin MediaStore/permiso no hay carátula (README). |
| P7 | Baja | Reordenar la cola arrastrando solo mueve dentro de la zona visible (README). |
| P8 | Cosmética | Destinos Search/History/Queue/Onboarding usan el icono `Info` como marcador (no se muestran en la barra inferior). |
| P9 | Info | Strings sin uso: `default_notification_channel_name`, `queue_title` (`unknown_*` ya se usan desde la Fase 9). |
| P11 | Media (CORREGIDO en Fase 3) | Carrera: `persistQueue` borraba la cola guardada antes de conectar el controlador. |
| P12 | Info | Riesgos de Fase 3 sin comprobar: firma exacta de `onPlaybackResumption` en Media3 1.4.1, comportamiento de Android 12+ con servicios en primer plano iniciados desde botón, y reanudación con caché vacía (no reanuda). |
| P13 | Info | Riesgo 4a: `rescanIfStale` cancela y relanza el escaneo vía `collectLatest`; verificar que no parpadee la barra de progreso ni gaste batería en bibliotecas grandes. |
| P10 | Info | `gradlew` llegó sin bit de ejecución en el ZIP original; el ZIP de esta fase lo conserva. |

## Pruebas ejecutadas y resultados
- Pruebas unitarias: NO ejecutadas. Compilación: NO verificada. Pruebas instrumentadas: no existen.
- Verificaciones estáticas (strings, manifiesto, imports, wrapper): OK. Detalle en AETHER_TESTS.md.

## Hoja de ruta (renumerada tras la Fase 5)
- Fases 1–5: hechas (ver arriba), ninguna con compilación verificada.
- Fase 6: varias carpetas (HECHA, sin compilar). La fase correctiva prevista no fue necesaria: el build de la Fase 5 salió verde.
- Fase 7: pruebas de LibraryQueries (HECHA, sin ejecutar). Pendiente de la antigua Fase 7: verificación en dispositivo de F3/F4a/F6, pruebas de coordinador y caché, y P4 (doble ordenación), según resultados.
- Fase 8 (alta): listas de reproducción (HECHA, sin compilar). Pendiente de esta línea: cola mejorada y reordenar canciones dentro de una lista.
- Fase 9 (alta): idiomas (HECHA en parte: inglés + idioma por app, sin compilar). Pendiente: personalización visual (más temas/colores, tipografía), plurales.
- Fase 10 (alta): marcadores musicales y letras sincronizadas (.lrc).
- Fase 11 (alta): ecualizador/efectos (`android.media.audiofx`).
- Fase 12+ (posterior): Aether Studio, visualizadores, estadísticas, recomendaciones, widgets, integraciones (una fase por función).
Cada fase se entrega como `AetherPlayer_Phase_NN.zip`.

## Próximos pasos exactos
1. Diego: compilar `AetherPlayer_Phase_09.zip` (incluye fases 8 y 9) con el workflow y confirmar (o enviar el Summary si falla).
2. Si compila, probar en el teléfono: (a) cambiar el idioma del sistema a inglés → toda la app debe verse en inglés (incluida "Unknown artist"); (b) Android 13+: Ajustes de la app → Idioma abre el selector del sistema; (c) todo lo de la Fase 8 (listas) y las pruebas manuales pendientes de las fases 3, 4a y 6.
3. Después: personalización visual, reordenar canciones en listas, o marcadores/letras según prioridad del protocolo.
