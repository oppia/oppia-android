package org.oppia.android.util.parser.image

import android.graphics.Bitmap
import com.bumptech.glide.load.Options
import com.bumptech.glide.load.engine.Resource
import com.bumptech.glide.load.resource.transcode.ResourceTranscoder

/** Transcoder for [Bitmap]s to [OppiaImage.BitmapImage]s. */
class BitmapToOppiaImageTranscoder : ResourceTranscoder<Bitmap, OppiaImage> {
  override fun transcode(toTranscode: Resource<Bitmap>, options: Options): Resource<OppiaImage> =
    BitmapImageResource(toTranscode)

  /**
   * A [Resource] that wraps [bitmapResource] so that Glide's memory cache still sees the real size
   * of the bitmap, and so that the bitmap is returned to Glide's pool when this is recycled.
   */
  private class BitmapImageResource(
    private val bitmapResource: Resource<Bitmap>
  ) : Resource<OppiaImage> {
    private val image = OppiaImage.BitmapImage(bitmapResource.get())

    override fun getResourceClass(): Class<OppiaImage> = OppiaImage::class.java

    override fun get(): OppiaImage = image

    override fun getSize(): Int = bitmapResource.size

    override fun recycle() = bitmapResource.recycle()
  }
}
