package io.github.huig7.shi.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.huig7.shi.domain.model.CategoryTree
import io.github.huig7.shi.ui.common.DateRangePickerSheet
import io.github.huig7.shi.ui.home.CategoryDot
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate

/**
 * 备注搜索页：整屏列表（不用 Scaffold），顶部是返回箭头 + 自动聚焦的搜索框，
 * 下面是分类筛选与结果列表；命中记录按「备注 / 分类路径 / 日期 + 时间段」展示，点击回调事件 id。
 * 支持只按分类筛选（不输关键词），所选分类包含其整棵子树。
 */
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenEvent: (Long) -> Unit,
    viewModel: SearchViewModel,
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val page by viewModel.page.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val results = page.events
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(filter.copy(limit = 0)) { listState.scrollToItem(0) }
    var datePicker by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now()
    val hasRange = filter.from != Long.MIN_VALUE
    val first = if (hasRange) DateTimeFormat.toLocalDateTime(filter.from).toLocalDate() else today.minusDays(6)
    val last = if (hasRange) DateTimeFormat.toLocalDateTime(filter.until - 1).toLocalDate() else today
    val tree by viewModel.categoryTree.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var showCategoryFilter by rememberSaveable { mutableStateOf(false) }

    // 分类在别处被删除后，筛选条件自动回到「全部分类」，避免停留在永远为空的结果。
    LaunchedEffect(tree, selectedCategoryId) {
        val selected = selectedCategoryId
        if (selected != null && tree.find(selected) == null) {
            viewModel.onCategorySelected(null)
        }
    }

    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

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
            focusRequester = focusRequester,
        )
        SearchFilterBar(
            selectedPath = selectedCategoryId?.let { tree.pathOf(it).ifBlank { null } },
            onOpen = {
                // 收起键盘，把弹窗空间留给分类树。
                focusManager.clearFocus()
                showCategoryFilter = true
            },
            onClear = { viewModel.onCategorySelected(null) },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
            TextButton(onClick = viewModel::sort) { Text(if (filter.longest) "时长 ↓" else "日期 ↓") }
            TextButton(onClick = { viewModel.dates(today.minusDays(6), today) }) { Text("近7天") }
            TextButton(onClick = { viewModel.dates(today.withDayOfMonth(1), today) }) { Text("本月") }
            TextButton(onClick = { focusManager.clearFocus(); datePicker = true }) {
                Text("自定义")
            }
        }
        if (hasRange) Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("$first 至 $last", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = { viewModel.dates(null, null) }) { Text("清除日期") }
        }
        if (datePicker) DateRangePickerSheet(first, last, { datePicker = false }) { a, b ->
            datePicker = false
            viewModel.dates(a, b)
        }
        if (page.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        when {
            filter.empty -> SearchHint()
            page.loading && results.isEmpty() -> Unit
            results.isEmpty() -> NoSearchResult(
                query = query,
                hasCategoryFilter = selectedCategoryId != null,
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
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = selectedPath != null,
            onClick = onOpen,
            modifier = Modifier.weight(1f, fill = false),
            label = {
                Text(
                    text = selectedPath ?: "全部分类",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
        )
        if (selectedPath != null) {
            TextButton(
                onClick = onClear,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            ) {
                Text(
                    text = "清除",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false,
                )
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
    focusRequester: FocusRequester,
) {
    val focusManager = LocalFocusManager.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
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
                .weight(1f)
                .focusRequester(focusRequester),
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
    }
}
