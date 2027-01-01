package org.oppia.android.domain.workmanager

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.Binds
import dagger.BindsInstance
import dagger.Component
import dagger.Module
import dagger.multibindings.IntoSet
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject
import javax.inject.Singleton

/** Tests for [StartupWorkerScheduleReadinessMonitor]. */
@RunWith(AndroidJUnit4::class)
@Suppress("FunctionName") // FunctionName: test names are conventionally named with underscores.
class StartupWorkerScheduleReadinessMonitorTest {
  @Inject lateinit var monitor: StartupWorkerScheduleReadinessMonitor
  @Inject lateinit var listenerCreationTracker: ListenerCreationTracker

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    DaggerStartupWorkerScheduleReadinessMonitorTest_TestComponent.builder()
      .setContext(context)
      .build()
      .inject(this)
  }

  @Test
  fun testMonitor_daggerInjectionDefersListenerCreationUntilInitializationCompletes() {
    // Injection alone must not create or schedule the listener.
    assertThat(listenerCreationTracker.listenerCreationCount).isEqualTo(0)
    assertThat(listenerCreationTracker.scheduleWorkCallCount).isEqualTo(0)

    monitor.onCreateStarted()

    // onCreateStarted() must also leave the listener uncreated.
    assertThat(listenerCreationTracker.listenerCreationCount).isEqualTo(0)
    assertThat(listenerCreationTracker.scheduleWorkCallCount).isEqualTo(0)

    monitor.onCompletedInitialization()

    // Completing initialization creates the listener and schedules it.
    assertThat(listenerCreationTracker.listenerCreationCount).isEqualTo(1)
    assertThat(listenerCreationTracker.scheduleWorkCallCount).isEqualTo(1)
    assertThat(listenerCreationTracker.receivedScheduler).isNotNull()
  }

  @Module
  interface TestModule {
    @Binds
    @IntoSet
    fun bindReadinessListener(
      listener: TestReadinessListener
    ): StartupWorkerScheduleReadinessListener
  }

  @Singleton
  @Component(modules = [TestModule::class])
  interface TestComponent {
    @Component.Builder
    interface Builder {
      @BindsInstance
      fun setContext(context: Context): Builder

      fun build(): TestComponent
    }

    fun inject(test: StartupWorkerScheduleReadinessMonitorTest)
  }

  @Singleton
  class ListenerCreationTracker @Inject constructor() {
    var listenerCreationCount = 0
    var scheduleWorkCallCount = 0
    var receivedScheduler: WorkManagerScheduler? = null
  }

  @Singleton
  class TestReadinessListener @Inject constructor(
    private val listenerCreationTracker: ListenerCreationTracker
  ) : StartupWorkerScheduleReadinessListener {
    init {
      listenerCreationTracker.listenerCreationCount += 1
    }

    override fun scheduleWork(workManagerScheduler: WorkManagerScheduler) {
      listenerCreationTracker.scheduleWorkCallCount += 1
      listenerCreationTracker.receivedScheduler = workManagerScheduler
    }
  }
}
