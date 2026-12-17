package io.github.huig7.shi.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.huig7.shi.data.repository.SearchPage
import io.github.huig7.shi.domain.StatsWindows
import io.github.huig7.shi.ui.stats.ModeSelector
import io.github.huig7.shi.ui.stats.RangeNav
import io.github.huig7.shi.ui.stats.statsLabel
import io.github.huig7.shi.domain.model.CategoryTree
import io.github.huig7.shi.ui.common.DateRangePickerSheet
import io.github.huig7.shi.ui.home.CategoryDot
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate

/** 无条件时按日期倒序列出所有记录，分类条件包含子树。 */
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenEvent: (Long) -> Unit,
    viewModel: SearchViewModel,
) {
    val controls by viewModel.state.collectAsStateWithLifecycle()
    val filter = controls.filter
    val query = filter.query
    val window = controls.window
    val page by viewModel.page.collectAsStateWithLifecycle(initialValue = SearchPage(loading = true))
    val results = page.events
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(filter.copy(limit = 0)) { listState.scrollToItem(0) }
    var datePicker by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now()
    val zone = DateTimeFormat.zone()
    val first = window?.let { StatsWindows.dateOf(it.startAt, zone) } ?: today.minusDays(6)
    val last = window?.let { StatsWindows.dateOf(it.endAt - 1, zone) } ?: today
    // 首次订阅还没拿到分类树时，不要把统计页传来的分类当成已删除。
    val loadedTree by viewModel.categoryTree.collectAsStateWithLifecycle(initialValue = null)
    val tree = loadedTree ?: CategoryTree()
    val selectedCategoryId = filter.category
    val focusManager = LocalFocusManager.current
    var showCategoryFilter by rememberSaveable { mutableStateOf(false) }

    // 分类在别处被删除后，筛选条件自动回到「全部分类」，避免停留在永远为空的结果。
    LaunchedEffect(loadedTree, selectedCategoryId) {
        val selected = selectedCategoryId
        if (loadedTree != null && selected != null && tree.find(selected) == null) {
            viewModel.onCategorySelected(null)
        }
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        SearchBar(
            query = query,
            onQueryChange = viewModel::onQueryChange,
            onBack = onBack,
            onToday = window?.let { { viewModel.selectMode(it.mode) } },
        )
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                SearchFilterBar(
                    selectedPath = selectedCategoryId?.let { tree.pathOf(it).ifBlank { null } },
                    onOpen = {
                        focusManager.clearFocus()
                        showCategoryFilter = true
                    },
                    onClear = { viewModel.onCategorySelected(null) },
                )
            }
            TextButton(onClick = viewModel::sort) { Text(if (filter.longest) "时长 ↓" else "日期 ↓") }
            TextButton(onClick = { viewModel.selectMode(null) }, enabled = window != null) {
                Text("全部时间")
            }
        }
        val openCalendar = { focusManager.clearFocus(); datePicker = true }
        ModeSelector(window?.mode, { focusManager.clearFocus(); viewModel.selectMode(it) }, openCalendar)
        if (window != null) {
            val now = System.currentTimeMillis()
            RangeNav(
                label = statsLabel(window, now, zone),
                mode = window.mode,
                canGoNext = StatsWindows.shift(window, 1, zone).startAt <= now,
                onPrevious = { viewModel.shift(-1) },
                onNext = { viewModel.shift(1) },
                onEditCustomRange = openCalendar,
            )
        }
        if (datePicker) DateRangePickerSheet(first, last, { datePicker = false }) { a, b ->
            datePicker = false
            viewModel.dates(a, b)
        }
        when {
            page.loading && results.isEmpty() -> Unit
            results.isEmpty() -> NoSearchResult(
                query = query,
                hasCategoryFilter = selectedCategoryId != null,
                hasTimeFilter = window != null,
            )
            else -> SearchResultList(
                results = results,
                totals = page.totals,
                more = viewModel::more,
                listState = listState,
                query = query,
                onOpenEvent = onOpenEvent,
            )
        }
    }

    if (showCategoryFilter) {
        CategoryFilterDialog(
            tree = tree,
            selectedCategoryId = selectedCategoryId,
            onSelect = { categoryId ->
                showCategoryFilter = false
                viewModel.onCategorySelected(categoryId)
            },
            onDismiss = { showCategoryFilter = false },
        )
    }
}

/** 搜索框下方的分类筛选：未选时显示「全部分类」，选中后显示完整路径并可一键清除。 */
@Composable
private fun SearchFilterBar(
    selectedPath: String?,
    onOpen: () -> Unit,
    onClear: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = selectedPath != null,
            onClick = onOpen,
            modifier = Modifier.weight(1f, fill = false),
            label = {
                Text(
                    text = selectedPath ?: if (LocalDensity.current.fontScale > 1.2f) "分类" else "全部分类",
                    modifier = Modifier.semantics { contentDescription = selectedPath ?: "全部分类" },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
        )
        if (selectedPath != null) {
            IconButton(onClick = onClear) {
                Icon(Icons.Rounded.Close, "清除分类筛选", modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** 分类筛选弹窗：单列缩进列出整棵树，选任意层级都包含其子树。 */
@Composable
private fun CategoryFilterDialog(
    tree: CategoryTree,
    selectedCategoryId: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    val rows = remember(tree) { tree.flatten() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("按分类筛选") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                item(key = "all") {
                    CategoryFilterRow(
                        title = "全部分类",
                        depth = 0,
                        colorHex = null,
                        selected = selectedCategoryId == null,
                        onClick = { onSelect(null) },
                    )
                }
                items(items = rows, key = { it.first.category.id }) { (node, depth) ->
                    CategoryFilterRow(
                        title = node.category.name,
                        depth = depth,
                        colorHex = node.category.colorHex,
                        selected = selectedCategoryId == node.category.id,
                        onClick = { onSelect(node.category.id) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

/** 筛选弹窗里的单行：缩进表示层级，右侧勾选当前筛选。 */
@Composable
private fun CategoryFilterRow(
    title: String,
    depth: Int,
    colorHex: Long?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = (depth * 16).dp, top = 11.dp, bottom = 11.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (colorHex != null) {
            CategoryDot(colorHex = colorHex, size = 8.dp)
        } else {
            Box(modifier = Modifier.size(8.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "当前筛选",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onToday: (() -> Unit)?,
) {
    val focusManager = LocalFocusManager.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = if (onToday == null) 16.dp else 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "返回",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f),
            placeholder = {
                Text(
                    text = "搜索备注",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "清空",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            shape = RoundedCornerShape(14.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary,
                focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        if (onToday != null) TextButton(onClick = onToday) { Text("今天") }
    }
}
