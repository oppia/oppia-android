package org.oppia.android.app.translation

import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.app.model.ReadingTextSize
import org.robolectric.annotation.LooperMode

/** Tests for [ActivityReadingTextSizeHandler]. */
// FunctionName: test names are conventionally named with underscores.
@Suppress("FunctionName")
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
class ActivityReadingTextSizeHandlerTest {
  private lateinit var appReadingTextSizeHandler: AppReadingTextSizeHandler
  private lateinit var activityReadingTextSizeHandler: ActivityReadingTextSizeHandler

  @Before
  fun setUp() {
    appReadingTextSizeHandler = AppReadingTextSizeHandler()
    activityReadingTextSizeHandler = ActivityReadingTextSizeHandler(appReadingTextSizeHandler)
  }

  @Test
  fun testReadingTextSize_initial_matchesAppHandler() {
    appReadingTextSizeHandler.updateReadingTextSize(ReadingTextSize.SMALL_TEXT_SIZE)

    assertThat(activityReadingTextSizeHandler.readingTextSize)
      .isEqualTo(ReadingTextSize.SMALL_TEXT_SIZE)
  }

  @Test
  fun testInitializeReadingTextSizeForActivity_setsExpectedFontScale() {
    appReadingTextSizeHandler.updateReadingTextSize(ReadingTextSize.LARGE_TEXT_SIZE)
    val configuration = Configuration().apply { fontScale = 2.0f }

    activityReadingTextSizeHandler.initializeReadingTextSizeForActivity(configuration)

    assertThat(configuration.fontScale).isEqualTo(1.2f)
  }

  @Test
  fun testUpdateReadingTextSize_sameSize_returnsFalse() {
    assertThat(
      activityReadingTextSizeHandler.updateReadingTextSize(ReadingTextSize.MEDIUM_TEXT_SIZE)
    ).isFalse()
  }

  @Test
  fun testUpdateReadingTextSize_differentSize_updatesAppHandlerAndReturnsTrue() {
    assertThat(activityReadingTextSizeHandler.readingTextSize)
      .isEqualTo(ReadingTextSize.MEDIUM_TEXT_SIZE)

    val changed = activityReadingTextSizeHandler.updateReadingTextSize(
      ReadingTextSize.EXTRA_LARGE_TEXT_SIZE
    )

    assertThat(changed).isTrue()
    assertThat(appReadingTextSizeHandler.getReadingTextSize())
      .isEqualTo(ReadingTextSize.EXTRA_LARGE_TEXT_SIZE)
    assertThat(activityReadingTextSizeHandler.readingTextSize)
      .isEqualTo(ReadingTextSize.MEDIUM_TEXT_SIZE)
  }
}
