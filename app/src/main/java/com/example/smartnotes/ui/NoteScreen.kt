package com.example.smartnotes.ui

import android.content.Context
import android.hardware.SensorManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smartnotes.R
import com.example.smartnotes.ui.components.AiChatSheet
import com.example.smartnotes.ui.components.NoteMetadataSheet
import com.example.smartnotes.ui.state.NoteEditorEvent
import com.example.smartnotes.ui.state.NoteEditorUiState
import com.example.smartnotes.ui.state.NoteEditorViewModel
import com.example.smartnotes.util.ShakeDetector

@Composable
fun NoteScreenRoute(
    noteId: Long,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: NoteEditorViewModel = viewModel(
        factory = NoteEditorViewModel.provideFactory(context, noteId)
    )

    val uiState by viewModel.uiState.collectAsState()
    var showAiSheet by remember { mutableStateOf(false) }
    var showMetadataSheet by remember { mutableStateOf(false) }
    
    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val shakeDetector = remember { ShakeDetector(sensorManager) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is NoteEditorEvent.Toast ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    // Shake detection
    LaunchedEffect(Unit) {
        shakeDetector.detectShake().collect {
            showMetadataSheet = true
        }
    }

    val exit: () -> Unit = {
        viewModel.saveIfNeeded {
            viewModel.deleteIfEmpty {
                onBack()
            }
        }
    }

    BackHandler { exit() }

    NoteScreen(
        state = uiState,
        onContentChanged = viewModel::updateContent,
        onAiClick = { showAiSheet = true },
        onDone = exit,
        onBack = exit
    )

    if (showAiSheet) {
        AiChatSheet(
            messages = uiState.aiMessages,
            isLoading = uiState.isAiLoading,
            onDismiss = { showAiSheet = false },
            onSend = viewModel::sendAiMessage
        )
    }
    
    if (showMetadataSheet) {
        NoteMetadataSheet(
            createdAt = uiState.createdAt,
            lastEditedAt = uiState.lastEditedAt,
            latitude = uiState.latitude,
            longitude = uiState.longitude,
            onDismiss = { showMetadataSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteScreen(
    state: NoteEditorUiState,
    onContentChanged: (String) -> Unit,
    onAiClick: () -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(text = state.title.ifBlank { stringResource(R.string.new_note_title) }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.icon_back))
                    }
                },
                actions = {
                    IconButton(onClick = onAiClick) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = stringResource(R.string.icon_ai))
                    }
                    IconButton(onClick = onDone) {
                        Icon(Icons.Default.Done, contentDescription = stringResource(R.string.icon_save))
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .imePadding()
        ) {
            TextField(
                value = state.content,
                onValueChange = onContentChanged,
                modifier = Modifier
                    .fillMaxSize(),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                placeholder = { Text(stringResource(R.string.placeholder_note_field)) },
                singleLine = false,
                minLines = 10
            )
        }
    }
}

