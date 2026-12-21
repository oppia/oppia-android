package org.oppia.android.domain.oppialogger.analytics

import org.oppia.android.app.model.LegacyProfileId
import org.oppia.android.app.model.ScreenName
import org.oppia.android.app.model.ScreenName.BACKGROUND_SCREEN
import org.oppia.android.app.model.ScreenName.FOREGROUND_SCREEN
import org.oppia.android.domain.oppialogger.LoggingIdentifierController
import org.oppia.android.domain.oppialogger.OppiaLogger
import org.oppia.android.domain.profile.ProfileManagementController
import org.oppia.android.util.logging.performancemetrics.PerformanceMetricsAssessor.AppIconification.APP_IN_BACKGROUND
import org.oppia.android.util.logging.performancemetrics.PerformanceMetricsAssessor.AppIconification.APP_IN_FOREGROUND
import org.oppia.android.util.platformparameter.EnablePerformanceMetricsCollection
import org.oppia.android.util.platformparameter.PlatformParameterValue
import org.oppia.android.util.profile.toLegacyProfileId
import org.oppia.android.util.threading.BackgroundTaskRunner
import javax.inject.Inject
import javax.inject.Singleton

/** Logger for major application and activity lifecycle changes. */
@Singleton
class ApplicationLifecycleLogger @Inject constructor(
  private val loggingIdentifierController: LoggingIdentifierController,
  private val learnerAnalyticsLogger: LearnerAnalyticsLogger,
  private val profileManagementController: ProfileManagementController,
  private val oppiaLogger: OppiaLogger,
  private val performanceMetricsLogger: PerformanceMetricsLogger,
  private val featureFlagsLogger: FeatureFlagsLogger,
  private val performanceMetricsController: PerformanceMetricsController,
  private val cpuPerformanceSnapshotter: CpuPerformanceSnapshotter,
  @LearnerAnalyticsInactivityLimitMillis private val inactivityLimitMillis: Long,
  private val backgroundTaskRunner: BackgroundTaskRunner,
  @EnablePerformanceMetricsCollection
  private val enablePerformanceMetricsCollection: PlatformParameterValue<Boolean>,
  private val analyticsController: AnalyticsController
) {

  private var isStartupLatencyLogged: Boolean = false
  private var currentScreen: ScreenName = ScreenName.SCREEN_NAME_UNSPECIFIED
  private val foregroundBackgroundRecordKeeper by lazy { ForegroundBackgroundRecordKeeper() }

  /**
   * Returns the current active UI screen that's visible to the user.
   *
   * A few exceptions:
   * [BACKGROUND_SCREEN] is returned when the UI is inactive or when the app is backgrounded.
   * [FOREGROUND_SCREEN] is never returned.
   * [SCREEN_NAME_UNSPECIFIED] is the default value for [currentScreen] and is returned until a
   * currentScreen value has been set by the launcher activity's onResume method.
   */
  fun getCurrentScreen(): ScreenName = currentScreen

  /**
   * Creates logs pertinent to when the application is first opened.
   *
   * Note that this should be called whenever the application opens including for background cases
   * like workers.
   *
   * @param appStartTimeMillis the system time, in milliseconds, when the application finished
   *     early initialization
   */
  fun recordAppOpened(appStartTimeMillis: Long) {
    logApplicationStartupMetrics(appStartTimeMillis)
    logAllFeatureFlags(appStartTimeMillis)
    if (enablePerformanceMetricsCollection.value) {
      cpuPerformanceSnapshotter.initialiseSnapshotter()
    }

    analyticsController.listenForConsoleErrorLogs()
    analyticsController.listenForNetworkCallLogs()
    analyticsController.listenForFailedNetworkCallLogs()
  }

  /**
   * Creates logs pertinent to when the app is made visible to the user.
   *
   * @param timestamp the system time, in milliseconds, when the app has been foregrounded
   */
  fun recordAppInForeground(timestamp: Long) {
    val timeSpentInBackgroundMs = foregroundBackgroundRecordKeeper.recordAppForegrounded(timestamp)
    if (timeSpentInBackgroundMs > inactivityLimitMillis) {
      loggingIdentifierController.updateSessionId()
    }
    if (enablePerformanceMetricsCollection.value) {
      cpuPerformanceSnapshotter.updateAppIconification(APP_IN_FOREGROUND)
    }
    performanceMetricsController.setAppInForeground()
    logAppLifecycleEventInBackground(learnerAnalyticsLogger::logAppInForeground, timestamp)
  }

  /**
   * Creates logs pertinent to when the app is made invisible to the user.
   *
   * Note that this should only be called after the app has been in the foreground (that is, it
   * shouldn't ever be called for background-only instantiations of the app such as for workers).
   *
   * @param timestamp the system time, in milliseconds, when the app has been backgrounded
   */
  fun recordAppInBackground(timestamp: Long) {
    val timeSpentInForegroundMs = foregroundBackgroundRecordKeeper.recordAppBackgrounded(timestamp)
    if (enablePerformanceMetricsCollection.value) {
      cpuPerformanceSnapshotter.updateAppIconification(APP_IN_BACKGROUND)
    }
    performanceMetricsController.setAppInBackground()
    logAppLifecycleEventInBackground(learnerAnalyticsLogger::logAppInBackground, timestamp)
    logAppInForegroundTime(timeSpentInForegroundMs, timestamp)
  }

  /**
   * Creates logs pertinent to when the user has resumed using the app after it has been briefly
   * sent to the background or paused.
   *
   * @param currentActivityScreen the [ScreenName] corresponding to the current visible screen
   * @param appStartTimeMillis the system time, in milliseconds, when the application finished
   *     early initialization
   * @param timestamp the system time, in milliseconds, when the app approximately was resumed
   */
  fun recordActivityResumed(
    currentActivityScreen: ScreenName,
    appStartTimeMillis: Long,
    timestamp: Long
  ) {
    currentScreen = currentActivityScreen
    try {
      if (!isStartupLatencyLogged) {
        // This is set first since a later attempt would record an incorrect latency.
        isStartupLatencyLogged = true
        performanceMetricsLogger.logStartupLatency(
          timestamp - appStartTimeMillis,
          currentScreen,
          timestamp
        )
      }
      performanceMetricsLogger.logMemoryUsage(currentScreen, timestamp)
    } catch (e: Exception) {
      oppiaLogger.e(
        "ApplicationLifecycleLogger",
        "Encountered error while trying to log activity resume metrics.",
        e
      )
    }
  }

  /** Records that the app is currently temporarily paused. */
  fun recordActivityPaused() {
    currentScreen = BACKGROUND_SCREEN
  }

  private fun logAppLifecycleEventInBackground(
    logMethod: (String?, LegacyProfileId?, String?, Long) -> Unit,
    timestamp: Long
  ) {
    backgroundTaskRunner.runInBackground(
      taskName = "LogAppLifecycleEvent",
      onFailure = {
        oppiaLogger.e(
          "ApplicationLifecycleLogger",
          "Encountered error while trying to log app lifecycle event.",
          it
        )
      }
    ) {
      val installationId = loggingIdentifierController.fetchInstallationId()
      val profileId = profileManagementController.getCurrentProfileId()
      val learnerId = profileManagementController.fetchCurrentLearnerId()
      logMethod(installationId, profileId?.toLegacyProfileId(), learnerId, timestamp)
    }
  }

  private fun logApplicationStartupMetrics(timestamp: Long) {
    backgroundTaskRunner.runInBackground(
      taskName = "LogApplicationStartupMetrics",
      onFailure = {
        oppiaLogger.e(
          "ActivityLifecycleObserver",
          "Encountered error while trying to log app's performance metrics.",
          it
        )
      }
    ) {
      performanceMetricsLogger.logApkSize(currentScreen, timestamp)
      performanceMetricsLogger.logStorageUsage(currentScreen, timestamp)
    }
  }

  private fun logAllFeatureFlags(timestamp: Long) {
    backgroundTaskRunner.runInBackground(
      taskName = "LogAllFeatureFlags",
      onFailure = {
        oppiaLogger.e(
          "ActivityLifecycleObserver",
          "Encountered error while logging feature flags.",
          it
        )
      }
    ) {
      // TODO(#5341): Replace appSessionId generation to the modified Twitter snowflake algorithm.
      val appSessionId = loggingIdentifierController.getAppSessionIdFlow().value
      featureFlagsLogger.logAllFeatureFlags(appSessionId, timestamp)
    }
  }

  private fun logAppInForegroundTime(timeSpentInForegroundMs: Long, timestamp: Long) {
    backgroundTaskRunner.runInBackground(
      taskName = "LogAppInForegroundTime",
      onFailure = {
        oppiaLogger.e(
          "ApplicationLifecycleLogger",
          "Encountered error while trying to log app's time in the foreground.",
          it
        )
      }
    ) {
      val sessionId = loggingIdentifierController.getSessionIdFlow().value
      val installationId = loggingIdentifierController.fetchInstallationId()
      analyticsController.logLowPriorityEvent(
        oppiaLogger.createAppInForegroundTimeContext(
          installationId = installationId,
          appSessionId = sessionId,
          foregroundTime = timeSpentInForegroundMs
        ),
        profileId = null,
        timestamp
      )
    }
  }

  private class ForegroundBackgroundRecordKeeper {
    private var timestampSinceLastChange: Long? = null
    private var currentState: State = State.BACKGROUND // Apps always begin in the background.

    /**
     * Records that the app is now in the foreground.
     *
     * @param timestamp the timestamp at which the app was foregrounded
     */
    fun recordAppForegrounded(timestamp: Long): Long {
      val lastTimestamp = timestampSinceLastChange
      return when (currentState) {
        State.FOREGROUND -> error("App is already thought to be in the foreground.")
        // A null timestamp means the app just opened so don't return any duration since it's not
        // an explicit delay of the user backgrounding the app.
        State.BACKGROUND -> if (lastTimestamp != null) timestamp - lastTimestamp else 0L
      }.also {
        timestampSinceLastChange = timestamp
        currentState = State.FOREGROUND
      }
    }

    /**
     * Records that the app is now in the background.
     *
     * @param timestamp the timestamp at which the app was backgrounded
     */
    fun recordAppBackgrounded(timestamp: Long): Long {
      val lastTimestamp = timestampSinceLastChange
      return when (currentState) {
        State.FOREGROUND -> {
          if (lastTimestamp != null) {
            timestamp - lastTimestamp
          } else error("App can't be foregrounded without a time record.")
        }
        State.BACKGROUND -> error("App is already thought to be in the background.")
      }.also {
        timestampSinceLastChange = timestamp
        currentState = State.BACKGROUND
      }
    }

    private enum class State {
      /** Corresponds to the app being in the foreground. */
      FOREGROUND,
      /** Corresponds to the app being in the background. */
      BACKGROUND
    }
  }
}
