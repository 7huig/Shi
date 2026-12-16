package io.github.huig7.shi.ui.category

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import io.github.huig7.shi.domain.plan.CategoryPlan
import io.github.huig7.shi.ui.common.Symbol
import androidx.compose.ui.draw.clip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.huig7.shi.domain.model.CategoryNode

/** 行在窗口中的位置：中心 y 与高度，用于拖拽浮层跟手。 */
internal data class RowBounds(val centerY: Float, val height: Float)

@Composable
internal fun CategoryRow(
    node: CategoryNode,
    depth: Int,
    expanded: Boolean,
    dragging: Boolean,
    plan: CategoryPlan?,
    icon: String,
    onOpenPlan: () -> Unit,
    modifier: Modifier = Modifier,
    onAddChild: (CategoryNode) -> Unit,
    onEdit: (CategoryNode) -> Unit,
    onDelete: (CategoryNode) -> Unit,
    onArchive: (CategoryNode) -> Unit,
    onToggleExpanded: (Long) -> Unit,
    onBoundsChanged: (centerY: Float, height: Float) -> Unit,
    onDragStart: (Float) -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    var rowTopWindow by remember { mutableFloatStateOf(0f) }
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)
    val hasChildren = node.children.isNotEmpty()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .onGloballyPositioned { coordinates ->
                val bounds = coordinates.boundsInWindow()
                rowTopWindow = bounds.top
                onBoundsChanged(bounds.center.y, bounds.height)
            }
            // 拖动时原行变成占位：保留一点底色，内容隐藏（浮层代替它跟手）。
            .background(
                if (dragging) MaterialTheme.colorScheme.primary.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (dragging) 0f else 1f)
                .clickable(onClickLabel = "设置分类计划", onClick = onOpenPlan)
                .pointerInput(node.category.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset -> currentOnDragStart(rowTopWindow + offset.y) },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            currentOnDrag(dragAmount.y)
                        },
                        onDragEnd = { currentOnDragEnd() },
                        onDragCancel = { currentOnDragCancel() },
                    )
                }
                .padding(start = (12 + depth * 14).dp, end = 2.dp)
                .heightIn(min = 58.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategorySymbol(icon, node.category.colorHex)
            Text(
                text = (if (node.category.archived) "已归档 · " else "") + node.category.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (hasChildren) ExpandArrow(expanded, node.category.name) { onToggleExpanded(node.category.id) }
            Text(
                text = planSummary(plan),
                modifier = Modifier.padding(start = 4.dp).widthIn(max = 96.dp),
                style = MaterialTheme.typography.bodySmall,
                color = if (plan?.hasAnySetting == true) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Box {
                var menu by remember { mutableStateOf(false) }
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = node.category.name + "的更多操作")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("编辑分类与图标") },
                        onClick = { menu = false; onEdit(node) })
                    if (depth < 2) DropdownMenuItem(text = { Text("添加子分类") },
                        onClick = { menu = false; onAddChild(node) })
                    DropdownMenuItem(text = { Text(if (node.category.archived) "取消归档" else "归档分类及子树") },
                        onClick = { menu = false; onArchive(node) })
                    DropdownMenuItem(text = { Text("删除分类", color = MaterialTheme.colorScheme.error) },
                        onClick = { menu = false; onDelete(node) })
                }
            }
        }
    }
}

private fun planSummary(plan: CategoryPlan?): String = when {
    plan == null || !plan.hasAnySetting -> "设置"
    plan.hasDailyGoal -> (if (plan.dailyLimit) "至多 " else "至少 ") + "${plan.dailyGoalMinutes} 分钟"
    plan.hasInterval -> "间隔提醒"
    plan.hasFixedTime -> "定时提醒"
    plan.showElapsed -> "显示间隔"
    else -> "热力图"
}

@Composable
private fun CategorySymbol(key: String, color: Long) {
    if (key != "none") {
        Symbol(key, color = Color(color))
        Spacer(Modifier.width(10.dp))
    }
}

/** 展开/收起箭头：展开指向下，收起旋转 -90 度指向右。 */
@Composable
private fun ExpandArrow(expanded: Boolean, name: String, onClick: () -> Unit) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 0f else -90f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "categoryArrowRotation",
    )
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (expanded) "收起" + name else "展开" + name,
            modifier = Modifier
                .size(22.dp)
                .rotate(rotation),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 拖拽时跟随手指的浮层：内容就是这一行（图标 + 名称）。
 * 用 Surface 做出「拿起来」的阴影层次；不接收点击，也不拦截列表手势。
 */
@Composable
internal fun DragOverlayRow(
    node: CategoryNode,
    depth: Int,
    heightPx: Float,
    icon: String,
    modifier: Modifier = Modifier,
) {
    val heightDp = with(LocalDensity.current) { heightPx.toDp() }
    Surface(
        modifier = modifier.padding(horizontal = 14.dp)
            .fillMaxWidth()
            .height(heightDp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 8.dp,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = (12 + depth * 14).dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategorySymbol(icon, node.category.colorHex)
            Text(
                text = (if (node.category.archived) "已归档 · " else "") + node.category.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
