package app.devflip

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun PermissionSetup(onRecheck: () -> Unit) {
    val context = LocalContext.current
    val command = "adb shell \"pm grant ${context.packageName} ${Manifest.permission.WRITE_SECURE_SETTINGS}" +
        " && am start -n ${context.packageName}/.MainActivity\""
    val label = stringResource(R.string.app_name)
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.ui_setup), style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(stringResource(R.string.ui_why), color = colors.onSurfaceVariant)
        Text(stringResource(R.string.ui_prepare))
        Text(stringResource(R.string.ui_connect))
        Text(stringResource(R.string.ui_grant))
        Surface(Modifier.fillMaxWidth(), RoundedCornerShape(20.dp), color = colors.surfaceContainer) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SelectionContainer {
                    Text(command, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                }
                FilledTonalButton(
                    onClick = {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard?.setPrimaryClip(ClipData.newPlainText(label, command))
                        if (clipboard != null && Build.VERSION.SDK_INT < 33) {
                            Toast.makeText(context, R.string.ui_copied, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.ui_copy))
                }
            }
        }
        Button(onRecheck, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(stringResource(R.string.ui_check))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PreferencesSheet(
    preferences: Preferences,
    update: (Option, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
            Text(
                stringResource(R.string.ui_preferences), Modifier.padding(horizontal = 24.dp),
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(R.string.ui_next_flip), Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            )
            PreferenceRow(R.string.ui_usb_on, preferences.usbOn) { update(Option.USB_ON, it) }
            PreferenceRow(R.string.ui_awake_on, preferences.awakeOn) { update(Option.AWAKE_ON, it) }
            PreferenceRow(R.string.ui_awake_off, preferences.awakeOff) { update(Option.AWAKE_OFF, it) }
            PreferenceRow(R.string.ui_haptics, preferences.haptics) { update(Option.HAPTICS, it) }
        }
    }
}

@Composable
private fun PreferenceRow(label: Int, checked: Boolean, update: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .toggleable(checked, role = Role.Switch, onValueChange = update)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f).padding(end = 16.dp))
        Switch(checked, onCheckedChange = null)
    }
}
