package com.example.smartnotes

import android.content.Context
import java.io.IOException

object EnvReader {
    private var envMap: Map<String, String> = emptyMap()

    fun loadEnv(context: Context) {
        try {
            val fileContent = context.assets.open("env").bufferedReader().use { it.readText() }
            
            envMap = fileContent.lineSequence()
                .filter { it.isNotBlank() && !it.trimStart().startsWith("#") }
                .map { line ->
                    val parts = line.split("=", limit = 2)
                    if (parts.size == 2) {
                        parts[0].trim() to parts[1].trim().trim('"', '\'')
                    } else {
                        null
                    }
                }
                .filterNotNull()
                .toMap()
        } catch (e: IOException) {
            envMap = emptyMap()
        }
    }

    fun get(key: String, defaultValue: String = ""): String {
        return envMap[key] ?: defaultValue
    }
}

