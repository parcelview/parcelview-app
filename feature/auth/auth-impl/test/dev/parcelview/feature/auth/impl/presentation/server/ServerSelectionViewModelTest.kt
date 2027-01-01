package dev.parcelview.feature.auth.impl.presentation.server

import dev.parcelview.core.common.result.Result
import dev.parcelview.core.network.server.ServerConfig
import dev.parcelview.core.network.server.ServerProbeError
import dev.parcelview.core.testing.network.ServerConfigRepositoryFake
import dev.parcelview.core.testing.network.ServerProbeFake
import dev.parcelview.feature.auth.impl.fake.MainDispatcherTest
import dev.parcelview.feature.auth.impl.presentation.server.ServerSelectionViewModel.UiEvent
import dev.parcelview.feature.auth.impl.presentation.server.ServerSelectionViewModel.UiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ServerSelectionViewModelTest : MainDispatcherTest() {

    private val servers = ServerConfigRepositoryFake()
    private val probe = ServerProbeFake()
    private val viewModel = ServerSelectionViewModel(servers, probe)
    private val content get() = viewModel.uiState.value as UiState.Content
    private val selfHosted = (ServerConfig.SelfHosted.parse("https://parcels.example.com") as Result.Success).data

    private fun enterSelfHosted(url: String) {
        viewModel.onEvent(UiEvent.SelectorClicked)
        viewModel.onEvent(UiEvent.SelfHostedChosen)
        viewModel.onEvent(UiEvent.UrlChanged(url))
    }

    @Test
    fun startsOnCurrentServer() {
        assertEquals(ServerConfig.Cloud, content.current)
        assertFalse(content.isSheetOpen)
    }

    @Test
    fun reachableSelfHostedServerIsProbedThenSelected() {
        enterSelfHosted("parcels.example.com")
        viewModel.onEvent(UiEvent.ConfirmClicked)
        assertEquals(listOf<ServerConfig>(selfHosted), probe.checked)
        assertEquals(selfHosted, servers.serverConfig.value)
        assertEquals(selfHosted, content.current)
        assertFalse(content.isSheetOpen)
    }

    @Test
    fun invalidUrlIsRejectedWithoutProbing() {
        enterSelfHosted("http://public.example.com")
        viewModel.onEvent(UiEvent.ConfirmClicked)
        assertEquals(ServerError.INSECURE, content.error)
        assertTrue(probe.checked.isEmpty())
        assertEquals(ServerConfig.Cloud, servers.serverConfig.value)
    }

    @Test
    fun unreachableServerKeepsSheetOpenWithError() {
        probe.result = Result.Failure(ServerProbeError.NOT_PARCELVIEW)
        enterSelfHosted("parcels.example.com")
        viewModel.onEvent(UiEvent.ConfirmClicked)
        assertEquals(ServerError.NOT_PARCELVIEW, content.error)
        assertTrue(content.isSheetOpen)
        assertFalse(content.isChecking)
        assertEquals(ServerConfig.Cloud, servers.serverConfig.value)
    }

    @Test
    fun localHttpIsFlaggedCleartext() {
        enterSelfHosted("http://192.168.1.20:2320")
        assertTrue(content.isCleartext)
    }

    @Test
    fun choosingCloudSelectsItWithoutProbing() {
        servers.select(selfHosted)
        viewModel.onEvent(UiEvent.SelectorClicked)
        assertTrue(content.isSelfHostedChosen)
        assertEquals("https://parcels.example.com", content.url)
        viewModel.onEvent(UiEvent.CloudChosen)
        viewModel.onEvent(UiEvent.ConfirmClicked)
        assertEquals(ServerConfig.Cloud, servers.serverConfig.value)
        assertTrue(probe.checked.isEmpty())
    }
}
