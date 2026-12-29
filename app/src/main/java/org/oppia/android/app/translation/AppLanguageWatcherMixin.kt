package org.oppia.android.app.translation

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import org.oppia.android.app.model.ForcedActivityLanguageMode
import org.oppia.android.app.model.ProfileId
import org.oppia.android.domain.locale.LocaleController
import org.oppia.android.domain.oppialogger.OppiaLogger
import org.oppia.android.domain.profile.ProfileManagementController
import org.oppia.android.domain.translation.TranslationController
import org.oppia.android.util.data.AsyncResult
import org.oppia.android.util.data.DataProvider
import org.oppia.android.util.data.DataProviders.Companion.toLiveData
import org.oppia.android.util.extensions.getProto
import org.oppia.android.util.extensions.putProto
import org.oppia.android.util.locale.OppiaLocale
import javax.inject.Inject

/**
 * Activity mixin for automatically monitoring & recreating the activity whenever the current app
 * language changes (such as if it's set to system language & the system language changes).
 *
 * This is an activity-level class & must be initialized with a call to [initialize].
 */
class AppLanguageWatcherMixin @Inject constructor(
  private val activity: AppCompatActivity,
  private val translationController: TranslationController,
  private val appLanguageLocaleHandler: AppLanguageLocaleHandler,
  private val localeController: LocaleController,
  private val oppiaLogger: OppiaLogger,
  private val activityRecreator: ActivityRecreator,
  private val profileManagementController: ProfileManagementController,
  private val activityLanguageLocaleHandler: ActivityLanguageLocaleHandler
) {
  private var usesAppLanguage = false
  private var localeLiveData: LiveData<AsyncResult<OppiaLocale.DisplayLocale>>? = null
  private var localeObserver: Observer<AsyncResult<OppiaLocale.DisplayLocale>>? = null

  /**
   * Initializes this mixin by starting language monitoring. This method should only ever be called
   * once for the lifetime of the current activity.
   *
   * Note that this method will synchronously ensure that [AppLanguageLocaleHandler] is properly
   * initialized if previous bootstrapping was lost (e.g. due to process death), so it must be
   * called before interacting with the locale handler to avoid inadvertent crashes in such
   * situations.
   *
   * @param forcedActivityLanguageMode the [ForcedActivityLanguageMode] that indicates how the
   *     locale should be resolved for an activity.
   */
  fun initialize(forcedActivityLanguageMode: ForcedActivityLanguageMode) {
    if (!appLanguageLocaleHandler.isInitialized()) {
      /* The handler might have been de-initialized since bootstrapping. This can generally happen
       * in two cases:
       * 1. Upon crash (later versions of Android will reopen the previous activity rather than
       *   starting from the launcher activity if the crash occurred with the app in the foreground)
       * 2. Upon low-memory process death (the system will restore from a saved instance Bundle of
       *   the application's activity stack)
       *
       * In both cases, the locale will be lost & can't be determined until the controller provides
       * the state. Since initialization happens during activity initialization, there's no way to
       * pass data from a previous instance of the application. Thus, the application can either
       * block the main thread on waiting for the data provider result (a strict mode violation that
       * could theoretically cause an ANR) or default the locale and, in the event the default is
       * wrong, restart the activity after the correct locale is retrieved. For the sake of avoiding
       * potential ANRs (even at the potential of perceived jank due to activity recreations), the
       * latter option is used here.
       */
      oppiaLogger.e(
        "AppLanguageWatcherMixin", "Restoring the display locale from de-initialization."
      )
      val defaultDisplayLocale = localeController.reconstituteDisplayLocale(
        localeController.getLikelyDefaultAppStringLocaleContext()
      )
      appLanguageLocaleHandler.initializeLocale(defaultDisplayLocale)
    }

    val currentUserProfileId = profileManagementController.getCurrentProfileId()

    val activityLanguageLocaleDataProvider = when (forcedActivityLanguageMode) {
      ForcedActivityLanguageMode.USE_SYSTEM_LANGUAGE ->
        translationController.getSystemLanguageLocale()
      ForcedActivityLanguageMode.USE_ENGLISH ->
        translationController.getEnglishLocale()
      ForcedActivityLanguageMode.USE_APP_LANGUAGE,
      ForcedActivityLanguageMode.FORCED_ACTIVITY_LANGUAGE_MODE_UNSPECIFIED,
      ForcedActivityLanguageMode.UNRECOGNIZED -> {
        usesAppLanguage = true
        if (currentUserProfileId == null) {
          translationController.getSystemLanguageLocale()
        } else {
          translationController.getAppLanguageLocale(currentUserProfileId)
        }
      }
    }

    watchLocale(activityLanguageLocaleDataProvider)
  }

  /**
   * Saves the current profile ID (if any) to [outState] so that [restoreCurrentProfile] can restore
   * it if the app's process is recreated, such as after a low-memory process death.
   */
  fun saveCurrentProfile(outState: Bundle) {
    profileManagementController.getCurrentProfileId()?.let { profileId ->
      outState.putProto(CURRENT_PROFILE_ID_KEY, profileId)
    }
  }

  /**
   * Restores the current profile saved by [saveCurrentProfile] if it was lost (such as after a
   * process death). If the activity uses the app language, it then watches the restored profile's
   * app language instead of the system language, and is recreated only if that language differs
   * from the language that the activity is currently using.
   *
   * This must be called after [initialize].
   */
  fun restoreCurrentProfile(savedInstanceState: Bundle?) {
    val savedState = savedInstanceState ?: return
    // Check for the key first since getProto() returns a default profile ID (with an internal ID of
    // 0, which can be a valid profile) when no profile ID was saved.
    if (!savedState.containsKey(CURRENT_PROFILE_ID_KEY)) return
    if (profileManagementController.getCurrentProfileId() != null) return
    val profileId = savedState.getProto(CURRENT_PROFILE_ID_KEY, ProfileId.getDefaultInstance())
    // Stop watching the system language until the profile is restored so that it can't recreate the
    // activity (or replace the locale) before the profile's app language is known.
    if (usesAppLanguage) stopWatchingLocale()
    val restoreLiveData = profileManagementController.restoreCurrentProfile(profileId).toLiveData()
    restoreLiveData.observe(
      activity,
      object : Observer<AsyncResult<Any?>> {
        override fun onChanged(restoreResult: AsyncResult<Any?>) {
          when (restoreResult) {
            is AsyncResult.Success -> {
              restoreLiveData.removeObserver(this)
              if (usesAppLanguage) {
                watchLocale(translationController.getAppLanguageLocale(profileId))
              }
            }
            is AsyncResult.Failure -> {
              oppiaLogger.e(
                "AppLanguageWatcherMixin",
                "Failed to restore the current profile.",
                restoreResult.error
              )
              // Fall back to the system language since there's still no current profile.
              if (usesAppLanguage) watchLocale(translationController.getSystemLanguageLocale())
            }
            is AsyncResult.Pending -> {} // Wait for an actual result.
          }
        }
      }
    )
  }

  /**
   * Starts watching the locale provided by [localeDataProvider] in place of any locale that was
   * previously being watched, and recreates the activity if it changes.
   */
  private fun watchLocale(localeDataProvider: DataProvider<OppiaLocale.DisplayLocale>) {
    stopWatchingLocale()
    val liveData = localeDataProvider.toLiveData()
    val observer = object : Observer<AsyncResult<OppiaLocale.DisplayLocale>> {
      override fun onChanged(localeResult: AsyncResult<OppiaLocale.DisplayLocale>) {
        when (localeResult) {
          is AsyncResult.Success -> {
            // Only recreate the activity if the locale actually changed (to avoid an infinite
            // recreation loop).
            if (activityLanguageLocaleHandler.updateLocale(localeResult.value)) {
              // Recreate the activity to apply the latest locale state. Note that in some cases
              // this may result in 2 recreations for the user: one to notify that there's a new
              // system locale, and a second to actually apply that locale. This is due to a
              // limitation in the infrastructure where the app can't know which system locale it
              // can use without a LiveData trigger (this class). While this isn't an ideal user
              // experience, the expectation is that the recreation should happen fairly quickly.
              // If, in practice, that's not the case, the team will need to look into ways of
              // synchronizing the UI-kept locale faster (maybe by short-circuiting some of the
              // system locale selection code since the underlying I/O state is technically fixed
              // and doesn't need a DataProvider past the splash screen). Finally, if the decision
              // is made to recreate the activity then ensure it can never happen again in this
              // activity by removing this observer.
              stopWatchingLocale()
              activityRecreator.recreate(activity)
            }
          }
          is AsyncResult.Failure -> {
            oppiaLogger.e(
              "AppLanguageWatcherMixin",
              "Failed to retrieve app string locale for activity: $activity"
            )
          }
          is AsyncResult.Pending -> {} // Wait for an actual result.
        }
      }
    }
    localeLiveData = liveData
    localeObserver = observer
    liveData.observe(activity, observer)
  }

  /** Stops watching the locale that was being watched by [watchLocale], if any. */
  private fun stopWatchingLocale() {
    localeObserver?.let { observer -> localeLiveData?.removeObserver(observer) }
    localeLiveData = null
    localeObserver = null
  }

  companion object {
    /** The saved instance state key used to store the current profile ID. */
    const val CURRENT_PROFILE_ID_KEY = "AppLanguageWatcherMixin.current_profile_id"
  }
}
