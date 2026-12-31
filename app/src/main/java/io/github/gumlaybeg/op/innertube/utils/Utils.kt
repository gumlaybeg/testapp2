package io.github.gumlaybeg.op.innertube.utils

import com.metrolist.innertubex.utils.parseCookieString as xParseCookieString
import io.github.gumlaybeg.op.innertube.YouTube
import io.github.gumlaybeg.op.innertube.pages.LibraryPage
import io.github.gumlaybeg.op.innertube.pages.PlaylistPage

suspend fun Result<PlaylistPage>.completed(): Result<PlaylistPage> = runCatching {
    val page = getOrThrow()
    val songs = page.songs.toMutableList()
    var continuation = page.songsContinuation
    while (continuation != null) {
        val continuationPage = YouTube.playlistContinuation(continuation).getOrNull() ?: break
        songs += continuationPage.songs
        continuation = continuationPage.continuation
    }
    PlaylistPage(
        playlist = page.playlist,
        songs = songs,
        songsContinuation = null,
        continuation = page.continuation,
    )
}

suspend fun Result<LibraryPage>.completedLibraryPage(): Result<LibraryPage> = runCatching {
    val page = getOrThrow()
    val items = page.items.toMutableList()
    var continuation = page.continuation
    while (continuation != null) {
        val continuationPage = YouTube.libraryContinuation(continuation).getOrNull() ?: break
        items += continuationPage.items
        continuation = continuationPage.continuation
    }
    LibraryPage(
        items = items,
        continuation = null,
    )
}

fun parseCookieString(cookie: String): Map<String, String> = xParseCookieString(cookie)
