package dev.parcelview.feature.settings.impl.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.parcelview.feature.settings.impl.presentation.SettingsViewModel.UiEvent
import dev.parcelview.feature.settings.impl.presentation.SettingsViewModel.UiState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import settings_impl.generated.resources.Res
import settings_impl.generated.resources.settings_account_section
import settings_impl.generated.resources.settings_delete_account
import settings_impl.generated.resources.settings_delete_cancel
import settings_impl.generated.resources.settings_delete_confirm
import settings_impl.generated.resources.settings_delete_error
import settings_impl.generated.resources.settings_delete_message
import settings_impl.generated.resources.settings_delete_title
import settings_impl.generated.resources.settings_server
import settings_impl.generated.resources.settings_sign_out
import settings_impl.generated.resources.settings_signed_in_as

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsState()
    when (val s = state) {
        is UiState.Content -> {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(Res.string.settings_account_section),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                ListItem(overlineContent = { Text(stringResource(Res.string.settings_signed_in_as)) }) {
                    Text(s.email.orEmpty())
                }
                ListItem(overlineContent = { Text(stringResource(Res.string.settings_server)) }) {
                    Text(s.serverName)
                }
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.onEvent(UiEvent.SignOutClicked) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(Res.string.settings_sign_out))
                    }
                    TextButton(
                        onClick = { viewModel.onEvent(UiEvent.DeleteAccountClicked) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(Res.string.settings_delete_account))
                    }
                }
            }
            if (s.isDeleteDialogOpen) DeleteAccountDialog(s, viewModel::onEvent)
        }
    }
}

@Composable
private fun DeleteAccountDialog(state: UiState.Content, onEvent: (UiEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onEvent(UiEvent.DeleteDismissed) },
        title = { Text(stringResource(Res.string.settings_delete_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.settings_delete_message))
                if (state.deleteFailed) {
                    Text(stringResource(Res.string.settings_delete_error), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onEvent(UiEvent.DeleteConfirmed) },
                enabled = !state.isDeleting,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                if (state.isDeleting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(Res.string.settings_delete_confirm))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(UiEvent.DeleteDismissed) }, enabled = !state.isDeleting) {
                Text(stringResource(Res.string.settings_delete_cancel))
            }
        },
    )
}
