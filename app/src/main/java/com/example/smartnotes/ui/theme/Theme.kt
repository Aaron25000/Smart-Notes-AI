package com.example.smartnotes.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.example.test.ui.theme.Typography

@Composable
fun SmartNotesTheme(
    darkMode: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkMode) {
        darkColorScheme()
    } else {
        lightColorScheme()
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}