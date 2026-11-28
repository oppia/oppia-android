package org.oppia.android.util.parser.html

import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Bundle
import android.text.Spannable
import android.text.style.ClickableSpan
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.customview.widget.ExploreByTouchHelper

/** Exposes links in a long parsed TextView as separate accessibility nodes. */
class AccessibleClickableSpansHelper(
  private val textView: TextView,
  private val text: Spannable,
  private val linkRoleDescription: String?
) : ExploreByTouchHelper(textView) {
  private val clickableSpans: List<ClickableSpan>
    get() = text.getSpans(0, text.length, ClickableSpan::class.java)
      .filter { text.getSpanStart(it) >= 0 && text.getSpanEnd(it) > text.getSpanStart(it) }
      .sortedBy { text.getSpanStart(it) }

  override fun getVirtualViewAt(x: Float, y: Float): Int {
    if (!hasMultipleLines()) return INVALID_ID
    val spanLineBounds = clickableSpans.map(::getSpanLineBounds)
    return findClickableSpanIndexAt(spanLineBounds, x.toInt(), y.toInt()) ?: INVALID_ID
  }

  /** Returns the virtual link ID at the specified coordinates. */
  @VisibleForTesting
  fun getVirtualViewIdAt(x: Float, y: Float): Int = getVirtualViewAt(x, y)

  override fun getVisibleVirtualViews(virtualViewIds: MutableList<Int>) {
    if (!hasMultipleLines()) return
    clickableSpans.indices.forEach(virtualViewIds::add)
  }

  override fun onPopulateNodeForVirtualView(
    virtualViewId: Int,
    node: AccessibilityNodeInfoCompat
  ) {
    val span = clickableSpans[virtualViewId]
    val spanStart = text.getSpanStart(span)
    val spanEnd = text.getSpanEnd(span)
    node.text = text.subSequence(spanStart, spanEnd).toString()
    node.className = TextView::class.java.name
    linkRoleDescription?.let { node.roleDescription = it }
    node.isClickable = true
    node.addAction(AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK)
    setBoundsInParent(node, getSpanBounds(span))
  }

  override fun onPerformActionForVirtualView(
    virtualViewId: Int,
    action: Int,
    arguments: Bundle?
  ): Boolean {
    if (action != AccessibilityNodeInfoCompat.ACTION_CLICK) return false
    clickableSpans.getOrNull(virtualViewId)?.onClick(textView) ?: return false
    sendEventForVirtualView(virtualViewId, AccessibilityEvent.TYPE_VIEW_CLICKED)
    return true
  }

  private fun hasMultipleLines(): Boolean = textView.layout?.lineCount?.let { it > 1 } == true

  @Suppress("DEPRECATION")
  private fun setBoundsInParent(node: AccessibilityNodeInfoCompat, bounds: Rect) {
    node.setBoundsInParent(bounds)
  }

  private fun getSpanBounds(span: ClickableSpan): Rect {
    val lineBounds = getSpanLineBounds(span)
    return lineBounds.reduceOrNull { bounds, nextBounds ->
      bounds.union(nextBounds)
      bounds
    } ?: Rect(0, 0, textView.width, textView.height)
  }

  private fun getSpanLineBounds(span: ClickableSpan): List<Rect> {
    val layout = textView.layout ?: return emptyList()
    val spanStart = text.getSpanStart(span)
    val spanEnd = text.getSpanEnd(span)
    val firstLine = layout.getLineForOffset(spanStart)
    val lastLine = layout.getLineForOffset(spanEnd - 1)
    return (firstLine..lastLine).mapNotNull { line ->
      val lineStart = maxOf(spanStart, layout.getLineStart(line))
      val lineEnd = minOf(spanEnd, layout.getLineVisibleEnd(line))
      if (lineStart >= lineEnd) return@mapNotNull null

      val path = Path()
      layout.getSelectionPath(lineStart, lineEnd, path)
      val pathBounds = RectF()
      path.computeBounds(pathBounds, /* exact= */ true)
      val bounds = Rect()
      if (pathBounds.isEmpty) {
        val textBeforeSpanWidth = textView.paint.measureText(
          text.toString(), layout.getLineStart(line), lineStart
        )
        val spanWidth = textView.paint.measureText(text.toString(), lineStart, lineEnd)
        val lineLeft = layout.getLineLeft(line)
        val lineRight = layout.getLineRight(line)
        val boundsLeft: Float
        val boundsRight: Float
        if (layout.getParagraphDirection(line) > 0) {
          boundsLeft = lineLeft + textBeforeSpanWidth
          boundsRight = boundsLeft + spanWidth
        } else {
          boundsRight = lineRight - textBeforeSpanWidth
          boundsLeft = boundsRight - spanWidth
        }
        RectF(
          boundsLeft,
          layout.getLineTop(line).toFloat(),
          boundsRight,
          layout.getLineBottom(line).toFloat()
        ).roundOut(bounds)
      } else {
        pathBounds.roundOut(bounds)
      }
      bounds.apply {
        offset(
          textView.compoundPaddingLeft - textView.scrollX,
          textView.compoundPaddingTop - textView.scrollY
        )
      }
    }
  }

  companion object {
    private fun findClickableSpanIndexAt(
      spanLineBounds: List<List<Rect>>,
      x: Int,
      y: Int
    ): Int? = spanLineBounds.indexOfFirst { bounds ->
      bounds.any { lineBounds -> lineBounds.contains(x, y) }
    }.takeIf { it >= 0 }
  }
}
