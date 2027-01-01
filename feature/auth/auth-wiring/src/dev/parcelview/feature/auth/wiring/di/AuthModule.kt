package dev.parcelview.feature.auth.wiring.di

import dev.parcelview.core.network.auth.AuthTokenProvider
import dev.parcelview.feature.auth.account.AccountRepository
import dev.parcelview.feature.auth.impl.data.local.SessionLocalDataSource
import dev.parcelview.feature.auth.impl.data.local.SessionLocalDataSourceReal
import dev.parcelview.feature.auth.impl.data.remote.AuthRemoteDataSource
import dev.parcelview.feature.auth.impl.data.remote.AuthRemoteDataSourceReal
import dev.parcelview.feature.auth.impl.data.repository.AccountRepositoryReal
import dev.parcelview.feature.auth.impl.data.repository.AuthRepositoryReal
import dev.parcelview.feature.auth.impl.data.session.AuthTokenProviderReal
import dev.parcelview.feature.auth.impl.data.session.SessionRepositoryReal
import dev.parcelview.feature.auth.impl.data.session.SessionStore
import dev.parcelview.feature.auth.impl.domain.repository.AuthRepository
import dev.parcelview.feature.auth.impl.presentation.createaccount.CreateAccountScreen
import dev.parcelview.feature.auth.impl.presentation.createaccount.CreateAccountViewModel
import dev.parcelview.feature.auth.impl.presentation.server.ServerSelectionViewModel
import dev.parcelview.feature.auth.impl.presentation.signin.SignInScreen
import dev.parcelview.feature.auth.impl.presentation.signin.SignInViewModel
import dev.parcelview.feature.auth.navigation.AuthNavKey
import dev.parcelview.feature.auth.navigation.CreateAccount
import dev.parcelview.feature.auth.navigation.SignIn
import dev.parcelview.feature.auth.session.SessionRepository
import dev.parcelview.feature.navigation.navigationEntries
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Scope for session work that must outlive any screen (restore, background logout). */
private val AuthScope = named("auth-scope")

/**
 * The auth feature: session, token provider (for core-network), repositories, screens.
 * Requires `coreStorageModule` and `coreNetworkModule`.
 */
val authModule = module {
    single(AuthScope) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }

    singleOf(::AuthRemoteDataSourceReal) { bind<AuthRemoteDataSource>() }
    singleOf(::SessionLocalDataSourceReal) { bind<SessionLocalDataSource>() }
    single { SessionStore(local = get(), serverConfig = get(), scope = get(AuthScope)) }
    // Lazy remote: the HTTP client depends on this provider, and the remote on the HTTP client.
    single<AuthTokenProvider> { AuthTokenProviderReal(store = get(), remote = lazy { get<AuthRemoteDataSource>() }) }
    single<SessionRepository> { SessionRepositoryReal(store = get(), remote = get(), scope = get(AuthScope)) }
    singleOf(::AuthRepositoryReal) { bind<AuthRepository>() }
    singleOf(::AccountRepositoryReal) { bind<AccountRepository>() }

    viewModelOf(::SignInViewModel)
    viewModelOf(::CreateAccountViewModel)
    viewModelOf(::ServerSelectionViewModel)

    navigationEntries(AuthNavKey.FEATURE_NAME) {
        entry<SignIn> { SignInScreen() }
        entry<CreateAccount> { CreateAccountScreen() }
    }
}
