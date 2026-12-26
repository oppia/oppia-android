package org.oppia.android.app.ongoingtopiclist

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import org.oppia.android.app.databinding.databinding.OngoingTopicItemBinding
import org.oppia.android.app.databinding.databinding.OngoingTopicListFragmentBinding
import org.oppia.android.app.recyclerview.BindableAdapter
import org.oppia.android.app.ui.R
import org.oppia.android.app.utility.edgetoedge.EdgeToEdgeHelper
import org.oppia.android.util.platformparameter.EnableEdgeToEdge
import org.oppia.android.util.platformparameter.PlatformParameterValue
import javax.inject.Inject

/** The presenter for [OngoingTopicListFragment]. */
class OngoingTopicListFragmentPresenter @Inject constructor(
  private val activity: AppCompatActivity,
  private val fragment: Fragment,
  private val ongoingTopicListViewModel: OngoingTopicListViewModel,
  private val singleTypeBuilderFactory: BindableAdapter.SingleTypeBuilder.Factory,
  @EnableEdgeToEdge private val enableEdgeToEdge: PlatformParameterValue<Boolean>
) {

  private lateinit var binding: OngoingTopicListFragmentBinding

  fun handleCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    internalProfileId: Int
  ): View? {
    binding =
      OngoingTopicListFragmentBinding.inflate(
        inflater,
        container,
        /* attachToRoot= */ false
      )
    ongoingTopicListViewModel.setProfileId(internalProfileId)

    binding.ongoingTopicListToolbar.setNavigationOnClickListener {
      (activity as OngoingTopicListActivity).finish()
    }
    // The title only scrolls (when it's too long to fit) while it's selected.
    binding.ongoingTopicListToolbarTitle.isSelected = true

    binding.ongoingTopicList.apply {
      adapter = createRecyclerViewAdapter()
      val spanCount = activity.resources.getInteger(R.integer.ongoing_topics_span_count)
      layoutManager = GridLayoutManager(context, spanCount)
    }

    // NB: Both the view model and lifecycle owner must be set in order to correctly bind LiveData
    // elements to data-bound view models.
    binding.let {
      it.lifecycleOwner = fragment
      it.viewModel = ongoingTopicListViewModel
    }

    if (enableEdgeToEdge.value) {
      EdgeToEdgeHelper.applyToAppBarLayout(
        activity,
        binding.ongoingTopicListToolbar,
        R.color.component_color_shared_activity_status_bar_color
      )
    }
    return binding.root
  }

  private fun createRecyclerViewAdapter(): BindableAdapter<OngoingTopicItemViewModel> {
    return singleTypeBuilderFactory.create<OngoingTopicItemViewModel>()
      .registerViewDataBinderWithSameModelType(
        inflateDataBinding = OngoingTopicItemBinding::inflate,
        setViewModel = OngoingTopicItemBinding::setViewModel
      )
      .build()
  }
}
