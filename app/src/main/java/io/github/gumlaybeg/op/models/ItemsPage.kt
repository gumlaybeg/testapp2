package io.github.gumlaybeg.op.models

import io.github.gumlaybeg.op.innertube.models.YTItem

data class ItemsPage(
    val items: List<YTItem>,
    val continuation: String?,
)
