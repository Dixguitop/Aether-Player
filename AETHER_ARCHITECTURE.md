# AETHER_ARCHITECTURE.md

Estado: línea base tras la Fase 1 (auditoría estática, sin cambios en código fuente).
Paquete raíz: `com.aetherplayer.music`. minSdk 26, targetSdk/compileSdk 35.

## Stack
Kotlin 2.0.21, AGP 8.7.2, Gradle 8.9, JDK 17. Jetpack Compose (BOM 2024.10.01) + Material3, Navigation Compose 2.8.4,
Media3 1.4.1 (exoplayer + session + common), DataStore Preferences 1.1.1, Coroutines 1.9.0, Coil 2.7.0,
Accompanist Permissions 0.36.0, Core SplashScreen 1.0.1. Pruebas: JUnit 4.13.2.
No hay Room, Hilt ni otros frameworks de DI: el cableado es manual en `AetherApp`.

## Capas

    AetherApp (Application)  ← único "composition root"; crea y expone los singletons
     ├─ UserPreferencesRepository   DataStore "aether_prefs": ajustes, favoritos, historial, última reproducción
     ├─ MusicRepository             biblioteca (SAF) → StateFlow<LibraryState>
     │    ├─ DocumentTreeScanner    recorre el árbol SAF (BFS, protege contra ciclos/duplicados)
     │    ├─ MediaStoreIndex        metadatos/carátulas vía MediaStore si hay permiso de audio
     │    ├─ EmbeddedMetadataReader fallback con MediaMetadataRetriever
     │    └─ LibraryCache           library_cache.json en filesDir (clave: lastModified+size)
     ├─ PlaylistRepository          playlists.txt (PlaylistCodec) → StateFlow<PlaylistState>; escritura atómica antes de publicar
     ├─ QueueStore                  last_queue.txt (IDs estables, uno por línea)
     ├─ PlayerController            MediaController (Media3) → StateFlow<PlaybackState/PositionState>
     ├─ SleepTimer                  temporizador sobre appScope (sobrevive a la Activity)
     └─ PlaybackCoordinator         historial, guardado periódico de posición, persistencia/poda/restauración de cola

    AetherMediaService (MediaSessionService, foreground mediaPlayback)  ← dueño del ExoPlayer y la MediaSession
    MainActivity → MainViewModel (único ViewModel, vía MainViewModelFactory) → AetherNavGraph → pantallas Compose

## Flujos clave
- **Identidad de canción**: `StableId.forDocument(documentId)` = SHA-256 de `saf:<documentId>` (24 hex). Se usa como `mediaId`
  en Media3 y como clave en favoritos, historial, cola y última reproducción.
- **Biblioteca**: `MusicRepository.start()` combina la lista de carpetas SAF (DataStore `music_folder_uris`; migra la clave antigua `music_folder_uri`) con las peticiones de rescan; cada cambio
  cancela el escaneo anterior (`collectLatest`). Publica primero la caché, luego un estado provisional y finalmente el resultado.
  Cada pista cacheada recuerda su carpeta (`treeUri`); duplicados entre carpetas se resuelven por `documentId`. Carpetas sin permiso o con error se listan en `unavailableFolders` sin tumbar el resto. Estados: UNINITIALIZED, NO_FOLDER, READY, EMPTY, PERMISSION_LOST, ERROR.
- **Idiomas**: `values/` (español, por defecto) y `values-en/`; `locales_config.xml` habilita el idioma por app en Android 13+. `UnknownLabels` (cargado en `AetherApp`) aporta los textos de artista/álbum desconocido al modelo sin que `Song` dependa de `Context`.
- **Listas de reproducción**: guardan IDs estables; `MainViewModel.playlistViews` las combina con la biblioteca (canciones no disponibles se omiten sin borrarse). El menú "Añadir a lista" de cualquier canción llega por `LocalAddToPlaylist`, proporcionado por `AetherNavGraph`, que aloja el diálogo.
- **Reescaneo automático**: `MainActivity.onStart` → `MusicRepository.rescanIfStale()` (≥2 min desde el último escaneo, sin escaneo en curso, estado READY/EMPTY/ERROR) → `requestRescan()`.
- **Reproducción**: la UI nunca toca el ExoPlayer; habla con `PlayerController` (MediaController). Si el controlador aún no
  está conectado, `playSongs` deja una acción pendiente que se ejecuta al conectar. El ticker de posición (500 ms) solo corre
  con la app visible y reproduciendo.
- **Reanudación (botón multimedia, app cerrada)**: `AetherMediaService` implementa `onPlaybackResumption` → `ResumptionProvider.load()` (DataStore + `last_queue.txt` + `LibraryCache`) → `QueuePlan` → `MediaItemFactory`. La UI no participa; `PlaybackCoordinator` omite su restauración si la cola ya existe.
- **Segundo plano**: el ExoPlayer vive en `AetherMediaService`; `onTaskRemoved` detiene el servicio si está en pausa/vacío.
- **Errores de reproducción**: salta a la siguiente pista mientras `consecutiveErrors < mediaItemCount`; después emite `playbackErrors`.
- **Persistencia**: preferencias en DataStore; caché de biblioteca y cola en `filesDir`. Guardado de posición cada 15 s y al pausar/detener la app.
- **Navegación**: NavHost con 6 destinos en barra inferior (Home, Songs, Albums, Artists, Favorites, Settings) y pantallas
  secundarias (Search, History, Queue, FullPlayer, Onboarding). MiniPlayer visible si hay canción actual.

## Reglas de arquitectura (derivadas del protocolo)
1. Una sola fuente de verdad por dato (ver arriba); no duplicar repositorios ni servicios.
2. Las funciones experimentales no pueden tocar `PlayerController`/`AetherMediaService` sin pasar por una fase propia.
3. Cambios en `Song`, `QueueEntry`, `PlaybackState`, `LibraryState` o claves de DataStore requieren revisar a todos sus consumidores y, si procede, migración.
4. Trabajo pesado (escaneo, ordenación, serialización) fuera del hilo principal (hoy: `Dispatchers.IO`/`Default`).

## Deuda técnica / riesgos conocidos (detalle en AETHER_PROGRESS.md)
- `MainViewModel` concentra todo el estado de la app; aceptable ahora, vigilar su crecimiento.
- Orden duplicado: `MusicRepository.publish` ordena por título y `MainViewModel.sortedSongs` vuelve a ordenar.
- Reglas de backup solo incluyen `sharedpref`, no el directorio de DataStore.
