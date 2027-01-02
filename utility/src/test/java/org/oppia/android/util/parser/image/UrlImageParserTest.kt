package org.oppia.android.util.parser.image

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.Binds
import dagger.BindsInstance
import dagger.Component
import dagger.Module
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.junit.MockitoJUnit
import org.mockito.junit.MockitoRule
import org.oppia.android.domain.platformparameter.PlatformParameterSingletonModule
import org.oppia.android.testing.TestImageLoaderModule
import org.oppia.android.testing.TestLogReportingModule
import org.oppia.android.testing.platformparameter.TestPlatformParameterModule
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.TestDispatcherModule
import org.oppia.android.testing.time.FakeOppiaClockModule
import org.oppia.android.util.R
import org.oppia.android.util.caching.AssetModule
import org.oppia.android.util.locale.LocaleProdModule
import org.oppia.android.util.locale.OppiaLocale
import org.oppia.android.util.logging.ConsoleLogger
import org.oppia.android.util.logging.LoggerModule
import org.oppia.android.util.parser.html.CustomHtmlContentHandler.ImageRetriever.Type.BLOCK_IMAGE
import org.oppia.android.util.parser.html.CustomHtmlContentHandler.ImageRetriever.Type.INLINE_TEXT_IMAGE
import org.oppia.android.util.parser.svg.BlockPictureDrawable
import org.oppia.android.util.parser.svg.ScalableVectorGraphic
import org.robolectric.Robolectric
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowCanvas
import javax.inject.Inject
import javax.inject.Singleton

/** Tests for [UrlImageParser]. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
class UrlImageParserTest {
  @Rule
  @JvmField
  val mockitoRule: MockitoRule = MockitoJUnit.rule()

  @Inject lateinit var urlImageParserFactory: UrlImageParser.Factory
  @Inject lateinit var context: Context
  @Inject lateinit var testGlideImageLoader: TestGlideImageLoader
  @Inject @field:DefaultGcsPrefix lateinit var gcsPrefix: String
  @Inject @field:ImageDownloadUrlTemplate lateinit var imageDownloadUrlTemplate: String
  @Inject lateinit var consoleLogger: ConsoleLogger
  @Inject lateinit var machineLocale: OppiaLocale.MachineLocale

  private lateinit var testView: TextView
  private lateinit var urlImageParser: UrlImageParser

  @Before
  fun setUp() {
    setUpTestApplicationComponent()
    testView = TextView(context)
    urlImageParser = urlImageParserFactory.create(
      testView,
      gcsResourceName = "test_gcs_bucket",
      entityType = "test_entity_type",
      entityId = "test_entity_id",
      imageCenterAlign = true
    )
  }

  // TODO(#277): Add more test cases for loading images. The below doesn't include layout or
  //  sizing/positioning.

  @Test
  fun testGetDrawable_bitmap_loadsBitmapImage() {
    urlImageParser.getDrawable("test_image.png")

    val loadedBitmaps = testGlideImageLoader.getLoadedBitmaps()
    assertThat(loadedBitmaps).hasSize(1)
    assertThat(loadedBitmaps.first()).contains("test_image.png")
  }

  @Test
  fun testGetDrawable_svg_loadsSvgBlockImage() {
    urlImageParser.getDrawable("test_image.svg")

    val loadedBitmaps = testGlideImageLoader.getLoadedBlockSvgs()
    assertThat(loadedBitmaps).hasSize(1)
    assertThat(loadedBitmaps.first()).contains("test_image.svg")
  }

  @Test
  fun testLoadDrawable_bitmapFromUrl_loadsBlockImage() {
    val imageUrl = "https://example.com/test_image.png"
    urlImageParser.loadDrawable(imageUrl, BLOCK_IMAGE)

    val loadedBitmaps = testGlideImageLoader.getLoadedBitmaps()
    assertThat(loadedBitmaps).hasSize(1)
    assertThat(loadedBitmaps.first()).contains("test_image.png")
  }

  @Test
  fun testLoadDrawable_svgFromUrlBlockType_loadsBlockSvgImage() {
    val imageUrl = "https://example.com/test_image.svg"
    urlImageParser.loadDrawable(imageUrl, BLOCK_IMAGE)

    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val loadedSvgs = testGlideImageLoader.getLoadedBlockSvgs()
    assertThat(loadedSvgs).hasSize(1)
    assertThat(loadedSvgs.first()).contains("test_image.svg")
  }

  @Test
  fun testLoadDrawable_svgFromUrlBlockType_loadsBlockSvgImagePreservingAspectRatio() {
    val imageUrl = "https://example.com/test_image.svg"
    urlImageParser.loadDrawable(imageUrl, BLOCK_IMAGE)

    Shadows.shadowOf(Looper.getMainLooper()).idle()

    // Lesson images shouldn't be stretched when their filename size has a different aspect ratio.
    val loadedSvgs = testGlideImageLoader.getLoadedBlockSvgsPreservingAspectRatio()
    assertThat(loadedSvgs).hasSize(1)
    assertThat(loadedSvgs.first()).contains("test_image.svg")
  }

  @Test
  fun testLoadDrawable_svgzFromUrlBlockType_loadsBlockSvgImage() {
    val imageUrl = "https://example.com/test_image.svgz"
    urlImageParser.loadDrawable(imageUrl, BLOCK_IMAGE)

    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val loadedSvgs = testGlideImageLoader.getLoadedBlockSvgs()
    assertThat(loadedSvgs).hasSize(1)
    assertThat(loadedSvgs.first()).contains("test_image.svgz")
  }

  @Test
  fun testLoadMathDrawable_latexInlineType_loadsInlineLatexImage() {
    val rawLatex = "\\frac{2}{6}"
    urlImageParser.loadMathDrawable(
      rawLatex = rawLatex,
      lineHeight = 20f,
      type = INLINE_TEXT_IMAGE,
      equationColor = Color.BLACK
    )

    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val loadedMathDrawables = testGlideImageLoader.getLoadedMathDrawables()
    assertThat(loadedMathDrawables).hasSize(1)
    assertThat(loadedMathDrawables.first().rawLatex).isEqualTo("\\frac{2}{6}")
    assertThat(loadedMathDrawables.first().useInlineRendering).isTrue()
  }

  @Test
  fun testLoadDrawable_multipleImages_loadsAllImages() {
    val imageUrl1 = "https://example.com/test_image1.png"
    val imageUrl2 = "https://example.com/test_image2.svg"
    val imageUrl3 = "https://example.com/test_image3.svgz"

    urlImageParser.loadDrawable(imageUrl1, BLOCK_IMAGE)
    urlImageParser.loadDrawable(imageUrl2, BLOCK_IMAGE)
    urlImageParser.loadDrawable(imageUrl3, BLOCK_IMAGE)

    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val loadedBitmaps = testGlideImageLoader.getLoadedBitmaps()
    val loadedBlockSvgs = testGlideImageLoader.getLoadedBlockSvgs()

    assertThat(loadedBitmaps).hasSize(1)
    assertThat(loadedBlockSvgs).hasSize(2)
    assertThat(loadedBitmaps.first()).contains("test_image1.png")
    assertThat(loadedBlockSvgs.first()).contains("test_image2.svg")
    assertThat(loadedBlockSvgs[1]).contains("test_image3.svgz")
  }

  @Test
  fun testGetDrawable_svgz_loadsSvgzBlockImage() {
    urlImageParser.getDrawable("test_image.svgz")

    val loadedBitmaps = testGlideImageLoader.getLoadedBlockSvgs()
    assertThat(loadedBitmaps).hasSize(1)
    assertThat(loadedBitmaps.first()).contains("test_image.svgz")
  }

  @Test
  fun testLoadDrawable_bitmap_blockType_loadsBitmapImage() {
    urlImageParser.loadDrawable("test_image.png", BLOCK_IMAGE)

    val loadedBitmaps = testGlideImageLoader.getLoadedBitmaps()
    assertThat(loadedBitmaps).hasSize(1)
    assertThat(loadedBitmaps.first()).contains("test_image.png")
  }

  @Test
  fun testLoadDrawable_bitmap_inlineType_loadsBitmapImage() {
    urlImageParser.loadDrawable("test_image.png", INLINE_TEXT_IMAGE)

    // The request to load the bitmap inline is ignored since inline bitmaps aren't supported. The
    // bitmap is instead loaded in block format.
    // TODO(#3085): Introduce test for verifying that the warning log is logged in this case.
    val loadedBitmaps = testGlideImageLoader.getLoadedBitmaps()
    assertThat(loadedBitmaps).hasSize(1)
    assertThat(loadedBitmaps.first()).contains("test_image.png")
  }

  @Test
  fun testLoadDrawable_svg_blockType_loadsSvgBlockImage() {
    urlImageParser.loadDrawable("test_image.svg", BLOCK_IMAGE)

    val loadedBitmaps = testGlideImageLoader.getLoadedBlockSvgs()
    assertThat(loadedBitmaps).hasSize(1)
    assertThat(loadedBitmaps.first()).contains("test_image.svg")
  }

  @Test
  fun testLoadDrawable_svgz_blockType_loadsSvgzBlockImage() {
    urlImageParser.loadDrawable("test_image.svgz", BLOCK_IMAGE)

    val loadedBitmaps = testGlideImageLoader.getLoadedBlockSvgs()
    assertThat(loadedBitmaps).hasSize(1)
    assertThat(loadedBitmaps.first()).contains("test_image.svgz")
  }

  @Test
  fun testLoadDrawable_svg_inlineType_loadsSvgTextImage() {
    urlImageParser.loadDrawable("test_image.svg", INLINE_TEXT_IMAGE)

    // The request to load the bitmap inline is ignored since inline bitmaps aren't supported.
    val loadedBitmaps = testGlideImageLoader.getLoadedTextSvgs()
    assertThat(loadedBitmaps).hasSize(1)
    assertThat(loadedBitmaps.first()).contains("test_image.svg")
  }

  @Test
  fun testLoadDrawable_svgz_inlineType_loadsSvgzTextImage() {
    urlImageParser.loadDrawable("test_image.svgz", INLINE_TEXT_IMAGE)

    // The request to load the bitmap inline is ignored since inline bitmaps aren't supported.
    val loadedBitmaps = testGlideImageLoader.getLoadedTextSvgs()
    assertThat(loadedBitmaps).hasSize(1)
    assertThat(loadedBitmaps.first()).contains("test_image.svgz")
  }

  @Test
  fun testLoadDrawable_latex_inlineType_loadsInlineLatexImage() {
    urlImageParser.loadMathDrawable(
      rawLatex = "\\frac{2}{6}",
      lineHeight = 20f,
      type = INLINE_TEXT_IMAGE,
      equationColor = Color.BLACK
    )

    val mathDrawables = testGlideImageLoader.getLoadedMathDrawables()
    assertThat(mathDrawables).hasSize(1)
    assertThat(mathDrawables.first().rawLatex).isEqualTo("\\frac{2}{6}")
    assertThat(mathDrawables.first().lineHeight).isWithin(1e-5f).of(20f)
    assertThat(mathDrawables.first().useInlineRendering).isTrue()
  }

  @Test
  fun testLoadDrawable_latex_blockType_loadsBlockLatexImage() {
    urlImageParser.loadMathDrawable(
      rawLatex = "\\frac{2}{6}",
      lineHeight = 20f,
      type = BLOCK_IMAGE,
      equationColor = Color.BLACK
    )

    val mathDrawables = testGlideImageLoader.getLoadedMathDrawables()
    assertThat(mathDrawables).hasSize(1)
    assertThat(mathDrawables.first().rawLatex).isEqualTo("\\frac{2}{6}")
    assertThat(mathDrawables.first().lineHeight).isWithin(1e-5f).of(20f)
    assertThat(mathDrawables.first().useInlineRendering).isFalse()
  }

  @Test
  fun testLoadDrawable_latex_multiple_loadsEachLatexImage() {
    urlImageParser.loadMathDrawable(
      rawLatex = "\\frac{1}{6}",
      lineHeight = 20f,
      type = INLINE_TEXT_IMAGE,
      equationColor = Color.BLACK
    )
    urlImageParser.loadMathDrawable(
      rawLatex = "\\frac{2}{6}",
      lineHeight = 20f,
      type = INLINE_TEXT_IMAGE,
      equationColor = Color.BLACK
    )
    urlImageParser.loadMathDrawable(
      rawLatex = "\\frac{2}{6}",
      lineHeight = 19f,
      type = INLINE_TEXT_IMAGE,
      equationColor = Color.BLACK
    )
    urlImageParser.loadMathDrawable(
      rawLatex = "\\frac{2}{6}",
      lineHeight = 20f,
      type = BLOCK_IMAGE,
      equationColor = Color.BLACK
    )

    val mathDrawables = testGlideImageLoader.getLoadedMathDrawables()
    assertThat(mathDrawables).hasSize(4)
  }

  @Test
  @Config(qualifiers = "night")
  fun testDraw_nightMode_blockBitmap_drawsWhiteRoundedBackgroundWithPadding() {
    val padding = context.resources.getDimensionPixelSize(R.dimen.block_image_background_padding)
    assertThat(padding).isGreaterThan(0)
    val parser = createUrlImageParser(FakeImageLoader(context))
    val drawable = parser.loadDrawable("test_image.png", BLOCK_IMAGE)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val shadowCanvas = drawToCanvas(drawable)

    assertThat(shadowCanvas.roundRectPaintHistoryCount).isEqualTo(1)
    val drawnRoundRect = shadowCanvas.getDrawnRoundRect(0)
    assertThat(drawnRoundRect.paint.color).isEqualTo(Color.WHITE)
    val expectedCornerRadius =
      context.resources.getDimension(R.dimen.block_image_background_corner_radius)
    assertThat(drawnRoundRect.rx).isWithin(1e-5f).of(expectedCornerRadius)
    assertThat(drawnRoundRect.ry).isWithin(1e-5f).of(expectedCornerRadius)
    assertThat(drawnRoundRect.rect).isEqualTo(RectF(drawable.bounds))
    val minimumImageSize = context.resources.getDimensionPixelSize(R.dimen.minimum_image_size)
    assertThat(drawable.bounds.width()).isEqualTo(minimumImageSize + 2 * padding)
    assertThat(drawable.bounds.height()).isEqualTo(minimumImageSize + 2 * padding)
  }

  @Test
  @Config(qualifiers = "night")
  fun testDraw_nightMode_blockSvg_drawsWhiteRoundedBackgroundWithPadding() {
    val padding = context.resources.getDimensionPixelSize(R.dimen.block_image_background_padding)
    val minimumImageSize = context.resources.getDimensionPixelSize(R.dimen.minimum_image_size)
    val fakeImageLoader = FakeImageLoader(context)
    val parser = createUrlImageParser(fakeImageLoader)
    val drawable = parser.loadDrawable("test_image.svg", BLOCK_IMAGE)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val shadowCanvas = drawToCanvas(drawable)

    assertThat(shadowCanvas.roundRectPaintHistoryCount).isEqualTo(1)
    val drawnRoundRect = shadowCanvas.getDrawnRoundRect(0)
    assertThat(drawnRoundRect.paint.color).isEqualTo(Color.WHITE)
    val expectedCornerRadius =
      context.resources.getDimension(R.dimen.block_image_background_corner_radius)
    assertThat(drawnRoundRect.rx).isWithin(1e-5f).of(expectedCornerRadius)
    assertThat(drawnRoundRect.ry).isWithin(1e-5f).of(expectedCornerRadius)
    assertThat(drawnRoundRect.rect).isEqualTo(RectF(drawable.bounds))
    assertThat(drawable.bounds.width()).isEqualTo(minimumImageSize + 2 * padding)
    assertThat(drawable.bounds.height()).isEqualTo(minimumImageSize + 2 * padding)
    val innerDrawable = fakeImageLoader.lastLoadedBlockDrawable
    assertThat(innerDrawable?.bounds).isEqualTo(
      Rect(
        drawable.bounds.left + padding,
        drawable.bounds.top + padding,
        drawable.bounds.right - padding,
        drawable.bounds.bottom - padding
      )
    )
  }

  @Test
  @Config(qualifiers = "night")
  fun testDraw_nightMode_getDrawableSvg_drawsWhiteRoundedBackground() {
    val parser = createUrlImageParser(FakeImageLoader(context))
    val drawable = parser.getDrawable("test_image.svg")
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val shadowCanvas = drawToCanvas(drawable)

    assertThat(shadowCanvas.roundRectPaintHistoryCount).isEqualTo(1)
    val drawnRoundRect = shadowCanvas.getDrawnRoundRect(0)
    assertThat(drawnRoundRect.paint.color).isEqualTo(Color.WHITE)
  }

  @Test
  @Config(qualifiers = "notnight")
  fun testDraw_lightMode_blockSvg_doesNotDrawBackgroundOrAddPadding() {
    assertThat(
      context.getColor(R.color.component_color_shared_block_image_background_color)
    ).isEqualTo(Color.TRANSPARENT)
    val minimumImageSize = context.resources.getDimensionPixelSize(R.dimen.minimum_image_size)
    val fakeImageLoader = FakeImageLoader(context)
    val parser = createUrlImageParser(fakeImageLoader)
    val drawable = parser.loadDrawable("test_image.svg", BLOCK_IMAGE)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val shadowCanvas = drawToCanvas(drawable)

    assertThat(shadowCanvas.roundRectPaintHistoryCount).isEqualTo(0)
    assertThat(drawable.bounds.width()).isEqualTo(minimumImageSize)
    assertThat(drawable.bounds.height()).isEqualTo(minimumImageSize)
    assertThat(fakeImageLoader.lastLoadedBlockDrawable?.bounds).isEqualTo(drawable.bounds)
  }

  @Test
  @Config(qualifiers = "notnight")
  fun testDraw_lightMode_blockBitmap_doesNotDrawBackgroundOrAddPadding() {
    assertThat(
      context.getColor(R.color.component_color_shared_block_image_background_color)
    ).isEqualTo(Color.TRANSPARENT)
    val minimumImageSize = context.resources.getDimensionPixelSize(R.dimen.minimum_image_size)
    val parser = createUrlImageParser(FakeImageLoader(context))
    val drawable = parser.loadDrawable("test_image.png", BLOCK_IMAGE)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val shadowCanvas = drawToCanvas(drawable)

    assertThat(shadowCanvas.roundRectPaintHistoryCount).isEqualTo(0)
    assertThat(drawable.bounds.width()).isEqualTo(minimumImageSize)
    assertThat(drawable.bounds.height()).isEqualTo(minimumImageSize)
  }

  @Test
  @Config(qualifiers = "night")
  fun testDraw_nightMode_inlineSvg_doesNotDrawBackground() {
    val parser = createUrlImageParser(FakeImageLoader(context))
    val drawable = parser.loadDrawable("test_image.svg", INLINE_TEXT_IMAGE)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val shadowCanvas = drawToCanvas(drawable)

    assertThat(shadowCanvas.roundRectPaintHistoryCount).isEqualTo(0)
  }

  @Test
  @Config(qualifiers = "night")
  fun testDraw_nightMode_blockMathDrawable_doesNotDrawBackground() {
    val parser = createUrlImageParser(FakeImageLoader(context))
    val drawable = parser.loadMathDrawable(
      rawLatex = "\\frac{2}{6}",
      lineHeight = 20f,
      equationColor = Color.BLACK,
      type = BLOCK_IMAGE
    )
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val shadowCanvas = drawToCanvas(drawable)

    assertThat(shadowCanvas.roundRectPaintHistoryCount).isEqualTo(0)
  }

  @Test
  @Config(qualifiers = "night")
  fun testDraw_nightMode_wideSvgInAnswerChoiceNextToRadioButton_fitsWithoutClippingOrSqueezing() {
    assertWideSvgFitsAnswerChoiceNextToRadioButton(View.LAYOUT_DIRECTION_LTR)
  }

  @Test
  @Config(qualifiers = "night")
  fun testDraw_nightMode_rtlWideSvgInAnswerChoiceNextToRadioButton_fitsWithoutClipping() {
    assertWideSvgFitsAnswerChoiceNextToRadioButton(View.LAYOUT_DIRECTION_RTL)
  }

  private fun assertWideSvgFitsAnswerChoiceNextToRadioButton(textLayoutDirection: Int) {
    val padding = context.resources.getDimensionPixelSize(R.dimen.block_image_background_padding)
    val maxContentItemPadding =
      context.resources.getDimensionPixelSize(R.dimen.maximum_content_item_padding)
    val marginPx = (12 * context.resources.displayMetrics.density).toInt()
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    val relativeLayout = RelativeLayout(activity).apply {
      layoutDirection = textLayoutDirection
      layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
      )
    }
    val radioButton = RadioButton(activity).apply {
      id = View.generateViewId()
      layoutDirection = textLayoutDirection
      layoutParams = RelativeLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
      )
    }
    val answerTextView = TextView(activity).apply {
      layoutDirection = textLayoutDirection
      layoutParams = RelativeLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
      ).apply {
        addRule(RelativeLayout.END_OF, radioButton.id)
        marginStart = marginPx
        marginEnd = marginPx
      }
    }
    relativeLayout.addView(radioButton)
    relativeLayout.addView(answerTextView)
    activity.setContentView(relativeLayout)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertThat(radioButton.width).isGreaterThan(0)
    val availableAnswerWidth = relativeLayout.width - radioButton.width - 2 * marginPx

    val fakeImageLoader = FakeImageLoader(context, svgWidth = 800, svgHeight = 200)
    val parser = createUrlImageParser(
      fakeImageLoader,
      htmlContentTextView = answerTextView,
      imageCenterAlign = false
    )
    val drawable = parser.loadDrawable("wide_answer_choice.svg", BLOCK_IMAGE)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val shadowCanvas = drawToCanvas(drawable)

    assertThat(drawable.bounds.left).isEqualTo(0)
    assertThat(drawable.bounds.right).isAtMost(availableAnswerWidth - maxContentItemPadding)
    assertThat(shadowCanvas.roundRectPaintHistoryCount).isEqualTo(1)
    assertThat(shadowCanvas.getDrawnRoundRect(0).rect).isEqualTo(RectF(drawable.bounds))

    val innerBounds = fakeImageLoader.lastLoadedBlockDrawable?.bounds
    assertThat(innerBounds).isEqualTo(
      Rect(
        drawable.bounds.left + padding,
        drawable.bounds.top + padding,
        drawable.bounds.right - padding,
        drawable.bounds.bottom - padding
      )
    )
    val aspectRatio = innerBounds!!.width().toFloat() / innerBounds.height().toFloat()
    assertThat(aspectRatio).isWithin(0.1f).of(800f / 200f)
  }

  private fun createUrlImageParser(imageLoader: ImageLoader): UrlImageParser {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    val laidOutView = TextView(activity).apply {
      layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
      )
    }
    activity.setContentView(laidOutView)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    return createUrlImageParser(imageLoader, laidOutView, imageCenterAlign = true)
  }

  private fun createUrlImageParser(
    imageLoader: ImageLoader,
    htmlContentTextView: TextView,
    imageCenterAlign: Boolean
  ): UrlImageParser {
    return UrlImageParser.Factory(
      context,
      gcsPrefix,
      imageDownloadUrlTemplate,
      imageLoader,
      consoleLogger,
      machineLocale
    ).create(
      htmlContentTextView,
      gcsResourceName = "test_gcs_bucket",
      entityType = "test_entity_type",
      entityId = "test_entity_id",
      imageCenterAlign = imageCenterAlign
    )
  }

  private fun drawToCanvas(drawable: Drawable): ShadowCanvas {
    val outputBitmap = Bitmap.createBitmap(500, 500, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(outputBitmap)
    drawable.draw(canvas)
    return Shadows.shadowOf(canvas)
  }

  private class FakeImageLoader(
    private val context: Context,
    svgWidth: Int = 100,
    svgHeight: Int = 100
  ) : ImageLoader {
    private val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
    private val svg = ScalableVectorGraphic(
      "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"$svgWidth\" height=\"$svgHeight\" " +
        "style=\"vertical-align: 0px;\"></svg>"
    )
    var lastLoadedBlockDrawable: BlockPictureDrawable? = null
      private set

    override fun loadBitmap(
      imageUrl: String,
      target: ImageTarget<Bitmap>,
      transformations: List<ImageTransformation>
    ) {
      if (target is CustomImageTarget) {
        target.customTarget.onResourceReady(bitmap, /* transition= */ null)
      }
    }

    override fun loadBlockSvg(
      imageUrl: String,
      target: ImageTarget<BlockPictureDrawable>,
      transformations: List<ImageTransformation>,
      preserveAspectRatio: Boolean
    ) {
      if (target is CustomImageTarget) {
        val blockDrawable = BlockPictureDrawable(context, svg)
        lastLoadedBlockDrawable = blockDrawable
        target.customTarget.onResourceReady(blockDrawable, /* transition= */ null)
      }
    }

    override fun loadTextSvg(
      imageUrl: String,
      target: ImageTarget<TextPictureDrawable>,
      transformations: List<ImageTransformation>
    ) {
      if (target is CustomImageTarget) {
        target.customTarget.onResourceReady(
          TextPictureDrawable(context, svg),
          /* transition= */ null
        )
      }
    }

    override fun loadDrawable(
      imageDrawableResId: Int,
      target: ImageTarget<Drawable>,
      transformations: List<ImageTransformation>
    ) {}

    override fun loadMathDrawable(
      rawLatex: String,
      lineHeight: Float,
      useInlineRendering: Boolean,
      equationColor: Int,
      target: ImageTarget<Bitmap>
    ) {
      if (target is CustomImageTarget) {
        target.customTarget.onResourceReady(bitmap, /* transition= */ null)
      }
    }
  }

  private fun setUpTestApplicationComponent() {
    DaggerUrlImageParserTest_TestApplicationComponent.builder()
      .setApplication(ApplicationProvider.getApplicationContext())
      .build()
      .inject(this)
  }

  @Module
  interface TestModule {
    @Binds
    fun provideContext(application: Application): Context
  }

  // TODO(#89): Move this to a common test application component.
  @Singleton
  @Component(
    modules = [
      AssetModule::class,
      FakeOppiaClockModule::class,
      ImageParsingModule::class,
      PlatformParameterSingletonModule::class,
      TestPlatformParameterModule::class,
      LocaleProdModule::class,
      LoggerModule::class,
      RobolectricModule::class,
      TestDispatcherModule::class,
      TestImageLoaderModule::class,
      TestLogReportingModule::class,
      TestModule::class
    ]
  )
  interface TestApplicationComponent {
    @Component.Builder
    interface Builder {
      @BindsInstance
      fun setApplication(application: Application): Builder
      fun build(): TestApplicationComponent
    }

    fun inject(urlImageParserTest: UrlImageParserTest)
  }
}
