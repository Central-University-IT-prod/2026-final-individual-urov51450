package com.example.lean.data.local

import android.content.Context
import java.io.File

class ApplicationStorage(private val context: Context) {
    private val file: File
        get() = File(context.filesDir, "applications.json")

    fun read(): String? = if (file.exists()) file.readText() else null

    fun write(content: String) {
        file.writeText(content)
    }
}
