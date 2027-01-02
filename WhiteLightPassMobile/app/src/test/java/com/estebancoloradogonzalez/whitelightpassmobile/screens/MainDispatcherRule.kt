package com.estebancoloradogonzalez.whitelightpassmobile.screens

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** Runs the screens in the test, and what they ask for only when [finishWork] is called. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    private val scheduler = TestCoroutineScheduler()

    val work = StandardTestDispatcher(scheduler)

    fun finishWork() = scheduler.advanceUntilIdle()

    override fun starting(description: Description) = Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))

    override fun finished(description: Description) = Dispatchers.resetMain()
}
