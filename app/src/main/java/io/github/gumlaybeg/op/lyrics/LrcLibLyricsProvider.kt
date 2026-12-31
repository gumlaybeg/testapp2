package io.github.gumlaybeg.op.lyrics

import android.content.Context
import com.arturo254.lrclib.LrcLib
import io.github.gumlaybeg.op.constants.EnableLrcLibKey
import io.github.gumlaybeg.op.utils.dataStore
import io.github.gumlaybeg.op.utils.get

object LrcLibLyricsProvider : LyricsProvider {
    override val name = "LrcLib"

    override fun isEnabled(context: Context): Boolean = context.dataStore[EnableLrcLibKey] ?: true

    override suspend fun getLyrics(
        id: String,
        title: String,
        artist: String,
        duration: Int,
    ): Result<String> = LrcLib.getLyrics(title, artist, duration)

    override suspend fun getAllLyrics(
        id: String,
        title: String,
        artist: String,
        duration: Int,
        callback: (String) -> Unit,
    ) {
        LrcLib.getAllLyrics(title, artist, duration, null, callback)
    }
}
