package com.onyxdpi.app.model

enum class WebsiteFilterMode(
    val id: String,
    val title: String,
    val description: String,
) {
    ALL_SITES(
        id = "all",
        title = "Tüm Siteler",
        description = "Tüm web siteleri temiz DPI profilinden otomatik geçer"
    ),
    ONLY_LISTED(
        id = "only",
        title = "Sadece Ekli",
        description = "Yalnızca eklediğin siteler DPI aşımından geçer; diğerleri doğrudan bağlanır"
    ),
    EXCLUDE_LISTED(
        id = "exclude",
        title = "Hariç Tut",
        description = "Eklediğin siteler DPI aşımından hariç tutulur (doğrudan bağlanır)"
    );

    companion object {
        fun fromId(id: String?): WebsiteFilterMode =
            entries.firstOrNull { it.id == id } ?: ALL_SITES
    }
}
