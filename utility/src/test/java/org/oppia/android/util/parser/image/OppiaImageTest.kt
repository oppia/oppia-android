package org.oppia.android.util.parser.image

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.util.parser.svg.ScalableVectorGraphic
import org.robolectric.annotation.LooperMode

/** Tests for [OppiaImage]. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
class OppiaImageTest {
  @Test
  fun testBitmapImage_holdsProvidedBitmap() {
    val bitmap = Bitmap.createBitmap(/* width= */ 10, /* height= */ 20, Bitmap.Config.ARGB_8888)

    val image = OppiaImage.BitmapImage(bitmap)

    assertThat(image.bitmap).isSameInstanceAs(bitmap)
  }

  @Test
  fun testSvgImage_holdsProvidedSvg() {
    val svg = ScalableVectorGraphic(SVG_SOURCE)

    val image = OppiaImage.SvgImage(svg)

    assertThat(image.svg).isSameInstanceAs(svg)
  }

  private companion object {
    private const val SVG_SOURCE =
      "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"10\" height=\"20\"></svg>"
  }
}
