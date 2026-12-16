package io.github.huig7.shi

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.semantics.*
import io.github.huig7.shi.ui.common.Symbol
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

internal const val PAGE_TIMELINE = 0
internal const val PAGE_STATS = 1

internal const val PAGE_PLAN = 2
@Composable
internal fun AppHeader(
    page: Int,
    date: LocalDate,
    today: LocalDate,
    pickDate: () -> Unit,
    onToday: () -> Unit,
    onSearch: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAnnual: () -> Unit,
    onArrival: () -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 22.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (page) {
            PAGE_TIMELINE -> {
                ShiMark()
                Row(Modifier.weight(1f).heightIn(min = 48.dp).clickable(onClickLabel = "选择日期", onClick = pickDate)
                    .padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(DateTimeFormat.sectionSubtitle(date, today), style = MaterialTheme.typography.titleLarge, maxLines = 1)
                    Spacer(Modifier.width(8.dp))
                    val year = if (date.year != today.year) "${date.year}年" else ""
                    Text(year + DateTimeFormat.monthDay(date), style = MaterialTheme.typography.bodySmall,
                        color = muted, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                    Symbol("down", 20.dp)
                }
            }
            PAGE_STATS -> {
                Text("用时统计", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onToday) { Text("今天") }
            }
            else -> Text("分类计划", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        }
        IconButton(onClick = onSearch) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "搜索记录",
                tint = muted,
            )
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "更多",
                    tint = muted,
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("年度报告") },
                    onClick = {
                        menuExpanded = false
                        onOpenAnnual()
                    },
                )
                DropdownMenuItem(
                    text = { Text("每日到账") },
                    onClick = {
                        menuExpanded = false
                        onArrival()
                    },
                )
                DropdownMenuItem(
                    text = { Text("数据备份") },
                    onClick = {
                        menuExpanded = false
                        onOpenBackup()
                    },
                )
            }
        }
    }
}

@Composable
internal fun BottomTabs(page: Int, select: (Int) -> Unit, create: () -> Unit, onButtonBounds: (Rect) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            listOf("记录" to "log", "统计" to "stats", "计划" to "plan").forEachIndexed { i, (title, key) ->
                val active = i == page
                val fill by androidx.compose.animation.animateColorAsState(
                    if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, label = "切换页面")
                Column(Modifier.weight(1f).selectable(active, role = Role.Tab) { select(i) },
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.width(58.dp).height(32.dp).background(fill, RoundedCornerShape(24.dp)),
                        contentAlignment = Alignment.Center) {
                        Symbol(key, 24.dp, if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(title, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 3.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            FilledIconButton(onClick = create, shape = CircleShape,
                modifier = Modifier.size(56.dp).onGloballyPositioned { onButtonBounds(it.boundsInRoot()) }.semantics { contentDescription = "记录这段时间" }) {
                Symbol("add", 30.dp)
            }
        }
    }
}
