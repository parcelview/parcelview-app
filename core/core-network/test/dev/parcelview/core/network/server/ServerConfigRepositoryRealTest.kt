package dev.parcelview.core.network.server

import dev.parcelview.core.common.result.Result
import dev.parcelview.core.testing.storage.PreferencesStoreFake
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ServerConfigRepositoryRealTest {

    private val selfHosted = (ServerConfig.SelfHosted.parse("https://parcels.example.com") as Result.Success).data

    @Test
    fun defaultsToCloud() {
        assertEquals(ServerConfig.Cloud, ServerConfigRepositoryReal(PreferencesStoreFake()).serverConfig.value)
    }

    @Test
    fun selectUpdatesStateAndSurvivesRestart() {
        val preferences = PreferencesStoreFake()
        ServerConfigRepositoryReal(preferences).select(selfHosted)
        assertEquals(selfHosted, ServerConfigRepositoryReal(preferences).serverConfig.value)
    }

    @Test
    fun selectingCloudClearsStoredUrl() {
        val preferences = PreferencesStoreFake()
        val repository = ServerConfigRepositoryReal(preferences)
        repository.select(selfHosted)
        repository.select(ServerConfig.Cloud)
        assertEquals(ServerConfig.Cloud, repository.serverConfig.value)
        assertTrue(preferences.values.isEmpty())
    }

    @Test
    fun unparseableStoredUrlFallsBackToCloud() {
        val preferences = PreferencesStoreFake(mapOf("server.self_hosted_url" to "http://public.example.com"))
        assertEquals(ServerConfig.Cloud, ServerConfigRepositoryReal(preferences).serverConfig.value)
    }
}
