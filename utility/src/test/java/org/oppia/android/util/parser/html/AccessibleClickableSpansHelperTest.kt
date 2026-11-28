package org.oppia.android.util.parser.html

import android.content.Context
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ClickableSpan
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Tests that long-form clickable spans are exposed and activated through accessibility nodes. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [28])
class AccessibleClickableSpansHelperTest {
  @Suppress("DEPRECATION")
  @Test
  fun testMultilineClickableSpan_isExposedAndActivatedAsAccessibilityNode() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val linkText = "clickable link that spans\nmultiple lines"
    var linkActivated = false
    val clickableText = SpannableStringBuilder("Before $linkText after the link.").apply {
      val linkStart = indexOf(linkText)
      setSpan(
        object : ClickableSpan() {
          override fun onClick(widget: View) {
            linkActivated = true
          }
        },
        linkStart,
        linkStart + linkText.length,
        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
      )
    }
    val textView = TextView(context).apply {
      layoutParams = ViewGroup.LayoutParams(/* width= */ 120, ViewGroup.LayoutParams.WRAP_CONTENT)
      textSize = 20f
      text = clickableText
    }
    val helper = AccessibleClickableSpansHelper(textView, clickableText, "link")
    ViewCompat.setAccessibilityDelegate(textView, helper)
    textView.measure(
      View.MeasureSpec.makeMeasureSpec(120, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    )
    textView.layout(0, 0, textView.measuredWidth, textView.measuredHeight)

    assertThat(textView.layout.lineCount).isGreaterThan(1)
    val hostNode = AccessibilityNodeInfoCompat.wrap(textView.createAccessibilityNodeInfo())
    assertThat(hostNode.childCount).isEqualTo(1)
    val accessibilityDelegate = checkNotNull(ViewCompat.getAccessibilityDelegate(textView))
    val accessibilityNodeProvider =
      checkNotNull(accessibilityDelegate.getAccessibilityNodeProvider(textView))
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
}
