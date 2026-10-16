package com.app.mindfulwork.parental

data class ParentalRules(
    val bedtimeOn: Boolean = false,
    val bedtimeStartMin: Int = 21 * 60,
    val bedtimeEndMin: Int = 7 * 60,
    val windowOn: Boolean = false,
    val windowStartMin: Int = 16 * 60,
    val windowEndMin: Int = 18 * 60,
    val extraAllowed: List<String> = emptyList(),
    val blocked: List<String> = emptyList(),
    val limits: Map<String, Int> = emptyMap()
) {
    fun toJson(): String = buildString {
        appendLine("v1")
        appendLine("bedtimeOn=${if (bedtimeOn) 1 else 0}")
        appendLine("bedtimeStartMin=$bedtimeStartMin")
        appendLine("bedtimeEndMin=$bedtimeEndMin")
        appendLine("windowOn=${if (windowOn) 1 else 0}")
        appendLine("windowStartMin=$windowStartMin")
        appendLine("windowEndMin=$windowEndMin")
        appendLine("extraAllowed=${extraAllowed.joinToString(",")}")
        appendLine("blocked=${blocked.joinToString(",")}")
        append("limits=${limits.entries.joinToString(",") { "${it.key}:${it.value}" }}")
    }

    companion object {
        fun fromJson(raw: String?): ParentalRules {
            if (raw.isNullOrBlank()) return ParentalRules()
            return runCatching {
                val map = raw.lineSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && '=' in it }
                    .associate { line ->
                        val i = line.indexOf('=')
                        line.substring(0, i) to line.substring(i + 1)
                    }
                fun flag(key: String) = map[key] == "1" || map[key].equals("true", true)
                fun mins(key: String, fallback: Int) = map[key]?.toIntOrNull() ?: fallback
                fun list(key: String) = map[key].orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }
                val limits = map["limits"].orEmpty().split(',').mapNotNull { item ->
                    val parts = item.split(':')
                    if (parts.size != 2) return@mapNotNull null
                    val minutes = parts[1].toIntOrNull() ?: return@mapNotNull null
                    parts[0].trim() to minutes
                }.toMap()
                ParentalRules(
                    bedtimeOn = flag("bedtimeOn"),
                    bedtimeStartMin = mins("bedtimeStartMin", 21 * 60),
                    bedtimeEndMin = mins("bedtimeEndMin", 7 * 60),
                    windowOn = flag("windowOn"),
                    windowStartMin = mins("windowStartMin", 16 * 60),
                    windowEndMin = mins("windowEndMin", 18 * 60),
                    extraAllowed = list("extraAllowed"),
                    blocked = list("blocked"),
                    limits = limits
                )
            }.getOrDefault(ParentalRules())
        }
    }
}

object AlwaysAllowed {
    const val PHONE = "intent:phone"
    const val CAMERA = "intent:camera"
    const val MESSAGES = "intent:messages"
    const val SOS = "intent:sos"

    val coreLabels = listOf(
        PHONE to "Phone",
        SOS to "SOS",
        CAMERA to "Camera",
        MESSAGES to "Messages"
    )
}

fun formatClockMinutes(totalMinutes: Int): String {
    val wrapped = ((totalMinutes % 1440) + 1440) % 1440
    val hour24 = wrapped / 60
    val minute = wrapped % 60
    val am = hour24 < 12
    val hour12 = (hour24 % 12).let { if (it == 0) 12 else it }
    val suffix = if (am) "AM" else "PM"
    return "$hour12:${minute.toString().padStart(2, '0')} $suffix"
}
