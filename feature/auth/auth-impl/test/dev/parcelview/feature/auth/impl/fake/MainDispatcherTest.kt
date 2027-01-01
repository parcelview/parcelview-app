package dev.parcelview.feature.auth.impl.fake

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest

/**
 * Base for ViewModel tests: runs `viewModelScope` (Dispatchers.Main) on a test dispatcher.
 *
 * Set in `init`, not `@BeforeTest`: subclasses create their ViewModel in a field initializer,
 * which runs before `@BeforeTest`, and a ViewModel may launch from its own `init`.
 */
internal abstract class MainDispatcherTest {
    init {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()
}
