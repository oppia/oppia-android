package org.oppia.android.util.parser.image

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import org.oppia.android.util.parser.math.MathModel
import org.oppia.android.util.parser.svg.BlockPictureDrawable
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [TestGlideImageLoader] is designed to be used in tests. It uses real [GlideImageLoader]
 * except for [loadDrawable]. [loadDrawable] function is overridden to work with drawable matchers
 * in unit tests.
 */
@Singleton
class TestGlideImageLoader @Inject constructor(
  private val glideImageLoader: GlideImageLoader
) : ImageLoader {
  private val availableBitmaps = mutableMapOf<String, Int>()
  private val availableCustomTargetBitmaps = mutableMapOf<String, Bitmap>()
  private val loadedBitmaps = mutableListOf<String>()
  private val loadedBlockSvgs = mutableListOf<String>()
  private val loadedBlockSvgsPreservingAspectRatio = mutableListOf<String>()
  private val loadedTextSvgs = mutableListOf<String>()
  private val loadedMathDrawables = mutableListOf<MathModel>()

  override fun loadBitmap(
    imageUrl: String,
    target: ImageTarget<Bitmap>,
    transformations: List<ImageTransformation>
  ) {
    loadedBitmaps += imageUrl
    val filename = imageUrl.substringAfterLast('/')
    if (filename in availableBitmaps) {
      check(target is ImageViewTarget) {
        "Bitmaps arranged with arrangeBitmap() can only be loaded into an ImageViewTarget. Use" +
          " arrangeCustomTargetBitmap() for CustomImageTarget loads."
      }
      target.imageView.setImageResource(availableBitmaps.getValue(filename))
    } else if (target is CustomImageTarget && filename in availableCustomTargetBitmaps) {
      target.customTarget.onResourceReady(
        availableCustomTargetBitmaps.getValue(filename), /* transition= */ null
      )
    } else glideImageLoader.loadBitmap(imageUrl, target, transformations)
  }

  override fun loadBlockSvg(
    imageUrl: String,
    target: ImageTarget<BlockPictureDrawable>,
    transformations: List<ImageTransformation>,
    preserveAspectRatio: Boolean
  ) {
    loadedBlockSvgs += imageUrl
    if (preserveAspectRatio) loadedBlockSvgsPreservingAspectRatio += imageUrl
    glideImageLoader.loadBlockSvg(imageUrl, target, transformations, preserveAspectRatio)
  }

  override fun loadTextSvg(
    imageUrl: String,
    target: ImageTarget<TextPictureDrawable>,
    transformations: List<ImageTransformation>
  ) {
    loadedTextSvgs += imageUrl
    glideImageLoader.loadTextSvg(imageUrl, target, transformations)
  }

  /**
   * [loadDrawable] can be used in tests to match drawable ids:
   * `matches(withDrawable([imageDrawableResId]))`.
   *
   * Real [loadDrawable] in [GlideImageLoader] cannot be tested using such drawable matchers.
   */
  override fun loadDrawable(
    imageDrawableResId: Int,
    target: ImageTarget<Drawable>,
    transformations: List<ImageTransformation>
  ) {
    if (target is ImageViewTarget) {
      target.imageView.setImageResource(imageDrawableResId)
    }
  }

  override fun loadMathDrawable(
    rawLatex: String,
    lineHeight: Float,
    useInlineRendering: Boolean,
    equationColor: Int,
    target: ImageTarget<Bitmap>
  ) {
    loadedMathDrawables += MathModel(rawLatex, lineHeight, useInlineRendering, equationColor)
    glideImageLoader.loadMathDrawable(
      rawLatex, lineHeight,
      useInlineRendering, equationColor, target
    )
  }

  /**
   * Sets a test bitmap to load when [loadBitmap] is called, based on a specified filename.
   *
   * The image loaded will correspond to [imageDrawableResId] instead of being loaded from the
   * requested image URL.
   *
   * Subsequent calls to this method will override any previous arrangements for the same filename,
   * including one made with [arrangeCustomTargetBitmap]. Multiple filenames may point to the same
   * drawable IDs. Referenced drawables do not actually need to be bitmaps (they
   * can be any types of drawable).
   */
  fun arrangeBitmap(filename: String, @DrawableRes imageDrawableResId: Int) {
    availableCustomTargetBitmaps -= filename
    availableBitmaps[filename] = imageDrawableResId
  }

  /**
   * Sets a test [Bitmap] to be delivered directly to [CustomImageTarget]s when [loadBitmap] is
   * called for the specified filename, instead of loading the image through Glide.
   *
   * This allows tests to verify how a loaded image is handled by the target (such as how it's
   * sized and positioned). This replaces any previous arrangement for the same filename, including
   * one made with [arrangeBitmap].
   */
  fun arrangeCustomTargetBitmap(filename: String, bitmap: Bitmap) {
    availableBitmaps -= filename
    availableCustomTargetBitmaps[filename] = bitmap
  }

  /**
   * Returns the list of image URLs that have been loaded as bitmaps since the start of the
   * application.
   */
  fun getLoadedBitmaps(): List<String> = loadedBitmaps

  /**
   * Returns the list of image URLs that have been loaded as SVGs (in block format) since the start
   * of the application.
   */
  fun getLoadedBlockSvgs(): List<String> = loadedBlockSvgs

  /**
   * Returns the subset of [getLoadedBlockSvgs] that were requested to keep their own aspect ratio
   * (rather than being stretched to their rendered size).
   */
  fun getLoadedBlockSvgsPreservingAspectRatio(): List<String> =
    loadedBlockSvgsPreservingAspectRatio

  /**
   * Returns the list of image URLs that have been loaded as SVGs (in inline text format) since the
   * start of the application.
   */
  fun getLoadedTextSvgs(): List<String> = loadedTextSvgs

  /** Returns the list of renderable math LaTeX [MathModel]s that have been loaded as drawables. */
  fun getLoadedMathDrawables(): List<MathModel> = loadedMathDrawables
}
