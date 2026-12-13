package org.oppia.android.util.parser.svg

import com.bumptech.glide.load.Options
import com.bumptech.glide.load.engine.Resource
import com.bumptech.glide.load.resource.SimpleResource
import com.bumptech.glide.load.resource.transcode.ResourceTranscoder
import org.oppia.android.util.parser.image.OppiaImage

/** Transcoder for [ScalableVectorGraphic]s to [OppiaImage.SvgImage]s. */
class SvgToOppiaImageTranscoder : ResourceTranscoder<ScalableVectorGraphic, OppiaImage> {
  override fun transcode(
    toTranscode: Resource<ScalableVectorGraphic>,
    options: Options
  ): Resource<OppiaImage> = SimpleResource(OppiaImage.SvgImage(toTranscode.get()))
}
