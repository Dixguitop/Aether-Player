# AETHER_TESTS.md

Regla: aquí solo se marca como "ejecutada" una prueba que realmente se ejecutó. Entorno de la Fase 1: sin Android SDK,
sin acceso a red y sin `kotlinc`/Gradle con dependencias, por lo que **no se pudo compilar ni ejecutar ninguna prueba**.

## Pruebas existentes (código, `app/src/test/java/com/aetherplayer/music/`)
| Archivo | Cubre | Estado en Fase 1 |
|---|---|---|
| StableIdTest.kt | `StableId.forDocument` | NO EJECUTADA |
| FormatTest.kt | `TimeFormat` | NO EJECUTADA |
| HistoryCodecTest.kt | `HistoryCodec` encode/decode/record | NO EJECUTADA |
| QueueDragTest.kt | `QueueDrag` | NO EJECUTADA |
| MediaKeysTest.kt | `MediaKeys` | NO EJECUTADA |

Comando para ejecutarlas: `./gradlew testDebugUnitTest` (también las ejecuta el workflow `.github/workflows/android.yml`).

## Verificaciones estáticas realizadas en la Fase 1 (script sobre los fuentes)
| Verificación | Resultado |
|---|---|
| Todas las `R.string.*` usadas en Kotlin existen en `strings.xml` (141 referencias) | OK, 0 faltantes |
| Clases del manifiesto (`AetherApp`, `MainActivity`, `AetherMediaService`) existen | OK |
| Recursos del manifiesto (backup_rules, data_extraction_rules, mipmaps) existen | OK |
| Imports de símbolos del proyecto resuelven a declaraciones | OK (las 10 alertas del script eran funciones de extensión y `BuildConfig`, confirmadas a mano) |
| `gradle-wrapper.jar` íntegro (`unzip -t`) | OK |
| `gradlew` ejecutable dentro del ZIP | Se fija el bit de ejecución al empaquetar |

Esto NO sustituye a una compilación: no detecta errores de tipos, de sintaxis ni de dependencias.

## Cobertura pendiente (candidata a fases siguientes)
- Sin pruebas para `PlaybackCoordinator`, `PlayerController`, `MusicRepository`, `LibraryCache`, `DocumentTreeScanner`, `LibraryQueries`, `SleepTimer`.
- Sin pruebas instrumentadas (no hay `androidTest`).
- Verificación manual en dispositivo pendiente: reproducción en segundo plano, restauración de cola, pérdida de permiso SAF.

## Fase 2
- Los 2 XML de backup son XML bien formados (verificado con parser). No se pueden validar contra aapt2/Lint aquí. Restauración real: NO probada.
- Pruebas unitarias y compilación: siguen NO EJECUTADAS (mismo motivo que la Fase 1).

## Fase 3
- Nueva: `QueuePlanTest.kt` (5 casos, lógica pura). NO EJECUTADA.
- Reanudación por botón multimedia: probar en dispositivo → cerrar la app (deslizar), pausar, pulsar botón de auriculares/Bluetooth; esperado: arranca la última canción en su posición. NO PROBADA.
- Pasos de comprobación pendientes: `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`, `adb logcat -s AetherMediaService PlayerController`.
- Revisión estática de la fase: sin referencias colgantes a `toMediaItem`; el flujo de `restoreLastPlayback` conserva la semántica original.

## Fase 4a
- Sin pruebas unitarias nuevas (depende de `SystemClock`/ContentResolver). Comprobación manual pendiente: añadir un MP3 a la carpeta con la app en segundo plano ≥2 min, volver a la app; esperado: aparece sin pulsar Escanear. NO PROBADA.
- Compilación y pruebas existentes: siguen NO EJECUTADAS.

## Fase 5
- Workflow reescrito; YAML válido (parser). NO ejecutado en GitHub.
- Cómo leer el resultado: Actions → último run → Summary (errores de Kotlin y estado final) y artefactos `build-logs`, `aether-debug-apk`, `unit-test-reports`.

## Fase 6
- Reportado por Diego: la Fase 5 (fases 1–4a) compila en GitHub sin errores. Detalle de pruebas unitarias no confirmado.
- Nueva: `FolderListTest.kt` (5 casos, lógica pura). NO EJECUTADA aquí; la ejecutará el workflow.
- Verificaciones estáticas: llaves/paréntesis balanceados en los 9 archivos tocados, `strings.xml` válido, sin referencias a `musicFolderUri`, `LibraryState.folderUri`, `setMusicFolderUri` ni `releaseAccessExcept(null)`. Todos los usos de `CachedTrack(` pasan `treeUri`.
- Pruebas manuales pendientes: ver "Próximos pasos exactos" en AETHER_PROGRESS.md (migración, añadir/quitar carpeta, F3, F4a).

## Fase 7
- Nueva: `LibraryQueriesTest.kt` (9 casos) con mockk para `Uri`. NO EJECUTADA aquí; la ejecuta `./gradlew testDebugUnitTest` (workflow).
- Total de archivos de prueba: 8 (StableId, Format, HistoryCodec, QueueDrag, MediaKeys, QueuePlan, FolderList, LibraryQueries).
- Revisión estática: nombres de funciones/enums usados existen (`SortOrder.*`, `LibraryQueries.sort/albums/artists/search`, `Song.display*`); expectativas calculadas a mano contra el código actual.

## Fase 8
- Reportado por Diego: compilación de GitHub sin errores tras la Fase 7. Detalle de pruebas no confirmado.
- Nueva: `PlaylistCodecTest.kt` (6 casos: ida y vuelta, caracteres especiales, separadores crudos, cabecera errónea, líneas mal formadas, duplicados). Resultados esperados calculados a mano; NO EJECUTADA aquí.
- Verificaciones estáticas: llaves/paréntesis balanceados en los 12 archivos tocados/nuevos; XML válidos; todas las modificaciones de NavGraph/SongItem/SongList/ViewModel/App/Home confirmadas con grep.
- Pruebas manuales pendientes: ver "Próximos pasos exactos" en AETHER_PROGRESS.md.
- Sin pruebas automáticas para `PlaylistRepository` (usa `Context`/archivos); candidata a una fase con Robolectric o a extraer lógica pura.

## Fase 9
- Nueva: `UnknownLabelsTest.kt` (3 casos). `LibraryQueriesTest` sigue esperando los textos en español (valores por defecto). NO EJECUTADAS aquí.
- Verificación estática con script: 179 claves en español y 179 en inglés, mismas claves y mismos marcadores de formato; XML válidos; llaves/paréntesis balanceados en los 4 archivos Kotlin tocados; sin referencias a las constantes antiguas.
- Pruebas manuales pendientes: ver "Próximos pasos exactos" en AETHER_PROGRESS.md.

## Fase 10
- Plurales añadidos (4) y call sites actualizados a pluralStringResource. NO EJECUTADAS.
- moveSong en PlaylistRepository + moveInPlaylist en ViewModel. Sin prueba unitaria nueva (la lógica es trivial move de lista + escritura atómica ya cubierta por el patrón existente).
- Verificación estática: XML válido, imports de pluralStringResource presentes.

## Fase 11
- UI de reordenación (menú Mover arriba/abajo) en PlaylistDetailScreen.
- Extensión opcional de SongItem / songItems (no afecta otras pantallas).
- Resolución de índice real vía songId para soportar canciones faltantes.
- NO EJECUTADAS pruebas unitarias ni instrumentadas. Verificación estática de firmas y call sites OK.

## Fase 12
- Refresco visual: Color.kt, Theme.kt, Type.kt.
- Solo capa de tema; sin cambios de lógica ni layout.
- NO EJECUTADAS pruebas. Verificación estática de sintaxis y roles Material3 OK.

## Fase 13
- Animaciones de transición en NavHost + AnimatedVisibility del MiniPlayer.
- Solo AetherNavGraph.kt modificado.
- NO EJECUTADAS pruebas. Verificación estática de imports y parámetros de transición OK.

## Fase 14
- Rediseño visual MiniPlayer (progreso + botón circular) y SongItem (estado playing).
- MiniPlayerHost pasa positionState.
- NO EJECUTADAS pruebas. Verificación estática de firmas OK.
