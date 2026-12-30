package com.onyxdpi.app.model

enum class AppFilterMode(
    val id: String,
) {
    ALL_APPS(
        id = "all"
    ),
    ONLY_SELECTED(
        id = "only_selected"
    ),
    EXCLUDE_SELECTED(
        id = "exclude_selected"
    );

    companion object {
        fun fromId(id: String?): AppFilterMode =
            entries.firstOrNull { it.id == id } ?: ALL_APPS
    }
}
