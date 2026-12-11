package com.onyxdpi.app.util

import com.onyxdpi.app.model.WebsiteFilterMode

/**
 * Normalizes user-entered URLs/hostnames and injects ByeDPI -H <hostsFile> group rules
 * cleanly without breaking existing profile arguments.
 */
object DomainHelper {

    data class WebsitePreset(
        val label: String,
        val domains: List<String>,
    )

    val POPULAR_BYPASS_PRESETS: List<WebsitePreset> = listOf(
        WebsitePreset("Discord", listOf("discord.com", "discord.gg", "discordapp.com", "discordapp.net", "discord.media")),
        WebsitePreset("Roblox", listOf("roblox.com", "rbxcdn.com")),
        WebsitePreset("Wattpad", listOf("wattpad.com", "wattpad.net")),
        WebsitePreset("Instagram", listOf("instagram.com", "cdninstagram.com")),
    )

    val POPULAR_EXCLUDE_PRESETS: List<WebsitePreset> = listOf(
        WebsitePreset("e-Devlet", listOf("turkiye.gov.tr")),
        WebsitePreset("Bankalar", listOf("ziraatbank.com.tr", "garantibbva.com.tr", "isbank.com.tr", "yapikredi.com.tr", "akbank.com")),
    )

    private val VALID_HOST_REGEX = Regex("^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)+$")

    /**
     * Converts inputs like "https://www.Discord.com/channels/123" or "roblox.com:443"
     * into a clean lowercase domain ("discord.com", "roblox.com"), or null if invalid.
     */
    fun normalizeDomain(raw: String): String? {
        var s = raw.trim().lowercase()
        if (s.isEmpty()) return null
        // Strip scheme
        val schemeIdx = s.indexOf("://")
        if (schemeIdx >= 0) {
            s = s.substring(schemeIdx + 3)
        }
        // Strip path, query, fragment
        val cutIdx = s.indexOfFirst { it == '/' || it == '?' || it == '#' || it == ' ' }
        if (cutIdx >= 0) {
            s = s.substring(0, cutIdx)
        }
        // Strip userinfo if any
        val atIdx = s.lastIndexOf('@')
        if (atIdx >= 0) {
            s = s.substring(atIdx + 1)
        }
        // Strip port
        val colonIdx = s.indexOf(':')
        if (colonIdx >= 0) {
            s = s.substring(0, colonIdx)
        }
        // Strip leading www. or dots
        s = s.trimStart('.').trimEnd('.')
        if (s.startsWith("www.") && s.count { it == '.' } >= 2) {
            s = s.removePrefix("www.")
        }
        return if (VALID_HOST_REGEX.matches(s)) s else null
    }

    /**
     * Applies [WebsiteFilterMode] to a ByeDPI argument string using the native `-H <hostsFilePath>`
     * group matcher:
     * - ALL_SITES or empty hosts: returns [baseArgs] unchanged.
     * - EXCLUDE_LISTED: prepends `-H <hostsFilePath> -An` so listed domains match Group 0
     *   (untouched direct pass-through) while all other sites continue to the DPI profile groups.
     * - ONLY_LISTED: scopes every desync group in [baseArgs] with `-H <hostsFilePath>` and ensures
     *   a trailing `-An` direct pass-through group so unlisted sites connect 100% untouched.
     */
    fun applyWebsiteFilterToArgs(
        baseArgs: String,
        mode: WebsiteFilterMode,
        hostsFilePath: String?,
        domains: Set<String>,
    ): String {
        if (mode == WebsiteFilterMode.ALL_SITES || hostsFilePath.isNullOrBlank() || domains.isEmpty()) {
            return baseArgs
        }

        val tokens = CommandLineSplitter.split(baseArgs)
        if (tokens.isEmpty()) return baseArgs

        val quotedPath = if (hostsFilePath.contains(' ')) "\"$hostsFilePath\"" else hostsFilePath

        return when (mode) {
            WebsiteFilterMode.ALL_SITES -> baseArgs

            WebsiteFilterMode.EXCLUDE_LISTED -> {
                // Separate global options (-L*, -T*, -c*, etc.) before Group 0, then put
                // Group 0 = `-H <path>` (direct pass-through), Group 1+ = `-An <desync groups>`
                val globalTokens = mutableListOf<String>()
                val groupTokens = mutableListOf<String>()
                var inGroups = false
                for (tok in tokens) {
                    if (!inGroups && isGlobalOnlyOption(tok)) {
                        globalTokens.add(tok)
                    } else {
                        inGroups = true
                        groupTokens.add(tok)
                    }
                }
                buildList {
                    addAll(globalTokens)
                    add("-H")
                    add(quotedPath)
                    add("-An")
                    addAll(groupTokens)
                }.joinToString(" ")
            }

            WebsiteFilterMode.ONLY_LISTED -> {
                // Inject `-H <path>` into each desync group so ONLY listed domains are desynced,
                // and terminate with an unrestricted `-An` pass-through group for every other site.
                val globalTokens = mutableListOf<String>()
                val rest = mutableListOf<String>()
                var inGroups = false
                for (tok in tokens) {
                    if (!inGroups && isGlobalOnlyOption(tok)) {
                        globalTokens.add(tok)
                    } else {
                        inGroups = true
                        rest.add(tok)
                    }
                }

                // Split rest into groups separated by `-A...` tokens
                val out = mutableListOf<String>()
                out.addAll(globalTokens)

                var idx = 0
                var injectedCurrentGroup = false
                var trailingPlainAn = false
                while (idx < rest.size) {
                    val tok = rest[idx]
                    val isGroupBoundary = tok.startsWith("-A") && tok.length >= 3
                    if (isGroupBoundary) {
                        val isFinalEmptyAn = tok == "-An" && idx == rest.lastIndex
                        out.add(tok)
                        if (isFinalEmptyAn) {
                            trailingPlainAn = true
                        } else {
                            out.add("-H")
                            out.add(quotedPath)
                        }
                        injectedCurrentGroup = true
                    } else {
                        if (!injectedCurrentGroup) {
                            out.add("-H")
                            out.add(quotedPath)
                            injectedCurrentGroup = true
                        }
                        out.add(tok)
                    }
                    idx++
                }

                if (!trailingPlainAn) {
                    out.add("-An")
                }
                out.joinToString(" ")
            }
        }
    }

    private fun isGlobalOnlyOption(token: String): Boolean {
        return token.startsWith("-L") || token.startsWith("-T") || token == "-F"
    }
}
