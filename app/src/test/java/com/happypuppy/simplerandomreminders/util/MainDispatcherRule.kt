package com.happypuppy.simplerandomreminders.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * JUnit4 rule that swaps `Dispatchers.Main` for a [TestDispatcher] for the duration of each test
 * and resets it afterwards. Defaults to an [UnconfinedTestDispatcher] so coroutines launched
 * from a ViewModel's `viewModelScope` execute eagerly and synchronously, which is what we want
 * when collecting `StateFlow` with Turbine in unit tests.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
