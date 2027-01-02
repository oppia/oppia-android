package org.oppia.android.app.devoptions.imagerendering

import android.content.Context
import android.content.Intent
import android.os.Bundle
import org.oppia.android.app.activity.ActivityComponentImpl
import org.oppia.android.app.activity.InjectableAutoLocalizedAppCompatActivity
import org.oppia.android.app.model.ScreenName.IMAGE_RENDERING_ACTIVITY
import org.oppia.android.util.logging.CurrentAppScreenNameIntentDecorator.decorateWithScreenName
import javax.inject.Inject

/** Activity for testing image rendering in Developer Options. */
class ImageRenderingActivity : InjectableAutoLocalizedAppCompatActivity() {
  @Inject
  lateinit var imageRenderingActivityPresenter: ImageRenderingActivityPresenter

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    (activityComponent as ActivityComponentImpl).inject(this)
    imageRenderingActivityPresenter.handleOnCreate()
  }

  companion object {
    /** Returns an [Intent] to start [ImageRenderingActivity]. */
    fun createImageRenderingActivityIntent(context: Context): Intent {
      return Intent(context, ImageRenderingActivity::class.java).apply {
        decorateWithScreenName(IMAGE_RENDERING_ACTIVITY)
      }
    }
  }
}
