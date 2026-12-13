package org.oppia.android.util.parser.image

import android.graphics.Bitmap
import org.oppia.android.util.parser.svg.ScalableVectorGraphic

/** An image loaded by the app, either as a [Bitmap] or as a [ScalableVectorGraphic]. */
sealed class OppiaImage {
  /** An [OppiaImage] that holds a raster [bitmap]. */
  data class BitmapImage(val bitmap: Bitmap) : OppiaImage()

  /** An [OppiaImage] that holds a parsed [svg]. */
  data class SvgImage(val svg: ScalableVectorGraphic) : OppiaImage()
}
