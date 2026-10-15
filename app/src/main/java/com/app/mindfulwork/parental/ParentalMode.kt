package com.app.mindfulwork.parental

enum class ParentalMode {
    Personal,
    Parent,
    Child;

    companion object {
        fun fromStored(raw: String?): ParentalMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: Personal
    }
}

enum class ParentalOverlay {
    Hidden,
    Who,
    Setup
}
