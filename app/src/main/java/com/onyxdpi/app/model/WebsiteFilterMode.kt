package com.onyxdpi.app.model

enum class WebsiteFilterMode(
    val id: String,
) {
    ALL_SITES(
        id = "all"
    ),
    ONLY_LISTED(
        id = "only"
    ),
    EXCLUDE_LISTED(
        id = "exclude"
    );

    companion object {
        fun fromId(id: String?): WebsiteFilterMode =
            entries.firstOrNull { it.id == id } ?: ALL_SITES
    }
}
