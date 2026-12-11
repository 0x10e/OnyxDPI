package com.onyxdpi.app.model

enum class AppFilterMode(
    val id: String,
    val title: String,
    val description: String,
) {
    ALL_APPS(
        id = "all",
        title = "Tüm Uygulamalar",
        description = "Cihazdaki tüm uygulamalar DPI aşımından geçer"
    ),
    ONLY_SELECTED(
        id = "only_selected",
        title = "Sadece Seçililer",
        description = "Yalnızca seçtiğin uygulamalar (örn. Discord) tünelden geçer"
    ),
    EXCLUDE_SELECTED(
        id = "exclude_selected",
        title = "Seçilileri Hariç Tut",
        description = "Banka veya oyun uygulamaları hariç tüm uygulamalar geçer"
    );

    companion object {
        fun fromId(id: String?): AppFilterMode =
            entries.firstOrNull { it.id == id } ?: ALL_APPS
    }
}
