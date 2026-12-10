package org.oppia.android.app.devoptions.imagerendering

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.oppia.android.app.translation.AppLanguageLocaleHandler
import org.oppia.android.app.ui.R
import org.oppia.android.util.parser.html.HtmlParser
import javax.inject.Inject

/** The presenter for [ImageRenderingFragment]. */
class ImageRenderingFragmentPresenter @Inject constructor(
  private val htmlParserFactory: HtmlParser.Factory,
  private val appLanguageLocaleHandler: AppLanguageLocaleHandler
) {
  /** Inflates the sample view and renders the bundled images. */
  fun handleCreateView(inflater: LayoutInflater, container: ViewGroup?): View {
    val view = inflater.inflate(R.layout.image_rendering_fragment, container, false)
    val samples = view.findViewById<TextView>(R.id.image_rendering_samples_text_view)
    samples.text = htmlParserFactory.create(
      gcsResourceName = "",
      entityType = "",
      entityId = "",
      imageCenterAlign = true,
      displayLocale = appLanguageLocaleHandler.getDisplayLocale(),
      useBundledImages = true
    ).parseOppiaHtml(
      """
      <p>Bundled PNG</p>
      <oppia-noninteractive-image filepath-with-value="test_image.png"
        alt-with-value="PNG sample"></oppia-noninteractive-image>
      <p>Bundled SVGZ</p>
      <oppia-noninteractive-image filepath-with-value="test_image.svgz"
        alt-with-value="SVGZ sample"></oppia-noninteractive-image>
      """.trimIndent(),
      samples
    )
    return view
  }
}
