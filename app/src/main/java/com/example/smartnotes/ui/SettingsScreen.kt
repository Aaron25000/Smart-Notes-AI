package com.example.smartnotes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.smartnotes.R

import com.example.smartnotes.ui.state.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val logoutRequested by viewModel.logoutRequested.collectAsState()

    LaunchedEffect(logoutRequested) {
        if (logoutRequested) {
            viewModel.resetLogoutRequest()
            onLogout()
        }
    }

    Scaffold(
        modifier = Modifier.padding(12.dp, 6.dp),
        topBar = {
            TopAppBar(
                modifier = Modifier.padding(bottom = 12.dp),
                title = { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = { onBack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.icon_back)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues)) {
            Divider(thickness = 2.dp)
            ToggleItem(
                text = stringResource(R.string.switch_dark_mode),
                state = isDarkMode,
                onToggle = {
                    viewModel.onToggleDarkMode(it)
                }
            )
            Divider(thickness = 2.dp, modifier = Modifier.padding(vertical = 16.dp))
            Button(
                onClick = { viewModel.logout() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp, 12.dp)
            ) {
                Text("Logout")
            }
        }
    }
}

@Composable
fun ToggleItem(text: String, state: Boolean, onToggle: (state: Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp,12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium)
        Switch(
            checked = state,
            onCheckedChange = { onToggle(it) }
        )
    }
}