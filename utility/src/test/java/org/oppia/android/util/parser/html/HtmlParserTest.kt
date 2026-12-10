package org.oppia.android.util.parser.html

import android.app.Activity
import android.app.Application
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.BulletSpan
import android.text.style.ClickableSpan
import android.text.style.ImageSpan
import android.text.style.LeadingMarginSpan
import android.text.style.URLSpan
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.openLinkWithText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.Component
import org.hamcrest.CoreMatchers
import org.hamcrest.Matchers.not
import org.json.JSONObject
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
import org.mockito.Captor
import org.mockito.Mock
import org.mockito.Mockito.mock
import org.mockito.Mockito.reset
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoMoreInteractions
import org.mockito.junit.MockitoJUnit
import org.mockito.junit.MockitoRule
import org.oppia.android.app.activity.ActivityComponent
import org.oppia.android.app.activity.ActivityComponentFactory
import org.oppia.android.app.activity.route.ActivityRouterModule
import org.oppia.android.app.application.ApplicationComponent
import org.oppia.android.app.application.ApplicationInjector
import org.oppia.android.app.application.ApplicationInjectorProvider
import org.oppia.android.app.application.ApplicationModule
import org.oppia.android.app.application.ApplicationStartupListenerModule
import org.oppia.android.app.application.testing.TestingBuildFlavorModule
import org.oppia.android.app.devoptions.DeveloperOptionsModule
import org.oppia.android.app.devoptions.DeveloperOptionsStarterModule
import org.oppia.android.app.model.LanguageSupportDefinition
import org.oppia.android.app.model.OppiaLanguage
import org.oppia.android.app.model.OppiaLocaleContext
import org.oppia.android.app.model.OppiaRegion
import org.oppia.android.app.model.RegionSupportDefinition
import org.oppia.android.app.player.state.itemviewmodel.SplitScreenInteractionModule
import org.oppia.android.app.shim.ViewBindingShimModule
import org.oppia.android.app.testing.activity.TestActivity
import org.oppia.android.app.translation.AppLanguageLocaleHandler
import org.oppia.android.app.translation.testing.ActivityRecreatorTestModule
import org.oppia.android.data.backends.gae.NetworkConfigProdModule
import org.oppia.android.data.backends.gae.RetrofitModule
import org.oppia.android.data.backends.gae.RetrofitServiceModule
import org.oppia.android.domain.classify.InteractionsModule
import org.oppia.android.domain.classify.rules.algebraicexpressioninput.AlgebraicExpressionInputModule
import org.oppia.android.domain.classify.rules.continueinteraction.ContinueModule
import org.oppia.android.domain.classify.rules.dragAndDropSortInput.DragDropSortInputModule
import org.oppia.android.domain.classify.rules.fractioninput.FractionInputModule
import org.oppia.android.domain.classify.rules.imageClickInput.ImageClickInputModule
import org.oppia.android.domain.classify.rules.itemselectioninput.ItemSelectionInputModule
import org.oppia.android.domain.classify.rules.mathequationinput.MathEquationInputModule
import org.oppia.android.domain.classify.rules.multiplechoiceinput.MultipleChoiceInputModule
import org.oppia.android.domain.classify.rules.numberwithunits.NumberWithUnitsRuleModule
import org.oppia.android.domain.classify.rules.numericexpressioninput.NumericExpressionInputModule
import org.oppia.android.domain.classify.rules.numericinput.NumericInputRuleModule
import org.oppia.android.domain.classify.rules.ratioinput.RatioInputModule
import org.oppia.android.domain.classify.rules.textinput.TextInputRuleModule
import org.oppia.android.domain.exploration.ExplorationProgressModule
import org.oppia.android.domain.exploration.ExplorationStorageModule
import org.oppia.android.domain.hintsandsolution.HintsAndSolutionConfigModule
import org.oppia.android.domain.hintsandsolution.HintsAndSolutionProdModule
import org.oppia.android.domain.onboarding.ExpirationMetaDataRetrieverModule
import org.oppia.android.domain.oppialogger.LogStorageModule
import org.oppia.android.domain.oppialogger.LoggingIdentifierModule
import org.oppia.android.domain.oppialogger.analytics.ApplicationLifecycleModule
import org.oppia.android.domain.oppialogger.analytics.CpuPerformanceSnapshotterModule
import org.oppia.android.domain.oppialogger.logscheduler.MetricLogSchedulerModule
import org.oppia.android.domain.oppialogger.loguploader.LogReportWorkerModule
import org.oppia.android.domain.platformparameter.PlatformParameterSingletonModule
import org.oppia.android.domain.question.QuestionModule
import org.oppia.android.domain.workmanager.WorkManagerConfigurationModule
import org.oppia.android.testing.RunOn
import org.oppia.android.testing.TestImageLoaderModule
import org.oppia.android.testing.TestLogReportingModule
import org.oppia.android.testing.TestPlatform
import org.oppia.android.testing.firebase.TestAuthenticationModule
import org.oppia.android.testing.junit.DefineAppLanguageLocaleContext
import org.oppia.android.testing.junit.InitializeDefaultLocaleRule
import org.oppia.android.testing.mockito.capture
import org.oppia.android.testing.platformparameter.TestPlatformParameterModule
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.TestCoroutineDispatchers
import org.oppia.android.testing.threading.TestDispatcherModule
import org.oppia.android.testing.time.FakeOppiaClockModule
import org.oppia.android.util.accessibility.AccessibilityTestModule
import org.oppia.android.util.caching.AssetModule
import org.oppia.android.util.gcsresource.DefaultResourceBucketName
import org.oppia.android.util.gcsresource.GcsResourceModule
import org.oppia.android.util.locale.AndroidLocaleFactory
import org.oppia.android.util.locale.DisplayLocaleImpl
import org.oppia.android.util.locale.LocaleProdModule
import org.oppia.android.util.locale.OppiaBidiFormatter
import org.oppia.android.util.locale.OppiaLocale
import org.oppia.android.util.logging.ConsoleLogger
import org.oppia.android.util.logging.LoggerModule
import org.oppia.android.util.logging.SyncStatusModule
import org.oppia.android.util.networking.NetworkConnectionDebugUtilModule
import org.oppia.android.util.networking.NetworkConnectionUtilDebugModule
import org.oppia.android.util.parser.image.ImageParsingModule
import org.oppia.android.util.parser.image.TestGlideImageLoader
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import org.xml.sax.helpers.AttributesImpl
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass

// TODO(#277): Add tests for UrlImageParser.
/** Tests for [HtmlParser]. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(application = HtmlParserTest.TestApplication::class, qualifiers = "port-xxhdpi")
@DefineAppLanguageLocaleContext(
  oppiaLanguageEnumId = OppiaLanguage.ENGLISH_VALUE,
  appStringIetfTag = "en",
  appStringAndroidLanguageId = "en"
)
class HtmlParserTest {
  @get:Rule val initializeDefaultLocaleRule = InitializeDefaultLocaleRule()
  @field:[Rule JvmField] val mockitoRule: MockitoRule = MockitoJUnit.rule()

  @Mock lateinit var mockCustomOppiaTagActionListener: HtmlParser.CustomOppiaTagActionListener
  @Mock lateinit var mockPolicyOppiaTagActionListener: HtmlParser.PolicyOppiaTagActionListener

  @Captor lateinit var viewCaptor: ArgumentCaptor<View>
  @Captor lateinit var stringCaptor: ArgumentCaptor<String>
  @Captor lateinit var policyTypeCaptor: ArgumentCaptor<PolicyType>

  @Inject lateinit var context: Context
  @Inject lateinit var testCoroutineDispatchers: TestCoroutineDispatchers
  @Inject lateinit var htmlParserFactory: HtmlParser.Factory
  @Inject lateinit var machineLocale: OppiaLocale.MachineLocale
  @Inject lateinit var androidLocaleFactory: AndroidLocaleFactory
  @Inject lateinit var formatterFactory: OppiaBidiFormatter.Factory
  @Inject lateinit var appLanguageLocaleHandler: AppLanguageLocaleHandler
  @Inject lateinit var testGlideImageLoader: TestGlideImageLoader
  @Inject lateinit var consoleLogger: ConsoleLogger
  @field:[Inject DefaultResourceBucketName] lateinit var resourceBucketName: String

  @Before
  fun setUp() {
    setUpTestApplicationComponent()
    Intents.init()
  }

  @After
  fun tearDown() {
    Intents.release()
  }

  @Test
  fun testHtmlContent_withNoImageSupport_handleCustomPolicyTag_parsedHtmlDisplaysStyledText() {
    val htmlParser = htmlParserFactory.create(
      policyOppiaTagActionListener = mockPolicyOppiaTagActionListener,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView =
          it.findViewById(R.id.test_html_content_text_view)

        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "By using %s, you agree to our <br> <oppia-noninteractive-policy link=\"tos\">" +
            " Terms of Service </oppia-noninteractive-policy> and <oppia-noninteractive-policy " +
            "link=\"privacy\">Privacy Policy </oppia-noninteractive-policy>.",
          textView,
          supportsLinks = true,
          supportsConceptCards = false
        )
        textView.text = htmlResult

        // Verify the displayed text is correct & has a clickable span.
        val clickableSpans = htmlResult.getSpansFromWholeString(ClickableSpan::class)
        assertThat(htmlResult.toString()).isEqualTo(
          "By using %s, you agree to our \n" +
            "Terms of Service and Privacy Policy."
        )
        assertThat(clickableSpans).hasLength(2)
        clickableSpans.first().onClick(textView)

        // Verify that the tag listener is called.
        verify(mockPolicyOppiaTagActionListener).onPolicyPageLinkClicked(
          capture(policyTypeCaptor)
        )
        assertThat(policyTypeCaptor.value).isEqualTo(PolicyType.TERMS_OF_SERVICE)
      }
    }
  }

  @Test
  fun testHtmlContent_withNoImageSupport_handleImage_notParsed() {
    val htmlParser = htmlParserFactory.create(
      policyOppiaTagActionListener = mockPolicyOppiaTagActionListener,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val htmlResult = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        htmlParser.parseOppiaHtml(
          "<oppia-noninteractive-image filepath-with-value=\"test.png\">" +
            "</oppia-noninteractive-image>",
          textView
        )
      }

      // Verify that no image span is added since image support isn't enabled, and that nothing at
      // all is rendered (the AOSP whitespace workaround only applies when there's an image span).
      val imageSpans = htmlResult.getSpansFromWholeString(ImageSpan::class)
      assertThat(imageSpans).hasLength(0)
      assertThat(htmlResult.toString()).isEmpty()
      onView(withId(R.id.test_html_content_text_view)).check(matches(withText("")))
    }
  }

  @Test
  fun testHtmlContent_withImageSupport_handleCustomOppiaTags_parsedHtmlDisplaysStyledText() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val (textView, htmlResult) = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "\u003cp\u003e\"Let's try one last question,\" said Mr. Baker. \"Here's a " +
            "pineapple cake cut into pieces.\"\u003c/p\u003e\u003coppia-noninteractive-image " +
            "alt-with-value=\"\u0026amp;quot;Pineapple" +
            " cake with 7/9 having cherries.\u0026amp;quot;\" caption-with-value=\"\u0026" +
            "amp;quot;\u0026amp;quot;\" filepath-with-value=\"\u0026amp;quot;" +
            "pineapple_cake_height_479_width_480.png\u0026amp;quot;\"\u003e\u003c/" +
            "oppia-noninteractive-image\u003e\u003cp\u003e\u00a0\u003c/p\u003e\u003cp" +
            "\u003e\u003cstrong\u003eQuestion 6\u003c/strong\u003e: What " +
            "fraction of the cake has big red cherries in the pineapple slices?\u003c/p\u003e",
          textView
        )
        textView.text = htmlResult
        return@onActivityWithResult textView to htmlResult
      }
      assertThat(textView.text.toString()).isEqualTo(htmlResult.toString())
      onView(withId(R.id.test_html_content_text_view))
        .check(matches(isDisplayed()))
      onView(withId(R.id.test_html_content_text_view))
        .check(matches(withText(textView.text.toString())))
    }
  }

  @Test
  fun testHtmlContent_handleCustomOppiaTags_parsedHtmlDisplaysStyledText() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val (textView, htmlResult) = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "\u003cp\u003e\"Let's try one last question,\" said Mr. Baker. \"Here's a " +
            "pineapple cake cut into pieces.\"\u003c/p\u003e\u003coppia-noninteractive-image " +
            "alt-with-value=\"\u0026amp;quot;Pineapple" +
            " cake with 7/9 having cherries.\u0026amp;quot;\" caption-with-value=\"\u0026" +
            "amp;quot;\u0026amp;quot;\" filepath-with-value=\"\u0026amp;quot;" +
            "pineapple_cake_height_479_width_480.png\u0026amp;quot;\"\u003e\u003c/" +
            "oppia-noninteractive-image\u003e\u003cp\u003e\u00a0\u003c/p\u003e\u003cp" +
            "\u003e\u003cstrong\u003eQuestion 6\u003c/strong\u003e: What " +
            "fraction of the cake has big red cherries in the pineapple slices?\u003c/p\u003e",
          textView
        )
        textView.text = htmlResult
        return@onActivityWithResult textView to htmlResult
      }
      assertThat(textView.text.toString()).isEqualTo(htmlResult.toString())
      onView(withId(R.id.test_html_content_text_view))
        .check(matches(isDisplayed()))
      onView(withId(R.id.test_html_content_text_view))
        .check(matches(withText(textView.text.toString())))
    }
  }

  @Test
  fun testHtmlContent_nonCustomOppiaTags_notParsed() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val (textView, htmlResult) = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "\u003cp\u003e\"Let's try one last question,\" said Mr. Baker. \"Here's a " +
            "pineapple cake cut into pieces.\"\u003c/p\u003e\u003coppia--image " +
            "alt-with-value=\"\u0026amp;quot;Pineapple cake with 7/9 having cherries." +
            "\u0026amp;quot;\" caption-with-value=\"\u0026amp;quot;\u0026amp;quot;\"" +
            " filepath-value=\"\u0026amp;quot;pineapple_cake_height_479_width_480.png" +
            "\u0026amp;quot;\"\u003e\u003c/oppia-noninteractive-image" +
            "\u003e\u003cp\u003e\u00a0\u003c/p\u003e\u003cp\u003e\u003cstrongQuestion 6" +
            "\u003c/strong\u003e: What fraction of the cake has big " +
            "red cherries in the pineapple slices?\u003c/p\u003e",
          textView
        )
        return@onActivityWithResult textView to htmlResult
      }
      // The two strings aren't equal because this HTML contains a Non-Oppia/Non-Html tag e.g.
      // <image> tag and attributes "filepath-value" which isn't parsed.
      assertThat(textView.text.toString()).isNotEqualTo(htmlResult.toString())
      onView(withId(R.id.test_html_content_text_view)).check(matches(not(textView.text.toString())))
    }
  }

  @Test
  fun testHtmlContent_bulletList_isAddedCorrectlyWithNewLine() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val (_, htmlResult) = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "<ul><li>The counting numbers (1, 2, 3, 4, 5 ….)</li><li>How to tell whether one" +
            " counting number is bigger or smaller than another.</li></ul>",
          textView
        )
        textView.text = htmlResult
        return@onActivityWithResult textView to htmlResult
      }
      assertThat(htmlResult.toString()).isEqualTo(
        "The counting numbers (1, 2, 3, 4, 5 ….)\nHow to tell whether one counting " +
          "number is bigger or smaller than another."
      )
    }
  }

  @Test
  fun testHtmlContent_onlyWithImage_additionalSpacesAdded() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val htmlResult = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        return@onActivityWithResult htmlParser.parseOppiaHtml(
          "<oppia-noninteractive-image filepath-with-value=\"test.png\">" +
            "</oppia-noninteractive-image>",
          textView
        )
      }

      // Verify that the image span was parsed correctly.
      val imageSpans = htmlResult.getSpansFromWholeString(ImageSpan::class)
      assertThat(imageSpans).hasLength(1)
      assertThat(imageSpans.first().source).isEqualTo("test.png")
      // Verify that the image span is prefixed & suffixed with a space to work around an AOSP bug.
      assertThat(htmlResult.toString()).startsWith(" ")
      assertThat(htmlResult.toString()).endsWith(" ")
    }
  }

  @Test
  fun testHtmlContentParsing_removesUnwantedNewlines() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val (_, htmlResult) = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "<ul><li>\n\tThe counting numbers (1, 2, 3, 4, 5 ….)\n\n</li><li>\n\tHow to tell" +
            " whether one counting number is bigger or smaller than another.\n\n</li></ul>",
          textView
        )
        textView.text = htmlResult
        return@onActivityWithResult textView to htmlResult
      }

      assertThat(htmlResult.toString()).isEqualTo(
        "The counting numbers (1, 2, 3, 4, 5 ….)\nHow to tell whether one counting " +
          "number is bigger or smaller than another."
      )
    }
  }

  @Test
  fun testHtmlContentParsing_doesNotTrimNonNewlines() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val (_, htmlResult) = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "<ul><li>\n\ta). The counting numbers (1, 2, 3, 4, 5 ….)\n\n</li><li>\n\tHow to tell" +
            " whether one counting number is bigger or smaller than another...\n\n</li></ul>",
          textView
        )
        textView.text = htmlResult
        return@onActivityWithResult textView to htmlResult
      }

      assertThat(htmlResult.toString()).isEqualTo(
        "a). The counting numbers (1, 2, 3, 4, 5 ….)\nHow to tell whether one counting " +
          "number is bigger or smaller than another..."
      )
    }
  }

  @Test
  fun testHtmlContentParsing_withImageTag_trimsLeadingAndTrailingNewlines() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val htmlResult = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        return@onActivityWithResult htmlParser.parseOppiaHtml(
          "\n<oppia-noninteractive-image filepath-with-value=\"test.png\">" +
            "</oppia-noninteractive-image>\n",
          textView
        )
      }
      val imageSpans = htmlResult.getSpansFromWholeString(ImageSpan::class)
      assertThat(imageSpans).hasLength(1)
      assertThat(imageSpans.first().source).isEqualTo("test.png")

      assertThat(htmlResult.toString().startsWith("\n")).isFalse()
      assertThat(htmlResult.toString().endsWith("\n")).isFalse()
    }
  }

  @Test
  fun testHtmlContent_changeDeviceToLtr_textViewDirectionIsSetToLtr() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val textView = arrangeTextViewWithLayoutDirection(
        htmlParser,
        ViewCompat.LAYOUT_DIRECTION_LTR
      )
      assertThat(textView.textDirection).isEqualTo(View.TEXT_DIRECTION_LTR)
    }
  }

  @Test
  fun testHtmlParser_namespacedList_doesNotCreateFalseLinks() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val html = "<ul xmlns=\"http://www.w3.org/1999/xhtml\"><li>Test</li></ul>"

    runWithLaunchedActivity {
      val htmlResult = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        htmlParser.parseOppiaHtml(html, textView)
      }
      // Assert that zero link spans were accidentally generated
      val linkSpans = htmlResult.getSpans(0, htmlResult.length, URLSpan::class.java)
      assertThat(linkSpans).isEmpty()
    }
  }

  @Test
  fun testHtmlParser_withEmailAddress_linksWholeAddressWithMailto() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val html = "<p>Report a problem by contacting us at admin@oppia.org.</p>"

    runWithLaunchedActivity {
      val htmlResult = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        htmlParser.parseOppiaHtml(html, textView, supportsLinks = true)
      }
      val linkSpans = htmlResult.getSpans(0, htmlResult.length, URLSpan::class.java)
      assertThat(linkSpans).hasLength(1)
      val linkSpan = linkSpans.single()
      val linkedText =
        htmlResult.subSequence(htmlResult.getSpanStart(linkSpan), htmlResult.getSpanEnd(linkSpan))
      assertThat(linkedText.toString()).isEqualTo("admin@oppia.org")
      assertThat(linkSpan.url).isEqualTo("mailto:admin@oppia.org")
    }
  }

  @Test
  fun testHtmlParser_withEmailAddressAndWebUrl_linksBothSeparately() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val html = "<p>Visit https://www.oppia.org or write to admin@oppia.org</p>"

    runWithLaunchedActivity {
      val htmlResult = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        htmlParser.parseOppiaHtml(html, textView, supportsLinks = true)
      }
      val linkSpans = htmlResult.getSpans(0, htmlResult.length, URLSpan::class.java)
      val urls = linkSpans.map { it.url }
      assertThat(urls).containsExactly("https://www.oppia.org", "mailto:admin@oppia.org")
    }
  }

  @Test
  fun testHtmlParser_withEmailAddressAndWebUrl_linksNotSupported_createsNoLinks() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val html = "<p>Visit https://www.oppia.org or write to admin@oppia.org</p>"

    runWithLaunchedActivity {
      val htmlResult = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        htmlParser.parseOppiaHtml(html, textView, supportsLinks = false)
      }
      val linkSpans = htmlResult.getSpans(0, htmlResult.length, URLSpan::class.java)
      assertThat(linkSpans).isEmpty()
    }
  }

  // TODO(#3840): Make this test work on Espresso.
  @Test
  @DefineAppLanguageLocaleContext(
    oppiaLanguageEnumId = OppiaLanguage.ARABIC_VALUE,
    appStringIetfTag = "ar",
    appStringAndroidLanguageId = "ar"
  )
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testHtmlContent_changeDeviceToRtl_textViewDirectionIsSetToRtl() {
    val displayLocale = createDisplayLocaleImpl(EGYPT_ARABIC_CONTEXT)

    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = displayLocale
    )
    runWithLaunchedActivity {
      val textView = arrangeTextViewWithLayoutDirection(
        htmlParser,
        ViewCompat.LAYOUT_DIRECTION_RTL
      )
      assertThat(textView.textDirection).isEqualTo(View.TEXT_DIRECTION_RTL)
    }
  }

  @Test
  fun testHtmlContent_changeDeviceToRtlAndThenToLtr_textViewDirectionIsSetToRtlThenLtr() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      arrangeTextViewWithLayoutDirection(htmlParser, View.LAYOUT_DIRECTION_RTL)
      val textView = arrangeTextViewWithLayoutDirection(
        htmlParser,
        ViewCompat.LAYOUT_DIRECTION_LTR
      )
      assertThat(textView.textDirection).isEqualTo(View.TEXT_DIRECTION_LTR)
    }
  }

  @Test
  fun testHtmlContent_imageWithText_noAdditionalSpacesAdded() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val htmlResult = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        return@onActivityWithResult htmlParser.parseOppiaHtml(
          "A<oppia-noninteractive-image filepath-with-value=\"test.png\">" +
            "</oppia-noninteractive-image>",
          textView
        )
      }

      // Verify that the image span was parsed correctly.
      val imageSpans = htmlResult.getSpansFromWholeString(ImageSpan::class)
      assertThat(imageSpans).hasLength(1)
      assertThat(imageSpans.first().source).isEqualTo("test.png")
      // Verify that the image span does not start/end with a space since there is other text
      // present.
      assertThat(htmlResult.toString()).startsWith("A")
      assertThat(htmlResult.toString()).doesNotContain(" ")
    }
  }

  @Test
  fun testHtmlContent_withPngImage_loadsBitmap() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "A<oppia-noninteractive-image filepath-with-value=\"test.png\">" +
            "</oppia-noninteractive-image>",
          textView,
          supportsLinks = true,
          supportsConceptCards = true
        )
        textView.text = htmlResult
      }

      val loadedBitmaps = testGlideImageLoader.getLoadedBitmaps()
      assertThat(loadedBitmaps).hasSize(1)
      assertThat(loadedBitmaps.first()).contains("test.png")
    }
  }

  @Test
  fun testHtmlContent_withSvgImage_loadsBlockSvg() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "A<oppia-noninteractive-image filepath-with-value=\"test.svg\">" +
            "</oppia-noninteractive-image>",
          textView,
          supportsLinks = true,
          supportsConceptCards = true
        )
        textView.text = htmlResult
      }

      val loadedBlockImages = testGlideImageLoader.getLoadedBlockSvgs()
      assertThat(loadedBlockImages).hasSize(1)
      assertThat(loadedBlockImages.first()).contains("test.svg")
    }
  }

  @Test
  fun testHtmlContent_withConceptCard_conceptCardSupportDisabled_ignoresConceptCard() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val htmlResult = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        return@onActivityWithResult htmlParser.parseOppiaHtml(
          "Visit <oppia-noninteractive-skillreview skill_id-with-value=\"skill_id_1\" " +
            "text-with-value=\"refresher lesson\"></oppia-noninteractive-skillreview>",
          textView,
          supportsConceptCards = false
        )
      }

      // Verify the displayed text does not contain the concept card text, nor a clickable span.
      val clickableSpans = htmlResult.getSpansFromWholeString(ClickableSpan::class)
      assertThat(htmlResult.toString()).doesNotContain("refresher lesson")
      assertThat(clickableSpans).isEmpty()
    }
  }

  @Test
  fun testHtmlContent_withConceptCard_hasClickableSpanAndCorrectText() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      customOppiaTagActionListener = mockCustomOppiaTagActionListener,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val htmlResult = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        return@onActivityWithResult htmlParser.parseOppiaHtml(
          "Visit <oppia-noninteractive-skillreview skill_id-with-value=\"skill_id_1\" " +
            "text-with-value=\"refresher lesson\"></oppia-noninteractive-skillreview>",
          textView,
          supportsConceptCards = true
        )
      }

      // Verify the displayed text is correct & has a clickable span.
      val clickableSpans = htmlResult.getSpansFromWholeString(ClickableSpan::class)
      assertThat(htmlResult.toString()).isEqualTo("Visit refresher lesson")
      assertThat(clickableSpans).hasLength(1)
    }
  }

  @Test
  fun testHtmlContent_withWorkedExample_withoutLabels_ignoresWorkedExample() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)

    val htmlResult = htmlParser.parseOppiaHtml(WORKED_EXAMPLE_MARKUP, textView)

    // Note that the result is fully empty rather than whitespace: content that parses to nothing
    // must not pick up the padding that's only meant to work around the AOSP image span bug.
    assertThat(htmlResult.toString()).isEmpty()
    assertThat(textView.contentDescription.toString()).isEmpty()
  }

  @Test
  fun testHtmlContent_withWorkedExample_withoutLabels_preservesSurroundingContent() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)

    val htmlResult = htmlParser.parseOppiaHtml(
      "Content before.$WORKED_EXAMPLE_MARKUP Content after.",
      textView
    )

    assertThat(htmlResult.toString()).isEqualTo("Content before. Content after.")
    assertThat(textView.contentDescription.toString())
      .isEqualTo("Content before. Content after.")
  }

  @Test
  fun testHtmlContent_withWorkedExample_withLabels_rendersWorkedExample() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)

    val htmlResult = htmlParser.parseOppiaHtml(
      WORKED_EXAMPLE_MARKUP,
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    assertThat(htmlResult.toString()).isEqualTo(
      "Question:\nWhat is a fraction?\n\nAnswer:\nA fraction represents part of a whole."
    )
    assertThat(textView.contentDescription.toString()).isEqualTo(
      "Question: What is a fraction?\nAnswer: A fraction represents part of a whole."
    )
  }

  @Test
  fun testHtmlContent_withWorkedExample_withLabels_indentsWorkedExample() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)

    val htmlResult = htmlParser.parseOppiaHtml(
      WORKED_EXAMPLE_MARKUP,
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    // Verify that the worked example is indented. The margin itself comes from a dimension
    // resource, so it's scaled for the device's density rather than being a fixed pixel size.
    val leadingMarginSpan =
      htmlResult.getSpansFromWholeString(LeadingMarginSpan.Standard::class).single()
    assertThat(leadingMarginSpan.getLeadingMargin(/* first= */ true)).isGreaterThan(0)
  }

  @Test
  @DefineAppLanguageLocaleContext(
    oppiaLanguageEnumId = OppiaLanguage.ARABIC_VALUE,
    appStringIetfTag = "ar",
    appStringAndroidLanguageId = "ar"
  )
  fun testHtmlContent_withWorkedExample_rtlLocale_preservesLogicalReadingOrder() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = createDisplayLocaleImpl(EGYPT_ARABIC_CONTEXT)
    )
    val textView = TextView(context)
    ViewCompat.setLayoutDirection(textView, ViewCompat.LAYOUT_DIRECTION_RTL)

    val htmlResult = htmlParser.parseOppiaHtml(
      WORKED_EXAMPLE_MARKUP,
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    assertThat(textView.textDirection).isEqualTo(View.TEXT_DIRECTION_RTL)
    assertThat(htmlResult.toString().indexOf("Question:"))
      .isLessThan(htmlResult.toString().indexOf("Answer:"))
    assertThat(textView.contentDescription.toString().indexOf("Question:"))
      .isLessThan(textView.contentDescription.toString().indexOf("Answer:"))
  }

  @Test
  fun testHtmlContent_withWorkedExample_withNestedUnorderedList_usesOppiaBullets() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)

    val htmlResult = htmlParser.parseOppiaHtml(
      WORKED_EXAMPLE_WITH_NESTED_LISTS_MARKUP,
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    // Verify that the list nested in the question is rendered using Oppia's own bullets rather than
    // Android's built-in ones (which don't match the rest of the app's lists).
    val bulletSpans = htmlResult.getSpansFromWholeString(ListItemLeadingMarginSpan.UlSpan::class)
    assertThat(bulletSpans.map { htmlResult.getTextForSpan(it).trim() })
      .containsExactly("Two", "Three")
    assertThat(htmlResult.getSpansFromWholeString(BulletSpan::class)).isEmpty()
  }

  @Test
  fun testHtmlContent_withWorkedExample_withNestedOrderedList_usesOppiaNumbering() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)

    val htmlResult = htmlParser.parseOppiaHtml(
      WORKED_EXAMPLE_WITH_NESTED_LISTS_MARKUP,
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    // Verify that the ordered list nested in the answer is numbered rather than being rendered with
    // Android's built-in bullets.
    val numberSpans = htmlResult.getSpansFromWholeString(ListItemLeadingMarginSpan.OlSpan::class)
    assertThat(numberSpans.map { htmlResult.getTextForSpan(it).trim() })
      .containsExactly("Four", "Five")
  }

  @Test
  fun testHtmlContent_withWorkedExample_withNestedList_doesNotIndentAnswer() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)

    val htmlResult = htmlParser.parseOppiaHtml(
      WORKED_EXAMPLE_WITH_NESTED_LISTS_MARKUP,
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    // Verify that the question's last list item keeps its own bounds. Appending to a spannable
    // extends the spans that end where the new content starts, so without correction the item's
    // indentation would carry through the whole answer.
    val lastQuestionItem =
      htmlResult.getSpansFromWholeString(ListItemLeadingMarginSpan.UlSpan::class).last()
    assertThat(htmlResult.getTextForSpan(lastQuestionItem)).doesNotContain("Answer:")
  }

  @Test
  fun testHtmlContent_withWorkedExample_withNestedList_indentsMarkersWithTheExample() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)

    val htmlResult = htmlParser.parseOppiaHtml(
      WORKED_EXAMPLE_WITH_NESTED_LISTS_MARKUP,
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    // Verify that the nested lists are positioned against the worked example's own indentation.
    // Android applies that indentation in addition to each item's margin, so an item that isn't
    // aware of it draws its bullet or number at the start of the line instead, which leaves a gap
    // between the marker and the item's text.
    val exampleMargin = context.resources.getDimensionPixelSize(
      org.oppia.android.util.R.dimen.worked_example_leading_margin
    )
    val bulletSpan = htmlResult.getSpansFromWholeString(ListItemLeadingMarginSpan.UlSpan::class)
      .first()
    assertThat(bulletSpan.absoluteLeadingMargin)
      .isEqualTo(exampleMargin + bulletSpan.getLeadingMargin(/* first= */ true))
    val numberSpan = htmlResult.getSpansFromWholeString(ListItemLeadingMarginSpan.OlSpan::class)
      .first()
    assertThat(numberSpan.absoluteLeadingMargin)
      .isEqualTo(exampleMargin + numberSpan.getLeadingMargin(/* first= */ true))
  }

  @Test
  fun testHtmlContent_withListOutsideWorkedExample_doesNotIndentMarkers() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)

    val htmlResult = htmlParser.parseOppiaHtml("<ul><li>Two</li></ul>", textView)

    // Verify that a list that isn't within indented content still starts at the beginning of the
    // line.
    val bulletSpan = htmlResult.getSpansFromWholeString(ListItemLeadingMarginSpan.UlSpan::class)
      .first()
    assertThat(bulletSpan.absoluteLeadingMargin)
      .isEqualTo(bulletSpan.getLeadingMargin(/* first= */ true))
  }

  @Test
  fun testHtmlContent_withWorkedExampleWithinList_parsesOuterAndNestedLists() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)

    val htmlResult = htmlParser.parseOppiaHtml(
      "<ol><li>Outer</li><li>$WORKED_EXAMPLE_WITH_NESTED_LISTS_MARKUP</li></ol>",
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    // Verify that a worked example within a list item doesn't disturb the list that contains it
    // (the nested content is parsed part-way through the outer content's parsing).
    assertThat(htmlResult.getSpansFromWholeString(ListItemLeadingMarginSpan.OlSpan::class))
      .hasLength(4) // Two outer items, plus the two in the answer's ordered list.
    assertThat(htmlResult.getSpansFromWholeString(ListItemLeadingMarginSpan.UlSpan::class))
      .hasLength(2)
    assertThat(htmlResult.toString()).contains("Outer")
    assertThat(htmlResult.toString()).contains("Question:")
  }

  @Test
  fun testHtmlContent_withConsecutiveWorkedExamples_separatesThemWithABlankLine() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)

    val htmlResult = htmlParser.parseOppiaHtml(
      "<p>Intro</p>$WORKED_EXAMPLE_MARKUP$SECOND_WORKED_EXAMPLE_MARKUP<p>Outro</p>",
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    // Verify that the two examples are separated by a blank line, matching the spacing between an
    // example and the paragraph that precedes it. Without it the second example's question runs
    // straight into the first example's answer.
    assertThat(htmlResult.toString()).isEqualTo(
      "Intro\n\nQuestion:\nWhat is a fraction?\n\nAnswer:\nA fraction represents part of a whole." +
        "\n\nQuestion:\nWhat is a numerator?\n\nAnswer:\nThe number above the line.\n\nOutro"
    )
  }

  @Test
  fun testHtmlContent_withConsecutiveWorkedExamplesEndingInLists_doesNotAccumulateMargins() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)
    val firstExample = createWorkedExampleMarkup(
      questionHtml = "First question",
      answerHtml =
        "<ul xmlns=\"http://www.w3.org/1999/xhtml\"><li>First answer</li></ul>"
    )
    val secondExample = createWorkedExampleMarkup(
      questionHtml = "Second question",
      answerHtml =
        "<ul xmlns=\"http://www.w3.org/1999/xhtml\"><li>Second answer</li></ul>"
    )
    val thirdExample = createWorkedExampleMarkup(
      questionHtml = "Third question",
      answerHtml =
        "<ul xmlns=\"http://www.w3.org/1999/xhtml\"><li>Third answer</li></ul>"
    )

    val htmlResult = htmlParser.parseOppiaHtml(
      firstExample + secondExample + thirdExample,
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    val questionRanges =
      listOf("First question", "Second question", "Third question").map { question ->
        val questionIndex = htmlResult.toString().indexOf(question)
        questionIndex until questionIndex + question.length
      }
    assertThat(
      questionRanges.map { range ->
        htmlResult.getSpans(
          range.first,
          range.last + 1,
          LeadingMarginSpan.Standard::class.java
        ).size
      }
    ).containsExactly(1, 1, 1).inOrder()
    assertThat(
      questionRanges.map { range ->
        htmlResult.getSpans(
          range.first,
          range.last + 1,
          ListItemLeadingMarginSpan::class.java
        ).size
      }
    ).containsExactly(0, 0, 0).inOrder()
  }

  @Test
  @Config(sdk = [29])
  fun testHtmlContent_withWorkedExampleAfterList_doesNotCrash() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)
    val workedExampleMarkup = createWorkedExampleMarkup(
      questionHtml = "<p xmlns=\"http://www.w3.org/1999/xhtml\">Write 0.15 as a fraction.</p>",
      answerHtml =
        "<p xmlns=\"http://www.w3.org/1999/xhtml\">Use these methods.</p>" +
          "<ol xmlns=\"http://www.w3.org/1999/xhtml\">" +
          "<li><strong>By place value:</strong><ul><li>The answer is 15/100.</li></ul></li>" +
          "<li><strong>By multiplication:</strong><ul><li>Multiply by 100.</li></ul></li>" +
          "<li><strong>By addition:</strong><ul><li>Add the fractions.</li></ul></li></ol>"
    )
    val precedingListMarkup =
      "<ul>\n<li>Read the whole-number part from right to left.</li>\n" +
        "<li>Read the decimal part from left to right.</li>\n</ul>\n\n"

    val htmlResult = htmlParser.parseOppiaHtml(
      precedingListMarkup + "<p><br>\n&nbsp;</p>" + workedExampleMarkup,
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    assertThat(htmlResult.toString()).contains("Read the decimal part from left to right.")
    assertThat(htmlResult.toString()).contains("Question:\nWrite 0.15 as a fraction.")
    assertThat(htmlResult.toString()).contains("The answer is 15/100.")
  }

  @Test
  @Config(sdk = [29])
  fun testWorkedExampleAfterListSpan_endsListSpanAtParagraphBoundary() {
    val output = SpannableStringBuilder("Previous list item.")
    val listSpan = ListItemLeadingMarginSpan.UlSpan(
      parent = null,
      context = context,
      indentationLevel = 0,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    output.setSpan(listSpan, 0, output.length, Spannable.SPAN_PARAGRAPH)
    val openIndex = output.length
    val attributes = AttributesImpl().apply {
      addAttribute("", "", "question-with-value", "CDATA", "Question")
      addAttribute("", "", "answer-with-value", "CDATA", "Answer")
    }
    val workedExampleHandler = WorkedExampleTagHandler(
      consoleLogger,
      WORKED_EXAMPLE_LABELS,
      leadingMarginPx = 10,
      nestedHtmlParser = object : WorkedExampleTagHandler.NestedHtmlParser {
        override fun parseHtml(html: String): Spannable = SpannableStringBuilder(html)

        override fun parseHtmlForContentDescription(html: String) = html
      }
    )

    workedExampleHandler.handleTag(
      attributes = attributes,
      openIndex = openIndex,
      closeIndex = openIndex,
      output = output,
      imageRetriever = null
    )

    val listSpanEnd = output.getSpanEnd(listSpan)
    assertThat(output.toString()).startsWith("Previous list item.\n\nQuestion:")
    assertThat(listSpanEnd).isEqualTo(openIndex + 1)
    assertThat(output[listSpanEnd - 1]).isEqualTo('\n')
  }

  @Test
  fun testHtmlContent_withWorkedExampleNamespacedList_preservesBlockSpacing() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)
    val workedExampleMarkup = createWorkedExampleMarkup(
      questionHtml = "Where should the content be separated?",
      answerHtml =
        "<ol xmlns=\"http://www.w3.org/1999/xhtml\"><li>Outer item one:<ul>" +
          "<li>Inner item one.</li><li>Inner item two.</li></ul></li>" +
          "<li>Outer item two.</li></ol><p>Following paragraph.</p>"
    )

    val htmlResult = htmlParser.parseOppiaHtml(
      workedExampleMarkup,
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    assertThat(htmlResult.getSpansFromWholeString(ListItemLeadingMarginSpan.OlSpan::class))
      .hasLength(2)
    assertThat(htmlResult.getSpansFromWholeString(ListItemLeadingMarginSpan.UlSpan::class))
      .hasLength(2)
    assertThat(htmlResult.toString()).contains("Inner item two.\nOuter item two.")
    assertThat(htmlResult.toString()).contains("Outer item two.\n\nFollowing paragraph.")
  }

  @Test
  fun testHtmlContent_withWorkedExampleNamespacedList_doesNotCreateFalseLinks() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val textView = TextView(context)
    val workedExampleMarkup = createWorkedExampleMarkup(
      questionHtml = "Add the decimals.",
      answerHtml =
        "<ul xmlns=\"http://www.w3.org/1999/xhtml\">" +
          "<li>Add a decimal point before the tenths place.</li>" +
          "<li>Now add the place value digits.</li>" +
          "<li>The answer is 5.682.</li></ul>"
    )

    val htmlResult = htmlParser.parseOppiaHtml(
      workedExampleMarkup,
      textView,
      workedExampleLabels = WORKED_EXAMPLE_LABELS
    )

    assertThat(htmlResult.toString()).contains("place.\nNow")
    assertThat(htmlResult.toString()).contains("digits.\nThe")
    assertThat(htmlResult.getSpansFromWholeString(URLSpan::class)).isEmpty()
  }

  @Test
  fun testHtmlContent_withUrl_hasClickableSpanAndCorrectText() {
    val htmlParser = htmlParserFactory.create(
      gcsResourceName = "", entityType = "", entityId = "", imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val (textView, htmlResult) = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "You can read more about the CC-BY-SA 4.0 license " +
            "<a href=\"https://creativecommons.org/licenses/by-sa/4.0/legalcode\"> here</a>",
          textView,
          supportsLinks = true,
        )
        textView.text = htmlResult
        return@onActivityWithResult textView to htmlResult
      }
      assertThat(textView.text.toString()).isEqualTo(htmlResult.toString())
      onView(withId(R.id.test_html_content_text_view))
        .check(matches(isDisplayed()))
      onView(withId(R.id.test_html_content_text_view))
        .check(matches(withText(textView.text.toString())))

      val link = "https://creativecommons.org/licenses/by-sa/4.0/legalcode"
      val expectingIntent = CoreMatchers.allOf(
        IntentMatchers.hasAction(Intent.ACTION_VIEW),
        IntentMatchers.hasData(link)
      )
      Intents.intending(expectingIntent).respondWith(Instrumentation.ActivityResult(0, null))
      onView(withId(R.id.test_html_content_text_view))
        .perform(openLinkWithText("here"))
      Intents.intended(expectingIntent)
    }
  }

  @Test
  fun testHtmlContent_withConceptCard_noLinkSupport_clickSpan_doesNothing() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      customOppiaTagActionListener = mockCustomOppiaTagActionListener,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "Visit <oppia-noninteractive-skillreview skill_id-with-value=\"skill_id_1\" " +
            "text-with-value=\"refresher lesson\"></oppia-noninteractive-skillreview>",
          textView,
          supportsLinks = false,
          supportsConceptCards = true
        )
        textView.text = htmlResult
      }

      // Click on the text view.
      onView(withId(R.id.test_html_content_text_view)).perform(click())

      // Verify the tag listener is not called since link support is disabled.
      verifyNoMoreInteractions(mockCustomOppiaTagActionListener)
    }
  }

  @Test
  fun testHtmlContent_withConceptCard_noLinkSupport_clickSpan_callsTagListener() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      customOppiaTagActionListener = mockCustomOppiaTagActionListener,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      val textView = onActivityWithResult {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "Visit <oppia-noninteractive-skillreview skill_id-with-value=\"skill_id_1\" " +
            "text-with-value=\"refresher lesson\"></oppia-noninteractive-skillreview>",
          textView,
          supportsLinks = true,
          supportsConceptCards = true
        )
        textView.text = htmlResult

        // Verify the displayed text is correct & has a clickable span.
        val clickableSpans = htmlResult.getSpansFromWholeString(ClickableSpan::class)
        assertThat(htmlResult.toString()).isEqualTo("Visit refresher lesson")
        assertThat(clickableSpans).hasLength(1)
        clickableSpans.first().onClick(textView)

        return@onActivityWithResult textView
      }

      // Click on the text view.
      reset(mockCustomOppiaTagActionListener) // Reset state from the onActivityWithResult block.
      onView(withId(R.id.test_html_content_text_view)).perform(click())

      // Verify that the tag listener is called.
      verify(mockCustomOppiaTagActionListener).onConceptCardLinkClicked(
        capture(viewCaptor),
        capture(stringCaptor)
      )
      assertThat(viewCaptor.value).isEqualTo(textView)
      assertThat(stringCaptor.value).isEqualTo("skill_id_1")
    }
  }

  @Test
  fun testContentDescription_withBasicHtml_returnsCorrectDescription() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "This is a <b>bold</b> and <i>italic</i> text.",
          textView
        )
        textView.text = htmlResult

        assertThat(textView.contentDescription.toString())
          .isEqualTo("This is a bold and italic text.")
      }
    }
  }

  @Test
  fun testContentDescription_withLinks_isClearedForAccessibilityNodes() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "Visit <a href=\"https://www.example.com\">this website</a>" +
            " for more information.",
          textView,
          supportsLinks = true
        )
        textView.text = htmlResult

        assertThat(htmlResult.getSpans(0, htmlResult.length, URLSpan::class.java)).hasLength(1)
        assertThat(textView.contentDescription).isNull()
        assertThat(ViewCompat.getAccessibilityDelegate(textView)).isNotNull()
      }
    }
  }

  @Suppress("DEPRECATION")
  @Test
  fun testHtmlContent_withMultipleLinksInLongText_exposesLinkAccessibilityNodes() {
    val htmlParser = htmlParserFactory.create(
      policyOppiaTagActionListener = mockPolicyOppiaTagActionListener,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val longLinkText = "This clickable link starts on one line<br>and continues on the next line"
    val externalUrl = "https://www.example.com/long-link"

    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "Before the link, <a href=\"$externalUrl\">$longLinkText</a>, and then " +
            "<oppia-noninteractive-policy link=\"privacy\">Privacy Policy" +
            "</oppia-noninteractive-policy>.",
          textView,
          supportsLinks = true,
          linkRoleDescription = "localized link"
        )
        textView.text = htmlResult
        assertThat(htmlResult.getSpans(0, htmlResult.length, ClickableSpan::class.java))
          .hasLength(2)
        assertThat(textView.accessibilityDelegate).isNotNull()
        textView.layoutParams.width = 180
        textView.measure(
          View.MeasureSpec.makeMeasureSpec(180, View.MeasureSpec.EXACTLY),
          View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        textView.layout(0, 0, textView.measuredWidth, textView.measuredHeight)

        assertThat(textView.layout.lineCount).isGreaterThan(1)
        val hostNode = AccessibilityNodeInfoCompat.wrap(textView.createAccessibilityNodeInfo())
        assertThat(hostNode.childCount).isEqualTo(2)
        assertThat(hostNode.contentDescription).isNull()
        assertThat(hostNode.text.toString()).isEqualTo(htmlResult.toString())
        assertThat(hostNode.getChild(0)).isNotNull()
        assertThat(hostNode.getChild(1)).isNotNull()
        val firstLinkNodeBounds = android.graphics.Rect()
        hostNode.getChild(0).getBoundsInParent(firstLinkNodeBounds)
        assertThat(firstLinkNodeBounds.width()).isLessThan(textView.width)
        assertThat(firstLinkNodeBounds.height()).isLessThan(textView.height)

        val accessibilityDelegate =
          checkNotNull(ViewCompat.getAccessibilityDelegate(textView))
        val accessibilityNodeProvider =
          checkNotNull(accessibilityDelegate.getAccessibilityNodeProvider(textView))
        val policyLinkNode =
          checkNotNull(accessibilityNodeProvider.createAccessibilityNodeInfo(1))
        assertThat(policyLinkNode.text.toString()).isEqualTo("Privacy Policy")
        assertThat(policyLinkNode.isClickable).isTrue()
        assertThat(policyLinkNode.roleDescription).isEqualTo("localized link")
        assertThat(
          accessibilityNodeProvider.performAction(
            1, AccessibilityNodeInfoCompat.ACTION_CLICK, /* arguments= */ null
          )
        ).isTrue()
        verify(mockPolicyOppiaTagActionListener)
          .onPolicyPageLinkClicked(PolicyType.PRIVACY_POLICY)
      }
    }
  }

  @Suppress("DEPRECATION")
  @Test
  fun testHtmlContent_touchOnSecondLink_doesNotHitWrappedFirstLinkBounds() {
    val htmlParser = htmlParserFactory.create(
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )

    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "<a href=\"https://www.example.com/first\">First link wraps<br>ok</a> " +
            "<a href=\"https://www.example.com/second\">second link</a>",
          textView,
          supportsLinks = true
        )
        textView.text = htmlResult
        textView.layoutParams.width = 180
        textView.measure(
          View.MeasureSpec.makeMeasureSpec(180, View.MeasureSpec.EXACTLY),
          View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        textView.layout(0, 0, textView.measuredWidth, textView.measuredHeight)

        val clickableSpans = htmlResult.getSpans(
          0, htmlResult.length, ClickableSpan::class.java
        ).sortedBy(htmlResult::getSpanStart)
        assertThat(clickableSpans).hasSize(2)
        val layout = checkNotNull(textView.layout)
        val firstLinkStart = htmlResult.getSpanStart(clickableSpans[0])
        val firstLinkEnd = htmlResult.getSpanEnd(clickableSpans[0])
        val secondLinkStart = htmlResult.getSpanStart(clickableSpans[1])
        val firstLinkLastLine = layout.getLineForOffset(firstLinkEnd - 1)
        assertThat(layout.getLineForOffset(firstLinkStart)).isLessThan(firstLinkLastLine)
        val secondLinkEnd = htmlResult.getSpanEnd(clickableSpans[1])
        val secondLinkLine = layout.getLineForOffset(secondLinkStart)
        assertThat(secondLinkLine).isEqualTo(firstLinkLastLine)
        val lineStart = layout.getLineStart(secondLinkLine)
        val textBeforeLinkWidth = textView.paint.measureText(
          htmlResult.toString(), lineStart, secondLinkStart
        )
        val secondLinkWidth = textView.paint.measureText(
          htmlResult.toString(), secondLinkStart, secondLinkEnd
        )
        val touchX =
          (layout.getLineLeft(secondLinkLine) + textBeforeLinkWidth + secondLinkWidth / 2).toInt() +
            textView.compoundPaddingLeft - textView.scrollX
        val touchY =
          (layout.getLineTop(secondLinkLine) + layout.getLineBottom(secondLinkLine)) / 2 +
            textView.compoundPaddingTop - textView.scrollY

        val helper = checkNotNull(ViewCompat.getAccessibilityDelegate(textView))
          as AccessibleClickableSpansHelper
        assertThat(helper.getVirtualViewIdAt(touchX.toFloat(), touchY.toFloat())).isEqualTo(1)
      }
    }
  }

  @Test
  fun testHtmlContent_reusedTextViewWithoutClickableSpans_removesVirtualLinks() {
    val htmlParser = htmlParserFactory.create(
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )

    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val linkedText = htmlParser.parseOppiaHtml(
          "<a href=\"https://www.example.com\">Link on the first line<br>and on the next" +
            " line</a>",
          textView,
          supportsLinks = true
        )
        textView.text = linkedText
        textView.layoutParams.width = 180
        textView.measure(
          View.MeasureSpec.makeMeasureSpec(180, View.MeasureSpec.EXACTLY),
          View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        textView.layout(0, 0, textView.measuredWidth, textView.measuredHeight)
        val linkedHostNode =
          AccessibilityNodeInfoCompat.wrap(textView.createAccessibilityNodeInfo())
        assertThat(linkedHostNode.childCount).isEqualTo(1)

        val plainText = htmlParser.parseOppiaHtml(
          "This plain paragraph has enough words<br>to wrap over multiple lines " +
            "after the view is reused.",
          textView
        )
        textView.text = plainText
        textView.measure(
          View.MeasureSpec.makeMeasureSpec(180, View.MeasureSpec.EXACTLY),
          View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        textView.layout(0, 0, textView.measuredWidth, textView.measuredHeight)

        assertThat(textView.layout.lineCount).isGreaterThan(1)
        val plainHostNode =
          AccessibilityNodeInfoCompat.wrap(textView.createAccessibilityNodeInfo())
        assertThat(plainHostNode.childCount).isEqualTo(0)
      }
    }
  }

  @Test
  fun testHtmlContent_withConceptCardLink_preservesContentDescription() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      customOppiaTagActionListener = mockCustomOppiaTagActionListener,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )

    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "<oppia-noninteractive-skillreview skill_id-with-value=\"skill_id_1\" " +
            "text-with-value=\"A concept card link that continues on the next line\"></" +
            "oppia-noninteractive-skillreview><br>Additional content",
          textView,
          supportsLinks = true,
          supportsConceptCards = true
        )
        textView.text = htmlResult
        assertThat(htmlResult.toString()).contains("A concept card link")
        textView.layoutParams.width = 180
        textView.measure(
          View.MeasureSpec.makeMeasureSpec(180, View.MeasureSpec.EXACTLY),
          View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        textView.layout(0, 0, textView.measuredWidth, textView.measuredHeight)

        assertThat(textView.layout.lineCount).isGreaterThan(1)
        val hostNode = AccessibilityNodeInfoCompat.wrap(textView.createAccessibilityNodeInfo())
        assertThat(hostNode.childCount).isEqualTo(1)
        assertThat(hostNode.contentDescription.toString()).contains("skill_id_1 concept card")
      }
    }
  }

  @Test
  fun testHtmlContent_accessibilityHelper_preservesDescriptionSetAfterParsing() {
    val htmlParser = htmlParserFactory.create(
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )

    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "<a href=\"https://www.example.com\">Lesson link<br>continued on next line</a>",
          textView,
          supportsLinks = true
        )
        textView.text = htmlResult
        textView.contentDescription = "Lesson text with accessible blank replacement"
        textView.layoutParams.width = 180
        textView.measure(
          View.MeasureSpec.makeMeasureSpec(180, View.MeasureSpec.EXACTLY),
          View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        textView.layout(0, 0, textView.measuredWidth, textView.measuredHeight)

        val hostNode = AccessibilityNodeInfoCompat.wrap(textView.createAccessibilityNodeInfo())
        assertThat(hostNode.childCount).isEqualTo(1)
        assertThat(hostNode.contentDescription)
          .isEqualTo("Lesson text with accessible blank replacement")
      }
    }
  }

  @Test
  fun testHtmlContent_withUrlAsLinkText_doesNotAddDuplicateUrlSpan() {
    val htmlParser = htmlParserFactory.create(
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    val url = "https://www.oppia.org"

    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "<a href=\"$url\">$url</a><br><a href=\"$url\">Read $url</a><br>" +
            "Additional content that wraps onto another line.",
          textView,
          supportsLinks = true
        )
        textView.text = htmlResult
        textView.layoutParams.width = 180
        textView.measure(
          View.MeasureSpec.makeMeasureSpec(180, View.MeasureSpec.EXACTLY),
          View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        textView.layout(0, 0, textView.measuredWidth, textView.measuredHeight)

        assertThat(htmlResult.getSpans(0, htmlResult.length, URLSpan::class.java)).hasLength(2)
        assertThat(textView.layout.lineCount).isGreaterThan(1)
        val hostNode = AccessibilityNodeInfoCompat.wrap(textView.createAccessibilityNodeInfo())
        assertThat(hostNode.childCount).isEqualTo(2)
      }
    }
  }

  @Test
  fun testHtmlContent_withClickableSpanAndLinkSupportDisabled_doesNotAddAccessibilityHelper() {
    val htmlParser = htmlParserFactory.create(
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )

    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult = htmlParser.parseOppiaHtml(
          "<a href=\"https://www.example.com\">Link on the first line<br>and on the next" +
            " line</a>",
          textView,
          supportsLinks = false
        )
        textView.text = htmlResult
        textView.layoutParams.width = 180
        textView.measure(
          View.MeasureSpec.makeMeasureSpec(180, View.MeasureSpec.EXACTLY),
          View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        textView.layout(0, 0, textView.measuredWidth, textView.measuredHeight)

        assertThat(textView.layout.lineCount).isGreaterThan(1)
        val hostNode = AccessibilityNodeInfoCompat.wrap(textView.createAccessibilityNodeInfo())
        assertThat(hostNode.childCount).isEqualTo(0)
      }
    }
  }

  @Test
  fun testContentDescription_withBulletList_containsListItems() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "<ul><li>First item</li><li>Second item</li><li>Third item</li></ul>",
          textView
        )
        textView.text = htmlResult

        assertThat(textView.contentDescription.toString()).contains("First item")
        assertThat(textView.contentDescription.toString()).contains("Second item")
        assertThat(textView.contentDescription.toString()).contains("Third item")
      }
    }
  }

  @Test
  fun testContentDescription_withConceptCard_includesTextValueInDescription() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      customOppiaTagActionListener = mockCustomOppiaTagActionListener,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "Visit <oppia-noninteractive-skillreview skill_id-with-value=\"skill_id_1\" " +
            "text-with-value=\"refresher lesson\">" +
            "</oppia-noninteractive-skillreview> to learn more.",
          textView,
          supportsConceptCards = true
        )
        textView.text = htmlResult

        assertThat(textView.contentDescription.toString()).isEqualTo(
          "Visit skill_id_1 concept card to learn more."
        )
      }
    }
  }

  @Test
  fun testContentDescription_withImage_includesAltText() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "Here is an image: <oppia-noninteractive-image " +
            "alt-with-value=\"A diagram showing the water cycle\" " +
            "caption-with-value=\"Figure 1: The Water Cycle\"" +
            " filepath-with-value=\"water_cycle.png\">" +
            "</oppia-noninteractive-image>",
          textView
        )
        textView.text = htmlResult

        assertThat(textView.contentDescription.toString())
          .contains("A diagram showing the water cycle")
      }
    }
  }

  @Test
  fun testContentDescription_withMathTag_includesRawLatex() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = false,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "The fraction is <oppia-noninteractive-math render-type=\"inline\"" +
            " math_content-with-value=\"{" +
            "&amp;quot;raw_latex&amp;quot;:&amp;quot;\\\\frac{2}{5}&amp;quot;}\">" +
            "</oppia-noninteractive-math> which equals 0.4",
          textView
        )
        textView.text = htmlResult

        assertThat(textView.contentDescription.toString()).isEqualTo(
          "The fraction is Math content {\"raw_latex\":\"\\\\frac{2}{5}\"} which equals 0.4"
        )
      }
    }
  }

  @Test
  fun testContentDescription_withPolicyTag_isClearedForAccessibilityNodes() {
    val htmlParser = htmlParserFactory.create(
      policyOppiaTagActionListener = mockPolicyOppiaTagActionListener,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView =
          it.findViewById(R.id.test_html_content_text_view)

        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "By using %s, you agree to our <br> " +
            "<oppia-noninteractive-policy link=\"tos\">Terms of Service" +
            "</oppia-noninteractive-policy> and <oppia-noninteractive-policy link=\"privacy\">" +
            "Privacy Policy</oppia-noninteractive-policy>.",
          textView,
          supportsLinks = true,
          supportsConceptCards = false
        )
        textView.text = htmlResult

        assertThat(htmlResult.getSpans(0, htmlResult.length, ClickableSpan::class.java))
          .hasLength(2)
        assertThat(textView.contentDescription).isNull()
        assertThat(ViewCompat.getAccessibilityDelegate(textView)).isNotNull()
      }
    }
  }

  @Test
  fun testHtmlContent_withConceptCard_clickSpan_noTagListener_doesNothing() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "Visit <oppia-noninteractive-skillreview skill_id-with-value=\"skill_id_1\" " +
            "text-with-value=\"refresher lesson\"></oppia-noninteractive-skillreview>",
          textView,
          supportsLinks = true,
          supportsConceptCards = true
        )
        textView.text = htmlResult
      }

      // Click on the text view. This should do nothing since there's no tag action listener. (The
      // verification is more or less that the test does not trigger an exception).
      onView(withId(R.id.test_html_content_text_view)).perform(click())
    }
  }

  @Test
  fun testHtmlContent_withMathTag_missingFileName_inlineMode_loadsNonMathModeKotlitexMathSpan() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "<oppia-noninteractive-math render-type=\"inline\" math_content-with-value=\"{" +
            "&amp;quot;raw_latex&amp;quot;:&amp;quot;\\\\frac{2}{5}&amp;quot;}\">" +
            "</oppia-noninteractive-math>",
          textView,
          supportsLinks = true,
          supportsConceptCards = true
        )
        textView.text = htmlResult
      }

      // The rendering mode should be inline for this render type.
      val loadedInlineImages = testGlideImageLoader.getLoadedMathDrawables()
      assertThat(loadedInlineImages).hasSize(1)
      assertThat(loadedInlineImages.first().rawLatex).isEqualTo("\\frac{2}{5}")
      assertThat(loadedInlineImages.first().useInlineRendering).isTrue()
    }
  }

  @Test
  fun testHtmlContent_withMathTag_missingFileName_blockMode_loadsMathModeKotlitexMathSpan() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "<oppia-noninteractive-math render-type=\"block\" math_content-with-value=\"{" +
            "&amp;quot;raw_latex&amp;quot;:&amp;quot;\\\\frac{2}{5}&amp;quot;}\">" +
            "</oppia-noninteractive-math>",
          textView,
          supportsLinks = true,
          supportsConceptCards = true,
        )
        textView.text = htmlResult
      }

      // The rendering mode should be non-inline for this render type.
      val loadedInlineImages = testGlideImageLoader.getLoadedMathDrawables()
      assertThat(loadedInlineImages).hasSize(1)
      assertThat(loadedInlineImages.first().rawLatex).isEqualTo("\\frac{2}{5}")
      assertThat(loadedInlineImages.first().useInlineRendering).isFalse()
    }
  }

  @Test
  fun testHtmlContent_withMathTag_loadsLatexDrawable() {
    val htmlParser = htmlParserFactory.create(
      resourceBucketName,
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale()
    )
    runWithLaunchedActivity {
      onActivity {
        val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
        val htmlResult: Spannable = htmlParser.parseOppiaHtml(
          "<oppia-noninteractive-math math_content-with-value=\"{" +
            "&amp;quot;raw_latex&amp;quot;:&amp;quot;\\\\frac{2}{5}&amp;quot;,&amp;quot;" +
            "svg_filename&amp;quot;:&amp;quot;math_image1.svg&amp;quot;}\">" +
            "</oppia-noninteractive-math>",
          textView,
          supportsLinks = true,
          supportsConceptCards = true
        )
        textView.text = htmlResult
      }

      val loadedMathDrawables = testGlideImageLoader.getLoadedMathDrawables()
      assertThat(loadedMathDrawables).hasSize(1)
      assertThat(loadedMathDrawables.first().rawLatex).isEqualTo("\\frac{2}{5}")
    }
  }

  private fun ActivityScenario<TestActivity>.arrangeTextViewWithLayoutDirection(
    htmlParser: HtmlParser,
    layoutDirection: Int
  ): TextView {
    return onActivityWithResult {
      val textView: TextView = it.findViewById(R.id.test_html_content_text_view)
      ViewCompat.setLayoutDirection(textView, layoutDirection)
      htmlParser.parseOppiaHtml(
        "<p>You should know the following before going on:<br></p>" +
          "<ul><li>The counting numbers (1, 2, 3, 4, 5 ….)<br></li>" +
          "<li>How to tell whether one counting number is bigger or " +
          "smaller than another<br></li></ul>",
        textView
      )
      return@onActivityWithResult textView
    }
  }

  private fun createDisplayLocaleImpl(context: OppiaLocaleContext): DisplayLocaleImpl {
    val formattingLocale = androidLocaleFactory.createOneOffAndroidLocale(context)
    return DisplayLocaleImpl(context, formattingLocale, machineLocale, formatterFactory)
  }

  private fun createWorkedExampleMarkup(questionHtml: String, answerHtml: String): String {
    return "<$CUSTOM_WORKED_EXAMPLE_TAG " +
      "question-with-value=\"${questionHtml.encodeAsWorkedExampleAttribute()}\" " +
      "answer-with-value=\"${answerHtml.encodeAsWorkedExampleAttribute()}\">" +
      "</$CUSTOM_WORKED_EXAMPLE_TAG>"
  }

  private fun String.encodeAsWorkedExampleAttribute(): String {
    return JSONObject.quote(this)
      .replace("&", "&amp;amp;")
      .replace("\"", "&amp;quot;")
      .replace("<", "&amp;lt;")
      .replace(">", "&amp;gt;")
  }

  private fun Spannable.getTextForSpan(span: Any): String =
    subSequence(getSpanStart(span), getSpanEnd(span)).toString()

  private fun <T : Any> Spannable.getSpansFromWholeString(spanClass: KClass<T>): Array<T> =
    getSpans(/* start= */ 0, /* end= */ length, spanClass.javaObjectType)

  private fun setUpTestApplicationComponent() {
    ApplicationProvider.getApplicationContext<TestApplication>().inject(this)
  }

  private fun runWithLaunchedActivity(testBlock: ActivityScenario<TestActivity>.() -> Unit) {
    ActivityScenario.launch<TestActivity>(TestActivity.createIntent(context)).use { scenario ->
      scenario.onActivity { it.setContentView(R.layout.test_html_parser_activity) }
      testCoroutineDispatchers.runCurrent()
      scenario.testBlock()
    }
  }

  private inline fun <reified V, A : Activity> ActivityScenario<A>.onActivityWithResult(
    crossinline action: (A) -> V
  ): V {
    // Use Mockito to ensure the routine is actually executed before returning the result.
    @Suppress("UNCHECKED_CAST") // The unsafe cast is necessary to make the routine generic.
    val fakeMock: Consumer<V> = mock(Consumer::class.java) as Consumer<V>
    val valueCaptor = ArgumentCaptor.forClass(V::class.java)
    onActivity { fakeMock.consume(action(it)) }
    verify(fakeMock).consume(valueCaptor.capture())
    return valueCaptor.value
  }

  // TODO(#59): Figure out a way to reuse modules instead of needing to re-declare them.
  @Singleton
  @Component(
    modules = [
      AccessibilityTestModule::class,
      ActivityRecreatorTestModule::class,
      ActivityRouterModule::class,
      AlgebraicExpressionInputModule::class,
      ApplicationLifecycleModule::class,
      ApplicationModule::class,
      ApplicationStartupListenerModule::class,
      AssetModule::class,
      ContinueModule::class,
      CpuPerformanceSnapshotterModule::class,
      DeveloperOptionsModule::class,
      DeveloperOptionsStarterModule::class,
      DragDropSortInputModule::class,
      ExpirationMetaDataRetrieverModule::class,
      ExplorationProgressModule::class,
      ExplorationStorageModule::class,
      FakeOppiaClockModule::class,
      FractionInputModule::class,
      GcsResourceModule::class,
      HintsAndSolutionConfigModule::class,
      HintsAndSolutionProdModule::class,
      HtmlParserEntityTypeModule::class,
      ImageClickInputModule::class,
      ImageParsingModule::class,
      InteractionsModule::class,
      ItemSelectionInputModule::class,
      LocaleProdModule::class,
      LogReportWorkerModule::class,
      LogStorageModule::class,
      LoggerModule::class,
      LoggingIdentifierModule::class,
      MathEquationInputModule::class,
      MetricLogSchedulerModule::class,
      MultipleChoiceInputModule::class,
      NetworkConfigProdModule::class,
      NetworkConnectionDebugUtilModule::class,
      NetworkConnectionUtilDebugModule::class,
      NumberWithUnitsRuleModule::class,
      NumericExpressionInputModule::class,
      NumericInputRuleModule::class,
      TestPlatformParameterModule::class,
      PlatformParameterSingletonModule::class,
      QuestionModule::class,
      RatioInputModule::class,
      RetrofitModule::class,
      RetrofitServiceModule::class,
      RobolectricModule::class,
      SplitScreenInteractionModule::class,
      SyncStatusModule::class,
      TestAuthenticationModule::class,
      TestDispatcherModule::class,
      TestImageLoaderModule::class,
      TestLogReportingModule::class,
      TestingBuildFlavorModule::class,
      TextInputRuleModule::class,
      ViewBindingShimModule::class,
      WorkManagerConfigurationModule::class
    ]
  )
  interface TestApplicationComponent : ApplicationComponent {
    @Component.Builder
    interface Builder : ApplicationComponent.Builder {
      override fun build(): TestApplicationComponent
    }

    fun inject(htmlParserTest: HtmlParserTest)
  }

  class TestApplication : Application(), ActivityComponentFactory, ApplicationInjectorProvider {
    private val component: TestApplicationComponent by lazy {
      DaggerHtmlParserTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build() as TestApplicationComponent
    }

    fun inject(htmlParserTest: HtmlParserTest) {
      component.inject(htmlParserTest)
    }

    override fun createActivityComponent(activity: AppCompatActivity): ActivityComponent {
      return component.getActivityComponentBuilderProvider().get().setActivity(activity).build()
    }

    override fun getApplicationInjector(): ApplicationInjector = component
  }

  private interface Consumer<T> {
    fun consume(value: T)
  }

  private companion object {

    private val WORKED_EXAMPLE_LABELS =
      WorkedExampleLabels(questionLabel = "Question:", answerLabel = "Answer:")

    private const val SECOND_WORKED_EXAMPLE_MARKUP =
      "<oppia-noninteractive-workedexample " +
        "question-with-value=\"&amp;quot;What is a numerator?&amp;quot;\" " +
        "answer-with-value=\"&amp;quot;The number above the line.&amp;quot;\">" +
        "</oppia-noninteractive-workedexample>"

    private const val WORKED_EXAMPLE_WITH_NESTED_LISTS_MARKUP =
      "<oppia-noninteractive-workedexample " +
        "question-with-value=\"&amp;quot;Pick the primes:&amp;lt;ul&amp;gt;&amp;lt;li&amp;gt;Two" +
        "&amp;lt;/li&amp;gt;&amp;lt;li&amp;gt;Three&amp;lt;/li&amp;gt;&amp;lt;/ul&amp;gt;" +
        "&amp;quot;\" " +
        "answer-with-value=\"&amp;quot;In order:&amp;lt;ol&amp;gt;&amp;lt;li&amp;gt;Four" +
        "&amp;lt;/li&amp;gt;&amp;lt;li&amp;gt;Five&amp;lt;/li&amp;gt;&amp;lt;/ol&amp;gt;" +
        "&amp;quot;\">" +
        "</oppia-noninteractive-workedexample>"

    private const val WORKED_EXAMPLE_MARKUP =
      "<oppia-noninteractive-workedexample " +
        "question-with-value=\"&amp;quot;What is a fraction?&amp;quot;\" " +
        "answer-with-value=\"&amp;quot;A fraction represents part of a whole.&amp;quot;\">" +
        "</oppia-noninteractive-workedexample>"

    private val EGYPT_ARABIC_CONTEXT = OppiaLocaleContext.newBuilder().apply {
      usageMode = OppiaLocaleContext.LanguageUsageMode.APP_STRINGS
      languageDefinition = LanguageSupportDefinition.newBuilder().apply {
        language = OppiaLanguage.ARABIC
        minAndroidSdkVersion = 1
        appStringId = LanguageSupportDefinition.LanguageId.newBuilder().apply {
          ietfBcp47Id = LanguageSupportDefinition.IetfBcp47LanguageId.newBuilder().apply {
            ietfLanguageTag = "ar"
          }.build()
        }.build()
      }.build()
      regionDefinition = RegionSupportDefinition.newBuilder().apply {
        region = OppiaRegion.REGION_UNSPECIFIED
        regionId = RegionSupportDefinition.IetfBcp47RegionId.newBuilder().apply {
          ietfRegionTag = "EG"
        }.build()
      }.build()
    }.build()
  }
}
