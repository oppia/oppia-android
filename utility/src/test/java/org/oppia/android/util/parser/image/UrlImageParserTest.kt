package org.oppia.android.util.parser.image

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Looper
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.Binds
import dagger.BindsInstance
import dagger.Component
import dagger.Module
import org.junit.After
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
import org.oppia.android.util.logging.LoggerModule
import org.oppia.android.util.parser.html.CustomHtmlContentHandler.ImageRetriever.Type.BLOCK_IMAGE
import org.oppia.android.util.parser.html.CustomHtmlContentHandler.ImageRetriever.Type.INLINE_TEXT_IMAGE
import org.robolectric.Robolectric
import org.robolectric.Shadows
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.LooperMode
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

  private lateinit var testView: TextView
  private lateinit var urlImageParser: UrlImageParser
  private val activityControllers = mutableListOf<ActivityController<Activity>>()

  private val minimumImageSize: Int
    get() = context.resources.getDimensionPixelSize(R.dimen.minimum_image_size)

  private val maxContentItemPadding: Int
    get() = context.resources.getDimensionPixelSize(R.dimen.maximum_content_item_padding)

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

  @After
  fun tearDown() {
    activityControllers.forEach { it.pause().stop().destroy() }
    activityControllers.clear()
  }

  // TODO(#277): Add sizing tests for inline SVG & LaTeX images, and for RTL alignment.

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
  fun testLoadDrawable_bitmap_blockType_beforeImageLoads_hasEmptyBounds() {
    val textView = createAttachedTextView(widthPx = 600)
    testGlideImageLoader.arrangeCustomTargetBitmap("test_image.png", createBitmap(10, 10))
    val parser = createParser(textView, imageCenterAlign = true)

    val drawable = parser.loadDrawable("test_image.png", BLOCK_IMAGE)

    // The drawable is only sized once the loaded image has been laid out in the TextView.
    assertThat(drawable.bounds).isEqualTo(Rect())
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertThat(drawable.bounds.isEmpty).isFalse()
  }

  @Test
  fun testLoadDrawable_smallBitmap_blockType_scalesUpToMinimumImageSize() {
    val textView = createAttachedTextView(widthPx = 600)

    val drawable = loadArrangedBitmap(textView, imageCenterAlign = true, width = 10, height = 10)

    assertThat(drawable.bounds.width()).isEqualTo(minimumImageSize)
    assertThat(drawable.bounds.height()).isEqualTo(minimumImageSize)
  }

  @Test
  fun testLoadDrawable_smallNonSquareBitmap_blockType_keepsAspectRatioWhenScaledUp() {
    val textView = createAttachedTextView(widthPx = 600)

    val drawable = loadArrangedBitmap(textView, imageCenterAlign = true, width = 10, height = 20)

    // The shorter side (width) is scaled up to the minimum size, and the height scales with it.
    assertThat(drawable.bounds.width()).isEqualTo(minimumImageSize)
    assertThat(drawable.bounds.height()).isEqualTo(minimumImageSize * 2)
  }

  @Test
  fun testLoadDrawable_largeBitmap_blockType_scalesDownToFitViewWidth() {
    val viewWidth = 600
    val textView = createAttachedTextView(widthPx = viewWidth)

    val drawable =
      loadArrangedBitmap(textView, imageCenterAlign = true, width = 2_000, height = 1_000)

    // The image is first scaled down (keeping its 2:1 aspect ratio) to the view width minus the
    // content item padding. The padding is then subtracted from the width a second time without
    // adjusting the height, so the final drawable is slightly less wide than 2:1 (e.g. 552x288 for
    // a 600px wide view). This test captures the current behavior.
    val maximumImageSize = viewWidth - maxContentItemPadding
    assertThat(drawable.bounds.width()).isEqualTo(maximumImageSize - maxContentItemPadding)
    assertThat(drawable.bounds.height()).isEqualTo(maximumImageSize / 2)
  }

  @Test
  fun testLoadDrawable_bitmap_blockType_centerAligned_isHorizontallyCentered() {
    val viewWidth = 600
    val textView = createAttachedTextView(widthPx = viewWidth)

    val drawable = loadArrangedBitmap(textView, imageCenterAlign = true, width = 10, height = 10)

    assertThat(drawable.bounds.width()).isEqualTo(minimumImageSize)
    assertThat(drawable.bounds.left).isEqualTo((viewWidth - minimumImageSize) / 2)
    assertThat(drawable.bounds.top).isEqualTo(0)
  }

  @Test
  fun testLoadDrawable_bitmap_blockType_notCenterAligned_isLeftAligned() {
    val textView = createAttachedTextView(widthPx = 600)

    val drawable = loadArrangedBitmap(textView, imageCenterAlign = false, width = 10, height = 10)

    assertThat(drawable.bounds.width()).isEqualTo(minimumImageSize)
    assertThat(drawable.bounds.left).isEqualTo(0)
    assertThat(drawable.bounds.top).isEqualTo(0)
  }

  /**
   * Returns a new [TextView] with a fixed width of [widthPx] pixels that's attached to a visible
   * activity, so that images loaded into it can be laid out.
   */
  private fun createAttachedTextView(widthPx: Int): TextView {
    val controller = Robolectric.buildActivity(Activity::class.java).create()
    activityControllers += controller
    val activity = controller.get()
    val textView = TextView(activity)
    val container = FrameLayout(activity)
    container.addView(
      textView, FrameLayout.LayoutParams(widthPx, FrameLayout.LayoutParams.WRAP_CONTENT)
    )
    activity.setContentView(container)
    controller.start().resume().visible()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    return textView
  }

  /** Returns a new [UrlImageParser] that loads images into the specified [textView]. */
  private fun createParser(textView: TextView, imageCenterAlign: Boolean): UrlImageParser {
    return urlImageParserFactory.create(
      textView,
      gcsResourceName = "test_gcs_bucket",
      entityType = "test_entity_type",
      entityId = "test_entity_id",
      imageCenterAlign = imageCenterAlign
    )
  }

  /**
   * Loads a block bitmap image of the specified pixel [width] and [height] into [textView], and
   * returns the drawable once it has been laid out.
   */
  private fun loadArrangedBitmap(
    textView: TextView,
    imageCenterAlign: Boolean,
    width: Int,
    height: Int
  ): Drawable {
    val filename = "test_image_${width}x$height.png"
    testGlideImageLoader.arrangeCustomTargetBitmap(filename, createBitmap(width, height))
    val drawable = createParser(textView, imageCenterAlign).loadDrawable(filename, BLOCK_IMAGE)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    return drawable
  }

  private fun createBitmap(width: Int, height: Int): Bitmap =
    Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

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
