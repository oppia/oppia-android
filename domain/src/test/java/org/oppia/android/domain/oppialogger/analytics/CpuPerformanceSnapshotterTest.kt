package org.oppia.android.domain.oppialogger.analytics

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.BindsInstance
import dagger.Component
import dagger.Module
import dagger.Provides
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.app.model.OppiaMetricLog.LoggableMetric.LoggableMetricTypeCase.CPU_USAGE_METRIC
import org.oppia.android.app.model.ScreenName
import org.oppia.android.domain.oppialogger.EventLogStorageCacheSize
import org.oppia.android.domain.oppialogger.ExceptionLogStorageCacheSize
import org.oppia.android.domain.oppialogger.LoggingIdentifierModule
import org.oppia.android.domain.oppialogger.PerformanceMetricsLogStorageCacheSize
import org.oppia.android.domain.platformparameter.PlatformParameterSingletonModule
import org.oppia.android.testing.FakeExceptionLogger
import org.oppia.android.testing.FakePerformanceMetricAssessor
import org.oppia.android.testing.FakePerformanceMetricsEventLogger
import org.oppia.android.testing.TestLogReportingModule
import org.oppia.android.testing.assertThrows
import org.oppia.android.testing.logging.SyncStatusTestModule
import org.oppia.android.testing.platformparameter.TestPlatformParameterModule
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.TestCoroutineDispatchers
import org.oppia.android.testing.threading.TestDispatcherModule
import org.oppia.android.testing.time.FakeOppiaClock
import org.oppia.android.testing.time.FakeOppiaClockModule
import org.oppia.android.util.caching.AssetModule
import org.oppia.android.util.data.DataProvidersInjector
import org.oppia.android.util.data.DataProvidersInjectorProvider
import org.oppia.android.util.locale.LocaleProdModule
import org.oppia.android.util.logging.EnableConsoleLog
import org.oppia.android.util.logging.EnableFileLog
import org.oppia.android.util.logging.GlobalLogLevel
import org.oppia.android.util.logging.LogLevel
import org.oppia.android.util.logging.performancemetrics.PerformanceMetricsAssessor.AppIconification.APP_IN_BACKGROUND
import org.oppia.android.util.logging.performancemetrics.PerformanceMetricsAssessor.AppIconification.APP_IN_FOREGROUND
import org.oppia.android.util.logging.performancemetrics.PerformanceMetricsAssessor.AppIconification.UNINITIALIZED
import org.oppia.android.util.networking.NetworkConnectionUtilDebugModule
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowLog
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val TEST_CPU_USAGE_ONE = 0.07192
private const val TEST_CPU_USAGE_TWO = 0.32192

/** Tests for [CpuPerformanceSnapshotter]. */
// FunctionName: test names are conventionally named with underscores.
@Suppress("FunctionName")
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(application = CpuPerformanceSnapshotterTest.TestApplication::class)
class CpuPerformanceSnapshotterTest {

  @Inject
  lateinit var cpuPerformanceSnapshotter: CpuPerformanceSnapshotter
  @Inject
  lateinit var fakePerformanceMetricsEventLogger: FakePerformanceMetricsEventLogger
  @Inject
  lateinit var testCoroutineDispatchers: TestCoroutineDispatchers
  @Inject
  lateinit var fakePerformanceMetricAssessor: FakePerformanceMetricAssessor
  @Inject
  lateinit var fakeOppiaClock: FakeOppiaClock
  @Inject
  lateinit var fakeExceptionLogger: FakeExceptionLogger

  @field:[JvmField Inject ForegroundCpuLoggingTimePeriodMillis]
  var foregroundCpuLoggingTimePeriodMillis: Long = Long.MIN_VALUE

  @field:[JvmField Inject BackgroundCpuLoggingTimePeriodMillis]
  var backgroundCpuLoggingTimePeriodMillis: Long = Long.MIN_VALUE

  @field:[JvmField Inject InitialIconificationCutOffTimePeriodMillis]
  var initialIconificationCutOffTimePeriodMillis: Long = Long.MIN_VALUE

  private val uncaughtExceptions = CopyOnWriteArrayList<Throwable>()
  private var previousUncaughtExceptionHandler: Thread.UncaughtExceptionHandler? = null

  @Before
  fun setUp() {
    // Exceptions that escape a background coroutine would crash the app, but they do not fail tests
    // on their own, so they are collected here to be verified explicitly.
    previousUncaughtExceptionHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { _, exception -> uncaughtExceptions += exception }
    TestPlatformParameterModule.forceEnablePerformanceMetricsCollection(true)
    setUpTestApplicationComponent()
  }

  @After
  fun tearDown() {
    Thread.setDefaultUncaughtExceptionHandler(previousUncaughtExceptionHandler)
    TestPlatformParameterModule.reset()
  }

  @Test
  fun testSnapshotter_updateIconificationToBackground_logsCpuUsageInBackgroundState() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    fakePerformanceMetricAssessor.setRelativeCpuUsage(TEST_CPU_USAGE_ONE)
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_BACKGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(backgroundCpuLoggingTimePeriodMillis)

    val event = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvent()

    assertThat(event.loggableMetric.loggableMetricTypeCase).isEqualTo(CPU_USAGE_METRIC)
    assertThat(event.loggableMetric.cpuUsageMetric.cpuUsageMetric).isEqualTo(TEST_CPU_USAGE_ONE)
    assertThat(event.currentScreen).isEqualTo(ScreenName.BACKGROUND_SCREEN)
  }

  @Test
  fun testSnapshotter_updateIconificationToForeground_logsCpuUsageInForegroundState() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    fakePerformanceMetricAssessor.setRelativeCpuUsage(TEST_CPU_USAGE_ONE)
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(foregroundCpuLoggingTimePeriodMillis)

    val event = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvent()

    assertThat(event.loggableMetric.loggableMetricTypeCase).isEqualTo(CPU_USAGE_METRIC)
    assertThat(event.loggableMetric.cpuUsageMetric.cpuUsageMetric).isEqualTo(TEST_CPU_USAGE_ONE)
    assertThat(event.currentScreen).isEqualTo(ScreenName.FOREGROUND_SCREEN)
  }

  @Test
  fun testSnapshotter_moveToForeground_moveToBackground_logsSequentially() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_BACKGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(backgroundCpuLoggingTimePeriodMillis)
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()

    val count = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val latestEvents =
      fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(count)
    // Event that got logged on third update call.
    val latestEvent = latestEvents[count - 1]
    // Event that got logged after time advancement.
    val secondLatestEvent = latestEvents[count - 2]
    // Event that got logged on second update call.
    val thirdLatestEvent = latestEvents[count - 3]

    assertThat(latestEvent.currentScreen).isEqualTo(ScreenName.BACKGROUND_SCREEN)
    assertThat(secondLatestEvent.currentScreen).isEqualTo(ScreenName.BACKGROUND_SCREEN)
    assertThat(thirdLatestEvent.currentScreen).isEqualTo(ScreenName.FOREGROUND_SCREEN)
  }

  @Test
  fun testSnapshotter_moveToForegorund_logsCpuUsage_logsCpuUsageAfterCorrectDelay() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    fakePerformanceMetricAssessor.setRelativeCpuUsage(TEST_CPU_USAGE_ONE)
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(foregroundCpuLoggingTimePeriodMillis)
    val firstEvent = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvent()

    fakePerformanceMetricAssessor.setRelativeCpuUsage(TEST_CPU_USAGE_TWO)
    testCoroutineDispatchers.advanceTimeBy(foregroundCpuLoggingTimePeriodMillis)
    val latestEvent = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvent()

    assertThat(latestEvent.isInitialized).isTrue()
    assertThat(latestEvent.currentScreen).isEqualTo(ScreenName.FOREGROUND_SCREEN)
    // Verifying that a CPU usage metric is logged after delay.
    assertThat(latestEvent.loggableMetric.cpuUsageMetric.cpuUsageMetric)
      .isWithin(1e-5).of(TEST_CPU_USAGE_TWO)
    // Verifying that the logged CPU usage metric does not equal to the previously logged metric.
    assertThat(latestEvent.loggableMetric.cpuUsageMetric.cpuUsageMetric)
      .isNotWithin(1e-5).of(firstEvent.loggableMetric.cpuUsageMetric.cpuUsageMetric)
  }

  @Test
  fun testSnapshotter_moveToFg_logsCpuUsage_failsToLogSecondCpuLogBeforeCorrectDelay() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    fakePerformanceMetricsEventLogger.clearAllPerformanceMetricsEvents()

    val timePeriodLessThanFgCpuLoggingTimePeriod = foregroundCpuLoggingTimePeriodMillis - 1000
    testCoroutineDispatchers.advanceTimeBy(timePeriodLessThanFgCpuLoggingTimePeriod)

    val eventCount = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(eventCount)
    assertThat(events).isEmpty()
  }

  @Test
  fun testSnapshotter_moveToBackgorund_logsCpuUsage_logsCpuUsageAfterCorrectDelay() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    fakePerformanceMetricAssessor.setRelativeCpuUsage(TEST_CPU_USAGE_ONE)
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_BACKGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(backgroundCpuLoggingTimePeriodMillis)
    val firstEvent = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvent()

    fakePerformanceMetricAssessor.setRelativeCpuUsage(TEST_CPU_USAGE_TWO)
    testCoroutineDispatchers.advanceTimeBy(backgroundCpuLoggingTimePeriodMillis)
    val latestEvent = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvent()

    assertThat(latestEvent.isInitialized).isTrue()
    assertThat(latestEvent.currentScreen).isEqualTo(ScreenName.BACKGROUND_SCREEN)
    // Verifying that a CPU usage metric is logged after delay.
    assertThat(latestEvent.loggableMetric.cpuUsageMetric.cpuUsageMetric)
      .isWithin(1e-5).of(TEST_CPU_USAGE_TWO)
    // Verifying that the logged CPU usage metric does not equal to the previously logged metric.
    assertThat(latestEvent.loggableMetric.cpuUsageMetric.cpuUsageMetric)
      .isNotWithin(1e-5).of(firstEvent.loggableMetric.cpuUsageMetric.cpuUsageMetric)
  }

  @Test
  fun testSnapshotter_moveToBg_logsCpuUsage_failsToLogSecondCpuLogBeforeCorrectDelay() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_BACKGROUND)
    testCoroutineDispatchers.runCurrent()
    fakePerformanceMetricsEventLogger.clearAllPerformanceMetricsEvents()

    val timePeriodLessThanBgCpuLoggingTimePeriod = backgroundCpuLoggingTimePeriodMillis - 1000
    testCoroutineDispatchers.advanceTimeBy(timePeriodLessThanBgCpuLoggingTimePeriod)

    val eventCount = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(eventCount)
    assertThat(events).isEmpty()
  }

  @Test
  fun testSnapshotter_moveToBg_logsCpuUsage_moveToFg_logsTailEventBeforeNewEvent() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_BACKGROUND)
    testCoroutineDispatchers.runCurrent()
    fakePerformanceMetricsEventLogger.clearAllPerformanceMetricsEvents()

    val timePeriodLessThanBgCpuLoggingTimePeriod = backgroundCpuLoggingTimePeriodMillis - 1000
    testCoroutineDispatchers.advanceTimeBy(timePeriodLessThanBgCpuLoggingTimePeriod)
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()

    val latestEventCount = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val latestEvents =
      fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(latestEventCount)

    assertThat(latestEvents[latestEventCount - 1].currentScreen)
      .isEqualTo(ScreenName.BACKGROUND_SCREEN)
  }

  @Test
  fun testSnapshotter_logCpuUsage_correctCpuUsageValueIsLogged() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    fakePerformanceMetricAssessor.setRelativeCpuUsage(TEST_CPU_USAGE_ONE)
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(foregroundCpuLoggingTimePeriodMillis)

    val latestEvent = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvent()

    assertThat(latestEvent.loggableMetric.cpuUsageMetric.cpuUsageMetric)
      .isWithin(1e-5).of(TEST_CPU_USAGE_ONE)
  }

  @Test
  fun testSnapshotter_relativeCpuUsageEqualsNull_doesNotLogCpuUsage() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    fakePerformanceMetricAssessor.setRelativeCpuUsage(null)
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()

    val eventCount = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(eventCount)
    assertThat(events).isEmpty()
  }

  @Test
  fun testSnapshotter_inited_moveToForegroundBeforeCutOff_logsCpuUsageInForegroundAfterDelay() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    testCoroutineDispatchers.runCurrent()
    // Clearing up all app startup performance metrics: apk size and storage usage.
    fakePerformanceMetricsEventLogger.clearAllPerformanceMetricsEvents()
    testCoroutineDispatchers.advanceTimeBy(1000)
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(foregroundCpuLoggingTimePeriodMillis)

    val count = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(count)
    assertThat(events).hasSize(1)
    assertThat(events.single().currentScreen).isEqualTo(ScreenName.FOREGROUND_SCREEN)
  }

  @Test
  fun testSnapshotter_moveToFgBeforeCutOff_moveToBgBeforeDelayEnds_logsInFg_logsInBgAfterDelay() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    testCoroutineDispatchers.runCurrent()
    // Clearing up all app startup performance metrics: apk size and storage usage.
    fakePerformanceMetricsEventLogger.clearAllPerformanceMetricsEvents()
    testCoroutineDispatchers.advanceTimeBy(1000)
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(2))
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_BACKGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(backgroundCpuLoggingTimePeriodMillis)

    val count = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(count)
    assertThat(events).hasSize(2)
    assertThat(events[0].currentScreen).isEqualTo(ScreenName.FOREGROUND_SCREEN)
    assertThat(events[1].currentScreen).isEqualTo(ScreenName.BACKGROUND_SCREEN)
  }

  @Test
  fun testSnapshotter_moveToFgBeforeCutOff_moveToBgAfterFirstDelay_logsCpuWithCorrectIcon() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    testCoroutineDispatchers.runCurrent()
    // Clearing up all app startup performance metrics: apk size and storage usage.
    fakePerformanceMetricsEventLogger.clearAllPerformanceMetricsEvents()
    testCoroutineDispatchers.advanceTimeBy(1000)
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(foregroundCpuLoggingTimePeriodMillis)
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(1))
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_BACKGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(backgroundCpuLoggingTimePeriodMillis)

    val count = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(count)
    assertThat(events).hasSize(3)
    assertThat(events[0].currentScreen).isEqualTo(ScreenName.FOREGROUND_SCREEN)
    assertThat(events[1].currentScreen).isEqualTo(ScreenName.FOREGROUND_SCREEN)
    assertThat(events[2].currentScreen).isEqualTo(ScreenName.BACKGROUND_SCREEN)
  }

  @Test
  fun testSnapshotter_inited_setsIconificationToBgAfterCutOff_logsCpuInBgAfterCorrectDelay() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    testCoroutineDispatchers.runCurrent()
    // Clearing up all app startup performance metrics: apk size and storage usage.
    fakePerformanceMetricsEventLogger.clearAllPerformanceMetricsEvents()
    testCoroutineDispatchers.advanceTimeBy(
      initialIconificationCutOffTimePeriodMillis + backgroundCpuLoggingTimePeriodMillis
    )

    val count = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(count)
    assertThat(events).hasSize(1)
    assertThat(events[0].currentScreen).isEqualTo(ScreenName.BACKGROUND_SCREEN)
  }

  @Test
  fun testSnapshotter_inited_setsIconToBgAfterCutOff_moveToFgAndLogsCpuInBg_logsCpuInFg() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    testCoroutineDispatchers.runCurrent()
    // Clearing up all app startup performance metrics: apk size and storage usage.
    fakePerformanceMetricsEventLogger.clearAllPerformanceMetricsEvents()
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.MINUTES.toMillis(5))
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(foregroundCpuLoggingTimePeriodMillis)

    val count = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(count)
    assertThat(events).hasSize(2)
    assertThat(events[0].currentScreen).isEqualTo(ScreenName.BACKGROUND_SCREEN)
    assertThat(events[1].currentScreen).isEqualTo(ScreenName.FOREGROUND_SCREEN)
  }

  @Test
  fun testSnapshotter_setsIconToBgAfterCutOff_logsCpuInBg_moveToFgAndLogsCpuInBg_logsCpuInFg() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    testCoroutineDispatchers.runCurrent()
    // Clearing up all app startup performance metrics: apk size and storage usage.
    fakePerformanceMetricsEventLogger.clearAllPerformanceMetricsEvents()
    testCoroutineDispatchers.advanceTimeBy(
      backgroundCpuLoggingTimePeriodMillis + TimeUnit.MINUTES.toMillis(
        3
      )
    )
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(foregroundCpuLoggingTimePeriodMillis)

    val count = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(count)
    assertThat(events).hasSize(3)
    assertThat(events[0].currentScreen).isEqualTo(ScreenName.BACKGROUND_SCREEN)
    assertThat(events[1].currentScreen).isEqualTo(ScreenName.BACKGROUND_SCREEN)
    assertThat(events[2].currentScreen).isEqualTo(ScreenName.FOREGROUND_SCREEN)
  }

  @Test
  fun testSnapshotter_updateIconification_withoutInitialization_doesNotLogAnyCpuUsage() {
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_BACKGROUND)
    testCoroutineDispatchers.runCurrent()

    val eventCount = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(eventCount)
    assertThat(events).isEmpty()
  }

  @Test
  fun testSnapshotter_updateToUninitializedIcon_withoutInitializingSnapshotter_noCpuLogExists() {
    cpuPerformanceSnapshotter.updateAppIconification(UNINITIALIZED)
    testCoroutineDispatchers.runCurrent()

    val eventCount = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(eventCount)
    assertThat(events).isEmpty()
  }

  @Test
  fun testSnapshotter_updateToUninitializedIcon_withInitializedSnapshotter_noCpuLogExists() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    cpuPerformanceSnapshotter.updateAppIconification(UNINITIALIZED)
    testCoroutineDispatchers.runCurrent()

    val eventCount = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(eventCount)
    assertThat(events).isEmpty()
  }

  @Test
  fun testSnapshotter_withoutInitializing_doesNotLogEventAfterAutomaticBackgroundIconDelay() {
    testCoroutineDispatchers.advanceTimeBy(
      initialIconificationCutOffTimePeriodMillis + backgroundCpuLoggingTimePeriodMillis
    )

    val eventCount = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(eventCount)
    assertThat(events).isEmpty()
  }

  @Test
  fun testSnapshotter_withoutInitializing_updateIconToFg_doesNotLogEventAfterFgIconDelay() {
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(foregroundCpuLoggingTimePeriodMillis)

    val eventCount = fakePerformanceMetricsEventLogger.getPerformanceMetricsEventListCount()
    val events = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvents(eventCount)
    assertThat(events).isEmpty()
  }

  @Test
  fun testSnapshotter_initializeOnce_initializeAgain_throwsErrorOnReinitialization() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()

    val exception = assertThrows<IllegalArgumentException>() {
      cpuPerformanceSnapshotter.initialiseSnapshotter()
    }

    assertThat(exception).hasMessageThat()
      .contains("CpuPerformanceSnapshotter: Class has already been initialized.")
  }

  @Test
  fun testSnapshotter_loggingCpuUsageFails_logsErrorWithoutCrashing() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    fakePerformanceMetricAssessor.setRelativeCpuUsage(TEST_CPU_USAGE_ONE)
    fakePerformanceMetricsEventLogger.setFailure(IllegalStateException("Failure"))

    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(foregroundCpuLoggingTimePeriodMillis)

    assertThat(uncaughtExceptions).isEmpty()
    val errorLogs = ShadowLog.getLogsForTag("CpuPerformanceSnapshotter").map { it.msg }
    assertThat(errorLogs.any { it.contains("Failure while processing command") }).isTrue()
    assertThat(fakeExceptionLogger.getMostRecentException()).hasMessageThat().isEqualTo("Failure")
  }

  @Test
  fun testSnapshotter_loggingCpuUsageFails_thenSucceeds_logsLaterCpuUsage() {
    cpuPerformanceSnapshotter.initialiseSnapshotter()
    fakePerformanceMetricAssessor.setRelativeCpuUsage(TEST_CPU_USAGE_ONE)
    fakePerformanceMetricsEventLogger.setFailure(IllegalStateException("Failure"))
    cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    testCoroutineDispatchers.runCurrent()
    testCoroutineDispatchers.advanceTimeBy(foregroundCpuLoggingTimePeriodMillis)

    fakePerformanceMetricsEventLogger.setFailure(null)
    fakePerformanceMetricAssessor.setRelativeCpuUsage(TEST_CPU_USAGE_TWO)
    testCoroutineDispatchers.advanceTimeBy(foregroundCpuLoggingTimePeriodMillis)

    val event = fakePerformanceMetricsEventLogger.getMostRecentPerformanceMetricsEvent()
    assertThat(event.loggableMetric.cpuUsageMetric.cpuUsageMetric).isEqualTo(TEST_CPU_USAGE_TWO)
  }

  private fun setUpTestApplicationComponent() {
    ApplicationProvider.getApplicationContext<TestApplication>().inject(this)
  }

  // TODO(#89): Move this to a common test application component.
  @Module
  class TestModule {
    @Provides
    @Singleton
    fun provideContext(application: Application): Context {
      return application
    }

    // TODO(#59): Either isolate these to their own shared test module, or use the real logging
    // module in tests to avoid needing to specify these settings for tests.
    @EnableConsoleLog
    @Provides
    fun provideEnableConsoleLog(): Boolean = true

    @EnableFileLog
    @Provides
    fun provideEnableFileLog(): Boolean = false

    @GlobalLogLevel
    @Provides
    fun provideGlobalLogLevel(): LogLevel = LogLevel.VERBOSE
  }

  @Module
  class TestLogStorageModule {

    @Provides
    @EventLogStorageCacheSize
    fun provideEventLogStorageCacheSize(): Int = 2

    @Provides
    @PerformanceMetricsLogStorageCacheSize
    fun providePerformanceMetricsLogStorageCacheSize(): Int = 5

    @Provides
    @ExceptionLogStorageCacheSize
    fun provideExceptionLogStorageCacheSize(): Int = 2
  }

  // TODO(#89): Move this to a common test application component.
  @Singleton
  @Component(
    modules = [
      ApplicationLifecycleModule::class,
      AssetModule::class,
      CpuPerformanceSnapshotterModule::class,
      FakeOppiaClockModule::class,
      LocaleProdModule::class,
      LoggingIdentifierModule::class,
      NetworkConnectionUtilDebugModule::class,
      PlatformParameterSingletonModule::class,
      RobolectricModule::class,
      SyncStatusTestModule::class,
      TestDispatcherModule::class,
      TestLogReportingModule::class,
      TestLogStorageModule::class,
      TestModule::class,
      TestPlatformParameterModule::class
    ]
  )
  interface TestApplicationComponent : DataProvidersInjector {
    @Component.Builder
    interface Builder {
      @BindsInstance
      fun setApplication(application: Application): Builder
      fun build(): TestApplicationComponent
    }

    fun inject(cpuPerformanceSnapshotterTest: CpuPerformanceSnapshotterTest)
  }

  class TestApplication : Application(), DataProvidersInjectorProvider {
    private val component: TestApplicationComponent by lazy {
      DaggerCpuPerformanceSnapshotterTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build()
    }

    fun inject(cpuPerformanceSnapshotterTest: CpuPerformanceSnapshotterTest) {
      component.inject(cpuPerformanceSnapshotterTest)
    }

    override fun getDataProvidersInjector(): DataProvidersInjector = component
  }
}
