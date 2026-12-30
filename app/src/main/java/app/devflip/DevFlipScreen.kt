package app.devflip

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun DevFlipScreen(
    state: DevModeState?,
    model: MainViewModel,
    onRecheck: () -> Unit,
    onAddTile: () -> Unit,
    onPinWidget: (() -> Unit)?,
) {
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            if (state == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
                return@Box
            }
            var showPreferences by rememberSaveable { mutableStateOf(false) }
            Column(
                Modifier.widthIn(max = 540.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Header(state.granted) { showPreferences = true }
                if (state.granted) {
                    ModeControl(state, model::setEnabled)
                    SystemStatus(state)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilledTonalButton(onAddTile, Modifier.weight(1f).heightIn(min = 52.dp)) {
                            Text(stringResource(R.string.ui_add_tile), textAlign = TextAlign.Center)
                        }
                        if (onPinWidget != null) {
                            FilledTonalButton(onPinWidget, Modifier.weight(1f).heightIn(min = 52.dp)) {
                                Text(stringResource(R.string.ui_add_widget), textAlign = TextAlign.Center)
                            }
                        }
                    }
                } else {
                    PermissionSetup(onRecheck)
                }
            }
            if (showPreferences && state.granted) {
                val preferences by model.preferences.collectAsStateWithLifecycle()
                PreferencesSheet(preferences, model::update) { showPreferences = false }
            }
        }
    }
}

@Composable
private fun Header(granted: Boolean, openPreferences: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(R.drawable.ic_devflip), null,
            Modifier.padding(end = 12.dp).size(46.dp), tint = MaterialTheme.colorScheme.primary,
        )
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.ui_tagline), color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace,
            )
        }
        if (granted) {
            IconButton(onClick = openPreferences) {
                Icon(painterResource(R.drawable.ui_sliders), stringResource(R.string.ui_preferences))
            }
        }
    }
}

@Composable
private fun ModeControl(state: DevModeState, setEnabled: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val active = state.active
    val title = when {
        state.busy -> R.string.ui_applying
        active == true -> R.string.ui_mode_on
        active == false -> R.string.ui_mode_off
        else -> R.string.ui_mode
    }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(title), style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        if (active != null) {
            ModeSwitch(active, !state.busy, setEnabled)
        } else {
            Row(Modifier.widthIn(max = 320.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val action = Modifier.weight(1f).heightIn(min = 76.dp)
                FilledTonalButton({ setEnabled(false) }, action, enabled = !state.busy) {
                    Text(stringResource(R.string.ui_off), style = MaterialTheme.typography.titleLarge)
                }
                Button(
                    { setEnabled(true) }, action, enabled = !state.busy,
                    colors = ButtonDefaults.buttonColors(colors.primaryContainer, colors.onPrimaryContainer),
                ) {
                    Text(stringResource(R.string.ui_on), style = MaterialTheme.typography.titleLarge)
                }
            }
            val unknown = state.developer == null || state.usb == null || state.awake == null
            Text(
                stringResource(if (unknown) R.string.ui_hidden_values else R.string.ui_mixed_values),
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (!state.busy && state.result != Outcome.IDLE && state.result != Outcome.APPLIED) {
            Text(
                stringResource(state.result.messageId()),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium, color = colors.error,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ModeSwitch(active: Boolean, enabled: Boolean, setEnabled: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val travel by animateFloatAsState(
        if (active) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 340f), label = "thumb",
    )
    val track by animateColorAsState(if (active) colors.primaryContainer else colors.surfaceContainerHighest)
    val thumb by animateColorAsState(if (active) colors.onPrimaryContainer else colors.onSurface)
    val label = stringResource(R.string.ui_mode)
    Box(
        Modifier.widthIn(max = 224.dp).fillMaxWidth().aspectRatio(2f)
            .clip(CircleShape).background(track)
            .semantics { contentDescription = label }
            .toggleable(active, enabled = enabled, role = Role.Switch, onValueChange = setEnabled),
        contentAlignment = AbsoluteAlignment.CenterLeft,
    ) {
        Box(
            Modifier.fillMaxWidth(0.5f).aspectRatio(1f)
                .graphicsLayer { translationX = size.width * travel }
                .padding(9.dp).background(thumb, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ui_code), null, Modifier.fillMaxWidth(0.56f), tint = track)
        }
    }
}

@Composable
private fun SystemStatus(state: DevModeState) {
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            StatusRow(R.string.ui_developer, state.developer)
            StatusRow(R.string.ui_usb, state.usb)
            StatusRow(R.string.ui_awake, state.awake)
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            StatusRow(R.string.ui_permission, state.granted, R.string.ui_granted)
        }
    }
}

@Composable
private fun StatusRow(label: Int, value: Boolean?, enabledLabel: Int = R.string.ui_enabled) {
    val status = when (value) {
        true -> enabledLabel
        false -> R.string.ui_disabled
        null -> R.string.ui_unknown
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 50.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(status), style = MaterialTheme.typography.labelLarge,
            color = if (value == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
