package org.oppia.android.domain.workmanager

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Provider

/** Tests for [StartupWorkerScheduleReadinessMonitor]. */
@RunWith(AndroidJUnit4::class)
@Suppress("FunctionName") // FunctionName: test names are conventionally named with underscores.
class StartupWorkerScheduleReadinessMonitorTest {
  private lateinit var workManagerScheduler: WorkManagerScheduler

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    workManagerScheduler = WorkManagerScheduler(context)
  }

  @Test
  fun testMonitor_noCallbacks_doesNotCreateOrScheduleListeners() {
    val readinessListenersProvider = FakeReadinessListenersProvider()

    createMonitor(readinessListenersProvider)

    assertThat(readinessListenersProvider.getCallCount).isEqualTo(0)
    assertThat(readinessListenersProvider.createdListeners).isEmpty()
  }

  @Test
  fun testMonitor_onCreateStarted_doesNotCreateOrScheduleListeners() {
    val readinessListenersProvider = FakeReadinessListenersProvider()
    val monitor = createMonitor(readinessListenersProvider)

    monitor.onCreateStarted()

    assertThat(readinessListenersProvider.getCallCount).isEqualTo(0)
    assertThat(readinessListenersProvider.createdListeners).isEmpty()
  }

  @Test
  fun testMonitor_onCompletedInitialization_schedulesAllListeners() {
    val readinessListenersProvider = FakeReadinessListenersProvider()
    val monitor = createMonitor(readinessListenersProvider)

    // The provider must remain unresolved until initialization is complete.
    assertThat(readinessListenersProvider.getCallCount).isEqualTo(0)
    monitor.onCreateStarted()
    assertThat(readinessListenersProvider.getCallCount).isEqualTo(0)
    assertThat(readinessListenersProvider.createdListeners).isEmpty()

    monitor.onCompletedInitialization()

    assertThat(readinessListenersProvider.getCallCount).isEqualTo(1)
    assertThat(readinessListenersProvider.createdListeners).hasSize(2)
    for (listener in readinessListenersProvider.createdListeners) {
      assertThat(listener.scheduleWorkCallCount).isEqualTo(1)
      assertThat(listener.receivedScheduler).isSameInstanceAs(workManagerScheduler)
    }
  }

  private fun createMonitor(
    readinessListenersProvider: Provider<Set<StartupWorkerScheduleReadinessListener>>
  ): StartupWorkerScheduleReadinessMonitor {
    return StartupWorkerScheduleReadinessMonitor(
      workManagerScheduler,
      readinessListenersProvider
    )
  }

  private class FakeReadinessListenersProvider :
    Provider<Set<StartupWorkerScheduleReadinessListener>> {
    val createdListeners = mutableListOf<FakeReadinessListener>()
    var getCallCount = 0
      private set

    override fun get(): Set<StartupWorkerScheduleReadinessListener> {
      getCallCount += 1
      val firstListener = FakeReadinessListener()
      val secondListener = FakeReadinessListener()
      createdListeners.add(firstListener)
      createdListeners.add(secondListener)
      return setOf(firstListener, secondListener)
    }
  }

  private class FakeReadinessListener : StartupWorkerScheduleReadinessListener {
    var scheduleWorkCallCount = 0
      private set
    var receivedScheduler: WorkManagerScheduler? = null
      private set

    override fun scheduleWork(workManagerScheduler: WorkManagerScheduler) {
      scheduleWorkCallCount += 1
      receivedScheduler = workManagerScheduler
    }
  }
}
