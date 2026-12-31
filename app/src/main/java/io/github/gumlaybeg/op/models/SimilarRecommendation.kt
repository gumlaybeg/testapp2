package io.github.gumlaybeg.op.models

import io.github.gumlaybeg.op.innertube.models.YTItem
import io.github.gumlaybeg.op.db.entities.LocalItem

data class SimilarRecommendation(
    val title: LocalItem,
    val items: List<YTItem>,
)
