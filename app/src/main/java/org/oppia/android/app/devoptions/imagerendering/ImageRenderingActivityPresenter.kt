package org.oppia.android.app.devoptions.imagerendering

import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import org.oppia.android.app.activity.ActivityScope
import org.oppia.android.app.ui.R
import org.oppia.android.app.utility.edgetoedge.EdgeToEdgeHelper
import org.oppia.android.util.platformparameter.EnableEdgeToEdge
import org.oppia.android.util.platformparameter.PlatformParameterValue
import javax.inject.Inject

/** The presenter for [ImageRenderingActivity]. */
@ActivityScope
class ImageRenderingActivityPresenter @Inject constructor(
  private val activity: AppCompatActivity,
  @EnableEdgeToEdge private val enableEdgeToEdge: PlatformParameterValue<Boolean>
) {
  /** Sets up the toolbar and hosts the image rendering fragment. */
  fun handleOnCreate() {
    if (enableEdgeToEdge.value) {
      EdgeToEdgeHelper.enableEdgeToEdgeDispatch(activity)
    }
    activity.setContentView(R.layout.image_rendering_activity)
    setUpToolbar()

    val fragmentManager = activity.supportFragmentManager
    if (fragmentManager.findFragmentById(R.id.image_rendering_fragment_container) == null) {
      fragmentManager.beginTransaction().add(
        R.id.image_rendering_fragment_container,
        ImageRenderingFragment.newInstance()
      ).commitNow()
    }
  }

  private fun setUpToolbar() {
    val toolbar = activity.findViewById<Toolbar>(R.id.image_rendering_toolbar)
    activity.setSupportActionBar(toolbar)
    activity.supportActionBar?.setDisplayHomeAsUpEnabled(true)
    toolbar.setNavigationOnClickListener {
      activity.onBackPressedDispatcher.onBackPressed()
    }
    if (enableEdgeToEdge.value) {
      EdgeToEdgeHelper.applyToToolbarContainer(
        activity,
        toolbar,
        R.color.component_color_shared_activity_status_bar_color
      )
    }
  }
}
