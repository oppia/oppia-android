
package org.oppia.android.app.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.AlertDialog
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.oppia.android.app.ui.R

/**
 * Composable that represents the admin's reset app data confirmation dialog.
 */
@Composable
fun DataResetConfirmationDialog(
  onDismissRequest: () -> Unit,
  deleteAppData: () -> Unit
) {
  val appName = stringResource(R.string.app_name)
  var confirmationInputWord by remember { mutableStateOf("") }
  val resetConfirmationWord = stringResource(R.string.admin_confirm_app_wipe_confirmation_word)

  AlertDialog(
    backgroundColor = colorResource(R.color.component_color_profile_login_dialog_background_color),
    title = {
      Text(
        text = stringResource(R.string.admin_confirm_app_wipe_title, appName),
        color = colorResource(R.color.component_color_profile_login_dialog_title_text_color)
      )
    },
    text = {
      Column {
        Text(
          text = stringResource(R.string.admin_confirm_app_wipe_message, appName),
          color = colorResource(R.color.component_color_profile_login_dialog_message_text_color)
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
          value = confirmationInputWord,
          onValueChange = { confirmationInputWord = it },
          colors = TextFieldDefaults.outlinedTextFieldColors(
            textColor = colorResource(
              R.color.component_color_profile_login_dialog_input_text_color
            ),
            focusedBorderColor = colorResource(
              R.color.component_color_profile_login_dialog_input_box_border_color
            ),
            unfocusedBorderColor = colorResource(
              R.color.component_color_profile_login_dialog_input_box_border_color
            ),
            focusedLabelColor = colorResource(
              R.color.component_color_profile_login_dialog_input_label_color
            ),
            unfocusedLabelColor = colorResource(
              R.color.component_color_profile_login_dialog_input_label_color
            ),
            cursorColor = colorResource(
              R.color.component_color_shared_pin_cursor_color
            ),
          ),
          label = {
            Text(
              stringResource(
                R.string.admin_confirm_app_wipe_input_hint,
                resetConfirmationWord
              )
            )
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    properties = DialogProperties(
      dismissOnClickOutside = false,
      dismissOnBackPress = false
    ),
    onDismissRequest = { onDismissRequest() },
    dismissButton = {
      TextButton(
        onClick = { onDismissRequest() }
      ) {
        Text(
          text = stringResource(R.string.admin_confirm_app_wipe_negative_button_text),
          color = colorResource(R.color.component_color_profile_login_dialog_button_text_color)
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = { deleteAppData() },
        enabled = confirmationInputWord == resetConfirmationWord,
        colors = ButtonDefaults.textButtonColors(
          contentColor = colorResource(
            R.color.component_color_profile_login_dialog_button_text_color
          ),
          disabledContentColor = colorResource(
            R.color.component_color_shared_secondary_2_text_color
          )
        )
      ) {
        Text(text = stringResource(R.string.admin_confirm_app_wipe_positive_button_text))
      }
    }
  )
}
