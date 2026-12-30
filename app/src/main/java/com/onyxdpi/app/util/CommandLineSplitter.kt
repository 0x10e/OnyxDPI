package com.onyxdpi.app.util

/**
 * Splits a ByeDPI command-line argument string into argv tokens, supporting single
 * and double quotes and backslash escapes.
 */
object CommandLineSplitter {

    fun split(commandLine: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var inSingleQuote = false
        var inDoubleQuote = false
        var escaping = false
        var tokenStarted = false

        for (ch in commandLine) {
            when {
                escaping -> {
                    current.append(ch)
                    escaping = false
                    tokenStarted = true
                }
                ch == '\\' && !inSingleQuote -> {
                    escaping = true
                    tokenStarted = true
                }
                ch == '\'' && !inDoubleQuote -> {
                    inSingleQuote = !inSingleQuote
                    tokenStarted = true
                }
                ch == '"' && !inSingleQuote -> {
                    inDoubleQuote = !inDoubleQuote
                    tokenStarted = true
                }
                ch.isWhitespace() && !inSingleQuote && !inDoubleQuote -> {
                    if (tokenStarted) {
                        tokens.add(current.toString())
                        current.setLength(0)
                        tokenStarted = false
                    }
                }
                else -> {
                    current.append(ch)
                    tokenStarted = true
                }
            }
        }

        if (escaping) {
            current.append('\\')
        }
        if (tokenStarted) {
            tokens.add(current.toString())
        }

        return tokens
    }

    /** getopt_long also accepts unambiguous prefixes such as --po for --port. */
    private fun isReservedLongOption(name: String): Boolean =
        name == "--ip" || (name.length >= 4 && ("--port".startsWith(name) || "--pidfile".startsWith(name)))

    /**
     * Builds the final native argv array for ByeDPI bound to loopback [host]:[port],
     * stripping any conflicting listen/daemon flags supplied by custom user args.
     */
    fun buildByeDpiArgv(
        rawArgs: String,
        listenHost: String = "127.0.0.1",
        listenPort: Int = 1080,
    ): Array<String> {
        val parsed = split(rawArgs)
        val filtered = mutableListOf<String>()
        var idx = 0
        while (idx < parsed.size) {
            val token = parsed[idx]
            when {
                token == "-i" || token == "--ip" ||
                    token == "-p" || token == "--port" ||
                    token == "-w" || token == "--pidfile" -> {
                    idx += 2 // skip flag + value
                }
                token.startsWith("-i") && token.length > 2 -> idx += 1
                token.startsWith("-p") && token.length > 2 -> idx += 1
                token.startsWith("-w") && token.length > 2 -> idx += 1
                isReservedLongOption(token.substringBefore('=')) -> {
                    idx += if ('=' in token) 1 else 2
                }
                token == "-D" || token == "--daemon" ||
                    token == "-E" || token == "--transparent" ||
                    token == "-h" || token == "--help" ||
                    token == "-v" || token == "--version" -> {
                    idx += 1
                }
                else -> {
                    filtered.add(token)
                    idx += 1
                }
            }
        }

        val result = ArrayList<String>(filtered.size + 4)
        result.add("-i")
        result.add(listenHost)
        result.add("-p")
        result.add(listenPort.toString())
        result.addAll(filtered)
        return result.toTypedArray()
    }
}
