package com.aetherplayer.music.data.model

/**
 * Textos de "desconocido" que se muestran cuando faltan metadatos. Se rellenan desde los recursos
 * (según el idioma) al iniciar la app y al cambiar la configuración; por defecto, español.
 */
object UnknownLabels {

    @Volatile
    var artist: String = "Artista desconocido"
        private set

    @Volatile
    var album: String = "Álbum desconocido"
        private set

    /** Devuelve true si algún texto cambió. */
    fun update(artist: String, album: String): Boolean {
        val changed = artist != this.artist || album != this.album
        this.artist = artist
        this.album = album
        return changed
    }
}
