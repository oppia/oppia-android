package org.oppia.android.app.devoptions.devoptionsitemviewmodel

import org.oppia.android.app.devoptions.RouteToImageRenderingTestListener
import org.oppia.android.app.devoptions.RouteToMathExpressionParserTestListener

/**
 * [DeveloperOptionsItemViewModel] to provide features to test and debug math expressions,
 * equations, and image rendering.
 */
class DeveloperOptionsTestParsersViewModel(
  private val routeToMathExpressionParserTestListener: RouteToMathExpressionParserTestListener,
  private val routeToImageRenderingTestListener: RouteToImageRenderingTestListener
) : DeveloperOptionsItemViewModel() {
  /** Routes the user to an activity for testing math expressions & equations. */
  fun onMathExpressionsClicked() {
    routeToMathExpressionParserTestListener.routeToMathExpressionParserTest()
  }

  /** Routes the user to an activity for testing image rendering. */
  fun onImageRenderingClicked() {
    routeToImageRenderingTestListener.routeToImageRenderingTest()
  }
}
