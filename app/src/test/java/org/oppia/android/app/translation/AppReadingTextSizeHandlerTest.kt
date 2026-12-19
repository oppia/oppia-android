package org.oppia.android.app.translation

import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.app.model.ReadingTextSize
import org.robolectric.annotation.LooperMode

/** Tests for [AppReadingTextSizeHandler]. */
// FunctionName: test names are conventionally named with underscores.
@Suppress("FunctionName")
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
class AppReadingTextSizeHandlerTest {
  private lateinit var appReadingTextSizeHandler: AppReadingTextSizeHandler

  @Before
  fun setUp() {
    appReadingTextSizeHandler = AppReadingTextSizeHandler()
  }

  @Test
  fun testGetReadingTextSize_initial_returnsMedium() {
    assertThat(appReadingTextSizeHandler.getReadingTextSize())
      .isEqualTo(ReadingTextSize.MEDIUM_TEXT_SIZE)
  }

  @Test
  fun testUpdateReadingTextSize_sameSize_returnsFalse() {
    assertThat(
      appReadingTextSizeHandler.updateReadingTextSize(ReadingTextSize.MEDIUM_TEXT_SIZE)
    ).isFalse()
  }

  @Test
  fun testUpdateReadingTextSize_newSize_updatesAndReturnsTrue() {
    val updated = appReadingTextSizeHandler.updateReadingTextSize(ReadingTextSize.LARGE_TEXT_SIZE)

    assertThat(updated).isTrue()
    assertThat(appReadingTextSizeHandler.getReadingTextSize())
      .isEqualTo(ReadingTextSize.LARGE_TEXT_SIZE)
  }

  @Test
  fun testUpdateReadingTextSize_unspecified_defaultsToMedium() {
    appReadingTextSizeHandler.updateReadingTextSize(ReadingTextSize.EXTRA_LARGE_TEXT_SIZE)

    val updated = appReadingTextSizeHandler.updateReadingTextSize(
      ReadingTextSize.TEXT_SIZE_UNSPECIFIED
    )

    assertThat(updated).isTrue()
    assertThat(appReadingTextSizeHandler.getReadingTextSize())
      .isEqualTo(ReadingTextSize.MEDIUM_TEXT_SIZE)
  }

  @Test
  fun testInitializeReadingTextSizeForActivity_overridesSystemFontScale() {
    appReadingTextSizeHandler.updateReadingTextSize(ReadingTextSize.EXTRA_LARGE_TEXT_SIZE)
    val configuration = Configuration().apply { fontScale = 2.0f }

    appReadingTextSizeHandler.initializeReadingTextSizeForActivity(configuration)

    assertThat(configuration.fontScale).isEqualTo(1.4f)
  }

  @Test
  fun testGetFontScale_returnsExpectedScaleForEachReadingTextSize() {
    assertThat(AppReadingTextSizeHandler.getFontScale(ReadingTextSize.SMALL_TEXT_SIZE))
      .isEqualTo(0.8f)
    assertThat(AppReadingTextSizeHandler.getFontScale(ReadingTextSize.MEDIUM_TEXT_SIZE))
      .isEqualTo(1.0f)
    assertThat(AppReadingTextSizeHandler.getFontScale(ReadingTextSize.LARGE_TEXT_SIZE))
      .isEqualTo(1.2f)
    assertThat(AppReadingTextSizeHandler.getFontScale(ReadingTextSize.EXTRA_LARGE_TEXT_SIZE))
      .isEqualTo(1.4f)
    assertThat(AppReadingTextSizeHandler.getFontScale(ReadingTextSize.TEXT_SIZE_UNSPECIFIED))
      .isEqualTo(1.0f)
  }
}
