# AETHER_PROGRESS.md

## Fase actual
Fase 6 — Varias carpetas de música con migración de la carpeta única. **Estado: implementada; compilación y pruebas de esta fase NO verificadas.**
Verificado por Diego (reportado, en GitHub Actions): el ZIP de la Fase 5 (que incluye las fases 1–4a) compila sin errores. No se detalló el resultado de las pruebas unitarias ni hay pruebas en dispositivo de las fases 3 y 4a.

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
| P9 | Info | 4 strings sin uso: `unknown_album`, `unknown_artist`, `default_notification_channel_name`, `queue_title`. |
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
- Fase 7 (crítica): verificación en dispositivo de F3/F4a/F6, ampliar pruebas (coordinador, caché) y P4 (doble ordenación), según resultados.
- Fase 8 (alta): listas de reproducción persistentes y cola mejorada.
- Fase 9 (alta): temas, idiomas y personalización visual.
- Fase 10 (alta): marcadores musicales y letras sincronizadas (.lrc).
- Fase 11 (alta): ecualizador/efectos (`android.media.audiofx`).
- Fase 12+ (posterior): Aether Studio, visualizadores, estadísticas, recomendaciones, widgets, integraciones (una fase por función).
Cada fase se entrega como `AetherPlayer_Phase_NN.zip`.

## Próximos pasos exactos
1. Diego: compilar `AetherPlayer_Phase_06.zip` con el workflow y confirmar (o enviar el Summary si falla).
2. Si compila: instalar el APK y probar en el teléfono, en este orden: (a) actualizar sobre una instalación previa con carpeta única → la biblioteca debe aparecer sin pedir carpeta; (b) Ajustes → Añadir carpeta → quitar una; (c) cerrar la app, pausar y pulsar botón de auriculares (F3); (d) añadir un MP3 y volver a la app tras 2 min (F4a).
3. Con esos resultados: Fase 7 (correcciones y pruebas) o Fase 8 (listas de reproducción).
