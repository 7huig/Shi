package io.github.huig7.shi.ui.common

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.huig7.shi.R

private val symbols = FontFamily(Font(R.font.shi_symbols))
private val glyphs = mapOf(
    "moon" to "\uf159",
    "book" to "\uea19",
    "cup" to "\uefef",
    "bowl" to "\uea64",
    "walk" to "\ue536",
    "brief" to "\ue943",
    "screen" to "\ue320",
    "flower" to "\ueb4c",
    "train" to "\ueffa",
    "home" to "\ue9b2",
    "note" to "\ue405",
    "bag" to "\uf1cc",
    "pen" to "\ue746",
    "sun" to "\ue430",
    "chat" to "\ue8af",
    "game" to "\uea28",
    "camera" to "\ue412",
    "leaf" to "\uea35",
    "heart" to "\ue87e",
    "drops" to "\ue798",
    "film" to "\ue404",
    "map" to "\uf1db",
    "clock" to "\uefd6",
    "list" to "\ue6b1",
    "log" to "\ue8e9",
    "stats" to "\ue26b",
    "calendar" to "\uebcc",
    "more" to "\ue5d4",
    "next" to "\ue5cc",
    "back" to "\ue5c4",
    "add" to "\ue145",
    "down" to "\ue313",
    "close" to "\ue5cd",
    "check" to "\ue668",
    "play" to "\ue037",
    "plan" to "\ueb7b",
    "volume" to "\ue050",
    "mute" to "\ue04f",
    "search" to "\uef7a",
    "tree" to "\ue72c",
    "sliders" to "\ue429",
    "rewind" to "\ue8b3",
    "arrow" to "\ue5c8",
    "dial" to "\uf157",
    "time" to "\ue425",
    "reset" to "\uf053",
    "edit" to "\uf097",
    "archive" to "\ue666",
    "bell" to "\ue7f5",
    "trash" to "\ue92e",
    "up" to "\ue316",
    "left" to "\ue5cb",
    "today" to "\ue8df",
    "drag" to "\ue25d",
    "menu" to "\ue5d2",
    "done" to "\uf0be",
    "pie" to "\ue917",
    "settings" to "\ue8b8",
    "repeat" to "\ue042",
    "forward" to "\uf8ce",
    "palette" to "\ue40a",
    "info" to "\ue88e",
    "expand" to "\uf1ce",
)
private val labels = listOf("月亮", "阅读", "茶饮", "餐食", "运动", "工作", "电脑", "花朵", "交通", "居家", "音乐", "购物", "书写", "太阳", "交流", "游戏", "摄影", "叶子", "爱心", "水滴", "影视", "地点", "时间", "清单")

@Composable
internal fun Symbol(key: String, size: Dp = 22.dp, color: Color = LocalContentColor.current) {
    if (key == "none") return
    val sp = with(LocalDensity.current) { size.toSp() }
    Box(Modifier.size(size).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        Text(glyphs[key] ?: glyphs.getValue("clock"), fontFamily = symbols, color = color,
            fontSize = sp, lineHeight = sp, maxLines = 1, softWrap = false,
            modifier = Modifier.wrapContentSize(unbounded = true))
    }
}

@Composable
internal fun IconField(key: String, inherited: String, root: Boolean, change: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val keys = glyphs.keys.take(labels.size)
    val reset = if (root) "自动" else "继承上级"
    val title = labels.getOrNull(keys.indexOf(key)) ?: if (key == "none") "隐藏" else reset
    TextButton(onClick = { open = !open }, modifier = Modifier.fillMaxWidth()) {
        Text("分类图标", Modifier.weight(1f))
        Symbol(key.ifEmpty { inherited })
        Text(title, Modifier.padding(horizontal = 8.dp))
        Symbol(if (open) "up" else "down")
    }
    if (open) {
        keys.chunked(4).forEachIndexed { row, items ->
            Row {
                items.forEachIndexed { i, icon ->
                    Surface(onClick = { change(icon) }, shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp).semantics {
                            contentDescription = labels[row * 4 + i]
                            selected = icon == key
                        },
                        color = if (icon == key) MaterialTheme.colorScheme.primaryContainer else Color.Transparent) {
                        Box(contentAlignment = Alignment.Center) { Symbol(icon) }
                    }
                }
            }
        }
        Row {
            TextButton({ change("") }) { Text(reset) }
            TextButton({ change("none") }) { Text("隐藏图标") }
        }
    }
}
