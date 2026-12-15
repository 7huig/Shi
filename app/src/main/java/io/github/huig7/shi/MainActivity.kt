package io.github.huig7.shi

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.huig7.shi.data.repository.TimeLogRepository
import io.github.huig7.shi.ui.annual.AnnualReportScreen
import io.github.huig7.shi.ui.annual.AnnualReportViewModel
import io.github.huig7.shi.ui.category.CategoryManageScreen
import io.github.huig7.shi.ui.category.CategoryManageViewModel
import io.github.huig7.shi.ui.data.DataBackupScreen
import io.github.huig7.shi.ui.data.DataTransferViewModel
import io.github.huig7.shi.ui.home.HomeUiEvent
import io.github.huig7.shi.ui.home.HomeViewModel
import io.github.huig7.shi.ui.home.TimelineFabOverlay
import io.github.huig7.shi.ui.home.TimelinePage
import io.github.huig7.shi.ui.plan.CategoryPlanEditorDialog
import io.github.huig7.shi.ui.plan.CategoryPlanViewModel
import io.github.huig7.shi.ui.record.PendingChip
import io.github.huig7.shi.ui.record.RecordSheet
import io.github.huig7.shi.ui.record.RecordViewModel
import io.github.huig7.shi.ui.search.SearchScreen
import io.github.huig7.shi.ui.search.SearchViewModel
import io.github.huig7.shi.ui.stats.StatisticsScreen
import io.github.huig7.shi.ui.stats.StatisticsViewModel
import io.github.huig7.shi.ui.theme.TimeLogTheme
import io.github.huig7.shi.util.DateTimeFormat
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as TimeLogApplication).repository
        setContent {
            TimeLogTheme {
                TimeLogApp(repository)
            }
        }
    }
}

private const val OVERLAY_SEARCH = "search"
private const val OVERLAY_CATEGORIES = "categories"
private const val OVERLAY_ANNUAL = "annual"
private const val OVERLAY_DATA = "data"

private const val PREFS_UI = "shi_ui"
private const val KEY_ONBOARDED = "onboarded_v1"

/**
 * 应用外壳：紧凑顶栏 + 左右滑动的主界面/统计页。
 * 时间轴页的「+」点击新建；搜索、分类、数据备份是整屏浮层。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimeLogApp(repository: TimeLogRepository) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE) }
    val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(repository))
    val recordViewModel: RecordViewModel = viewModel(factory = RecordViewModel.factory(repository, prefs))
    val pending by recordViewModel.pendingEstimate.collectAsStateWithLifecycle()
    val categoryViewModel: CategoryManageViewModel = viewModel(
        factory = CategoryManageViewModel.factory(repository),
    )
    val searchViewModel: SearchViewModel = viewModel(factory = SearchViewModel.factory(repository))
    val planViewModel: CategoryPlanViewModel = viewModel(
        factory = CategoryPlanViewModel.factory(repository),
    )
    val statisticsViewModel: StatisticsViewModel = viewModel(
        factory = StatisticsViewModel.factory(repository),
    )
    val transferViewModel: DataTransferViewModel = viewModel(
        factory = DataTransferViewModel.factory(repository, recordViewModel::ledgerReplaced),
    )

    val editorTarget by homeViewModel.editor.collectAsStateWithLifecycle()
    val recordState by recordViewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var overlay by rememberSaveable { mutableStateOf<String?>(null) }
    var showOnboarding by rememberSaveable {
        mutableStateOf(!prefs.getBoolean(KEY_ONBOARDED, false))
    }
    var arrivalOptions by rememberSaveable { mutableStateOf(false) }
    val currentPage = pagerState.currentPage
    val closeEditor = {
        homeViewModel.closeRecord()
        recordViewModel.reset()
    }

    LaunchedEffect(Unit) {
        recordViewModel.resumedTarget?.let { homeViewModel.resume(it) }
    }

    LaunchedEffect(Unit) {
        recordViewModel.saves.collect { (change, estimate) ->
            if (snackbarHostState.showSnackbar("已保存", "撤销", duration = SnackbarDuration.Long)
                == SnackbarResult.ActionPerformed) {
                val success = runCatching { repository.undo(change) }.getOrDefault(false)
                if (success) estimate?.let(recordViewModel::restoreEstimate)
                snackbarHostState.showSnackbar(if (success) "已撤销本次保存" else "记录已变化，无法撤销")
            }
        }
    }

    LaunchedEffect(editorTarget) {
        editorTarget?.let(recordViewModel::start)
    }

    LaunchedEffect(recordState.saved) {
        if (recordState.saved) {
            closeEditor()
        }
    }

    // 从统计页返回时先回时间轴，而不是直接退出应用。
    BackHandler(
        enabled = overlay == null && currentPage != PAGE_TIMELINE,
    ) {
        scope.launch { pagerState.animateScrollToPage(PAGE_TIMELINE) }
    }

    // 删除 / 撤销 / 失败提示统一走 Snackbar。
    LaunchedEffect(Unit) {
        homeViewModel.uiEvents.collect { event ->
            when (event) {
                is HomeUiEvent.Adjusted -> launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar("已调整时间", "撤销", duration = SnackbarDuration.Long)
                    if (result == SnackbarResult.ActionPerformed) {
                        val ok = runCatching { repository.undo(event.change) }.getOrDefault(false)
                        snackbarHostState.showSnackbar(if (ok) "已撤销调整" else "记录已变化，无法撤销")
                    }
                }

                is HomeUiEvent.Deleted -> {
                    val label = "已删除 " + event.event.categoryPath + " · " +
                        DateTimeFormat.durationText(
                            event.event.event.startAt,
                            event.event.event.endAt,
                        )
                    val result = snackbarHostState.showSnackbar(
                        message = label,
                        actionLabel = "撤销",
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        homeViewModel.undoDelete(event.event)
                    }
                }

                is HomeUiEvent.Restored -> {
                    snackbarHostState.showSnackbar("已恢复这条记录")
                }

                is HomeUiEvent.Message -> {
                    snackbarHostState.showSnackbar(event.text)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppHeader(
                page = currentPage,
                onSelectPage = { target ->
                    scope.launch { pagerState.animateScrollToPage(target) }
                },
                onSearch = { overlay = OVERLAY_SEARCH },
                onOpenCategories = { overlay = OVERLAY_CATEGORIES },
                onArrival = { arrivalOptions = true },
                onOpenAnnual = { overlay = OVERLAY_ANNUAL },
                onOpenBackup = { overlay = OVERLAY_DATA },
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
            ) { page ->
                when (page) {
                    PAGE_TIMELINE -> TimelinePage(
                        state = homeViewModel.uiState.collectAsStateWithLifecycle().value,
                        visible = currentPage == PAGE_TIMELINE && overlay == null && editorTarget == null && !showOnboarding,
                        onOlder = homeViewModel::older,
                        onGoTo = homeViewModel::goTo,
                        onArrived = homeViewModel::arrived,
                        onEventClick = homeViewModel::openEditRecord,
                        onEventLongClick = homeViewModel::requestDelete,
                        onMoveBoundary = homeViewModel::moveBoundary,
                        onFillGap = homeViewModel::openFillGap,
                        onNewRecord = homeViewModel::openNewRecord,
                        onPlanRecord = homeViewModel::openPlanRecord,
                        snackbarHostState = snackbarHostState,
                    )

                    else -> StatisticsScreen(
                        state = statisticsViewModel.uiState.collectAsStateWithLifecycle().value,
                        onModeSelected = statisticsViewModel::selectMode,
                        onPrevious = statisticsViewModel::goPrevious,
                        onNext = statisticsViewModel::goNext,
                        onCustomRangeSelected = statisticsViewModel::setCustomRange,
                        onCategoryDrilled = statisticsViewModel::drillInto,
                        onDrillUp = statisticsViewModel::drillUp,
                        onCrumbSelected = statisticsViewModel::focusAt,
                        onToday = statisticsViewModel::goToday,
                    )
                }
            }
        }

        // 浮动「+」入口：叠在内容之上，不占用列表高度；只在時記页显示。
        if (currentPage == PAGE_TIMELINE) {
            pending?.let { estimate ->
                PendingChip(estimate, recordState.tree.find(estimate.categoryId)?.category?.name,
                    homeViewModel::openNewRecord, { recordViewModel.cancelEstimate(estimate) })
            }
            TimelineFabOverlay(
                onNewRecord = homeViewModel::openNewRecord,
            )
        }

        if (overlay == OVERLAY_SEARCH) {
            Surface(modifier = Modifier.fillMaxSize()) {
                SearchScreen(
                    onBack = { overlay = null },
                    onOpenEvent = { eventId ->
                        homeViewModel.openEditRecord(eventId)
                    },
                    viewModel = searchViewModel,
                )
            }
        }

        if (overlay == OVERLAY_CATEGORIES) {
            val categoryState by categoryViewModel.uiState.collectAsStateWithLifecycle()
            val planState by planViewModel.uiState.collectAsStateWithLifecycle()
            val plansByCategory = remember(planState.rows) {
                planState.rows.mapNotNull { row -> row.plan?.let { row.categoryId to it } }.toMap()
            }
            BackHandler { overlay = null }
            CategoryManageScreen(
                state = categoryState,
                plans = plansByCategory,
                onBack = { overlay = null },
                onOpenPlan = { node -> planViewModel.startEdit(node.category.id) },
                onAddRoot = { categoryViewModel.startCreate(null) },
                onAddChild = categoryViewModel::startCreate,
                onEdit = categoryViewModel::startEdit,
                onDelete = categoryViewModel::requestDelete,
                onArchive = categoryViewModel::archive,
                onEditorNameChange = categoryViewModel::onEditorNameChange,
                onEditorColorChange = categoryViewModel::onEditorColorChange,
                onEditorParentChange = categoryViewModel::onEditorParentChange,
                onEditorDismiss = categoryViewModel::dismissEditor,
                onEditorSave = categoryViewModel::saveEditor,
                onDeleteDismiss = categoryViewModel::dismissDelete,
                onDeleteConfirm = categoryViewModel::confirmDelete,
                onDeleteMoveEvents = categoryViewModel::confirmDeleteMovingEvents,
                onMove = categoryViewModel::moveCategory,
                onToggleExpanded = categoryViewModel::toggleExpanded,
                onExpandAll = { categoryViewModel.expandAll() },
                onCollapseAll = { categoryViewModel.collapseAll() },
                onMessageShown = categoryViewModel::consumeMessage,
            )
            planState.editor?.let { editor ->
                CategoryPlanEditorDialog(
                    editor = editor,
                    viewModel = planViewModel,
                    onDismiss = planViewModel::dismissEditor,
                    onSave = planViewModel::save,
                )
            }
        }

        if (overlay == OVERLAY_ANNUAL) {
            val annual: AnnualReportViewModel = viewModel(factory = AnnualReportViewModel.factory(repository))
            BackHandler { overlay = null }
            Surface(modifier = Modifier.fillMaxSize()) {
                AnnualReportScreen(
                    state = annual.uiState.collectAsStateWithLifecycle().value,
                    onClose = { overlay = null },
                    onOlderYear = annual::goOlderYear,
                    onNewerYear = annual::goNewerYear,
                    onWish = annual::wish,
                    onPlan = planViewModel::startEdit,
                    onDismissError = annual::dismissError,
                )
            }
        }

        if (overlay == OVERLAY_ANNUAL) {
            val planState by planViewModel.uiState.collectAsStateWithLifecycle()
            planState.editor?.let {
                CategoryPlanEditorDialog(it, planViewModel, planViewModel::dismissEditor, planViewModel::save)
            }
        }

        if (overlay == OVERLAY_DATA) {
            DataBackupScreen(
                viewModel = transferViewModel,
                onBack = { overlay = null },
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp)
                .padding(bottom = 92.dp)
                .navigationBarsPadding(),
        )

    }

    if (editorTarget != null) {
        RecordSheet(
            state = recordState,
            onDismiss = closeEditor,
            onNoteChange = recordViewModel::onNoteChange,
            onCategorySelected = recordViewModel::onCategorySelected,
            onStartDateSelected = recordViewModel::onStartDateSelected,
            onStartTimeSelected = recordViewModel::onStartTimeSelected,
            onEndDateSelected = recordViewModel::onEndDateSelected,
            onEndTimeSelected = recordViewModel::onEndTimeSelected,
            canEstimate = pending == null,
            onSeparateRecord = recordViewModel::separateRecord,
            onBeginEstimate = { minutes ->
                recordViewModel.beginEstimate(minutes)
                closeEditor()
            },
            onSave = recordViewModel::save,
            onNow = recordViewModel::endNow,
            onDelete = {
                recordState.eventId?.let { eventId ->
                    homeViewModel.deleteEvent(eventId)
                    closeEditor()
                }
            },
            onConfirmOverwrite = recordViewModel::confirmOverwrite,
            onCancelOverwrite = recordViewModel::dismissOverwrite,
        )
    }

    if (!showOnboarding) {
        DailyArrival(prefs, arrivalOptions, { arrivalOptions = false },
            currentPage == PAGE_TIMELINE && overlay == null && editorTarget == null && recordViewModel.resumedTarget == null)
    }
    if (showOnboarding) {
        OnboardingDialog(
            onDone = {
                prefs.edit { putBoolean(KEY_ONBOARDED, true) }
                showOnboarding = false
            },
        )
    }
}
