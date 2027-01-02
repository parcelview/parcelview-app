package dev.parcelview.core.network.di

import dev.parcelview.core.network.api.ApiClient
import dev.parcelview.core.network.auth.AuthTokenProvider
import dev.parcelview.core.network.auth.BearerAuthContributor
import dev.parcelview.core.network.client.HttpClientContributor
import dev.parcelview.core.network.client.HttpClientFactory
import dev.parcelview.core.network.server.ServerConfigRepository
import dev.parcelview.core.network.server.ServerConfigRepositoryReal
import dev.parcelview.core.network.server.ServerProbe
import dev.parcelview.core.network.server.ServerProbeReal
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * The shared client and server selection. Requires `coreStorageModule`. The auth feature binds
 * [AuthTokenProvider]; without it, requests go out unauthenticated. Other modules extend the
 * client by binding [HttpClientContributor]s.
 */
val coreNetworkModule: Module = module {
    single<ServerConfigRepository> { ServerConfigRepositoryReal(get()) }
    single {
        val serverConfig = get<ServerConfigRepository>()
        val bearer = getOrNull<AuthTokenProvider>()?.let { BearerAuthContributor(it, serverConfig) }
        HttpClientFactory.create(contributors = listOfNotNull(bearer) + getAll<HttpClientContributor>())
    }
    single { ApiClient(get(), get()) }
    single<ServerProbe> { ServerProbeReal(get()) }
}
