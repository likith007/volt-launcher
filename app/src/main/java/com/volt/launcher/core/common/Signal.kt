package com.volt.launcher.core.common

/**
 * A value that is either genuinely available from a verified source, or explicitly
 * unavailable. UI must render the reason instead of inventing a value.
 */
sealed class Signal<out T> {
    data class Available<T>(val value: T) : Signal<T>()
    data class Unavailable(val reason: String) : Signal<Nothing>()
    data class PermissionRequired(val permission: String, val reason: String) : Signal<Nothing>()

    fun valueOrNull(): T? = (this as? Available)?.value
}

data class Capability(
    val id: String,
    val label: String,
    val supported: Boolean,
    val source: String,
    val detail: String
)
