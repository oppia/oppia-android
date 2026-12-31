package org.oppia.android.app.profile

import android.graphics.Typeface
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.text.method.PasswordTransformationMethod
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.EditText
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Observer
import org.oppia.android.app.classroom.ClassroomListActivity
import org.oppia.android.app.databinding.databinding.PinPasswordActivityBinding
import org.oppia.android.app.home.HomeActivity
import org.oppia.android.app.model.IntroActivityParams
import org.oppia.android.app.model.LegacyProfileId
import org.oppia.android.app.model.PinPasswordActivityParams
import org.oppia.android.app.onboarding.IntroActivity
import org.oppia.android.app.profile.PinPasswordActivity.Companion.PIN_PASSWORD_ACTIVITY_PARAMS_KEY
import org.oppia.android.app.translation.AppLanguageResourceHandler
import org.oppia.android.app.ui.R
import org.oppia.android.app.utility.TextInputEditTextHelper.Companion.onTextChanged
import org.oppia.android.app.utility.edgetoedge.EdgeToEdgeHelper
import org.oppia.android.app.utility.lifecycle.LifecycleSafeTimerFactory
import org.oppia.android.domain.profile.ProfileManagementController
import org.oppia.android.util.accessibility.AccessibilityService
import org.oppia.android.util.data.AsyncResult
import org.oppia.android.util.data.DataProviders.Companion.toLiveData
import org.oppia.android.util.extensions.getProtoExtra
import org.oppia.android.util.platformparameter.EnableEdgeToEdge
import org.oppia.android.util.platformparameter.EnableMultipleClassrooms
import org.oppia.android.util.platformparameter.EnableOnboardingFlowV2
import org.oppia.android.util.platformparameter.PlatformParameterValue
import org.oppia.android.util.profile.toProfileIdPreservingZero
import javax.inject.Inject
import kotlin.system.exitProcess

private const val TAG_ADMIN_SETTINGS_DIALOG = "ADMIN_SETTINGS_DIALOG"
private const val TAG_RESET_PIN_DIALOG = "RESET_PIN_DIALOG"

/** The presenter for [PinPasswordActivity]. */
class PinPasswordActivityPresenter @Inject constructor(
  private val activity: AppCompatActivity,
  private val profileManagementController: ProfileManagementController,
  private val lifecycleSafeTimerFactory: LifecycleSafeTimerFactory,
  private val pinViewModel: PinPasswordViewModel,
  private val resourceHandler: AppLanguageResourceHandler,
  private val accessibilityService: AccessibilityService,
  @EnableMultipleClassrooms private val enableMultipleClassrooms: PlatformParameterValue<Boolean>,
  @EnableOnboardingFlowV2 private val enableOnboardingFlowV2: PlatformParameterValue<Boolean>,
  @EnableEdgeToEdge private val enableEdgeToEdge: PlatformParameterValue<Boolean>
) {
  private var internalProfileId = -1
  private var profileId = LegacyProfileId.getDefaultInstance()
  private var confirmedDeletion = false
  private lateinit var alertDialog: AlertDialog

  fun handleOnCreate() {
    val args = activity.intent.getProtoExtra(
      PIN_PASSWORD_ACTIVITY_PARAMS_KEY,
      PinPasswordActivityParams.getDefaultInstance()
    )

    val adminPin = args?.adminPin
    internalProfileId = args?.internalProfileId ?: -1
    profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build()

    if (enableEdgeToEdge.value) {
      EdgeToEdgeHelper.enableEdgeToEdgeDispatch(activity)
    }
    val binding = DataBindingUtil.setContentView<PinPasswordActivityBinding>(
      activity,
      R.layout.pin_password_activity
    )

    pinViewModel.setProfileId(internalProfileId)
    binding.apply {
      lifecycleOwner = activity
      viewModel = pinViewModel
    }

    binding.pinPasswordToolbar.setNavigationOnClickListener {
      (activity as PinPasswordActivity).finish()
    }

    if (enableEdgeToEdge.value) {
      EdgeToEdgeHelper.applyToAppBarLayout(
        activity,
        binding.pinPasswordToolbar,
        R.color.component_color_shared_activity_status_bar_color
      )
    }

    binding.showPin.setOnClickListener {
      pinViewModel.showPassword.set(!pinViewModel.showPassword.get()!!)
      if (!pinViewModel.showPassword.get()!!) {
        binding.pinPasswordInputPinEditText.transformationMethod = PasswordTransformationMethod()
        binding.pinPasswordInputPinEditText.setSelection(
          binding.pinPasswordInputPinEditText.text.toString().length
        )
      } else {
        binding.pinPasswordInputPinEditText.transformationMethod = null
        binding.pinPasswordInputPinEditText.setSelection(
          binding.pinPasswordInputPinEditText.text.toString().length
        )
      }
    }

    // If the screen reader is off, the EditText will receive focus.
    // If the screen reader is on, the EditText won't receive focus.
    // This is needed because requesting focus on the EditText when the screen reader is on gives
    // TalkBack priority over other views in the screen, ignoring view hierachy.
    if (!accessibilityService.isScreenReaderEnabled())
      binding.pinPasswordInputPinEditText.requestFocus()

    // [onTextChanged] is a extension function defined at [TextInputEditTextHelper]
    binding.pinPasswordInputPinEditText.onTextChanged { pin ->
      pin?.let { inputtedPin ->
        if (inputtedPin.isNotEmpty()) {
          pinViewModel.errorMessage.set("")
        }
        if (inputtedPin.length == pinViewModel.correctPin.get()!!.length &&
          inputtedPin.isNotEmpty() && pinViewModel.correctPin.get()!!
            .isNotEmpty()
        ) {
          if (inputtedPin == pinViewModel.correctPin.get()) {
            profileManagementController
              .loginToProfile(profileId.toProfileIdPreservingZero()).toLiveData().observe(
                activity,
                Observer
                {
                  if (it is AsyncResult.Success) {
                    if (enableOnboardingFlowV2.value) {
                      ensureProfileIsOnboarded()
                    } else {
                      launchHomeScreen()
                    }
                    activity.finish()
                  }
                }
              )
          } else {
            pinViewModel.errorMessage.set(
              resourceHandler.getStringInLocale(R.string.pin_password_incorrect_pin)
            )
            binding.pinPasswordInputPinEditText.startAnimation(
              AnimationUtils.loadAnimation(
                activity,
                R.anim.shake
              )
            )
            lifecycleSafeTimerFactory.createTimer(1000).observe(
              activity,
              Observer
              {
                binding.pinPasswordInputPinEditText.setText("")
              }
            )
          }
        }
      }
    }

    binding.forgotPin.setOnClickListener {
      val isAdmin = pinViewModel.isAdmin.get() ?: false
      if (isAdmin) {
        showAdminForgotPin()
      } else {
        val previousFrag =
          activity.supportFragmentManager.findFragmentByTag(TAG_ADMIN_SETTINGS_DIALOG)
        if (previousFrag != null) {
          activity.supportFragmentManager.beginTransaction()
            .remove(previousFrag)
            .commitNow()
        }

        val nameValue = pinViewModel.name.get()

        if (adminPin != null && nameValue != null) {
          val dialogFragment = AdminSettingsDialogFragment
            .newInstance(adminPin, profileId, nameValue)
          dialogFragment.showNow(
            activity.supportFragmentManager,
            TAG_ADMIN_SETTINGS_DIALOG
          )
        }
      }
    }

    if (pinViewModel.showAdminPinForgotPasswordPopUp.get() == true) {
      showAdminForgotPin()
    }
  }

  fun handleRouteToResetPinDialog() {
    (
      activity
        .supportFragmentManager
        .findFragmentByTag(
          TAG_ADMIN_SETTINGS_DIALOG
        ) as DialogFragment
      ).dismiss()
    val dialogFragment = ResetPinDialogFragment.newInstance(
      internalProfileId,
      pinViewModel.name.get()!!
    )
    dialogFragment.showNow(activity.supportFragmentManager, TAG_RESET_PIN_DIALOG)
  }

  fun handleRouteToSuccessDialog() {
    (
      activity
        .supportFragmentManager
        .findFragmentByTag(
          TAG_RESET_PIN_DIALOG
        ) as DialogFragment
      ).dismiss()
    showSuccessDialog()
  }

  private fun showAdminForgotPin() {
    val appName = resourceHandler.getStringInLocale(R.string.app_name)
    pinViewModel.showAdminPinForgotPasswordPopUp.set(true)
    val resetDataButtonText =
      resourceHandler.getStringInLocaleWithWrapping(
        R.string.admin_forgot_pin_reset_app_data_button_text, appName
      )
    alertDialog = AlertDialog.Builder(activity, R.style.OppiaAlertDialogTheme)
      .setTitle(R.string.pin_password_forgot_title)
      .setMessage(
        resourceHandler.getStringInLocaleWithWrapping(R.string.admin_forgot_pin_message, appName)
      )
      .setNegativeButton(R.string.admin_settings_cancel) { dialog, _ ->
        pinViewModel.showAdminPinForgotPasswordPopUp.set(false)
        dialog.dismiss()
      }
      .setPositiveButton(resetDataButtonText) { dialog, _ ->
        // Show a confirmation dialog since this is a permanent action.
        dialog.dismiss()
        showConfirmAppResetDialog()
      }.create()
    alertDialog.setCanceledOnTouchOutside(false)
    alertDialog.show()
  }

  private fun showConfirmAppResetDialog() {
    val appName = resourceHandler.getStringInLocale(R.string.app_name)
    val resetConfirmationWord =
      resourceHandler.getStringInLocale(R.string.admin_confirm_app_wipe_confirmation_word)
    val input = EditText(activity).apply {
      inputType = InputType.TYPE_CLASS_TEXT
      isSingleLine = true
      hint =
        resourceHandler.getStringInLocaleWithWrapping(
          R.string.admin_confirm_app_wipe_input_hint,
          resetConfirmationWord
        )
      setHintTextColor(
        activity.getColor(R.color.component_color_shared_secondary_2_text_color)
      )
      setTypeface(Typeface.DEFAULT, Typeface.NORMAL)
    }

    val container = FrameLayout(activity)
    val params = FrameLayout.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply {
      val margin = activity.resources.getDimensionPixelSize(R.dimen.activity_horizontal_margin)
      val topMargin = activity.resources.getDimensionPixelSize(R.dimen.activity_vertical_margin)
      setMargins(margin, topMargin, margin, 0)
    }
    input.layoutParams = params
    container.addView(input)

    val alertDialogBuilder =
      AlertDialog.Builder(activity, R.style.OppiaAlertDialogTheme)
        .setTitle(
          resourceHandler.getStringInLocaleWithWrapping(
            R.string.admin_confirm_app_wipe_title,
            appName
          )
        )
        .setMessage(
          resourceHandler.getStringInLocaleWithWrapping(
            R.string.admin_confirm_app_wipe_message,
            appName
          )
        )
        .setView(container)
        .setCancelable(false)
        .setNegativeButton(R.string.admin_confirm_app_wipe_negative_button_text) { dialog, _ ->
          pinViewModel.showAdminPinForgotPasswordPopUp.set(false)
          dialog.dismiss()
        }
        .setPositiveButton(R.string.admin_confirm_app_wipe_positive_button_text) { _, _ ->
          profileManagementController.deleteAllProfiles().toLiveData().observe(
            activity,
            Observer {
              // Regardless of the result of the operation, always restart the app.
              confirmedDeletion = true
              activity.finishAffinity()
            }
          )
        }

    alertDialog = alertDialogBuilder.create()
    alertDialog.setCanceledOnTouchOutside(false)

    alertDialog.setOnShowListener { dialogInterface ->
      val dialog = dialogInterface as AlertDialog
      val positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
      positiveButton.setTextColor(
        dialog.context.getColorStateList(R.color.component_color_profile_reset_confirmation_button)
      )
      positiveButton.isEnabled = false

      input.addTextChangedListener(object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) {
          positiveButton.isEnabled = s?.toString() == resetConfirmationWord
        }
      })
    }

    alertDialog.show()
  }

  fun handleOnDestroy() {
    if (::alertDialog.isInitialized && alertDialog.isShowing) {
      alertDialog.dismiss()
    }

    if (confirmedDeletion) {
      confirmedDeletion = false

      // End the process forcibly since the app is not designed to recover from major on-disk state
      // changes that happen from underneath it (like deleting all profiles).
      exitProcess(0)
    }
  }

  private fun showSuccessDialog() {
    AlertDialog.Builder(activity, R.style.OppiaAlertDialogTheme)
      .setMessage(R.string.pin_password_success)
      .setPositiveButton(R.string.pin_password_close) { dialog, _ ->
        dialog.dismiss()
      }.create().show()
  }

  private fun ensureProfileIsOnboarded() {
    val profile = checkNotNull(pinViewModel.profile.value)

    if (!profile.completedProfileOnboarding) {
      launchOnboardingScreen(profile.id, profile.name)
    } else {
      launchHomeScreen()
    }
  }

  private fun launchOnboardingScreen(profileId: LegacyProfileId, profileName: String) {
    val introActivityParams = IntroActivityParams.newBuilder()
      .setProfileNickname(profileName)
      .setParentScreen(IntroActivityParams.ParentScreen.PIN_PASSWORD_SCREEN)
      .build()

    val intent = IntroActivity.createIntroActivity(activity, introActivityParams, profileId)
    activity.startActivity(intent)
  }

  private fun launchHomeScreen() {
    activity.startActivity(
      if (enableMultipleClassrooms.value) {
        ClassroomListActivity.createClassroomListActivity(activity, profileId)
      } else {
        HomeActivity.createHomeActivity(activity, profileId)
      }
    )
  }
}
