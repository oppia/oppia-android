package org.oppia.android.app.devoptions.devoptionsitemviewmodel

import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoMoreInteractions
import org.mockito.junit.MockitoJUnit
import org.mockito.junit.MockitoRule
import org.oppia.android.app.devoptions.RouteToImageRenderingTestListener
import org.oppia.android.app.devoptions.RouteToMathExpressionParserTestListener

/** Tests for [DeveloperOptionsTestParsersViewModel]. */
// FunctionName: test names are conventionally named with underscores.
@Suppress("FunctionName")
class DeveloperOptionsTestParsersViewModelTest {
  @Rule
  @JvmField
  val mockitoRule: MockitoRule = MockitoJUnit.rule()

  @Mock lateinit var mockMathParserRouteListener: RouteToMathExpressionParserTestListener
  @Mock lateinit var mockImageRenderingRouteListener: RouteToImageRenderingTestListener

  private lateinit var viewModel: DeveloperOptionsTestParsersViewModel

  @Before
  fun setUp() {
    viewModel = DeveloperOptionsTestParsersViewModel(
      mockMathParserRouteListener, mockImageRenderingRouteListener
    )
  }

  @Test
  fun testInitialized_doesNotCallRouteCallbacks() {
    verifyNoMoreInteractions(mockMathParserRouteListener, mockImageRenderingRouteListener)
  }

  @Test
  fun testOnMathExpressionsClicked_callsRouteToMathExpressionParserCallback() {
    viewModel.onMathExpressionsClicked()

    verify(mockMathParserRouteListener).routeToMathExpressionParserTest()
    verifyNoMoreInteractions(mockImageRenderingRouteListener)
  }

  @Test
  fun testOnImageRenderingClicked_callsRouteToImageRenderingTestCallback() {
    viewModel.onImageRenderingClicked()

    verify(mockImageRenderingRouteListener).routeToImageRenderingTest()
    verifyNoMoreInteractions(mockMathParserRouteListener)
  }
}
