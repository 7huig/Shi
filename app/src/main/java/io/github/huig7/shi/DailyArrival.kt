package io.github.huig7.shi

import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate

private const val LAST_DAY = "arrival.last"
private const val ENABLED = "arrival.enabled"
private const val SOUND = "arrival.sound"

@Composable
internal fun DailyArrival(prefs: SharedPreferences, button: androidx.compose.ui.geometry.Rect, options: Boolean, dismiss: () -> Unit, available: Boolean) {
    var enabled by remember { mutableStateOf(prefs.getBoolean(ENABLED, true)) }
    var sound by remember { mutableStateOf(prefs.getBoolean(SOUND, false)) }
    var playing by remember { mutableStateOf<LocalDate?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val today = LocalDate.now(DateTimeFormat.zone())
        if (prefs.getString(LAST_DAY, null) != today.toString()) {
            prefs.edit { putString(LAST_DAY, today.toString()) }
            if (enabled && available && !options) playing = today
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { playing = null }
    if (options) AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("每日到账") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("每天首次打开时播放", Modifier.weight(1f))
                    Switch(enabled, { enabled = it; prefs.edit { putBoolean(ENABLED, it) } })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("到账音效", Modifier.weight(1f))
                    Switch(sound, { sound = it; prefs.edit { putBoolean(SOUND, it) } })
                }
                Text("每天都有新的 24 小时。动画可以轻触跳过，不会增加记录。")
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("完成") } },
        dismissButton = { TextButton(onClick = {
            dismiss()
            playing = LocalDate.now(DateTimeFormat.zone())
        }) { Text("重播") } },
    )
    val day = playing ?: return
    val context = LocalContext.current
    val elapsed = remember(day) { Animatable(0f) }
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val resources = LocalResources.current
    val jade = remember(resources) { BitmapFactory.decodeResource(resources, R.drawable.shi_jade) }
    val scene = remember(day, dark) { ArrivalScene(DateTimeFormat.dateWithWeekday(day), dark, jade) }
    if (sound) DisposableEffect(day) {
        val player = runCatching {
            val audio = context.getSystemService(AudioManager::class.java)
            if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL)
                MediaPlayer.create(context, R.raw.arrival) else null
        }.getOrNull()
        runCatching { player?.start() }
        onDispose { player?.release() }
    }
    LaunchedEffect(day) {
        val duration = ArrivalScene.DURATION_MS
        elapsed.animateTo(duration / 1000f, tween(duration, easing = LinearEasing))
        playing = null
    }
    BackHandler { playing = null }
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = "今天的 24 小时已到账" }
        .clickable(onClickLabel = "跳过动画", indication = null, interactionSource = null) { playing = null }) {
        scene.draw(drawContext.canvas.nativeCanvas, size.width, size.height, elapsed.value, button)
    }
}
