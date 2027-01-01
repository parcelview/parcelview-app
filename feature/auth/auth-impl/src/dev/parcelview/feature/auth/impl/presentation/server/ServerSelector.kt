package dev.parcelview.feature.auth.impl.presentation.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import auth_impl.generated.resources.Res
import auth_impl.generated.resources.auth_server_change
import auth_impl.generated.resources.auth_server_cleartext_warning
import auth_impl.generated.resources.auth_server_cloud
import auth_impl.generated.resources.auth_server_confirm
import auth_impl.generated.resources.auth_server_label
import auth_impl.generated.resources.auth_server_self_hosted
import auth_impl.generated.resources.auth_server_self_hosted_description
import auth_impl.generated.resources.auth_server_sheet_title
import auth_impl.generated.resources.auth_server_url_label
import auth_impl.generated.resources.auth_server_url_placeholder
import dev.parcelview.core.network.server.ServerConfig
import dev.parcelview.feature.auth.impl.presentation.components.SubmitButton
import dev.parcelview.feature.auth.impl.presentation.server.ServerSelectionViewModel.UiEvent
import dev.parcelview.feature.auth.impl.presentation.server.ServerSelectionViewModel.UiState
import dev.parcelview.feature.auth.impl.presentation.text.message
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** "Server: parcelview.dev · Change" row; opens the server sheet. */
@Composable
internal fun ServerSelector(
    enabled: Boolean,
    viewModel: ServerSelectionViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    when (val s = state) {
        is UiState.Content -> {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(Res.string.auth_server_label), style = MaterialTheme.typography.labelMedium)
                    Text(s.current.displayName, style = MaterialTheme.typography.bodyLarge)
                }
                TextButton(onClick = { viewModel.onEvent(UiEvent.SelectorClicked) }, enabled = enabled) {
                    Text(stringResource(Res.string.auth_server_change))
                }
            }
            if (s.isSheetOpen) ServerSheet(s, viewModel::onEvent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerSheet(state: UiState.Content, onEvent: (UiEvent) -> Unit) {
    ModalBottomSheet(onDismissRequest = { onEvent(UiEvent.SheetDismissed) }) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(Res.string.auth_server_sheet_title), style = MaterialTheme.typography.titleLarge)
            ServerOption(
                title = stringResource(Res.string.auth_server_cloud),
                description = ServerConfig.Cloud.displayName,
                selected = !state.isSelfHostedChosen,
                enabled = !state.isChecking,
                onClick = { onEvent(UiEvent.CloudChosen) },
            )
            ServerOption(
                title = stringResource(Res.string.auth_server_self_hosted),
                description = stringResource(Res.string.auth_server_self_hosted_description),
                selected = state.isSelfHostedChosen,
                enabled = !state.isChecking,
                onClick = { onEvent(UiEvent.SelfHostedChosen) },
            )
            if (state.isSelfHostedChosen) {
                OutlinedTextField(
                    value = state.url,
                    onValueChange = { onEvent(UiEvent.UrlChanged(it)) },
                    label = { Text(stringResource(Res.string.auth_server_url_label)) },
                    placeholder = { Text(stringResource(Res.string.auth_server_url_placeholder)) },
                    isError = state.error != null,
                    supportingText = when {
                        state.error != null -> { { Text(state.error.message()) } }
                        state.isCleartext -> { { Text(stringResource(Res.string.auth_server_cleartext_warning)) } }
                        else -> null
                    },
                    singleLine = true,
                    enabled = !state.isChecking,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done, autoCorrectEnabled = false),
                    keyboardActions = KeyboardActions(onDone = { onEvent(UiEvent.ConfirmClicked) }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SubmitButton(
                text = stringResource(Res.string.auth_server_confirm),
                enabled = true,
                isLoading = state.isChecking,
                onClick = { onEvent(UiEvent.ConfirmClicked) },
            )
        }
    }
}

@Composable
private fun ServerOption(title: String, description: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(description, style = MaterialTheme.typography.bodySmall)
        }
    }
}
