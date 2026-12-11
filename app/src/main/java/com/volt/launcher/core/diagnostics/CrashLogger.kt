package com.volt.launcher.core.diagnostics

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashLogger {
    private const val MAX_FILES = 10

    @Volatile private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(app, thread, error) }
            previous?.uncaughtException(thread, error)
        }
    }

    fun logDir(context: Context): File = File(context.filesDir, "crashlogs").apply { mkdirs() }

    fun list(context: Context): List<File> = logDir(context)
        .listFiles { f -> f.isFile }
        ?.sortedByDescending { it.lastModified() }
        ?: emptyList()

    fun clear(context: Context) {
        list(context).forEach { it.delete() }
    }

    private fun write(context: Context, thread: Thread, error: Throwable) {
        val dir = logDir(context)
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val file = File(dir, "crash-$stamp.txt")
        val sw = StringWriter()
        PrintWriter(sw).use { pw ->
            pw.println("VOLT local crash report")
            pw.println("time=${Date()}")
            pw.println("thread=${thread.name}")
            pw.println("package=${context.packageName}")
            pw.println("device=${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
            pw.println("android=${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
            pw.println("abis=${android.os.Build.SUPPORTED_ABIS.joinToString()}")
            pw.println()
            error.printStackTrace(pw)
        }
        file.writeText(sw.toString())
        list(context).drop(MAX_FILES).forEach { it.delete() }
    }
}
