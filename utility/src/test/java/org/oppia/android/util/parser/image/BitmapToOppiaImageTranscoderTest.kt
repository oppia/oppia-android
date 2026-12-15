package org.oppia.android.util.parser.image

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bumptech.glide.load.Options
import com.bumptech.glide.load.engine.Initializable
import com.bumptech.glide.load.engine.bitmap_recycle.BitmapPool
import com.bumptech.glide.load.resource.bitmap.BitmapResource
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.verify
import org.mockito.junit.MockitoJUnit
import org.mockito.junit.MockitoRule
import org.robolectric.annotation.LooperMode

/** Tests for [BitmapToOppiaImageTranscoder]. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
class BitmapToOppiaImageTranscoderTest {
  @Rule
  @JvmField
  val mockitoRule: MockitoRule = MockitoJUnit.rule()

  @Mock lateinit var mockBitmapPool: BitmapPool
  @Mock lateinit var mockBitmapResource: BitmapResource

  private val transcoder = BitmapToOppiaImageTranscoder()
  private val bitmap =
    Bitmap.createBitmap(/* width= */ 10, /* height= */ 20, Bitmap.Config.ARGB_8888)

  @Test
  fun testTranscode_returnsBitmapImageWithSameBitmap() {
    val bitmapResource = BitmapResource(bitmap, mockBitmapPool)

    val result = transcoder.transcode(bitmapResource, Options())

    assertThat(result.get()).isEqualTo(OppiaImage.BitmapImage(bitmap))
    assertThat((result.get() as OppiaImage.BitmapImage).bitmap).isSameInstanceAs(bitmap)
  }

  @Test
  fun testTranscode_resourceClass_isOppiaImage() {
    val bitmapResource = BitmapResource(bitmap, mockBitmapPool)

    val result = transcoder.transcode(bitmapResource, Options())

    assertThat(result.resourceClass).isEqualTo(OppiaImage::class.java)
  }

  @Test
  fun testTranscode_size_matchesBitmapResourceSize() {
    val bitmapResource = BitmapResource(bitmap, mockBitmapPool)

    val result = transcoder.transcode(bitmapResource, Options())

    // ARGB_8888 uses 4 bytes per pixel, so the 10x20 bitmap is 800 bytes.
    assertThat(result.size).isEqualTo(bitmapResource.size)
    assertThat(result.size).isEqualTo(800)
  }

  @Test
  fun testTranscode_recycle_returnsBitmapToPool() {
    val bitmapResource = BitmapResource(bitmap, mockBitmapPool)
    val result = transcoder.transcode(bitmapResource, Options())

    result.recycle()

    verify(mockBitmapPool).put(bitmap)
  }

  @Test
  fun testTranscode_initialize_initializesBitmapResource() {
    `when`(mockBitmapResource.get()).thenReturn(bitmap)
    val result = transcoder.transcode(mockBitmapResource, Options())

    (result as Initializable).initialize()

    verify(mockBitmapResource).initialize()
  }
}
