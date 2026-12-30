package app.devflip

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.CircularProgressIndicator
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.Switch
import androidx.glance.appwidget.SwitchDefaults
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.ToggleableStateKey
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Compact = DpSize(40.dp, 40.dp)
private val Wide = DpSize(110.dp, 40.dp)
private val Detailed = DpSize(110.dp, 110.dp)

private val Surface = ColorProvider(Color(0xFFF2F5F3), Color(0xFF202724))
private val Ink = ColorProvider(Color(0xFF35443D), Color(0xFFE2EAE5))
private val Green = ColorProvider(Color(0xFF006C47), Color(0xFF82DEAC))
private val OnGreen = ColorProvider(Color.White, Color(0xFF003822))
private val Neutral = ColorProvider(Color(0xFFD9E0DC), Color(0xFF46504B))

class DevFlipWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = DevFlipWidget()
}

class DevFlipWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(Compact, Wide, Detailed))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = context.devFlip
        repository.refresh()
        provideContent {
            WidgetContent(repository.state.collectAsState().value)
        }
    }
}

private val Target = ActionParameters.Key<Boolean>("enabled")

private fun setAction(enabled: Boolean) =
    actionRunCallback<WidgetSetEnabled>(actionParametersOf(Target to enabled))

class WidgetSetEnabled : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val enabled = parameters[Target] ?: parameters[ToggleableStateKey] ?: return
        val result = context.devFlip.setEnabled(enabled).result
        if (result != Outcome.APPLIED && result != Outcome.IDLE) {
            withContext(Dispatchers.Main.immediate) {
                Toast.makeText(context, result.messageId(), Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
private fun WidgetContent(state: DevModeState) {
    val context = LocalContext.current
    val compact = LocalSize.current == Compact
    val detailed = LocalSize.current == Detailed
    val active = state.active
    val surface = GlanceModifier.fillMaxSize().appWidgetBackground()
        .cornerRadius(android.R.dimen.system_app_widget_background_radius)
        .background(Surface)
    if (!state.granted) {
        Column(
            surface.clickable(actionStartActivity<MainActivity>()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (compact) WidgetName()
            Text(
                text = context.getString(if (compact) R.string.widget_setup_short else R.string.widget_setup),
                style = TextStyle(color = Green, fontSize = if (compact) 11.sp else 13.sp, fontWeight = FontWeight.Bold),
            )
        }
        return
    }

    val body = if (compact && active != null) surface.clickable(setAction(!active)) else surface
    Column(
        modifier = body,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (compact) WidgetName()
        val controls = if (detailed) GlanceModifier.fillMaxWidth().height(48.dp)
            else GlanceModifier.fillMaxWidth().defaultWeight()
        when {
            active == null && state.busy -> Box(controls, contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = GlanceModifier.size(24.dp), color = Green)
            }
            active == null -> ExplicitControls(controls, compact)
            // Keep the native Switch mounted while the launcher animates its thumb.
            else -> Switch(
                checked = active,
                onCheckedChange = actionRunCallback<WidgetSetEnabled>(),
                modifier = if (compact) GlanceModifier.semantics {
                    contentDescription = context.getString(if (active) R.string.widget_disable else R.string.widget_enable)
                } else controls.padding(horizontal = 10.dp),
                text = if (compact) "" else context.getString(R.string.app_name),
                style = TextStyle(color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnGreen,
                    uncheckedThumbColor = Ink,
                    checkedTrackColor = Green,
                    uncheckedTrackColor = Neutral,
                ),
                maxLines = 1,
            )
        }
        if (compact && active != null) {
            Text(
                text = context.getString(if (active) R.string.widget_status_on else R.string.widget_status_off),
                style = TextStyle(color = if (active) Green else Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
        if (detailed) {
            Column(GlanceModifier.fillMaxWidth().defaultWeight().padding(horizontal = 10.dp, vertical = 6.dp)) {
                val line = GlanceModifier.fillMaxWidth().defaultWeight()
                SettingLine(line, R.string.widget_developer, state.developer)
                SettingLine(line, R.string.widget_usb, state.usb)
                SettingLine(line, R.string.widget_awake, state.awake)
            }
        }
    }
}

@Composable
private fun WidgetName() {
    Text(
        text = LocalContext.current.getString(R.string.app_name),
        style = TextStyle(color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold),
        maxLines = 1,
    )
}

@Composable
private fun ExplicitControls(modifier: GlanceModifier, compact: Boolean) {
    if (compact) {
        Column(modifier) {
            val half = GlanceModifier.fillMaxWidth().defaultWeight()
            TargetButton(half, true)
            TargetButton(half, false)
        }
    } else {
        Row(modifier) {
            val half = GlanceModifier.fillMaxHeight().defaultWeight()
            TargetButton(half, true)
            TargetButton(half, false)
        }
    }
}

@Composable
private fun TargetButton(modifier: GlanceModifier, enabled: Boolean) {
    val context = LocalContext.current
    Box(
        modifier = modifier.background(if (enabled) Green else Neutral).clickable(setAction(enabled))
            .semantics {
                contentDescription = context.getString(if (enabled) R.string.widget_enable else R.string.widget_disable)
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = context.getString(if (enabled) R.string.widget_turn_on else R.string.widget_turn_off),
            style = TextStyle(color = if (enabled) OnGreen else Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}

@Composable
private fun SettingLine(modifier: GlanceModifier, label: Int, enabled: Boolean?) {
    val context = LocalContext.current
    val status = when (enabled) {
        true -> R.string.widget_on
        false -> R.string.widget_off
        null -> R.string.widget_unknown
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = context.getString(label),
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(color = Ink, fontSize = 11.sp),
            maxLines = 1,
        )
        Text(
            text = context.getString(status),
            style = TextStyle(color = if (enabled == true) Green else Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}
