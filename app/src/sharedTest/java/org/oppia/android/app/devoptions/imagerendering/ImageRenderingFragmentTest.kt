package org.oppia.android.app.devoptions.imagerendering

import android.content.Context
import android.text.Spanned
import android.text.style.ImageSpan
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.app.test.R
import org.oppia.android.app.testing.activity.TestActivity
import org.oppia.android.testing.junit.InitializeDefaultLocaleRule
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

/** Tests the samples produced by [ImageRenderingFragment]. */
// FunctionName: test names are conventionally named with underscores.
@Suppress("FunctionName")
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(application = ImageRenderingActivityTest.TestApplication::class, qualifiers = "port-xxhdpi")
class ImageRenderingFragmentTest {
  @get:Rule
  val initializeDefaultLocaleRule = InitializeDefaultLocaleRule()

  @Test
  fun testFragment_created_containsBothSampleImageSpans() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ActivityScenario.launch<TestActivity>(TestActivity.createIntent(context)).use { scenario ->
      scenario.onActivity { activity ->
        val fragment = ImageRenderingFragment.newInstance()
        activity.supportFragmentManager.beginTransaction()
          .add(R.id.test_fragment_placeholder, fragment)
          .commitNow()

        val samples = fragment.requireView()
          .findViewById<TextView>(R.id.image_rendering_samples_text_view)
        val text = samples.text as Spanned
        val spans = text.getSpans(0, text.length, ImageSpan::class.java)
        assertThat(spans.map { it.source }).containsExactly("test_image.png", "test_image.svgz")
      }
    }
  }
}
