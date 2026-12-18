package org.oppia.android.app.translation

import android.content.res.Configuration
import org.oppia.android.app.model.ReadingTextSize
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Application-scoped handler for the current [ReadingTextSize] configured for all app layer
 * components.
 *
 * Note that this handler acts as the single source of truth for the current reading text size that
 * should be used for scaling text across activities. It is kept up-to-date with
 * [AppLanguageWatcherMixin].
 */
@Singleton
class AppReadingTextSizeHandler @Inject constructor() {
  private var readingTextSize: ReadingTextSize = ReadingTextSize.MEDIUM_TEXT_SIZE

  /**
   * Initializes the specified [Configuration] to utilize the current [ReadingTextSize],
   * overriding the device's system font scale.
   */
  fun initializeReadingTextSizeForActivity(newConfiguration: Configuration) {
    newConfiguration.fontScale = getFontScale(readingTextSize)
  }

  /**
   * Updates the tracked [ReadingTextSize] to [newReadingTextSize].
   *
   * @return whether the new reading text size is actually different from the current one
   */
  fun updateReadingTextSize(newReadingTextSize: ReadingTextSize): Boolean {
    val resolvedNewSize = resolveReadingTextSize(newReadingTextSize)
    return readingTextSize.let { oldReadingTextSize ->
      readingTextSize = resolvedNewSize
      return@let oldReadingTextSize != resolvedNewSize
    }
  }

  /** Returns the current [ReadingTextSize]. */
  fun getReadingTextSize(): ReadingTextSize = readingTextSize

  companion object {
    /** Returns the `fontScale` float multiplier corresponding to [readingTextSize]. */
    fun getFontScale(readingTextSize: ReadingTextSize): Float {
      return when (readingTextSize) {
        ReadingTextSize.SMALL_TEXT_SIZE -> 0.8f
        ReadingTextSize.MEDIUM_TEXT_SIZE -> 1.0f
        ReadingTextSize.LARGE_TEXT_SIZE -> 1.2f
        ReadingTextSize.EXTRA_LARGE_TEXT_SIZE -> 1.4f
        ReadingTextSize.TEXT_SIZE_UNSPECIFIED,
        ReadingTextSize.UNRECOGNIZED -> 1.0f
      }
    }

    private fun resolveReadingTextSize(readingTextSize: ReadingTextSize): ReadingTextSize {
      return when (readingTextSize) {
        ReadingTextSize.SMALL_TEXT_SIZE,
        ReadingTextSize.MEDIUM_TEXT_SIZE,
        ReadingTextSize.LARGE_TEXT_SIZE,
        ReadingTextSize.EXTRA_LARGE_TEXT_SIZE -> readingTextSize
        ReadingTextSize.TEXT_SIZE_UNSPECIFIED,
        ReadingTextSize.UNRECOGNIZED -> ReadingTextSize.MEDIUM_TEXT_SIZE
      }
    }
  }
}
