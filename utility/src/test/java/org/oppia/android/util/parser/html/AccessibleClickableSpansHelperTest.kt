package org.oppia.android.util.parser.html

import android.content.Context
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ClickableSpan
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.accessibility.AccessibilityNodeProviderCompat
import androidx.customview.widget.ExploreByTouchHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Tests that clickable spans are exposed and activated through accessibility nodes. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [28])
class AccessibleClickableSpansHelperTest {
  private val context by lazy { ApplicationProvider.getApplicationContext<Context>() }

  @Test
  fun testMultilineClickableSpan_isExposedAndActivatedAsAccessibilityNode() {
    val linkText = "clickable link that spans\nmultiple lines"
    var linkActivated = false
    val clickableText = createTextWithLink("Before $linkText after the link.", linkText) {
      linkActivated = true
    }
    val textView = createTextView(clickableText)
    attachHelper(textView)

    assertThat(textView.layout.lineCount).isGreaterThan(1)
    val hostNode = AccessibilityNodeInfoCompat.wrap(textView.createAccessibilityNodeInfo())
    assertThat(hostNode.childCount).isEqualTo(1)
    val accessibilityNodeProvider = getNodeProvider(textView)
    val linkNode = checkNotNull(accessibilityNodeProvider.createAccessibilityNodeInfo(0))
    assertThat(linkNode.text.toString()).isEqualTo(linkText)
    assertThat(linkNode.isClickable).isTrue()
    assertThat(linkNode.roleDescription).isEqualTo("link")
    assertThat(
      accessibilityNodeProvider.performAction(
        0, AccessibilityNodeInfoCompat.ACTION_CLICK, /* arguments= */ null
      )
    ).isTrue()
    assertThat(linkActivated).isTrue()
  }

  @Test
  fun testSingleLineClickableSpan_isExposedAsAccessibilityNode() {
    val textView = createTextView(createTextWithLink("A link", "link"), width = 1000)
    attachHelper(textView)

    assertThat(textView.layout.lineCount).isEqualTo(1)
    val hostNode = AccessibilityNodeInfoCompat.wrap(textView.createAccessibilityNodeInfo())
    assertThat(hostNode.childCount).isEqualTo(1)
    val linkNode = checkNotNull(getNodeProvider(textView).createAccessibilityNodeInfo(0))
    assertThat(linkNode.text.toString()).isEqualTo("link")
  }

  @Test
  fun testTextChangedAfterHelperIsAttached_exposesLinksFromCurrentText() {
    val textView = createTextView(createTextWithLink("Old link", "Old link"))
    attachHelper(textView)

    textView.text = createTextWithLink("Some new text with a new link", "new link")
    layOut(textView, width = 120)

    val linkNode = checkNotNull(getNodeProvider(textView).createAccessibilityNodeInfo(0))
    assertThat(linkNode.text.toString()).isEqualTo("new link")
  }

  @Test
  fun testTextWithoutSpans_exposesNoAccessibilityNodes() {
    val textView = createTextView(text = "Plain text without any links")
    attachHelper(textView)

    val hostNode = AccessibilityNodeInfoCompat.wrap(textView.createAccessibilityNodeInfo())
    assertThat(hostNode.childCount).isEqualTo(0)
  }

  @Test
  fun testStaleVirtualViewId_afterTextLosesLinks_returnsNonClickablePlaceholderNode() {
    val twoLinkText = createTextWithLink("First link and second link", "First link").apply {
      val secondLinkStart = indexOf("second link")
      setSpan(
        createClickableSpan {}, secondLinkStart, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
      )
    }
    val textView = createTextView(twoLinkText)
    attachHelper(textView)
    textView.text = createTextWithLink("Only one link", "one link")
    layOut(textView, width = 120)

    // ID 1 belonged to the previous text, which had two links.
    val staleNode = checkNotNull(getNodeProvider(textView).createAccessibilityNodeInfo(1))
    assertThat(staleNode.isClickable).isFalse()
    assertThat(staleNode.text).isNull()
    assertThat(
      getNodeProvider(textView).performAction(
        1, AccessibilityNodeInfoCompat.ACTION_CLICK, /* arguments= */ null
      )
    ).isFalse()
  }

  @Test
  fun testPerformAction_nonClickAction_isNotHandled() {
    var linkActivated = false
    val textView = createTextView(createTextWithLink("A link", "link") { linkActivated = true })
    attachHelper(textView)

    assertThat(
      getNodeProvider(textView).performAction(
        0, AccessibilityNodeInfoCompat.ACTION_LONG_CLICK, /* arguments= */ null
      )
    ).isFalse()
    assertThat(linkActivated).isFalse()
  }

  @Test
  fun testGetVirtualViewIdAt_linkCenter_returnsLinkId() {
    val text = "Some text before a link"
    val textView = createTextView(createTextWithLink(text, "a link"))
    val helper = attachHelper(textView)
    val (linkCenterX, linkCenterY) = computeLinkCenter(textView, text, linkText = "a link")

    assertThat(helper.getVirtualViewIdAt(linkCenterX, linkCenterY)).isEqualTo(0)
  }

  @Test
  fun testGetVirtualViewIdAt_outsideLinks_returnsInvalidId() {
    val textView = createTextView(createTextWithLink("Some text before a link", "a link"))
    val helper = attachHelper(textView)

    assertThat(helper.getVirtualViewIdAt(x = -10f, y = -10f))
      .isEqualTo(ExploreByTouchHelper.INVALID_ID)
  }

  @Test
  fun testDispatchHoverEvent_overLinkWithTouchExploration_isHandled() {
    val text = "Some text before a link"
    val textView = createTextView(createTextWithLink(text, "a link"))
    val helper = attachHelper(textView)
    val (linkCenterX, linkCenterY) = computeLinkCenter(textView, text, linkText = "a link")
    enableTouchExploration()

    val hoverEvent = MotionEvent.obtain(
      /* downTime= */ 0L,
      /* eventTime= */ 0L,
      MotionEvent.ACTION_HOVER_MOVE,
      linkCenterX,
      linkCenterY,
      /* metaState= */ 0
    )

    assertThat(helper.dispatchHoverEvent(hoverEvent)).isTrue()
  }

  private fun createClickableSpan(onClick: () -> Unit): ClickableSpan =
    object : ClickableSpan() {
      override fun onClick(widget: View) = onClick()
    }

  private fun createTextWithLink(
    text: String,
    linkText: String,
    onClick: () -> Unit = {}
  ): SpannableStringBuilder = SpannableStringBuilder(text).apply {
    val linkStart = indexOf(linkText)
    setSpan(
      createClickableSpan(onClick),
      linkStart,
      linkStart + linkText.length,
      Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
    )
  }

  private fun createTextView(text: CharSequence, width: Int = 120): TextView =
    TextView(context).apply {
      layoutParams = ViewGroup.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT)
      textSize = 20f
      this.text = text
      layOut(this, width)
    }

  private fun layOut(textView: TextView, width: Int) {
    textView.measure(
      View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    )
    textView.layout(0, 0, textView.measuredWidth, textView.measuredHeight)
  }

  private fun attachHelper(textView: TextView): AccessibleClickableSpansHelper {
    val helper = AccessibleClickableSpansHelper(textView, linkRoleDescription = "link")
    ViewCompat.setAccessibilityDelegate(textView, helper)
    return helper
  }

  private fun getNodeProvider(textView: TextView): AccessibilityNodeProviderCompat {
    val accessibilityDelegate = checkNotNull(ViewCompat.getAccessibilityDelegate(textView))
    return checkNotNull(accessibilityDelegate.getAccessibilityNodeProvider(textView))
  }

  /**
   * Returns the center of the specified single-line, left-to-right link, in the TextView's
   * coordinates.
   *
   * Robolectric doesn't keep a virtual node's bounds when the node provider copies it, so the
   * expected position is computed from the TextView's layout instead.
   */
  private fun computeLinkCenter(
    textView: TextView,
    text: String,
    linkText: String
  ): Pair<Float, Float> {
    val layout = textView.layout
    val linkStart = text.indexOf(linkText)
    val line = layout.getLineForOffset(linkStart)
    val textBeforeLinkWidth = textView.paint.measureText(text, layout.getLineStart(line), linkStart)
    val linkWidth = textView.paint.measureText(linkText)
    val linkCenterX = layout.getLineLeft(line) + textBeforeLinkWidth + linkWidth / 2
    val linkCenterY = (layout.getLineTop(line) + layout.getLineBottom(line)) / 2f
    return Pair(
      linkCenterX + textView.totalPaddingLeft - textView.scrollX,
      linkCenterY + textView.totalPaddingTop - textView.scrollY
    )
  }

  private fun enableTouchExploration() {
    val accessibilityManager =
      context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    shadowOf(accessibilityManager).setEnabled(true)
    shadowOf(accessibilityManager).setTouchExplorationEnabled(true)
  }
}
