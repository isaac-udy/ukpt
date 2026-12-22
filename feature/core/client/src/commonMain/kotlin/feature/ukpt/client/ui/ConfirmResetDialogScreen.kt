package feature.ukpt.client.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.enro.annotations.NavigationDestination
import dev.enro.ui.NavigationDestinationProvider
import dev.enro.ui.navigationDestination
import dev.enro.ui.scenes.directOverlayWithFade
import platform.design.UkptColors
import platform.design.UkptPreviewFrame
import platform.design.UkptTheme

@NavigationDestination(ConfirmResetDestination::class)
val confirmResetDialogDestination: NavigationDestinationProvider<ConfirmResetDestination> =
    navigationDestination(metadata = { directOverlayWithFade() }) {
        val viewModel: ConfirmResetViewModel = viewModel()
        ConfirmResetDialogScreenContent(
            onConfirm = viewModel::onConfirm,
            onDismiss = viewModel::onDismiss,
        )
    }

@Composable
internal fun ConfirmResetDialogScreenContent(
    onConfirm: () -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(ConfirmResetDialogTags.Dialog),
        title = {
            Text(
                text = "Reset the greeting count now?",
                style = UkptTheme.typography.title,
            )
        },
        text = {
            Text(
                text = "The greeting count will be set back to zero.",
                style = UkptTheme.typography.body,
                color = UkptTheme.colors.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(ConfirmResetDialogTags.ResetButton)) {
                Text(
                    text = "Reset",
                    color = UkptTheme.colors.accent,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag(ConfirmResetDialogTags.CancelButton)) {
                Text(text = "Cancel")
            }
        },
    )
}

@Preview
@Composable
internal fun ConfirmResetDialogPreview() {
    UkptPreviewFrame(colors = UkptColors.Light) {
        ConfirmResetDialogScreenContent()
    }
}

@Preview
@Composable
internal fun ConfirmResetDialogDarkPreview() {
    UkptPreviewFrame(colors = UkptColors.Dark) {
        ConfirmResetDialogScreenContent()
    }
}
