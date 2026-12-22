package org.oppia.android.domain.workmanager.testing

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.SynchronousExecutor
import com.google.common.truth.Truth.assertThat
import com.google.common.util.concurrent.ListenableFuture
import com.google.firebase.FirebaseApp
import dagger.Binds
import dagger.BindsInstance
import dagger.Component
import dagger.Module
import dagger.multibindings.IntoMap
import dagger.multibindings.StringKey
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.domain.platformparameter.PlatformParameterControllerInjector
import org.oppia.android.domain.platformparameter.PlatformParameterControllerInjectorProvider
import org.oppia.android.domain.workmanager.BootstrapOppiaWorker
import org.oppia.android.domain.workmanager.OppiaWorker
import org.oppia.android.domain.workmanager.WorkManagerScheduler
import org.oppia.android.domain.workmanager.testing.OppiaWorkManagerTestDriverTest.FakeOppiaWorker.TaskType.FAILING_TASK
import org.oppia.android.domain.workmanager.testing.OppiaWorkManagerTestDriverTest.FakeOppiaWorker.TaskType.OTHER_SUCCEEDING_TASK
import org.oppia.android.domain.workmanager.testing.OppiaWorkManagerTestDriverTest.FakeOppiaWorker.TaskType.SUCCEEDING_TASK
import org.oppia.android.testing.assertThrows
import org.oppia.android.testing.platformparameter.TestPlatformParameterModule
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.TestCoroutineDispatchers
import org.oppia.android.testing.threading.TestDispatcherModule
import org.oppia.android.testing.time.FakeOppiaClock
import org.oppia.android.testing.time.FakeOppiaClock.FakeTimeMode.MODE_FIXED_FAKE_TIME
import org.oppia.android.testing.time.FakeOppiaClock.FakeTimeMode.MODE_UPTIME_MILLIS
import org.oppia.android.testing.time.FakeOppiaClockModule
import org.oppia.android.util.caching.AssetModule
import org.oppia.android.util.locale.LocaleProdModule
import org.oppia.android.util.logging.LoggerModule
import org.oppia.android.util.logging.firebase.DebugLogReportingModule
import org.oppia.android.util.threading.DispatcherInjector
import org.oppia.android.util.threading.DispatcherInjectorProvider
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowLog
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Tests for [OppiaWorkManagerTestDriver]. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(application = OppiaWorkManagerTestDriverTest.TestApplication::class)
@Suppress("FunctionName") // FunctionName: test names are conventionally named with underscores.
class OppiaWorkManagerTestDriverTest {
  @Inject lateinit var context: Context
  @Inject lateinit var testCoroutineDispatchers: TestCoroutineDispatchers
  @Inject lateinit var testDriver: OppiaWorkManagerTestDriver
  @Inject lateinit var fakeOppiaClock: FakeOppiaClock
  @Inject lateinit var workManagerScheduler: WorkManagerScheduler
  @Inject lateinit var bootstrapOppiaWorkerFactory: BootstrapOppiaWorker.Factory

  private val testLogStream = PrintStream(ByteArrayOutputStream())
  private val requestedWorkerClassNames = CopyOnWriteArrayList<String>()
  private var originalLogStream: PrintStream? = null

  @Before
  fun setUp() {
    setUpTestApplicationComponent()
    FirebaseApp.initializeApp(context)

    // ShadowLog's stream is static, so it is replaced with a known stream for each test (to be able
    // to check whether the driver changes it) and restored afterwards.
    originalLogStream = ShadowLog.stream
    ShadowLog.stream = testLogStream

    // Reset static state between tests.
    workerRuns.clear()
  }

  @After
  fun tearDown() {
    ShadowLog.stream = originalLogStream
  }

  /* Tests for initializeWorkManager(). */

  @Test
  fun testInitializeWorkManager_defaultArgs_setsClockToUptimeMillisMode() {
    testDriver.initializeWorkManager()

    assertThat(fakeOppiaClock.getFakeTimeMode()).isEqualTo(MODE_UPTIME_MILLIS)
  }

  @Test
  fun testInitializeWorkManager_defaultArgs_forwardsShadowLogToStandardOutput() {
    testDriver.initializeWorkManager()

    assertThat(ShadowLog.stream).isSameInstanceAs(System.out)
  }

  @Test
  fun testInitializeWorkManager_defaultArgs_enablesWorkManagerDebugLogs() {
    testDriver.initializeWorkManager()

    testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    // WorkManager prefixes its log tags with "WM-", and does not output debug logs by default.
    val workManagerLogs = ShadowLog.getLogs().filter { it.tag.startsWith("WM-") }
    assertThat(workManagerLogs.map { it.type }).contains(Log.DEBUG)
  }

  @Test
  fun testInitializeWorkManager_clockModeUpdateDisabled_keepsCurrentClockMode() {
    fakeOppiaClock.setFakeTimeMode(MODE_FIXED_FAKE_TIME)

    testDriver.initializeWorkManager(autoSetModeUptimeMillisClockMode = false)

    assertThat(fakeOppiaClock.getFakeTimeMode()).isEqualTo(MODE_FIXED_FAKE_TIME)
  }

  @Test
  fun testInitializeWorkManager_shadowLogForwardingDisabled_keepsCurrentShadowLogStream() {
    testDriver.initializeWorkManager(autoSetUpShadowLogForwarding = false)

    assertThat(ShadowLog.stream).isSameInstanceAs(testLogStream)
  }

  @Test
  fun testInitializeWorkManager_configOverride_keepsCurrentClockMode() {
    fakeOppiaClock.setFakeTimeMode(MODE_FIXED_FAKE_TIME)

    testDriver.initializeWorkManager(createRecordingConfiguration())

    // The clock mode is only changed by default when the driver's own configuration is used.
    assertThat(fakeOppiaClock.getFakeTimeMode()).isEqualTo(MODE_FIXED_FAKE_TIME)
  }

  @Test
  fun testInitializeWorkManager_configOverride_clockModeUpdateEnabled_setsUptimeMillisMode() {
    testDriver.initializeWorkManager(
      createRecordingConfiguration(), autoSetModeUptimeMillisClockMode = true
    )

    assertThat(fakeOppiaClock.getFakeTimeMode()).isEqualTo(MODE_UPTIME_MILLIS)
  }

  @Test
  fun testInitializeWorkManager_configOverride_forwardsShadowLogToStandardOutput() {
    testDriver.initializeWorkManager(createRecordingConfiguration())

    assertThat(ShadowLog.stream).isSameInstanceAs(System.out)
  }

  @Test
  fun testInitializeWorkManager_configOverride_createsWorkersWithOverrideWorkerFactory() {
    testDriver.initializeWorkManager(createRecordingConfiguration())

    val monitor = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(requestedWorkerClassNames).containsExactly(BootstrapOppiaWorker::class.java.name)
    assertThat(monitor.state).isEqualTo(WorkInfo.State.SUCCEEDED)
  }

  @Test
  fun testInitializeWorkManager_calledTwice_throwsException() {
    testDriver.initializeWorkManager()

    val exception = assertThrows<IllegalStateException> { testDriver.initializeWorkManager() }

    assertThat(exception).hasMessageThat().contains("Cannot initialize WorkManager more than once.")
  }

  @Test
  fun testLookUpPeriodicMonitor_beforeInitialization_throwsException() {
    assertThrows<UninitializedPropertyAccessException> {
      testDriver.lookUpPeriodicMonitor(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    }
  }

  @Test
  fun testRunOneOffWork_beforeInitialization_throwsException() {
    assertThrows<UninitializedPropertyAccessException> {
      testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    }
  }

  @Test
  fun testRunPeriodicWork_beforeInitialization_throwsException() {
    assertThrows<UninitializedPropertyAccessException> {
      testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    }
  }

  /* Tests for runOneOffWork(). */

  @Test
  fun testRunOneOffWork_validWorker_runsWorkerOnceAndSucceeds() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(workerRuns.map { it.taskType }).containsExactly(SUCCEEDING_TASK)
    assertThat(monitor.state).isEqualTo(WorkInfo.State.SUCCEEDED)
  }

  @Test
  fun testRunOneOffWork_failingWorker_runsWorkerOnceAndFails() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, FAILING_TASK)

    assertThat(workerRuns.map { it.taskType }).containsExactly(FAILING_TASK)
    assertThat(monitor.state).isEqualTo(WorkInfo.State.FAILED)
  }

  @Test
  fun testRunOneOffWork_validWorker_returnsNonPeriodicMonitorWithNoInterval() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(monitor.isPeriodic).isFalse()
    assertThat(monitor.intervalDurationMs).isEqualTo(0)
  }

  @Test
  fun testRunOneOffWork_validWorker_returnsNonRedundantMonitor() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(monitor.isRedundant).isFalse()
  }

  @Test
  fun testRunOneOffWork_validWorker_returnsMonitorWithBootstrapWorkerTag() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(monitor.tags).containsExactly(BootstrapOppiaWorker::class.java.name)
  }

  @Test
  fun testRunOneOffWork_validWorker_returnsMonitorWithoutConstraints() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(monitor.requiredNetworkType).isEqualTo(NetworkType.NOT_REQUIRED)
    assertThat(monitor.requiresBatteryNotLow).isFalse()
  }

  @Test
  fun testRunOneOffWork_sameWorkerTwice_runsBothWithDifferentIds() {
    testDriver.initializeWorkManager()

    val monitor1 = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    val monitor2 = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(monitor1.id).isNotEqualTo(monitor2.id)
    assertThat(workerRuns.map { it.taskType }).containsExactly(SUCCEEDING_TASK, SUCCEEDING_TASK)
  }

  @Test
  fun testRunOneOffWork_nullWorkerName_cancelsWorkWithoutRunningWorker() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runOneOffWork(workerName = null, operation = null)

    assertThat(workerRuns).isEmpty()
    assertThat(monitor.state).isEqualTo(WorkInfo.State.CANCELLED)
  }

  @Test
  fun testRunOneOffWork_nullOperation_cancelsWorkWithoutRunningWorker() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, operation = null)

    assertThat(workerRuns).isEmpty()
    assertThat(monitor.state).isEqualTo(WorkInfo.State.CANCELLED)
  }

  @Test
  fun testRunOneOffWork_unsupportedOperation_cancelsWorkWithoutRunningWorker() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, UnsupportedTaskType)

    assertThat(workerRuns).isEmpty()
    assertThat(monitor.state).isEqualTo(WorkInfo.State.CANCELLED)
  }

  @Test
  fun testRunOneOffWork_nonBootstrapWorkerClass_cancelsWorkWithoutRunningWorker() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runOneOffWork(
      FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK, workerClass = FakeListenableWorker::class.java
    )

    assertThat(workerRuns).isEmpty()
    assertThat(monitor.state).isEqualTo(WorkInfo.State.CANCELLED)
  }

  @Test
  fun testRunOneOffWork_nonBootstrapWorkerClass_returnsMonitorWithWorkerClassTag() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runOneOffWork(
      FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK, workerClass = FakeListenableWorker::class.java
    )

    assertThat(monitor.tags).containsExactly(FakeListenableWorker::class.java.name)
  }

  /* Tests for runPeriodicWork(). */

  @Test
  fun testRunPeriodicWork_validWorker_runsWorkerImmediatelyAndStaysEnqueued() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(workerRuns.map { it.taskType }).containsExactly(SUCCEEDING_TASK)
    assertThat(monitor.state).isEqualTo(WorkInfo.State.ENQUEUED)
  }

  @Test
  fun testRunPeriodicWork_failingWorker_runsWorkerImmediatelyAndStaysEnqueued() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, FAILING_TASK)

    // Periodic jobs are scheduled again even when a run fails.
    assertThat(workerRuns.map { it.taskType }).containsExactly(FAILING_TASK)
    assertThat(monitor.state).isEqualTo(WorkInfo.State.ENQUEUED)
  }

  @Test
  fun testRunPeriodicWork_validWorker_returnsNonRedundantPeriodicMonitor() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(monitor.isPeriodic).isTrue()
    assertThat(monitor.isRedundant).isFalse()
  }

  @Test
  fun testRunPeriodicWork_defaultInterval_returnsMonitorWithFifteenMinuteInterval() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(monitor.intervalDurationMs).isEqualTo(TimeUnit.MINUTES.toMillis(15))
  }

  @Test
  fun testRunPeriodicWork_thirtyMinuteInterval_returnsMonitorWithThirtyMinuteInterval() {
    testDriver.initializeWorkManager()

    val monitor =
      testDriver.runPeriodicWork(
        FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK, repeatIntervalMins = 30
      )

    assertThat(monitor.intervalDurationMs).isEqualTo(TimeUnit.MINUTES.toMillis(30))
  }

  @Test
  fun testRunPeriodicWork_fiveMinuteInterval_returnsMonitorWithFifteenMinuteInterval() {
    testDriver.initializeWorkManager()

    val monitor =
      testDriver.runPeriodicWork(
        FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK, repeatIntervalMins = 5
      )

    // WorkManager does not allow periodic jobs to run more often than every 15 minutes.
    assertThat(monitor.intervalDurationMs).isEqualTo(TimeUnit.MINUTES.toMillis(15))
  }

  @Test
  fun testRunPeriodicWork_validWorker_returnsMonitorWithBootstrapWorkerTag() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(monitor.tags).containsExactly(BootstrapOppiaWorker::class.java.name)
  }

  @Test
  fun testRunPeriodicWork_validWorker_returnsMonitorWithoutConstraints() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(monitor.requiredNetworkType).isEqualTo(NetworkType.NOT_REQUIRED)
    assertThat(monitor.requiresBatteryNotLow).isFalse()
  }

  @Test
  fun testRunPeriodicWork_sameWorkerTwice_returnsRedundantMonitorWithOriginalId() {
    testDriver.initializeWorkManager()

    val monitor1 = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    val monitor2 = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    // The second request is ignored by WorkManager since the job is already scheduled.
    assertThat(monitor1.isRedundant).isFalse()
    assertThat(monitor2.isRedundant).isTrue()
    assertThat(monitor2.id).isEqualTo(monitor1.id)
    assertThat(workerRuns.map { it.taskType }).containsExactly(SUCCEEDING_TASK)
  }

  @Test
  fun testRunPeriodicWork_differentOperationsOfSameWorker_returnsSeparateMonitors() {
    testDriver.initializeWorkManager()

    val monitor1 = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    val monitor2 = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, OTHER_SUCCEEDING_TASK)

    assertThat(monitor1.id).isNotEqualTo(monitor2.id)
    assertThat(monitor2.isRedundant).isFalse()
    assertThat(workerRuns.map { it.taskType })
      .containsExactly(SUCCEEDING_TASK, OTHER_SUCCEEDING_TASK)
  }

  @Test
  fun testRunPeriodicWork_nullWorkerName_returnsNonRedundantCancelledMonitor() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runPeriodicWork(workerName = null, operation = null)

    assertThat(workerRuns).isEmpty()
    assertThat(monitor.isRedundant).isFalse()
    assertThat(monitor.state).isEqualTo(WorkInfo.State.CANCELLED)
  }

  @Test
  fun testRunPeriodicWork_nullOperation_returnsNonRedundantCancelledMonitor() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, operation = null)

    assertThat(workerRuns).isEmpty()
    assertThat(monitor.isRedundant).isFalse()
    assertThat(monitor.state).isEqualTo(WorkInfo.State.CANCELLED)
  }

  @Test
  fun testRunPeriodicWork_unsupportedOperation_cancelsWorkWithoutRunningWorker() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, UnsupportedTaskType)

    assertThat(workerRuns).isEmpty()
    assertThat(monitor.state).isEqualTo(WorkInfo.State.CANCELLED)
  }

  @Test
  fun testRunPeriodicWork_nonBootstrapWorkerClass_cancelsWorkWithoutRunningWorker() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runPeriodicWork(
      FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK, workerClass = FakeListenableWorker::class.java
    )

    assertThat(workerRuns).isEmpty()
    assertThat(monitor.state).isEqualTo(WorkInfo.State.CANCELLED)
  }

  /* Tests for periodic jobs being kept in sync with the test dispatchers and clock. */

  @Test
  fun testRunPeriodicWork_advanceTimeByLessThanInterval_runsWorkerOnlyOnce() {
    testDriver.initializeWorkManager()

    testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(14))

    assertThat(workerRuns).hasSize(1)
  }

  @Test
  fun testRunPeriodicWork_advanceTimeByTwoIntervals_runsWorkerAtEachIntervalOnClock() {
    testDriver.initializeWorkManager()
    val startTimeMs = fakeOppiaClock.getCurrentTimeMs()

    testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(35))

    // The job runs right away when it is scheduled and then once every 15 minutes, and the clock
    // seen by the worker matches the time that was advanced by the test.
    assertThat(workerRuns.map { it.timeMs - startTimeMs }).containsExactly(
      0L, TimeUnit.MINUTES.toMillis(15), TimeUnit.MINUTES.toMillis(30)
    ).inOrder()
  }

  @Test
  fun testRunPeriodicWork_thirtyMinuteInterval_advanceTimeByTwoIntervals_runsAtEachInterval() {
    testDriver.initializeWorkManager()
    val startTimeMs = fakeOppiaClock.getCurrentTimeMs()

    testDriver.runPeriodicWork(
      FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK, repeatIntervalMins = 30
    )
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(65))

    assertThat(workerRuns.map { it.timeMs - startTimeMs }).containsExactly(
      0L, TimeUnit.MINUTES.toMillis(30), TimeUnit.MINUTES.toMillis(60)
    ).inOrder()
  }

  @Test
  fun testRunPeriodicWork_fiveMinuteInterval_advanceTimeByTwentyMinutes_runsEveryFifteenMinutes() {
    testDriver.initializeWorkManager()
    val startTimeMs = fakeOppiaClock.getCurrentTimeMs()

    testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK, repeatIntervalMins = 5)
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(20))

    // The driver follows the interval that WorkManager actually uses for the job.
    assertThat(workerRuns.map { it.timeMs - startTimeMs })
      .containsExactly(0L, TimeUnit.MINUTES.toMillis(15))
      .inOrder()
  }

  @Test
  fun testRunPeriodicWork_twoJobsWithDifferentIntervals_runsEachJobAtItsOwnInterval() {
    testDriver.initializeWorkManager()
    val startTimeMs = fakeOppiaClock.getCurrentTimeMs()

    testDriver.runPeriodicWork(
      FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK, repeatIntervalMins = 15
    )
    testDriver.runPeriodicWork(
      FakeOppiaWorker.WORKER_NAME, OTHER_SUCCEEDING_TASK, repeatIntervalMins = 20
    )
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(35))

    val firstJobRunTimes =
      workerRuns.filter { it.taskType == SUCCEEDING_TASK }.map { it.timeMs - startTimeMs }
    val secondJobRunTimes =
      workerRuns.filter { it.taskType == OTHER_SUCCEEDING_TASK }.map { it.timeMs - startTimeMs }
    assertThat(firstJobRunTimes).containsExactly(
      0L, TimeUnit.MINUTES.toMillis(15), TimeUnit.MINUTES.toMillis(30)
    ).inOrder()
    assertThat(secondJobRunTimes).containsExactly(0L, TimeUnit.MINUTES.toMillis(20)).inOrder()
  }

  @Test
  fun testRunPeriodicWork_cancelledJob_advanceUntilIdle_finishesWithoutRunningWorker() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, UnsupportedTaskType)
    // This never finishes if the driver keeps scheduling new runs for the cancelled job.
    testCoroutineDispatchers.advanceUntilIdle()

    assertThat(workerRuns).isEmpty()
    assertThat(monitor.state).isEqualTo(WorkInfo.State.CANCELLED)
  }

  @Test
  fun testRunPeriodicWork_cancelledAfterTwoRuns_advanceUntilIdle_doesNotRunWorkerAgain() {
    testDriver.initializeWorkManager()
    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(20))

    WorkManager.getInstance(context).cancelWorkById(monitor.id)
    // This never finishes if the driver keeps scheduling new runs for the cancelled job.
    testCoroutineDispatchers.advanceUntilIdle()

    assertThat(workerRuns).hasSize(2)
    assertThat(monitor.state).isEqualTo(WorkInfo.State.CANCELLED)
  }

  @Test
  fun testRunPeriodicWork_configOverride_advanceTimeByTwoIntervals_runsWorkerThreeTimes() {
    testDriver.initializeWorkManager(createRecordingConfiguration())

    testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(35))

    // Periodic runs follow the test dispatchers even when a custom configuration is used.
    assertThat(workerRuns).hasSize(3)
  }

  @Test
  fun testRunPeriodicWork_configOverrideAndClockMode_advanceTimeByInterval_runsAtIntervalOnClock() {
    testDriver.initializeWorkManager(
      createRecordingConfiguration(), autoSetModeUptimeMillisClockMode = true
    )
    val startTimeMs = fakeOppiaClock.getCurrentTimeMs()

    testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(20))

    assertThat(workerRuns.map { it.timeMs - startTimeMs })
      .containsExactly(0L, TimeUnit.MINUTES.toMillis(15))
      .inOrder()
  }

  /* Tests for lookUpPeriodicMonitor(). */

  @Test
  fun testLookUpPeriodicMonitor_jobNeverScheduled_throwsException() {
    testDriver.initializeWorkManager()

    val exception = assertThrows<IllegalStateException> {
      testDriver.lookUpPeriodicMonitor(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    }

    assertThat(exception)
      .hasMessageThat()
      .contains("Expected worker ID for unique worker: FakeOppiaWorker, SUCCEEDING_TASK.")
  }

  @Test
  fun testLookUpPeriodicMonitor_onlyOneOffWorkRun_throwsException() {
    testDriver.initializeWorkManager()
    testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    // One-off jobs are not unique work, so they cannot be looked up this way.
    assertThrows<IllegalStateException> {
      testDriver.lookUpPeriodicMonitor(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    }
  }

  @Test
  fun testLookUpPeriodicMonitor_scheduledJob_returnsSameMonitorAsRunPeriodicWork() {
    testDriver.initializeWorkManager()
    val runMonitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    val lookUpMonitor =
      testDriver.lookUpPeriodicMonitor(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(lookUpMonitor).isSameInstanceAs(runMonitor)
  }

  @Test
  fun testLookUpPeriodicMonitor_afterRedundantRequest_returnsOriginalMonitor() {
    testDriver.initializeWorkManager()
    val originalMonitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    val lookUpMonitor =
      testDriver.lookUpPeriodicMonitor(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(lookUpMonitor).isSameInstanceAs(originalMonitor)
  }

  @Test
  fun testLookUpPeriodicMonitor_jobScheduledOutsideDriver_returnsMonitorForJob() {
    testDriver.initializeWorkManager()
    workManagerScheduler.schedulePeriodicWorker(
      FakeOppiaWorker.WORKER_NAME,
      SUCCEEDING_TASK,
      repeatInterval = 20,
      intervalUnit = TimeUnit.MINUTES
    )

    val monitor = testDriver.lookUpPeriodicMonitor(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(monitor.isPeriodic).isTrue()
    assertThat(monitor.isRedundant).isFalse()
    assertThat(monitor.intervalDurationMs).isEqualTo(TimeUnit.MINUTES.toMillis(20))
  }

  @Test
  fun testLookUpPeriodicMonitor_finishedJob_returnsCancelledMonitor() {
    testDriver.initializeWorkManager()
    testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, UnsupportedTaskType)

    val monitor =
      testDriver.lookUpPeriodicMonitor(FakeOppiaWorker.WORKER_NAME, UnsupportedTaskType)

    assertThat(monitor.state).isEqualTo(WorkInfo.State.CANCELLED)
  }

  /* Tests for WorkerMonitor. */

  @Test
  fun testWorkerMonitor_state_jobCancelledAfterLookUp_returnsLatestState() {
    testDriver.initializeWorkManager()
    // The job cannot run until its constraints are met, and it is cancelled once it runs since its
    // task type is not supported.
    workManagerScheduler.schedulePeriodicWorker(
      FakeOppiaWorker.WORKER_NAME,
      UnsupportedTaskType,
      repeatInterval = 15,
      intervalUnit = TimeUnit.MINUTES
    )
    val monitor =
      testDriver.lookUpPeriodicMonitor(FakeOppiaWorker.WORKER_NAME, UnsupportedTaskType)
    val stateBeforeRun = monitor.state

    monitor.forceConstraintsMet()

    assertThat(stateBeforeRun).isEqualTo(WorkInfo.State.ENQUEUED)
    assertThat(monitor.state).isEqualTo(WorkInfo.State.CANCELLED)
  }

  @Test
  fun testWorkerMonitor_state_jobRemovedFromWorkManager_throwsException() {
    testDriver.initializeWorkManager()
    val monitor = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    // Pruning removes finished jobs from WorkManager's database.
    WorkManager.getInstance(context).pruneWork()
    testCoroutineDispatchers.runCurrent()

    val exception = assertThrows<IllegalStateException> { monitor.state }

    assertThat(exception)
      .hasMessageThat()
      .contains("Expected live WorkInfo to be available for worker: ${monitor.id}.")
  }

  @Test
  fun testWorkerMonitor_periodicJob_autoTrackConstraints_isFalseByDefault() {
    testDriver.initializeWorkManager()

    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    assertThat(monitor.autoTrackConstraints).isFalse()
  }

  @Test
  fun testWorkerMonitor_periodicJob_forceConstraintsMet_enablesAutoTrackConstraints() {
    testDriver.initializeWorkManager()
    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    monitor.forceConstraintsMet()

    assertThat(monitor.autoTrackConstraints).isTrue()
  }

  @Test
  fun testWorkerMonitor_periodicJob_autoTrackDisabled_forceConstraintsMet_keepsItDisabled() {
    testDriver.initializeWorkManager()
    val monitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    monitor.autoTrackConstraints = false

    monitor.forceConstraintsMet()

    assertThat(monitor.autoTrackConstraints).isFalse()
  }

  @Test
  fun testWorkerMonitor_oneOffJob_forceConstraintsMet_keepsAutoTrackConstraintsDisabled() {
    testDriver.initializeWorkManager()
    val monitor = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    monitor.forceConstraintsMet()

    // Auto-tracking only applies to periodic jobs, and a finished one-off job should not run again.
    assertThat(monitor.autoTrackConstraints).isFalse()
    assertThat(workerRuns).hasSize(1)
  }

  @Test
  fun testWorkerMonitor_oneOffJob_setAutoTrackConstraints_throwsException() {
    testDriver.initializeWorkManager()
    val monitor = testDriver.runOneOffWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    val exception = assertThrows<IllegalStateException> { monitor.autoTrackConstraints = true }

    assertThat(exception)
      .hasMessageThat()
      .contains("It doesn't make sense to set auto-constraints for a one-off job.")
  }

  @Test
  fun testWorkerMonitor_redundantPeriodicJob_setAutoTrackConstraints_throwsException() {
    testDriver.initializeWorkManager()
    testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    val redundantMonitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    val exception =
      assertThrows<IllegalStateException> { redundantMonitor.autoTrackConstraints = true }

    assertThat(exception)
      .hasMessageThat()
      .contains("Cannot override auto-tracking on a redundant monitor.")
  }

  @Test
  fun testWorkerMonitor_redundantPeriodicJob_forceConstraintsMet_throwsException() {
    testDriver.initializeWorkManager()
    testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
    val redundantMonitor = testDriver.runPeriodicWork(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)

    val exception = assertThrows<IllegalStateException> { redundantMonitor.forceConstraintsMet() }

    assertThat(exception)
      .hasMessageThat()
      .contains("Cannot override auto-tracking on a redundant monitor.")
  }

  @Test
  fun testWorkerMonitor_constrainedPeriodicJob_returnsMonitorWithConstraints() {
    testDriver.initializeWorkManager()

    val monitor = scheduleConstrainedPeriodicWork()

    assertThat(monitor.requiredNetworkType).isEqualTo(NetworkType.CONNECTED)
    assertThat(monitor.requiresBatteryNotLow).isTrue()
  }

  @Test
  fun testWorkerMonitor_constrainedPeriodicJob_constraintsNotMet_doesNotRunWorker() {
    testDriver.initializeWorkManager()
    val monitor = scheduleConstrainedPeriodicWork()

    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(35))

    assertThat(workerRuns).isEmpty()
    assertThat(monitor.state).isEqualTo(WorkInfo.State.ENQUEUED)
  }

  @Test
  fun testWorkerMonitor_constrainedPeriodicJob_forceConstraintsMet_runsWorkerAtEachInterval() {
    testDriver.initializeWorkManager()
    val startTimeMs = fakeOppiaClock.getCurrentTimeMs()
    val monitor = scheduleConstrainedPeriodicWork()

    monitor.forceConstraintsMet()
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(35))

    // The constraints are met again automatically at each interval since auto-tracking is enabled
    // by the first forceConstraintsMet() call.
    assertThat(workerRuns.map { it.timeMs - startTimeMs }).containsExactly(
      0L, TimeUnit.MINUTES.toMillis(15), TimeUnit.MINUTES.toMillis(30)
    ).inOrder()
    assertThat(monitor.state).isEqualTo(WorkInfo.State.ENQUEUED)
  }

  @Test
  fun testWorkerMonitor_constrainedPeriodicJob_autoTrackDisabled_forceConstraintsMet_runsOnce() {
    testDriver.initializeWorkManager()
    val monitor = scheduleConstrainedPeriodicWork()
    monitor.autoTrackConstraints = false

    monitor.forceConstraintsMet()
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(35))

    // Without auto-tracking, the constraints are not met again for the later runs.
    assertThat(workerRuns).hasSize(1)
    assertThat(monitor.state).isEqualTo(WorkInfo.State.ENQUEUED)
  }

  @Test
  fun testWorkerMonitor_constrainedPeriodicJob_autoTrackEnabled_runsWorkerFromFirstInterval() {
    testDriver.initializeWorkManager()
    val startTimeMs = fakeOppiaClock.getCurrentTimeMs()
    val monitor = scheduleConstrainedPeriodicWork()

    monitor.autoTrackConstraints = true
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(35))

    // The job does not run right away since auto-tracking only meets constraints at each interval.
    assertThat(workerRuns.map { it.timeMs - startTimeMs })
      .containsExactly(TimeUnit.MINUTES.toMillis(15), TimeUnit.MINUTES.toMillis(30))
      .inOrder()
  }

  private fun scheduleConstrainedPeriodicWork(): OppiaWorkManagerTestDriver.WorkerMonitor {
    // The production scheduler always adds battery and (by default) network constraints.
    workManagerScheduler.schedulePeriodicWorker(
      FakeOppiaWorker.WORKER_NAME,
      SUCCEEDING_TASK,
      repeatInterval = 15,
      intervalUnit = TimeUnit.MINUTES
    )
    return testDriver.lookUpPeriodicMonitor(FakeOppiaWorker.WORKER_NAME, SUCCEEDING_TASK)
  }

  private fun createRecordingConfiguration(): Configuration {
    // This records each worker that is requested so that tests can tell that the override was
    // actually used. SynchronousExecutor keeps WorkManager's own operations deterministic.
    return Configuration.Builder()
      .setExecutor(SynchronousExecutor())
      .setTaskExecutor(SynchronousExecutor())
      .setWorkerFactory(object : WorkerFactory() {
        override fun createWorker(
          appContext: Context,
          workerClassName: String,
          workerParameters: WorkerParameters
        ): ListenableWorker {
          requestedWorkerClassNames += workerClassName
          return bootstrapOppiaWorkerFactory.createBootstrapWorker(
            workerClassName, workerParameters
          )
        }
      })
      .build()
  }

  private fun setUpTestApplicationComponent() {
    ApplicationProvider.getApplicationContext<TestApplication>().inject(this)
  }

  companion object {
    val workerRuns = CopyOnWriteArrayList<WorkerRun>()
  }

  /** A single run of [FakeOppiaWorker], with the time it ran according to [FakeOppiaClock]. */
  data class WorkerRun(val taskType: FakeOppiaWorker.TaskType, val timeMs: Long)

  @Module
  interface TestModule {
    @Binds fun bindApplicationContext(application: Application): Context
  }

  @Module
  interface TestWorkManagerModule {
    @Binds
    @IntoMap
    @StringKey(FakeOppiaWorker.WORKER_NAME)
    fun provideFakeOppiaWorkerFactory(factory: FakeOppiaWorker.Factory): OppiaWorker.Factory<*>
  }

  // TODO(#89): Move this to a common test application component.
  @Singleton
  @Component(
    modules = [
      TestModule::class, RobolectricModule::class, TestDispatcherModule::class,
      FakeOppiaClockModule::class, TestWorkManagerModule::class,
      LocaleProdModule::class,
      LoggerModule::class,
      TestPlatformParameterModule::class,
      AssetModule::class,
      DebugLogReportingModule::class
    ]
  )
  interface TestApplicationComponent : DispatcherInjector, PlatformParameterControllerInjector {
    @Component.Builder
    interface Builder {
      @BindsInstance
      fun setApplication(application: Application): Builder
      fun build(): TestApplicationComponent
    }

    fun inject(test: OppiaWorkManagerTestDriverTest)
  }

  class TestApplication :
    Application(), DispatcherInjectorProvider, PlatformParameterControllerInjectorProvider {
    private val component: TestApplicationComponent by lazy {
      DaggerOppiaWorkManagerTestDriverTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build()
    }

    fun inject(test: OppiaWorkManagerTestDriverTest) {
      component.inject(test)
    }

    override fun getDispatcherInjector() = component
    override fun getPlatformParameterControllerInjector() = component
  }

  class FakeOppiaWorker private constructor(
    private val fakeOppiaClock: FakeOppiaClock
  ) : OppiaWorker<FakeOppiaWorker.TaskType> {
    enum class TaskType(override val persistentName: String) : OppiaWorker.TaskType {
      SUCCEEDING_TASK("succeeding_task"),
      OTHER_SUCCEEDING_TASK("other_succeeding_task"),
      FAILING_TASK("failing_task")
    }

    override suspend fun doWork(taskType: TaskType): OppiaWorker.Result {
      workerRuns += WorkerRun(taskType, fakeOppiaClock.getCurrentTimeMs())
      return when (taskType) {
        SUCCEEDING_TASK, OTHER_SUCCEEDING_TASK -> OppiaWorker.Result.SUCCESS
        FAILING_TASK -> OppiaWorker.Result.FAILURE
      }
    }

    class Factory @Inject constructor(
      private val fakeOppiaClock: FakeOppiaClock
    ) : OppiaWorker.Factory<TaskType> {
      override val supportedTaskTypes: List<TaskType> = TaskType.values().toList()

      override fun createWorker(): OppiaWorker<TaskType> = FakeOppiaWorker(fakeOppiaClock)
    }

    companion object {
      const val WORKER_NAME = "FakeOppiaWorker"
    }
  }

  /** A task type that is not supported by any worker. */
  private object UnsupportedTaskType : OppiaWorker.TaskType {
    override val persistentName = "unsupported_task"
  }

  /** A [ListenableWorker] that is not run through [BootstrapOppiaWorker]. */
  private class FakeListenableWorker(
    appContext: Context,
    workerParams: WorkerParameters
  ) : ListenableWorker(appContext, workerParams) {
    override fun startWork(): ListenableFuture<Result> = error("Not expected to be run.")
  }
}
