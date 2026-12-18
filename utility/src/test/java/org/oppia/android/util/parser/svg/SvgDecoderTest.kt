package org.oppia.android.util.parser.svg

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bumptech.glide.load.Options
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.util.parser.svg.ScalableVectorGraphic.SvgSizeSpecs
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.GZIPOutputStream

private const val SVG_SOURCE =
  """
  <svg xmlns="http://www.w3.org/2000/svg" width="48" height="24">
    <rect width="48" height="24"/>
  </svg>
  """

/** Tests for [SvgDecoder]. */
@RunWith(AndroidJUnit4::class)
class SvgDecoderTest {
  private val svgDecoder = SvgDecoder()

  @Test
  fun testDecode_plainAndGzipSvg_preservesDimensions() {
    val compressedSvg = ByteArrayOutputStream()
    GZIPOutputStream(compressedSvg).use { it.write(SVG_SOURCE.toByteArray()) }

    val expectedSize = SvgSizeSpecs(intrinsicWidth = 48f, intrinsicHeight = 24f)
    assertThat(decodeSize(SVG_SOURCE.byteInputStream())).isEqualTo(expectedSize)
    assertThat(decodeSize(compressedSvg.toByteArray().inputStream())).isEqualTo(expectedSize)
  }

  private fun decodeSize(source: InputStream): SvgSizeSpecs {
    val resource = svgDecoder.decode(source, width = 1, height = 1, options = Options())
    val svg = checkNotNull(resource.get())
    return svg.computeSizeSpecs()
  }
}
