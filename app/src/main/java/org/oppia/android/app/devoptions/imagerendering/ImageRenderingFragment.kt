package org.oppia.android.app.devoptions.imagerendering

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import org.oppia.android.app.fragment.FragmentComponentImpl
import org.oppia.android.app.fragment.InjectableFragment
import javax.inject.Inject

/** Fragment that displays the bundled image rendering samples. */
class ImageRenderingFragment : InjectableFragment() {
  @Inject
  lateinit var imageRenderingFragmentPresenter: ImageRenderingFragmentPresenter

  companion object {
    /** Returns a new instance of [ImageRenderingFragment]. */
    fun newInstance(): ImageRenderingFragment = ImageRenderingFragment()
  }

  override fun onAttach(context: Context) {
    super.onAttach(context)
    (fragmentComponent as FragmentComponentImpl).inject(this)
  }

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    return imageRenderingFragmentPresenter.handleCreateView(inflater, container)
  }
}
