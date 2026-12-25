package org.oppia.android.util.parser.svg

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bumptech.glide.load.Options
import com.bumptech.glide.load.resource.SimpleResource
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.util.parser.image.OppiaImage
import org.robolectric.annotation.LooperMode

/** Tests for [SvgToOppiaImageTranscoder]. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
class SvgToOppiaImageTranscoderTest {
  private val transcoder = SvgToOppiaImageTranscoder()

  @Test
  fun testTranscode_returnsSvgImageWithSameSvg() {
    val svg = ScalableVectorGraphic(SVG_SOURCE)

    val result = transcoder.transcode(SimpleResource(svg), Options())

    assertThat(result.get()).isEqualTo(OppiaImage.SvgImage(svg))
    assertThat((result.get() as OppiaImage.SvgImage).svg).isSameInstanceAs(svg)
  }

  private companion object {
    private const val SVG_SOURCE =
      "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"10\" height=\"20\"></svg>"
  }
}
