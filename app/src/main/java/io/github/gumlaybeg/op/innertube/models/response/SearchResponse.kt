/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package io.github.gumlaybeg.op.innertube.models.response

import io.github.gumlaybeg.op.innertube.models.Continuation
import io.github.gumlaybeg.op.innertube.models.MusicResponsiveListItemRenderer
import io.github.gumlaybeg.op.innertube.models.Tabs
import kotlinx.serialization.Serializable

@Serializable
data class SearchResponse(
    val contents: Contents?,
    val continuationContents: ContinuationContents?,
) {
    @Serializable
    data class Contents(
        val tabbedSearchResultsRenderer: Tabs?,
        val twoColumnSearchResultsRenderer: TwoColumnSearchResultsRenderer?,
        val sectionListRenderer: io.github.gumlaybeg.op.innertube.models.SectionListRenderer?
    )

    @Serializable
    data class TwoColumnSearchResultsRenderer(
        val primaryContents: PrimaryContents?
    ) {
        @Serializable
        data class PrimaryContents(
            val sectionListRenderer: io.github.gumlaybeg.op.innertube.models.SectionListRenderer?
        )
    }

    @Serializable
    data class ContinuationContents(
        val musicShelfContinuation: MusicShelfContinuation?,
        val sectionListContinuation: SectionListContinuation?
    ) {
        @Serializable
        data class MusicShelfContinuation(
            val contents: List<Content>,
            val continuations: List<Continuation>?,
        ) {
            @Serializable
            data class Content(
                val musicResponsiveListItemRenderer: MusicResponsiveListItemRenderer,
            )
        }

        @Serializable
        data class SectionListContinuation(
            val contents: List<io.github.gumlaybeg.op.innertube.models.SectionListRenderer.Content> = emptyList(),
            val continuations: List<Continuation>?,
        )
    }
}
