package org.basnalcorp.shared.systems.configurations

fun parsePropertiesFile(content: String): Map<String, String> {
    val result = linkedMapOf<String, String>()
    for (rawLine in content.lineSequence()) {
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith("#") || line.startsWith("!")) continue
        val sep = line.indexOf('=')
        if (sep <= 0) continue
        val key = line.substring(0, sep).trim()
        val value = line.substring(sep + 1).trim()
        if (key.isNotEmpty()) result[key] = value
    }
    return result
}

internal fun serializeUserProperties(entries: Map<String, String>): String = buildString {
    append("# InkWise user configuration\n")
    entries.entries.sortedBy { it.key }.forEach { (key, value) ->
        append(key).append('=').append(value).append('\n')
    }
}

internal fun decodePropertyValue(raw: String): Any {
    val trimmed = raw.trim()
    if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
        return MapConfigValue(parseSimpleJsonObject(trimmed))
    }
    trimmed.toIntOrNull()?.let { return it }
    trimmed.toFloatOrNull()?.let { return it }
    trimmed.toBooleanStrictOrNull()?.let { return it }
    return raw
}

internal fun encodePropertyValue(value: Any): String = when (value) {
    is String -> value
    is Int, is Float, is Boolean, is Long, is Double -> value.toString()
    is IConfigValue -> encodeConfigValue(value)
    else -> value.toString()
}

private fun encodeConfigValue(value: IConfigValue): String = when (value) {
    is MapConfigValue -> encodeSimpleJsonObject(value.entries)
    else -> error("Unsupported IConfigValue: ${value::class.simpleName}")
}

internal fun encodeSimpleJsonObject(entries: Map<String, Any>): String {
    if (entries.isEmpty()) return "{}"
    return entries.entries.joinToString(prefix = "{", postfix = "}", separator = ",") { (k, v) ->
        val encoded = when (v) {
            is String -> "\"${v.replace("\\", "\\\\").replace("\"", "\\\"")}\""
            is Number, is Boolean -> v.toString()
            is IConfigValue -> encodeConfigValue(v)
            else -> "\"$v\""
        }
        "\"$k\":$encoded"
    }
}

internal fun parseSimpleJsonObject(json: String): Map<String, Any> {
    val trimmed = json.trim()
    if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return emptyMap()
    val inner = trimmed.substring(1, trimmed.length - 1).trim()
    if (inner.isEmpty()) return emptyMap()
    val result = linkedMapOf<String, Any>()
    var i = 0
    while (i < inner.length) {
        while (i < inner.length && inner[i].isWhitespace()) i++
        if (i >= inner.length) break
        if (inner[i] != '"') break
        val keyEnd = inner.indexOf('"', i + 1)
        if (keyEnd < 0) break
        val key = inner.substring(i + 1, keyEnd)
        i = keyEnd + 1
        while (i < inner.length && (inner[i].isWhitespace() || inner[i] == ':')) i++
        if (i >= inner.length) break
        when (inner[i]) {
            '"' -> {
                val valStart = i + 1
                val valEnd = inner.indexOf('"', valStart)
                if (valEnd < 0) break
                result[key] = inner.substring(valStart, valEnd)
                i = valEnd + 1
            }
            else -> {
                val valStart = i
                while (i < inner.length && inner[i] != ',' && inner[i] != '}') i++
                val token = inner.substring(valStart, i).trim()
                result[key] = token.toIntOrNull()
                    ?: token.toFloatOrNull()
                    ?: token.toBooleanStrictOrNull()
                    ?: token
            }
        }
        while (i < inner.length && (inner[i].isWhitespace() || inner[i] == ',')) i++
    }
    return result
}