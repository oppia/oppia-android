package org.oppia.android.util.parser.html

import android.app.Application
import android.content.Context
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.URLSpan
import android.text.util.Linkify
import android.util.Patterns
import android.view.View
import android.widget.TextView
import androidx.core.text.util.LinkifyCompat
import androidx.core.view.ViewCompat
import org.oppia.android.util.R
import org.oppia.android.util.locale.OppiaLocale
import org.oppia.android.util.logging.ConsoleLogger
import org.oppia.android.util.parser.image.UrlImageParser
import org.oppia.android.util.platformparameter.CacheLatexRendering
import org.oppia.android.util.platformparameter.PlatformParameterValue
import javax.inject.Inject

/** Html Parser to parse custom Oppia tags with Android-compatible versions. */
class HtmlParser private constructor(
  private val context: Context,
  private val urlImageParserFactory: UrlImageParser.Factory?,
  private val gcsResourceName: String,
  private val entityType: String,
  private val entityId: String,
  private val imageCenterAlign: Boolean,
  private val consoleLogger: ConsoleLogger,
  private val cacheLatexRendering: Boolean,
  customOppiaTagActionListener: CustomOppiaTagActionListener?,
  policyOppiaTagActionListener: PolicyOppiaTagActionListener?,
  private val displayLocale: OppiaLocale.DisplayLocale
) {
  private val conceptCardTagHandler by lazy {
    ConceptCardTagHandler(
      object : ConceptCardTagHandler.ConceptCardLinkClickListener {
        override fun onConceptCardLinkClicked(view: View, skillId: String) {
          customOppiaTagActionListener?.onConceptCardLinkClicked(view, skillId)
        }
      },
      consoleLogger
    )
  }

  private val policyPageTagHandler by lazy {
    PolicyPageTagHandler(
      object : PolicyPageTagHandler.PolicyPageLinkClickListener {
        override fun onPolicyPageLinkClicked(policyType: PolicyType) {
          policyOppiaTagActionListener?.onPolicyPageLinkClicked(policyType)
        }
      },
      consoleLogger
    )
  }
  private val bulletTagHandler by lazy { LiTagHandler(context, displayLocale) }
  private val imageTagHandler by lazy { ImageTagHandler(consoleLogger) }

  private val isRtl by lazy {
    displayLocale.getLayoutDirection() == ViewCompat.LAYOUT_DIRECTION_RTL
  }

  /**
   * Parses a raw HTML string with support for custom Oppia tags.
   *
   * @param rawString raw HTML to parse
   * @param htmlContentTextView the [TextView] that will contain the returned [Spannable]
   * @param supportsLinks whether the provided [TextView] should support link forwarding (it's
   *     recommended not to use this for [TextView]s that are within other layouts that need to
   *     support clicking (default false)
   * @param workedExampleLabels the localized labels to display with worked examples, or null if
   *     worked examples shouldn't be displayed (default null)
   * @param linkRoleDescription localized description of the link role for accessibility nodes,
   *     or null to use the platform's default role semantics (default null)
   * @return a [Spannable] representing the styled text.
   */
  fun parseOppiaHtml(
    rawString: String,
    htmlContentTextView: TextView,
    supportsLinks: Boolean = false,
    supportsConceptCards: Boolean = false,
    workedExampleLabels: WorkedExampleLabels? = null,
    linkRoleDescription: String? = null
  ): Spannable {
    var htmlContent = rawString

    // Canvas does not support RTL, it always starts from left to right in RTL due to which compound drawables are
    // not center aligned. To avoid this situation check if RTL is enabled and set the textDirection.
    if (isRtl) {
      htmlContentTextView.textDirection = View.TEXT_DIRECTION_RTL

      val regex = Regex("""<oppia-noninteractive-image [^>]*>.*?</oppia-noninteractive-image>""")
      val modifiedHtmlContent = rawString.replace(regex) {
        val oppiaImageTag = it.value
        """<div style="text-align: center;">$oppiaImageTag</div>"""
      }
      htmlContent = modifiedHtmlContent
    } else {
      htmlContentTextView.textDirection = View.TEXT_DIRECTION_LTR
    }

    htmlContentTextView.invalidate()

    if ("\n\t" in htmlContent) {
      htmlContent = htmlContent.replace("\n\t", "")
    }
    if ("\n\n" in htmlContent) {
      htmlContent = htmlContent.replace("\n\n", "")
    }
    htmlContent = replaceListTags(htmlContent)

    // https://stackoverflow.com/a/8662457
    if (supportsLinks) {
      htmlContentTextView.movementMethod = LinkMovementMethod.getInstance()
      LinkifyCompat.addLinks(htmlContentTextView, Linkify.WEB_URLS)
    }

    val imageGetter = urlImageParserFactory?.create(
      htmlContentTextView,
      gcsResourceName,
      entityType,
      entityId,
      imageCenterAlign
    )

    val htmlSpannable = CustomHtmlContentHandler.fromHtml(
      htmlContent,
      imageGetter,
      computeCustomTagHandlers(
        supportsConceptCards, htmlContentTextView, workedExampleLabels, imageGetter
      )
    )

    if (supportsLinks) {
      // Email addresses are linked first so that the whole address opens a mail app. Otherwise
      // WEB_URL would only match the domain part (e.g. "oppia.org" in "admin@oppia.org").
      val emailMatcher = Patterns.EMAIL_ADDRESS.matcher(htmlSpannable)
      while (emailMatcher.find()) {
        val start = emailMatcher.start()
        val end = emailMatcher.end()
        val email = htmlSpannable.subSequence(start, end).toString()
        val hasExistingClickableSpan =
          htmlSpannable.getSpans(start, end, ClickableSpan::class.java).any {
            htmlSpannable.getSpanStart(it) < end && htmlSpannable.getSpanEnd(it) > start
          }
        if (!hasExistingClickableSpan) {
          htmlSpannable.setSpan(
            URLSpan("mailto:$email"), start, end, Spanned.SPAN_EXCLUSIVE_INCLUSIVE
          )
        }
      }

      val urlMatcher = Patterns.WEB_URL.matcher(htmlSpannable)
      while (urlMatcher.find()) {
        val start = urlMatcher.start()
        val end = urlMatcher.end()
        val url = htmlSpannable.subSequence(start, end).toString()
        val hasExistingClickableSpan =
          htmlSpannable.getSpans(start, end, ClickableSpan::class.java).any {
            htmlSpannable.getSpanStart(it) < end && htmlSpannable.getSpanEnd(it) > start
          }
        if (!hasExistingClickableSpan) {
          val urlSpan = URLSpan(url)
          htmlSpannable.setSpan(urlSpan, start, end, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
        }
      }
    }
    htmlContentTextView.contentDescription = CustomHtmlContentHandler.getContentDescription(
      htmlContent,
      computeCustomTagHandlers(
        supportsConceptCards, htmlContentTextView, workedExampleLabels, imageRetriever = null
      )
    )
    val parsedText = ensureNonEmpty(trimSpannable(htmlSpannable as SpannableStringBuilder))
    val hasClickableSpans =
      parsedText.getSpans(0, parsedText.length, ClickableSpan::class.java).isNotEmpty()
    if (supportsLinks && hasClickableSpans) {
      val hasContentDescriptionTags =
        htmlContent.contains(CUSTOM_MATH_TAG) ||
          htmlContent.contains(CUSTOM_IMG_TAG) ||
          htmlContent.contains(CUSTOM_CONCEPT_CARD_TAG) ||
          htmlContent.contains(CUSTOM_WORKED_EXAMPLE_TAG)
      if (!hasContentDescriptionTags) {
        // Clear the parser's flat description now so later binding can set a richer one if needed.
        htmlContentTextView.contentDescription = null
      }
      val accessibilityHelper =
        AccessibleClickableSpansHelper(htmlContentTextView, linkRoleDescription)
      ViewCompat.setAccessibilityDelegate(htmlContentTextView, accessibilityHelper)
      // Forward hover events so that touch exploration can focus individual links.
      htmlContentTextView.setOnHoverListener { _, event ->
        accessibilityHelper.dispatchHoverEvent(event)
      }
    } else if (
      ViewCompat.getAccessibilityDelegate(htmlContentTextView) is AccessibleClickableSpansHelper
    ) {
      ViewCompat.setAccessibilityDelegate(htmlContentTextView, /* delegate= */ null)
      htmlContentTextView.setOnHoverListener(/* l= */ null)
    }
    return parsedText
  }

  private fun computeCustomTagHandlers(
    supportsConceptCards: Boolean,
    htmlContentTextView: TextView,
    workedExampleLabels: WorkedExampleLabels?,
    imageRetriever: UrlImageParser?
  ): Map<String, CustomHtmlContentHandler.CustomTagHandler> {
    val handlersMap = mutableMapOf<String, CustomHtmlContentHandler.CustomTagHandler>()
    bulletTagHandler.setTextView(htmlContentTextView)
    handlersMap[CUSTOM_LIST_LI_TAG] = bulletTagHandler
    handlersMap[CUSTOM_LIST_UL_TAG] = bulletTagHandler
    handlersMap[CUSTOM_LIST_OL_TAG] = bulletTagHandler
    handlersMap[CUSTOM_IMG_TAG] = imageTagHandler
    handlersMap[CUSTOM_MATH_TAG] =
      MathTagHandler(
        consoleLogger,
        context.assets,
        htmlContentTextView.lineHeight.toFloat(),
        cacheLatexRendering,
        context as? Application ?: context.applicationContext as Application
      )
    if (supportsConceptCards) {
      handlersMap[CUSTOM_CONCEPT_CARD_TAG] = conceptCardTagHandler
    }
    handlersMap[CUSTOM_POLICY_PAGE_TAG] = policyPageTagHandler
    if (workedExampleLabels != null) {
      // A worked example's question and answer are HTML that's nested within the tag's attributes,
      // so they're parsed using the handlers computed above. Note that the snapshot deliberately
      // excludes the worked example handler itself since worked examples can't be nested.
      // Lists are the one exception: LiTagHandler tracks state across the tags that it processes,
      // and a worked example's HTML is parsed part-way through the outer parse, so reusing the
      // outer handler would corrupt any list that the worked example is itself within.
      val workedExampleLeadingMarginPx =
        context.resources.getDimensionPixelSize(R.dimen.worked_example_leading_margin)
      // The nested handler is told about the example's own indentation since Android applies that
      // in addition to a list's, and the list draws its bullets and numbers itself.
      val nestedBulletTagHandler = LiTagHandler(
        context, displayLocale, enclosingLeadingMargin = workedExampleLeadingMarginPx
      ).apply { setTextView(htmlContentTextView) }
      val nestedTagHandlers: Map<String, CustomHtmlContentHandler.CustomTagHandler> =
        handlersMap + mapOf(
          CUSTOM_LIST_LI_TAG to nestedBulletTagHandler,
          CUSTOM_LIST_UL_TAG to nestedBulletTagHandler,
          CUSTOM_LIST_OL_TAG to nestedBulletTagHandler
        )
      handlersMap[CUSTOM_WORKED_EXAMPLE_TAG] = WorkedExampleTagHandler(
        consoleLogger,
        labels = workedExampleLabels,
        leadingMarginPx = workedExampleLeadingMarginPx,
        nestedHtmlParser = object : WorkedExampleTagHandler.NestedHtmlParser {
          override fun parseHtml(html: String): Spannable =
            CustomHtmlContentHandler.fromHtml(
              replaceListTags(html), imageRetriever, nestedTagHandlers
            )

          override fun parseHtmlForContentDescription(html: String): String =
            CustomHtmlContentHandler.getContentDescription(
              replaceListTags(html), nestedTagHandlers
            )
        }
      )
    }
    return handlersMap
  }

  /**
   * Returns [html] with its list tags replaced by the custom tags that [LiTagHandler] processes.
   *
   * This is needed since Android's built-in list rendering doesn't match Oppia's (in particular, it
   * renders ordered lists as bullets rather than as numbers).
   */
  private fun replaceListTags(html: String): String {
    return html
      .replaceListTag(originalTag = "li", replacementTag = CUSTOM_LIST_LI_TAG)
      .replaceListTag(originalTag = "ul", replacementTag = CUSTOM_LIST_UL_TAG)
      .replaceListTag(originalTag = "ol", replacementTag = CUSTOM_LIST_OL_TAG)
  }

  /**
   * Replaces opening and closing [originalTag] tags while preserving attributes such as the XHTML
   * namespace included by Oppia's rich-text editor.
   */
  private fun String.replaceListTag(originalTag: String, replacementTag: String): String {
    return replace(
      Regex("""<(/?)$originalTag(?=[\s>])""", RegexOption.IGNORE_CASE),
      "<$1$replacementTag"
    )
  }

  private fun trimSpannable(spannable: SpannableStringBuilder): SpannableStringBuilder {
    val text = spannable.toString()

    // Find the first non-newline from the start.
    var start = 0
    while (start < text.length && text[start] == '\n') { start++ }

    // Find the last non-newline from the end.
    var end = text.length
    while (end > start && text[end - 1] == '\n') { end-- }

    // Return only the trimmed span.
    return SpannableStringBuilder(spannable.subSequence(start, end))
  }

  private fun ensureNonEmpty(spannable: SpannableStringBuilder): SpannableStringBuilder {
    // Per AOSP, ImageSpans are prefixed by a control character. If the string only contains this
    // control character and no other text, the ImageSpan isn't actually considered in the
    // dimensions of the image. This is likely a bug in AOSP. One hacky workaround is to add
    // whitespace around the drawable to give Android something to "draw" (or at least measure to
    // ensure the image's dimensions are measured). Note that this needs to be a visible character
    // to remedy the bug.
    // TODO(#1796): Find a better workaround for this bug.
    // Note that the emptiness check is needed because all() is vacuously true for an empty
    // spannable, which would otherwise pad content that parsed to nothing with two spaces.
    return if (spannable.isNotEmpty() && spannable.toString().all { it == '\uFFFC' }) {
      spannable.insert(/* where= */ 0, " ").append(" ")
    } else spannable
  }

  /** Listener that's called when a custom tag triggers an event. */
  interface CustomOppiaTagActionListener {
    /**
     * Called when an embedded concept card link is clicked in the specified view with the skillId
     * corresponding to the card that should be shown.
     */
    fun onConceptCardLinkClicked(view: View, skillId: String)
  }

  /** Listener that's called when a custom tag triggers an event. */
  interface PolicyOppiaTagActionListener {
    /**
     * Called when a policy page link is clicked that corresponds to the page that should be shown.
     */
    fun onPolicyPageLinkClicked(policyType: PolicyType)
  }

  /** Factory for creating new [HtmlParser]s. */
  class Factory @Inject constructor(
    private val urlImageParserFactory: UrlImageParser.Factory,
    private val consoleLogger: ConsoleLogger,
    private val context: Context,
    @CacheLatexRendering private val enableCacheLatexRendering: PlatformParameterValue<Boolean>
  ) {
    /**
     * Returns a new [HtmlParser] with the specified entity type and ID for loading images, and an
     * optionally specified [CustomOppiaTagActionListener] and [PolicyOppiaTagActionListener] for
     * handling custom Oppia tag events.
     */
    fun create(
      gcsResourceName: String,
      entityType: String,
      entityId: String,
      imageCenterAlign: Boolean,
      customOppiaTagActionListener: CustomOppiaTagActionListener? = null,
      displayLocale: OppiaLocale.DisplayLocale
    ): HtmlParser {
      return HtmlParser(
        context = context,
        urlImageParserFactory = urlImageParserFactory,
        gcsResourceName = gcsResourceName,
        entityType = entityType,
        entityId = entityId,
        imageCenterAlign = imageCenterAlign,
        consoleLogger = consoleLogger,
        cacheLatexRendering = enableCacheLatexRendering.value,
        customOppiaTagActionListener = customOppiaTagActionListener,
        policyOppiaTagActionListener = null,
        displayLocale = displayLocale
      )
    }

    /**
     * Returns a new [HtmlParser] with the empty entity type and ID for loading images,
     * doesn't require GCS properties and imageCenterAlign set to false
     * optionally specified [CustomOppiaTagActionListener] for handling custom Oppia tag events.
     */
    fun create(
      displayLocale: OppiaLocale.DisplayLocale
    ): HtmlParser {
      return HtmlParser(
        context = context,
        urlImageParserFactory = urlImageParserFactory,
        gcsResourceName = "",
        entityType = "",
        entityId = "",
        imageCenterAlign = false,
        consoleLogger = consoleLogger,
        cacheLatexRendering = enableCacheLatexRendering.value,
        customOppiaTagActionListener = null,
        policyOppiaTagActionListener = null,
        displayLocale = displayLocale
      )
    }

    /**
     * Returns a new [HtmlParser] with an optionally specified [CustomOppiaTagActionListener] and
     * [PolicyOppiaTagActionListener] for handling custom Oppia tag events. Note that Oppia image
     * loading is specifically not supported (see the other [create] method if image support is
     * needed).
     */
    fun create(
      policyOppiaTagActionListener: PolicyOppiaTagActionListener? = null,
      displayLocale: OppiaLocale.DisplayLocale
    ): HtmlParser {
      return HtmlParser(
        context = context,
        urlImageParserFactory = null,
        gcsResourceName = "",
        entityType = "",
        entityId = "",
        imageCenterAlign = false,
        consoleLogger = consoleLogger,
        cacheLatexRendering = false,
        customOppiaTagActionListener = null,
        policyOppiaTagActionListener = policyOppiaTagActionListener,
        displayLocale = displayLocale
      )
    }
  }
}
