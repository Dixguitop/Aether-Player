# AetherPlayer

Reproductor de música local para Android (Jetpack Compose, Media3, DataStore). minSdk 26, targetSdk 35.

## Funciones

- Biblioteca limitada a las carpetas elegidas (varias, añadir/quitar en Ajustes) mediante Storage Access Framework, con permiso persistente, subcarpetas, detección de audio, eliminación de duplicados y recuperación cuando se pierde el permiso.
- Metadatos desde MediaStore (si se concede el permiso de audio) o desde los propios archivos; caché en disco para no releer archivos sin cambios.
- Identificadores estables derivados del documentId SAF (SHA-256), usados en favoritos, historial, cola y última reproducción.
- Favoritos con pantalla propia, botón en listas y en el reproductor completo.
- Historial con fecha, sin duplicados, reproducible y limpiable.
- Cola editable y sincronizada con Media3: reproducir a continuación, añadir, quitar, reordenar arrastrando, saltar a una canción y limpiar.
- La biblioteca se actualiza sola al volver a la app si pasaron más de 2 minutos desde el último escaneo.
- Listas de reproducción persistentes: crear, renombrar, eliminar, añadir y quitar canciones desde el menú de cualquier canción, reproducir en orden o aleatorio.
- Interfaz en español e inglés (sigue el idioma del sistema; en Android 13+ también por app desde Ajustes → Idioma).
- Temporizador de apagado en el reproductor y en Ajustes, que sigue activo en segundo plano.
- Restauración de la última canción, cola y posición (según la preferencia) al abrir la aplicación.
- Reproducción en segundo plano con MediaSession y notificación; reanudación de la última cola desde el botón multimedia con la app cerrada (`onPlaybackResumption`).

## Compilar

Requiere JDK 17 y Android SDK 35.

    ./gradlew testDebugUnitTest
    ./gradlew assembleDebug

El APK queda en `app/build/outputs/apk/debug/`. El workflow `.github/workflows/android.yml` ejecuta las pruebas, genera el APK debug y lo publica como artefacto.

## Limitaciones conocidas

- Las carátulas solo se muestran para canciones indexadas por MediaStore y con el permiso de audio concedido; no se leen carátulas incrustadas.
- La reordenación de la cola mediante arrastre solo mueve dentro de la zona visible.
- Los favoritos e historial de versiones anteriores no se migran, porque usaban identificadores basados en hashCode().
- La reanudación desde el botón multimedia con la app cerrada usa la caché de biblioteca en disco; si no hay caché, carpeta o permiso, no reanuda. Sin verificar en dispositivo.
