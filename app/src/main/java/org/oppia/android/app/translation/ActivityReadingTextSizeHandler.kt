package org.oppia.android.app.translation

import android.content.res.Configuration
import org.oppia.android.app.activity.ActivityScope
import org.oppia.android.app.model.ReadingTextSize
import javax.inject.Inject

/**
 * Activity-scoped handler for the current [ReadingTextSize] configured for an activity.
 *
 * The handler is automatically initialized from [AppReadingTextSizeHandler] and kept up-to-date
 * with [AppLanguageWatcherMixin].
 */
@ActivityScope
class ActivityReadingTextSizeHandler @Inject constructor(
  private val appReadingTextSizeHandler: AppReadingTextSizeHandler
) {
  /**
   * Holds an Activity-scoped [ReadingTextSize] which is loaded lazily from
   * [AppReadingTextSizeHandler.getReadingTextSize].
   */
  val readingTextSize: ReadingTextSize by lazy {
    appReadingTextSizeHandler.getReadingTextSize()
  }

  /**
   * Initializes the specified [Configuration] to utilize this activity's [readingTextSize],
   * overriding the device's system font scale.
   */
  fun initializeReadingTextSizeForActivity(newConfiguration: Configuration) {
    newConfiguration.fontScale = AppReadingTextSizeHandler.getFontScale(readingTextSize)
  }

  /**
   * Updates the application-level [ReadingTextSize] and returns whether this activity's
   * [readingTextSize] differs from the new value (indicating that the activity should be recreated).
   */
  fun updateReadingTextSize(newReadingTextSize: ReadingTextSize): Boolean {
    return readingTextSize.let { oldReadingTextSize ->
      appReadingTextSizeHandler.updateReadingTextSize(newReadingTextSize)
      val resolvedNewSize = appReadingTextSizeHandler.getReadingTextSize()
      return@let oldReadingTextSize != resolvedNewSize
    }
  }
}
