package com.volt.launcher.core.config

import org.json.JSONObject

/**
 * Versioned, validated JSON backup for VOLT user configuration only.
 * It never contains media library data, crash logs, or third-party app data.
 */
object BackupCodec {
    const val FORMAT = "volt-backup"
    const val CURRENT_SCHEMA = 1

    fun export(settings: AppSettings, versionName: String, nowMillis: Long): String {
        val settingsJson = JSONObject(SettingsCodec.encode(settings)).apply {
            // Diagnostics-only flag is deliberately not portable.
            put("mockTelemetry", false)
        }
        return JSONObject().apply {
            put("format", FORMAT)
            put("schema", CURRENT_SCHEMA)
            put("app", "VOLT")
            put("appVersion", versionName)
            put("exportedAt", nowMillis)
            put("settings", settingsJson)
        }.toString(2)
    }

    fun parse(raw: String): Result<AppSettings> = runCatching {
        require(raw.isNotBlank()) { "Backup file is empty" }
        val root = JSONObject(raw)
        require(root.optString("format") == FORMAT) { "Not a VOLT backup file" }
        val schema = root.optInt("schema", -1)
        require(schema >= 0) { "Backup has no schema version" }
        require(schema <= CURRENT_SCHEMA) {
            "Backup was created by a newer VOLT version (schema $schema)"
        }
        val settingsObj = root.optJSONObject("settings")
            ?: error("Backup contains no settings object")
        // Schema 0 legacy backups are settings-only objects and migrate by defaulting
        // every newly introduced field.
        val decoded = SettingsCodec.decode(settingsObj.toString())
        decoded.copy(mockTelemetry = false).sanitized()
    }
}
