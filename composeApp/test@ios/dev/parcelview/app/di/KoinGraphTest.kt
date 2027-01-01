package dev.parcelview.app.di

import dev.parcelview.core.network.api.ApiClient
import dev.parcelview.core.network.auth.AuthTokenProvider
import dev.parcelview.core.network.server.ServerConfigRepository
import dev.parcelview.core.network.server.ServerProbe
import dev.parcelview.feature.auth.account.AccountRepository
import dev.parcelview.feature.auth.session.SessionRepository
import dev.parcelview.feature.navigation.EntryProviderInstaller
import dev.parcelview.feature.navigation.Navigator
import io.ktor.client.HttpClient
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatform
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Starts the real Koin graph and resolves the app-level bindings, catching missing definitions
 * and dependency cycles (HttpClient -> AuthTokenProvider -> remote -> HttpClient is broken with a
 * lazy) that would otherwise only fail at runtime. iOS only: Android's storage needs a Context.
 */
class KoinGraphTest {

    @AfterTest
    fun tearDown() = stopKoin()

    @Test
    fun appGraphResolves() {
        initKoin()
        val koin = KoinPlatform.getKoin()
        koin.get<ServerConfigRepository>()
        koin.get<ServerProbe>()
        koin.get<AuthTokenProvider>()
        koin.get<HttpClient>()
        koin.get<ApiClient>()
        koin.get<SessionRepository>()
        koin.get<AccountRepository>()
        koin.get<Navigator>()
        // One entry installer per feature: auth, parcels, scanner, settings.
        assertEquals(4, koin.getAll<EntryProviderInstaller>().size)
    }
}
