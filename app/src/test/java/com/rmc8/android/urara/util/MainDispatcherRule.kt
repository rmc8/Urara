package com.rmc8.android.urara.util

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

/**
 * Cancels background work started by a ViewModel and waits for it to finish
 * before the test resets `Dispatchers.Main`, preventing late coroutine
 * resumptions from leaking into the next test.
 */
fun ViewModel.cancelScopeForTest() {
    val scopeJob = viewModelScope.coroutineContext.job
    scopeJob.cancel()
    if (!scopeJob.isCompleted) {
        // Wait outside the runTest scheduler so the join cannot stall the test body.
        runBlocking {
            withTimeoutOrNull(5_000) { scopeJob.join() }
        }
    }
}
