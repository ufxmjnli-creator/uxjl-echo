package top.uxjl.echo.ui

import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import android.net.Uri
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import android.provider.MediaStore
import android.content.ContentValues
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.abs
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.zIndex
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.sign
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.shrinkVertically
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.HapticFeedbackConstants
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.uxjl.echo.data.MutedAppEntity
import top.uxjl.echo.data.NotificationEntity
import top.uxjl.echo.service.EchoListenerService
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import top.uxjl.echo.ui.theme.EchoBrandFontFamily
import top.uxjl.echo.ui.theme.EchoUiZhFontFamily
import top.uxjl.echo.ui.theme.LocalUxjlTokens
import top.uxjl.echo.ui.theme.arcAmbientCanvas
import top.uxjl.echo.ui.theme.LocalLiquidGlassBackdrop
import top.uxjl.echo.ui.theme.LocalSpatialGlassTuning
import top.uxjl.echo.ui.theme.SpatialGlassTuning
import top.uxjl.echo.ui.theme.EchoGlassModalHost
import top.uxjl.echo.ui.theme.EchoHaptics
import top.uxjl.echo.ui.theme.EchoMotion
import top.uxjl.echo.ui.theme.EchoProgressiveTopScrim
import top.uxjl.echo.ui.theme.LocalModalDepthController
import top.uxjl.echo.ui.theme.ModalDepthController
import top.uxjl.echo.ui.theme.echoG2Shape
import top.uxjl.echo.ui.theme.echoGelPress
import top.uxjl.echo.ui.theme.echoLiquidGlass
import top.uxjl.echo.ui.theme.echoLiquidGlassLens
import top.uxjl.echo.ui.theme.liquidGlassBackdropSource
import top.uxjl.echo.ui.theme.rememberCombinedGlassBackdrop
import top.uxjl.echo.ui.theme.rememberLiquidGlassBackdropState
import top.uxjl.echo.ui.theme.arcGlassBorder
import top.uxjl.echo.ui.theme.verticalFadingEdge
import top.uxjl.echo.ui.theme.MercurySplitBridge
import top.uxjl.echo.util.AlertDispatcher
import top.uxjl.echo.util.AppCategory
import top.uxjl.echo.util.BillExtractor
import top.uxjl.echo.util.EchoIconManager
import top.uxjl.echo.util.NotificationActionCache
import top.uxjl.echo.util.JumpOutcome
import top.uxjl.echo.util.NotificationMediaStore
import top.uxjl.echo.util.PendingIntentCache
import android.util.LruCache
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars

private val iconCache = LruCache<String, ImageBitmap>(96)
private val missingIconPackages: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())
private val TIME_ONLY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
private val SAME_YEAR_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm", Locale.getDefault())
private val FULL_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.getDefault())

private fun openNotificationListenerSettings(context: Context) {
    val needsNewTask = context !is android.app.Activity
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        try {
            val detailIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
                putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    ComponentName(context, EchoListenerService::class.java).flattenToString()
                )
                if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(detailIntent)
            return
        } catch (_: Throwable) {
            // Fall through to standard notification listener list
        }
    }
    try {
        val listIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(listIntent)
    } catch (_: Throwable) {
        Toast.makeText(context, "请在系统设置中搜索「通知使用权」并开启 Echo", Toast.LENGTH_LONG).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: EchoViewModel,
    windowSizeClass: WindowSizeClass,
    hasListenerPermission: Boolean
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Calibrated cross-brand large-screen rule computed dynamically inside BoxWithConstraints:
    // Covers early foldables (Galaxy Fold 1 = 585dp, OPPO Find N = 597dp) & zoomed small tablets (>= 550dp)
    // while strictly excluding all slab phones portrait (<= 444dp) and landscape (height <= 450dp).

    var activeDetailItem by remember { mutableStateOf<NotificationEntity?>(null) }
    var returnToDetailAfterThread by remember { mutableStateOf<NotificationEntity?>(null) }
    var activeThreadKey by remember { mutableStateOf<String?>(null) }
    var selectedAppPkg by remember { mutableStateOf<String?>(null) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }
    var contextMenuItem by remember { mutableStateOf<NotificationEntity?>(null) }
    var contextMenuAnchor by remember { mutableStateOf<Rect?>(null) }
    var showMutedSheet by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var searchBarOpen by remember { mutableStateOf(false) }
    val feedScrollStates = remember { mutableStateMapOf<String, LazyListState>() }
    fun feedListStateFor(categoryKey: String): LazyListState =
        feedScrollStates.getOrPut(categoryKey) { LazyListState() }
    val drawerProgress = remember { Animatable(0f) }
    val drawerScope = rememberCoroutineScope()
    val drawerSpring = remember { EchoMotion.spatialDefault<Float>() }
    fun openCompactDrawer() {
        drawerScope.launch { drawerProgress.animateTo(1f, drawerSpring) }
    }
    fun closeCompactDrawer() {
        drawerScope.launch { drawerProgress.animateTo(0f, drawerSpring) }
    }
    fun scrollCurrentFeedToTop() {
        val currentKey = "${state.view.name}::${selectedAppPkg.orEmpty()}"
        val targetList = feedScrollStates[currentKey] ?: return
        drawerScope.launch {
            if (targetList.firstVisibleItemIndex > 0 || targetList.firstVisibleItemScrollOffset > 0) {
                targetList.animateScrollToItem(0)
            }
        }
    }
    var rulePrefill by remember { mutableStateOf<RulePrefill?>(null) }
    var browseWithoutPermission by remember { mutableStateOf(false) }
    val echoToast = remember { EchoToastState() }
    val deleteWithUndo: (NotificationEntity) -> Unit = { item ->
        viewModel.deleteItem(item)
        echoToast.show(
            text = "已删除",
            kind = EchoToastKind.INFO,
            actionLabel = "撤销",
            onAction = {
                viewModel.restoreItem(item)
                echoToast.show("已恢复", EchoToastKind.SUCCESS)
            }
        )
    }
    var showUpgradeWhatsNew by remember { mutableStateOf(false) }
    val currentAppVersion = remember {
        runCatching {
            val pi = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
            code to (pi.versionName ?: "26.12.57")
        }.getOrDefault(261258L to "26.12.57")
    }
    LaunchedEffect(hasListenerPermission, browseWithoutPermission) {
        val prefs = context.getSharedPreferences("echo_release_notes", Context.MODE_PRIVATE)
        val lastSeen = prefs.getLong("last_seen_version_code", 0L)
        val curCode = currentAppVersion.first
        if (lastSeen < curCode) {
            showUpgradeWhatsNew = true
        }
    }

    val handleJump: (NotificationEntity) -> Unit = { item ->
        if (!state.flags.enableDirectJump) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val started = runCatching { context.startActivity(launchIntent) }.isSuccess
                if (!started) {
                    echoToast.show("无法打开目标应用", EchoToastKind.WARNING)
                }
            } else if (item.imagePath != null) {
                previewImagePath = item.imagePath
            } else {
                echoToast.show("此系统通知无法直接跳转", EchoToastKind.WARNING)
            }
        } else {
            when (PendingIntentCache.launch(context, item.id, item.packageName)) {
                JumpOutcome.DIRECT_THREAD -> Unit
                JumpOutcome.APP_FALLBACK -> {
                    echoToast.show("原会话已过期，已为你打开 ${item.appName}", EchoToastKind.INFO)
                }
                JumpOutcome.FAILED -> {
                    if (item.imagePath != null) {
                        previewImagePath = item.imagePath
                    } else {
                        echoToast.show("此系统通知无法直接跳转", EchoToastKind.WARNING)
                    }
                }
            }
        }
    }

    val syncedDetail = activeDetailItem?.let { cur ->
        state.allItems.firstOrNull { it.id == cur.id } ?: cur
    }
    val selectedThread = activeThreadKey?.let { key -> state.threads.firstOrNull { it.key == key } }
    var lastRenderedDetail by remember { mutableStateOf<NotificationEntity?>(null) }
    if (syncedDetail != null) lastRenderedDetail = syncedDetail
    var lastRenderedThread by remember { mutableStateOf<NotificationThread?>(null) }
    if (selectedThread != null) lastRenderedThread = selectedThread

    val closeThreadBack: () -> Unit = {
        activeThreadKey = null
        val prev = returnToDetailAfterThread
        if (prev != null) {
            activeDetailItem = prev
            returnToDetailAfterThread = null
        }
    }

    val rootImeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    PredictiveBackHandler(
        enabled = !rootImeOpen && (contextMenuItem != null ||
            previewImagePath != null ||
            drawerProgress.value > 0.01f ||
            activeThreadKey != null ||
            activeDetailItem != null ||
            showSettings ||
            searchBarOpen ||
            state.query.isNotEmpty() ||
            selectedAppPkg != null)
    ) { progressFlow ->
        try {
            progressFlow.collect { }
            when {
                contextMenuItem != null -> contextMenuItem = null
                previewImagePath != null -> previewImagePath = null
                drawerProgress.value > 0.01f -> closeCompactDrawer()
                activeThreadKey != null -> closeThreadBack()
                activeDetailItem != null -> activeDetailItem = null
                showSettings -> showSettings = false
                searchBarOpen || state.query.isNotEmpty() -> {
                    viewModel.updateQuery("")
                    searchBarOpen = false
                }
                selectedAppPkg != null -> selectedAppPkg = null
            }
        } catch (_: CancellationException) {
            // Cancelled predictive back gesture; keep current state
        }
    }

    val glassBackdropState = rememberLiquidGlassBackdropState()
    val mainUiBackdrop = rememberLiquidGlassBackdropState()
    val modalDepthController = remember { ModalDepthController() }
    val rootModalDepth by animateFloatAsState(
        targetValue = modalDepthController.targetDepth,
        animationSpec = EchoMotion.spatialDefault(),
        label = "root_modal_depth"
    )
    CompositionLocalProvider(
        LocalEchoToast provides echoToast,
        LocalModalDepthController provides modalDepthController,
        LocalLiquidGlassBackdrop provides glassBackdropState,
        LocalSpatialGlassTuning provides SpatialGlassTuning(
            frost = state.flags.glassFrost,
            tint = state.flags.glassTint,
            refraction = state.flags.glassRefraction,
            lensHeight = state.flags.glassLensHeight,
            cardAlpha = state.flags.glassCardAlpha,
            depthEffect = state.flags.glassDepthEffect,
            chromatic = state.flags.glassChromatic,
            vibrancy = state.flags.glassVibrancy,
            darkEdge = state.flags.glassDarkEdge,
            experimentalAdaptive = state.flags.glassExperimentalAdaptive
        )
    ) {
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassBackdropSource(glassBackdropState, enabled = tokens.isLiquidGlass)
                .arcAmbientCanvas(tokens)
        )
    val contextBgBlur by animateDpAsState(
        targetValue = if (tokens.isLiquidGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && contextMenuItem != null) 12.dp else 0.dp,
        animationSpec = EchoMotion.effectsDefault(),
        label = "context_overlay_bg_blur"
    )
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (rootModalDepth > 0.002f) {
                    val s = 1f - 0.07f * rootModalDepth
                    scaleX = s
                    scaleY = s
                    clip = true
                    shape = echoG2Shape((24f * rootModalDepth).dp)
                }
            }
            .then(
                if (modalDepthController.isModalActive) {
                    Modifier.semantics { hideFromAccessibility() }
                } else Modifier
            )
            .liquidGlassBackdropSource(mainUiBackdrop, enabled = tokens.isLiquidGlass && contextMenuItem != null)
            .then(if (contextBgBlur > 0.2.dp) Modifier.blur(contextBgBlur) else Modifier)
            .statusBarsPadding()
    ) {
        val windowWidth = maxWidth
        val windowHeight = maxHeight
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val effectiveWidth = (windowWidth.value / fontScale).dp
        val isLargeWindow = effectiveWidth >= 550.dp && windowHeight >= 480.dp
        val isLandscape = windowWidth > windowHeight
        val aspectRatio = maxOf(windowWidth.value, windowHeight.value) / minOf(windowWidth.value, windowHeight.value).coerceAtLeast(1f)
        val isFoldable = aspectRatio < 1.35f
        val isFoldablePortrait = isLargeWindow && isFoldable && !isLandscape
        val isTabletLandscape3Pane = isLargeWindow && !isFoldable && isLandscape && windowWidth >= 1000.dp
        val compactSidebarRows = windowHeight < 700.dp
        val allowWholeSidebarScroll = windowHeight < 610.dp

        when {
            !hasListenerPermission && !browseWithoutPermission -> {
                PermissionOnboardingScreen(
                    onGrantPermission = { openNotificationListenerSettings(context) },
                    onSkipToBrowse = { browseWithoutPermission = true }
                )
            }
            isLargeWindow -> {
                // 4-state cross-brand adaptive geometry on unified Arc ambient canvas:
                // 1) Foldable Portrait: 40% left + 10% crease-clear gap + 50% right (right pane starts strictly at 50%)
                // 2) Tablet Landscape (>= 1000dp): 240dp left + 380dp middle feed + persistent right detail card
                // 3) Foldable Landscape / Tablet Portrait: fixed 232-248dp left + 20dp gap + fluid right feed
                Row(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val sidebarWidth = if (isTabletLandscape3Pane) {
                        (windowWidth * 0.24f).coerceIn(248.dp, 280.dp)
                    } else {
                        val minW = (260f * fontScale.coerceAtMost(1.15f)).dp
                        (windowWidth * 0.36f).coerceIn(minW, 300.dp)
                    }
                    val leftMod = Modifier.width(sidebarWidth).fillMaxHeight()
                    LargeScreenAppDirectoryPane(
                        state = state,
                        selectedAppKey = selectedAppPkg,
                        hasListenerPermission = hasListenerPermission,
                        settingsActive = showSettings,
                        compactRows = compactSidebarRows,
                        allowWholeScroll = allowWholeSidebarScroll,
                        searchExpanded = searchBarOpen,
                        onSearchExpandedChange = { open ->
                            searchBarOpen = open
                            if (!open && state.query.isNotEmpty()) {
                                viewModel.updateQuery("")
                            }
                        },
                        onRetapActive = { scrollCurrentFeedToTop() },
                        onSelectAppKey = { appKey ->
                            showSettings = false
                            activeDetailItem = null
                            returnToDetailAfterThread = null
                            activeThreadKey = null
                            selectedAppPkg = appKey
                            if (appKey != null && state.view == NavView.CLIPBOARD) {
                                viewModel.selectView(NavView.ALL)
                            }
                        },
                        onGrantPermission = { openNotificationListenerSettings(context) },
                        viewModel = viewModel,
                        onOpenRulesSheet = {
                            activeDetailItem = null
                            returnToDetailAfterThread = null
                            activeThreadKey = null
                            showSettings = !showSettings
                        },
                        modifier = leftMod
                    )

                    Spacer(
                        modifier = Modifier.width(
                            when {
                                isFoldablePortrait -> 10.dp
                                isTabletLandscape3Pane -> 12.dp
                                else -> 14.dp
                            }
                        )
                    )

                    val rightPaneHostMod = Modifier.weight(1f).fillMaxHeight()
                    val largePaneKey = when {
                        showSettings -> "settings"
                        !isTabletLandscape3Pane && syncedDetail != null -> "detail:${syncedDetail.id}"
                        selectedThread != null -> "thread:${selectedThread.key}"
                        else -> "feed"
                    }
                    AnimatedContent(
                        targetState = largePaneKey,
                        modifier = rightPaneHostMod,
                        transitionSpec = {
                            val isDrillIn = targetState != "feed" && initialState == "feed"
                            val isBackToFeed = targetState == "feed" && initialState != "feed"
                            when {
                                isDrillIn -> (slideInHorizontally(EchoMotion.spatialDefault()) { it / 16 } +
                                    fadeIn(EchoMotion.effectsFast()))
                                    .togetherWith(fadeOut(EchoMotion.effectsFast()))
                                isBackToFeed -> (slideInHorizontally(EchoMotion.spatialDefault()) { -it / 20 } +
                                    fadeIn(EchoMotion.effectsFast()))
                                    .togetherWith(slideOutHorizontally(EchoMotion.spatialExit()) { it / 18 } +
                                        fadeOut(EchoMotion.effectsFast()))
                                else -> fadeIn(EchoMotion.effectsFast())
                                    .togetherWith(fadeOut(EchoMotion.effectsFast()))
                            }
                        },
                        label = "large_right_pane_transition"
                    ) { paneKey ->
                    if (paneKey == "settings") {
                        Box(modifier = Modifier.fillMaxSize()) {
                            RulesCenterSheet(
                                state = state,
                                onUpdateFlags = viewModel::updateFeatureFlags,
                                onToggleRule = viewModel::toggleRule,
                                onAddRule = viewModel::addCustomRule,
                                onDeleteRule = viewModel::deleteRule,
                                onExportJson = viewModel::exportRulesJson,
                                onImportJson = viewModel::importRulesFromJson,
                                onSyncRulesOnline = viewModel::syncRulesOnline,
                                onSyncDictOnline = viewModel::syncDictOnline,
                                onTestWebhook = viewModel::testWebhook,
                                onRunRetentionCleanup = viewModel::runRetentionCleanup,
                                onGetMediaCacheBytes = viewModel::getMediaCacheBytes,
                                onClearMediaCache = viewModel::clearMediaCache,
                                onExportCsv = viewModel::exportCsvToUri,
                                onExportCsvFallback = viewModel::exportCsvToDownloads,
                                onExportBackup = viewModel::exportBackupToUri,
                                onExportBackupFallback = viewModel::exportBackupToDownloads,
                                onImportBackup = viewModel::importBackupFromUri,
                                onToggleLanMirror = viewModel::toggleLanMirror,
                                onRunStressTest = viewModel::runLocalStressTest,
                                onClearStressTest = viewModel::clearLocalStressTestData,
                                onCountStressTest = viewModel::countLocalStressTestData,
                                prefillRule = rulePrefill,
                                onClearPrefill = { rulePrefill = null },
                                embedded = true,
                                onBack = { showSettings = false }
                            )
                        }
                    } else if (paneKey.startsWith("detail:") && (syncedDetail ?: lastRenderedDetail) != null) {
                        val detail = syncedDetail ?: lastRenderedDetail!!
                        val rightMod = Modifier.fillMaxSize()
                        val isMuted = state.mutedApps.any { it.packageName == detail.packageName }
                        val dThreadKey = "${detail.packageName}::${detail.title.trim()}"
                        val dThreadCount = state.threads.firstOrNull { it.key == dThreadKey }?.count ?: 0
                        InlineDrilldownPane(
                            title = "通知详情",
                            onBack = { activeDetailItem = null },
                            modifier = rightMod,
                            scrollable = false,
                            trailingActions = {
                                NotificationDetailTopActions(
                                    item = detail,
                                    isMuted = isMuted,
                                    onToggleMute = {
                                        if (isMuted) {
                                            viewModel.unmuteApp(detail.packageName)
                                            echoToast.show("已恢复记录 ${detail.appName}")
                                        } else {
                                            viewModel.muteApp(detail.packageName, detail.appName)
                                            echoToast.show("已屏蔽 ${detail.appName} 的后续通知")
                                        }
                                    },
                                    onToggleStar = { viewModel.toggleStar(detail) },
                                    onDelete = {
                                        deleteWithUndo(detail)
                                        activeDetailItem = null
                                    }
                                )
                            }
                        ) {
                            NotificationDetailSheet(
                                item = detail,
                                isMuted = isMuted,
                                threadCount = dThreadCount,
                                onOpenThread = {
                                    returnToDetailAfterThread = detail
                                    activeDetailItem = null
                                    activeThreadKey = dThreadKey
                                },
                                onCreateRuleFromItem = {
                                    rulePrefill = RulePrefill(
                                        name = "处理 ${detail.appName} 类似通知",
                                        packageFilter = detail.packageName,
                                        pattern = detail.title.take(18)
                                    )
                                    activeDetailItem = null
                                    showSettings = true
                                },
                                onDismiss = { activeDetailItem = null },
                                onDirectJump = { handleJump(detail) },
                                onOpenImage = { path -> previewImagePath = path },
                                onToggleMute = {
                                    if (isMuted) {
                                        viewModel.unmuteApp(detail.packageName)
                                        echoToast.show("已恢复记录 ${detail.appName}", EchoToastKind.SUCCESS)
                                    } else {
                                        viewModel.muteApp(detail.packageName, detail.appName)
                                        echoToast.show("已屏蔽 ${detail.appName} 的后续通知", EchoToastKind.WARNING)
                                    }
                                },
                                onToggleStar = {
                                    viewModel.toggleStar(detail)
                                    activeDetailItem = detail.copy(isStarred = !detail.isStarred)
                                },
                                onTogglePickedUp = {
                                    viewModel.togglePickedUp(detail)
                                    activeDetailItem = detail.copy(isPickedUp = !detail.isPickedUp)
                                },
                                onDelete = {
                                    deleteWithUndo(detail)
                                    activeDetailItem = null
                                }
                            )
                        }
                    } else if (paneKey.startsWith("thread:") && (selectedThread ?: lastRenderedThread) != null) {
                        val thread = selectedThread ?: lastRenderedThread!!
                        val rightMod = Modifier.fillMaxSize()
                        InlineDrilldownPane(
                            title = "会话",
                            onBack = closeThreadBack,
                            modifier = rightMod
                        ) {
                            ThreadConversationSheet(
                                thread = thread,
                                onDirectJump = { handleJump(thread.latestItem) },
                                onOpenImage = { path -> previewImagePath = path }
                            )
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxSize()) {
                        val feedMod = when {
                            isTabletLandscape3Pane -> Modifier.width(380.dp).fillMaxHeight()
                            else -> Modifier.weight(1f).fillMaxHeight()
                        }
                        LargeScreenContentFeedPane(
                            state = state,
                            selectedAppKey = selectedAppPkg,
                            selectedItemId = if (isTabletLandscape3Pane) syncedDetail?.id else null,
                            selectedThreadKey = activeThreadKey,
                            hasListenerPermission = hasListenerPermission,
                            onGrantPermission = { openNotificationListenerSettings(context) },
                            viewModel = viewModel,
                            listStateForKey = ::feedListStateFor,
                            onScrollToTop = ::scrollCurrentFeedToTop,
                            onDeleteItem = deleteWithUndo,
                            activeContextItemId = contextMenuItem?.id,
                            onLongPressItem = { item, rect -> contextMenuAnchor = rect; contextMenuItem = item },
                            onOpenDetail = { activeDetailItem = it },
                            onOpenThread = { activeThreadKey = it.key },
                            onDirectJump = handleJump,
                            onOpenImage = { previewImagePath = it },
                            onToggleMuteApp = { pkg, appName, currentlyMuted ->
                                if (currentlyMuted) {
                                    viewModel.unmuteApp(pkg)
                                    echoToast.show("已恢复记录 $appName")
                                } else {
                                    viewModel.muteApp(pkg, appName)
                                    echoToast.show("已屏蔽 $appName 的后续通知")
                                }
                            },
                            modifier = feedMod
                        )

                        if (isTabletLandscape3Pane) {
                        Spacer(modifier = Modifier.width(16.dp))
                        val paneDetail = syncedDetail ?: state.filteredItems.firstOrNull {
                            selectedAppPkg == null || "${it.packageName}::${if (it.isCloneApp) 1 else 0}" == selectedAppPkg
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(top = 12.dp, end = 16.dp, bottom = 16.dp)
                        ) {
                            if (paneDetail != null) {
                                val isMuted = state.mutedApps.any { it.packageName == paneDetail.packageName }
                                val dThreadKey = "${paneDetail.packageName}::${paneDetail.title.trim()}"
                                val dThreadCount = state.threads.firstOrNull { it.key == dThreadKey }?.count ?: 0
                                Surface(
                                    color = tokens.bgSurface,
                                    shape = RoundedCornerShape(tokens.containerCorner),
                                    border = arcGlassBorder(tokens),
                                                                        modifier = Modifier.fillMaxSize()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(top = 10.dp)
                                    ) {
                                        NotificationDetailSheet(
                                            item = paneDetail,
                                            showInlineHeaderActions = true,
                                            isMuted = isMuted,
                                            threadCount = dThreadCount,
                                            onOpenThread = { activeThreadKey = dThreadKey },
                                            onCreateRuleFromItem = {
                                                rulePrefill = RulePrefill(
                                                    name = "处理 ${paneDetail.appName} 类似通知",
                                                    packageFilter = paneDetail.packageName,
                                                    pattern = paneDetail.title.take(18)
                                                )
                                                showSettings = true
                                            },
                                            onDismiss = {},
                                            onDirectJump = { handleJump(paneDetail) },
                                            onOpenImage = { path -> previewImagePath = path },
                                            onToggleMute = {
                                                if (isMuted) {
                                                    viewModel.unmuteApp(paneDetail.packageName)
                                                    echoToast.show("已恢复记录 ${paneDetail.appName}")
                                                } else {
                                                    viewModel.muteApp(paneDetail.packageName, paneDetail.appName)
                                                    echoToast.show("已屏蔽 ${paneDetail.appName} 的后续通知")
                                                }
                                            },
                                            onToggleStar = { viewModel.toggleStar(paneDetail) },
                                            onTogglePickedUp = { viewModel.togglePickedUp(paneDetail) },
                                            onDelete = {
                                                deleteWithUndo(paneDetail)
                                                activeDetailItem = null
                                            }
                                        )
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    EchoCloudEmptyState(
                                        title = "挑一条通知看看",
                                        mood = EchoCloudMood.CALM
                                    )
                                }
                            }
                        }
                    }
                        }
                    }
                    }
                }
            }
            else -> {
                val compactRouteKey = when {
                    showSettings -> "rules"
                    syncedDetail != null -> "detail:${syncedDetail.id}"
                    selectedThread != null -> "thread:${selectedThread.key}"
                    else -> "home"
                }
                AnimatedContent(
                    targetState = compactRouteKey,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        val targetDepth = if (targetState == "home") 0 else 1
                        val initialDepth = if (initialState == "home") 0 else 1
                        if (targetDepth > initialDepth) {
                            (slideInHorizontally(EchoMotion.spatialDefault()) { it / 6 } +
                                fadeIn(EchoMotion.effectsFast()))
                                .togetherWith(
                                    slideOutHorizontally(EchoMotion.spatialExit()) { -it / 10 } +
                                        fadeOut(EchoMotion.effectsFast())
                                )
                        } else if (targetDepth < initialDepth) {
                            (slideInHorizontally(EchoMotion.spatialDefault()) { -it / 8 } +
                                fadeIn(EchoMotion.effectsFast()))
                                .togetherWith(
                                    slideOutHorizontally(EchoMotion.spatialExit()) { it / 6 } +
                                        fadeOut(EchoMotion.effectsFast())
                                )
                        } else {
                            fadeIn(EchoMotion.effectsFast()).togetherWith(fadeOut(EchoMotion.effectsFast()))
                        }
                    },
                    label = "compact_route_transition"
                ) { cRoute ->
                when {
                    cRoute == "rules" -> {
                        RulesCenterSheet(
                            state = state,
                            onUpdateFlags = viewModel::updateFeatureFlags,
                            onToggleRule = viewModel::toggleRule,
                            onAddRule = viewModel::addCustomRule,
                            onDeleteRule = viewModel::deleteRule,
                            onExportJson = viewModel::exportRulesJson,
                            onImportJson = viewModel::importRulesFromJson,
                            onSyncRulesOnline = viewModel::syncRulesOnline,
                            onSyncDictOnline = viewModel::syncDictOnline,
                            onTestWebhook = viewModel::testWebhook,
                            onRunRetentionCleanup = viewModel::runRetentionCleanup,
                            onGetMediaCacheBytes = viewModel::getMediaCacheBytes,
                            onClearMediaCache = viewModel::clearMediaCache,
                            onExportCsv = viewModel::exportCsvToUri,
                            onExportCsvFallback = viewModel::exportCsvToDownloads,
                            onExportBackup = viewModel::exportBackupToUri,
                            onExportBackupFallback = viewModel::exportBackupToDownloads,
                            onImportBackup = viewModel::importBackupFromUri,
                            onToggleLanMirror = viewModel::toggleLanMirror,
                            onRunStressTest = viewModel::runLocalStressTest,
                            onClearStressTest = viewModel::clearLocalStressTestData,
                            onCountStressTest = viewModel::countLocalStressTestData,
                            prefillRule = rulePrefill,
                            onClearPrefill = { rulePrefill = null },
                            embedded = true,
                            onBack = { showSettings = false }
                        )
                    }
                    cRoute.startsWith("detail:") && (syncedDetail ?: lastRenderedDetail) != null -> {
                        val detail = syncedDetail ?: lastRenderedDetail!!
                        val isMuted = state.mutedApps.any { it.packageName == detail.packageName }
                        val dThreadKey = "${detail.packageName}::${detail.title.trim()}"
                        val dThreadCount = state.threads.firstOrNull { it.key == dThreadKey }?.count ?: 0
                        InlineDrilldownPane(
                            title = "通知详情",
                            onBack = { activeDetailItem = null },
                            modifier = Modifier.fillMaxSize(),
                            scrollable = false,
                            trailingActions = {
                                NotificationDetailTopActions(
                                    item = detail,
                                    isMuted = isMuted,
                                    onToggleMute = {
                                        if (isMuted) {
                                            viewModel.unmuteApp(detail.packageName)
                                            echoToast.show("已恢复记录 ${detail.appName}")
                                        } else {
                                            viewModel.muteApp(detail.packageName, detail.appName)
                                            echoToast.show("已屏蔽 ${detail.appName} 的后续通知")
                                        }
                                    },
                                    onToggleStar = { viewModel.toggleStar(detail) },
                                    onDelete = {
                                        deleteWithUndo(detail)
                                        activeDetailItem = null
                                    }
                                )
                            }
                        ) {
                            NotificationDetailSheet(
                                item = detail,
                                isMuted = isMuted,
                                threadCount = dThreadCount,
                                onOpenThread = {
                                    returnToDetailAfterThread = detail
                                    activeDetailItem = null
                                    activeThreadKey = dThreadKey
                                },
                                onCreateRuleFromItem = {
                                    rulePrefill = RulePrefill(
                                        name = "处理 ${detail.appName} 类似通知",
                                        packageFilter = detail.packageName,
                                        pattern = detail.title.take(18)
                                    )
                                    activeDetailItem = null
                                    showSettings = true
                                },
                                onDismiss = { activeDetailItem = null },
                                onDirectJump = { handleJump(detail) },
                                onOpenImage = { path -> previewImagePath = path },
                                onToggleMute = {
                                    if (isMuted) {
                                        viewModel.unmuteApp(detail.packageName)
                                        echoToast.show("已恢复记录 ${detail.appName}", EchoToastKind.SUCCESS)
                                    } else {
                                        viewModel.muteApp(detail.packageName, detail.appName)
                                        echoToast.show("已屏蔽 ${detail.appName} 的后续通知", EchoToastKind.WARNING)
                                    }
                                },
                                onToggleStar = {
                                    viewModel.toggleStar(detail)
                                    activeDetailItem = detail.copy(isStarred = !detail.isStarred)
                                },
                                onTogglePickedUp = {
                                    viewModel.togglePickedUp(detail)
                                    activeDetailItem = detail.copy(isPickedUp = !detail.isPickedUp)
                                },
                                onDelete = {
                                    deleteWithUndo(detail)
                                    activeDetailItem = null
                                }
                            )
                        }
                    }
                    cRoute.startsWith("thread:") && (selectedThread ?: lastRenderedThread) != null -> {
                        val thread = selectedThread ?: lastRenderedThread!!
                        InlineDrilldownPane(
                            title = "会话",
                            onBack = closeThreadBack,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            ThreadConversationSheet(
                                thread = thread,
                                onDirectJump = { handleJump(thread.latestItem) },
                                onOpenImage = { path -> previewImagePath = path }
                            )
                        }
                    }
                    else -> {
                        val drawerWidth = minOf(windowWidth * 0.82f, 296.dp)
                        val drawerWidthPx = with(LocalDensity.current) { drawerWidth.toPx().coerceAtLeast(1f) }
                        val progress = drawerProgress.value
                        val compactContentBackdrop = rememberLiquidGlassBackdropState()
                        val compactDrawerBackdrop = rememberCombinedGlassBackdrop(LocalLiquidGlassBackdrop.current, compactContentBackdrop)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(drawerWidthPx) {
                                    val velocityTracker = VelocityTracker()
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            velocityTracker.resetTracking()
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            val cur = drawerProgress.value
                                            if (cur <= 0f && dragAmount <= 0f) return@detectHorizontalDragGestures
                                            if (cur >= 1f && dragAmount >= 0f) return@detectHorizontalDragGestures
                                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                                            drawerScope.launch {
                                                drawerProgress.snapTo((drawerProgress.value + dragAmount / drawerWidthPx).coerceIn(0f, 1f))
                                            }
                                        },
                                        onDragEnd = {
                                            val vx = velocityTracker.calculateVelocity().x
                                            val cur = drawerProgress.value
                                            val target = when {
                                                vx > 480f -> 1f
                                                vx < -480f -> 0f
                                                cur > 0.35f -> 1f
                                                else -> 0f
                                            }
                                            drawerScope.launch {
                                                drawerProgress.animateTo(target, drawerSpring)
                                            }
                                        },
                                        onDragCancel = {
                                            val target = if (drawerProgress.value > 0.35f) 1f else 0f
                                            drawerScope.launch {
                                                drawerProgress.animateTo(target, drawerSpring)
                                            }
                                        }
                                    )
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .liquidGlassBackdropSource(compactContentBackdrop, enabled = tokens.isLiquidGlass)
                                    .then(
                                        if (tokens.isLiquidGlass) {
                                            Modifier.graphicsLayer {
                                                val s = 1f - 0.02f * drawerProgress.value
                                                scaleX = s
                                                scaleY = s
                                            }
                                        } else {
                                            Modifier.offset { IntOffset((drawerProgress.value * drawerWidthPx).roundToInt(), 0) }
                                        }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = if (tokens.isLiquidGlass) 10.dp else 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val sidebarBtnInteraction = remember { MutableInteractionSource() }
                                    Surface(
                                        onClick = { openCompactDrawer() },
                                        interactionSource = sidebarBtnInteraction,
                                        color = Color.Transparent,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .echoLiquidGlass(
                                                cornerRadius = 19.dp,
                                                enabled = tokens.isLiquidGlass,
                                                tintAlpha = 0.24f,
                                                blurRadius = 4.dp,
                                                lensHeight = 8.dp,
                                                lensAmount = 16.dp,
                                                shadowRadius = 8.dp,
                                                shadowAlpha = 0.10f,
                                                innerSheenAlpha = 0.10f,
                                                interactionSource = sidebarBtnInteraction
                                            )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = EchoIcons.Sidebar,
                                                contentDescription = "打开侧边栏",
                                                tint = tokens.iconDefault,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Echo",
                                        fontSize = 22.sp,
                                        fontFamily = EchoBrandFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = (-0.3).sp,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!hasListenerPermission) {
                                        Surface(
                                            onClick = { openNotificationListenerSettings(context) },
                                            color = tokens.amberSoft,
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "未监听",
                                                color = tokens.amber,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    val searchBtnInteraction = remember { MutableInteractionSource() }
                                    Surface(
                                        onClick = {
                                            if (searchBarOpen || state.query.isNotEmpty()) {
                                                viewModel.updateQuery("")
                                                searchBarOpen = false
                                            } else {
                                                searchBarOpen = true
                                            }
                                        },
                                        interactionSource = searchBtnInteraction,
                                        color = Color.Transparent,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .echoLiquidGlass(
                                                cornerRadius = 18.dp,
                                                enabled = tokens.isLiquidGlass,
                                                tintAlpha = 0.24f,
                                                blurRadius = 4.dp,
                                                lensHeight = 8.dp,
                                                lensAmount = 16.dp,
                                                shadowRadius = 8.dp,
                                                shadowAlpha = 0.10f,
                                                innerSheenAlpha = 0.10f,
                                                interactionSource = searchBtnInteraction
                                            )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (searchBarOpen || state.query.isNotEmpty()) {
                                                Icon(
                                                    imageVector = EchoIcons.Close,
                                                    contentDescription = "关闭搜索",
                                                    tint = tokens.accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else {
                                                Icon(
                                                    painter = painterResource(id = top.uxjl.echo.R.drawable.ic_ph_search),
                                                    contentDescription = "搜索",
                                                    tint = tokens.iconDefault,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }

                                }

                                AnimatedVisibility(
                                    visible = searchBarOpen || state.query.isNotEmpty(),
                                    enter = expandVertically(EchoMotion.spatialDefault()) + fadeIn(EchoMotion.effectsFast()),
                                    exit = shrinkVertically(EchoMotion.spatialExit()) + fadeOut(EchoMotion.effectsFast())
                                ) {
                                    val compactFocusRequester = remember { FocusRequester() }
                                    LaunchedEffect(searchBarOpen) {
                                        if (searchBarOpen) {
                                            runCatching { compactFocusRequester.requestFocus() }
                                        }
                                    }
                                    Surface(
                                        color = if (tokens.isLiquidGlass) Color.Transparent else tokens.bgSurface,
                                        shape = if (tokens.isLiquidGlass) CircleShape else RoundedCornerShape(14.dp),
                                        border = if (tokens.isLiquidGlass) null else BorderStroke(0.5.dp, tokens.borderHairline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 10.dp)
                                            .echoLiquidGlass(
                                                cornerRadius = 22.dp,
                                                enabled = tokens.isLiquidGlass,
                                                tintAlpha = 0.44f,
                                                blurRadius = 14.dp,
                                                lensHeight = 12.dp,
                                                lensAmount = 24.dp,
                                                shadowRadius = 10.dp
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = EchoIcons.Search,
                                                contentDescription = null,
                                                tint = tokens.textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Box(
                                                modifier = Modifier.weight(1f),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                if (state.query.isEmpty()) {
                                                    Text(
                                                        text = "搜索发件人、内容或验证码…",
                                                        color = tokens.textMuted,
                                                        fontSize = 13.5.sp,
                                                        maxLines = 1
                                                    )
                                                }
                                                BasicTextField(
                                                    value = state.query,
                                                    onValueChange = viewModel::updateQuery,
                                                    singleLine = true,
                                                    textStyle = TextStyle(
                                                        color = tokens.textPrimary,
                                                        fontSize = 13.5.sp,
                                                        fontFamily = EchoUiZhFontFamily
                                                    ),
                                                    cursorBrush = SolidColor(tokens.accent),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(compactFocusRequester)
                                                )
                                            }
                                            if (state.query.isNotEmpty()) {
                                                Icon(
                                                    imageVector = EchoIcons.Close,
                                                    contentDescription = "清空搜索",
                                                    tint = tokens.textMuted,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clickable { viewModel.updateQuery("") }
                                                )
                                            }
                                        }
                                    }
                                }

                                LargeScreenContentFeedPane(
                                    state = state,
                                    selectedAppKey = selectedAppPkg,
                                    hasListenerPermission = hasListenerPermission,
                                    onGrantPermission = { openNotificationListenerSettings(context) },
                                    viewModel = viewModel,
                                    listStateForKey = ::feedListStateFor,
                                    onScrollToTop = ::scrollCurrentFeedToTop,
                                    onDeleteItem = deleteWithUndo,
                                    activeContextItemId = contextMenuItem?.id,
                                    onLongPressItem = { item, rect -> contextMenuAnchor = rect; contextMenuItem = item },
                                    onOpenDetail = { activeDetailItem = it },
                                    onOpenThread = { activeThreadKey = it.key },
                                    onDirectJump = handleJump,
                                    onOpenImage = { previewImagePath = it },
                                    onToggleMuteApp = { pkg, appName, currentlyMuted ->
                                        if (currentlyMuted) {
                                            viewModel.unmuteApp(pkg)
                                            echoToast.show("已恢复记录 $appName")
                                        } else {
                                            viewModel.muteApp(pkg, appName)
                                            echoToast.show("已屏蔽 $appName 的后续通知")
                                        }
                                    },
                                    startPadding = 14.dp,
                                    endPadding = 14.dp,
                                    topPadding = 2.dp,
                                    compactTopInset = true,
                                    hideFloatingHeader = searchBarOpen || state.query.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                            }

                            if (progress > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(
                                            if (tokens.isLiquidGlass) Modifier
                                            else Modifier.offset { IntOffset((drawerProgress.value * drawerWidthPx).roundToInt(), 0) }
                                        )
                                        .background(Color.Black.copy(alpha = progress * when {
                                            tokens.isLiquidGlass -> 0.14f
                                            tokens.isDark -> 0.44f
                                            else -> 0.22f
                                        }))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { closeCompactDrawer() }
                                        )
                                )

                                Surface(
                                    color = if (tokens.isLiquidGlass) Color.Transparent else tokens.bgSurface,
                                    shadowElevation = if (!tokens.isDark && !tokens.isLiquidGlass) (6f * progress).dp else 0.dp,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .width(drawerWidth)
                                        .fillMaxHeight()
                                        .offset { IntOffset(((drawerProgress.value - 1f) * drawerWidthPx).roundToInt(), 0) }
                                        .then(
                                            if (tokens.isLiquidGlass) Modifier else Modifier.drawBehind {
                                                val strokePx = 0.75.dp.toPx()
                                                drawLine(
                                                    color = tokens.borderHairline,
                                                    start = Offset(size.width - strokePx / 2f, 0f),
                                                    end = Offset(size.width - strokePx / 2f, size.height),
                                                    strokeWidth = strokePx
                                                )
                                            }
                                        )
                                ) {
                                    CompositionLocalProvider(LocalLiquidGlassBackdrop provides compactDrawerBackdrop) {
                                    LargeScreenAppDirectoryPane(
                                        state = state,
                                        selectedAppKey = selectedAppPkg,
                                        hasListenerPermission = hasListenerPermission,
                                        settingsActive = showSettings,
                                        compactRows = compactSidebarRows,
                                        allowWholeScroll = allowWholeSidebarScroll,
                                        showSearchButton = false,
                                        isOverlayDrawer = true,
                                        onRetapActive = {
                                            closeCompactDrawer()
                                            scrollCurrentFeedToTop()
                                        },
                                        onSelectAppKey = { appKey ->
                                            showSettings = false
                                            returnToDetailAfterThread = null
                                            selectedAppPkg = appKey
                                            if (appKey != null && state.view == NavView.CLIPBOARD) {
                                                viewModel.selectView(NavView.ALL)
                                            }
                                            closeCompactDrawer()
                                        },
                                        onGrantPermission = {
                                            closeCompactDrawer()
                                            openNotificationListenerSettings(context)
                                        },
                                        viewModel = viewModel,
                                        onOpenRulesSheet = {
                                            closeCompactDrawer()
                                            returnToDetailAfterThread = null
                                            showSettings = true
                                        },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(end = 8.dp)
                                    )
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }

        // Adaptive 3-button navigation protection strip:
        val tappableBottom = WindowInsets.tappableElement.asPaddingValues().calculateBottomPadding()
        if (tappableBottom >= 36.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(tappableBottom)
                    .background(tokens.bgCanvas.copy(alpha = 0.88f))
            )
        }

        EchoToastHost(
            state = echoToast,
            modifier = Modifier.align(if (tokens.isLiquidGlass) Alignment.TopCenter else Alignment.BottomCenter)
        )

        val activeIcon = remember(state.flags.selectedIconKey, state.flags.enableHolidayAutoIcon) {
            EchoIconManager.resolveTargetIcon(state.flags)
        }
        WhatsNewDialog(
            visible = showUpgradeWhatsNew && (hasListenerPermission || browseWithoutPermission),
            versionName = currentAppVersion.second,
            iconRes = activeIcon.previewRes,
            onDismiss = {
                showUpgradeWhatsNew = false
                context.getSharedPreferences("echo_release_notes", Context.MODE_PRIVATE)
                    .edit()
                    .putLong("last_seen_version_code", currentAppVersion.first)
                    .apply()
            }
        )
    }

    }
    // Layer 2: Muted apps sheet outside Layer 1 so Layer 1 scales cleanly without scaling the modal
    val useGlassSheet = tokens.isLiquidGlass &&
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
        LocalLiquidGlassBackdrop.current != null
    EchoGlassModalHost(
        visible = showMutedSheet,
        onDismiss = { showMutedSheet = false },
        alignment = Alignment.BottomCenter,
        fromBottom = true
    ) {
        Surface(
            color = if (useGlassSheet) Color.Transparent else tokens.bgSurfaceSolid,
            shape = echoG2Shape(28.dp),
            border = if (useGlassSheet) null else BorderStroke(0.75.dp, tokens.borderHairline),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
                .then(
                    if (useGlassSheet) {
                        Modifier.echoLiquidGlass(
                            cornerRadius = 28.dp,
                            enabled = true,
                            tintAlpha = 0.84f,
                            blurRadius = 28.dp,
                            lensHeight = 10.dp,
                            lensAmount = 14.dp,
                            chromaticAberration = false,
                            shadowRadius = 26.dp,
                            shadowAlpha = 0.14f,
                            shadowOffsetY = 10.dp,
                            innerSheenAlpha = 0.14f,
                            minTintAlpha = 0.84f,
                            minBlurRadius = 26.dp,
                            maxLensAmount = 14.dp,
                            allowChromatic = false
                        )
                    } else Modifier
                )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 4.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(tokens.textMuted.copy(alpha = 0.35f))
                )
                MutedAppsSheet(
                    mutedApps = state.mutedApps,
                    applyNavPadding = false,
                    onUnmute = { app ->
                        viewModel.unmuteApp(app.packageName)
                    }
                )
            }
        }
    }
    var lastContextItem by remember { mutableStateOf<NotificationEntity?>(null) }
    var lastContextAnchor by remember { mutableStateOf<Rect?>(null) }
    var contextDismissForNav by remember { mutableStateOf(false) }
    if (contextMenuItem != null) {
        lastContextItem = contextMenuItem
        lastContextAnchor = contextMenuAnchor
        contextDismissForNav = false
    }
    PredictiveBackHandler(enabled = contextMenuItem != null) { progressFlow ->
        try {
            progressFlow.collect { }
            contextMenuItem = null
        } catch (_: CancellationException) {
        }
    }
    AnimatedVisibility(
        visible = contextMenuItem != null,
        enter = EnterTransition.None,
        exit = ExitTransition.None,
        modifier = Modifier.fillMaxSize()
    ) {
        val menuItem = contextMenuItem ?: lastContextItem
        val anchor = contextMenuAnchor ?: lastContextAnchor
        if (menuItem != null) {
            val fullCopyText = buildString {
                if (menuItem.title.isNotBlank()) append(menuItem.title)
                if (menuItem.content.isNotBlank()) {
                    if (isNotEmpty()) append('\n')
                    append(menuItem.content)
                }
            }.ifBlank { menuItem.appName }
            val density = LocalDensity.current
            val statusTopPx = with(density) {
                WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx() + 12.dp.toPx()
            }
            val navBottomPx = with(density) {
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx() + 14.dp.toPx()
            }
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .animateEnterExit(
                            enter = fadeIn(animationSpec = EchoMotion.effectsDefault()),
                            exit = fadeOut(animationSpec = EchoMotion.effectsFast())
                        )
                        .background(Color.Black.copy(alpha = if (tokens.isDark) 0.52f else 0.24f))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                            onClick = { contextMenuItem = null }
                        )
                )
                val screenW = constraints.maxWidth.toFloat()
                val screenH = constraints.maxHeight.toFloat()
                val edgePadPx = with(density) { 12.dp.toPx() }
                val estMenuHeightPx = with(density) { 290.dp.toPx() }
                val cardW = (anchor?.width ?: (screenW - edgePadPx * 2f).coerceAtMost(with(density) { 420.dp.toPx() }))
                    .coerceIn(with(density) { 248.dp.toPx() }, (screenW - edgePadPx * 2f).coerceAtLeast(with(density) { 248.dp.toPx() }))
                val cardWDp = with(density) { cardW.toDp() }
                val rawLeft = anchor?.left ?: ((screenW - cardW) / 2f)
                val cardLeftPx = rawLeft.coerceIn(edgePadPx, (screenW - cardW - edgePadPx).coerceAtLeast(edgePadPx))
                val spaceBelow = screenH - navBottomPx - (anchor?.bottom ?: (screenH * 0.42f))
                val placeMenuAbove = spaceBelow < estMenuHeightPx && (anchor?.top ?: 0f) > screenH * 0.44f
                var overlayColHeightPx by remember(menuItem.id) { mutableStateOf(0) }
                val targetTopPx = if (placeMenuAbove && overlayColHeightPx > 0) {
                    val desiredBottom = (anchor?.bottom ?: (screenH * 0.72f))
                    (desiredBottom - overlayColHeightPx).coerceIn(
                        statusTopPx,
                        (screenH - navBottomPx - overlayColHeightPx).coerceAtLeast(statusTopPx)
                    )
                } else {
                    val desiredTop = anchor?.top ?: (screenH * 0.22f)
                    val maxTop = if (overlayColHeightPx > 0) {
                        (screenH - navBottomPx - overlayColHeightPx).coerceAtLeast(statusTopPx)
                    } else {
                        (screenH - navBottomPx - estMenuHeightPx).coerceAtLeast(statusTopPx)
                    }
                    desiredTop.coerceIn(statusTopPx, maxTop)
                }

                val menuBackdrop = rememberCombinedGlassBackdrop(glassBackdropState, mainUiBackdrop)
                val liftedCard: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .width(cardWDp)
                            .animateEnterExit(
                                enter = scaleIn(EchoMotion.appleSpring(durationSec = 0.24f, bounce = 0.08f), initialScale = 0.992f),
                                exit = if (contextDismissForNav) {
                                    fadeOut(EchoMotion.effectsFast()) + scaleOut(EchoMotion.spatialExit(), targetScale = 0.96f)
                                } else {
                                    scaleOut(EchoMotion.spatialExit(), targetScale = 1.0f)
                                }
                            )
                    ) {
                        NotificationCard(
                            item = menuItem,
                            tapToOpenApp = state.flags.tapCardToOpenApp,
                            isSelected = false,
                            isParallelMode = false,
                            isFirstInGroup = true,
                            isLastInGroup = true,
                            onOpenDetail = {
                                contextDismissForNav = true
                                contextMenuItem = null
                                activeDetailItem = menuItem
                            },
                            onDirectJump = {
                                contextMenuItem = null
                                handleJump(menuItem)
                            },
                            onOpenImage = { path ->
                                contextDismissForNav = true
                                contextMenuItem = null
                                previewImagePath = path
                            },
                            onToggleStar = { viewModel.toggleStar(menuItem) },
                            onTogglePickedUp = { viewModel.togglePickedUp(menuItem) },
                            onDelete = {
                                contextDismissForNav = true
                                contextMenuItem = null
                                deleteWithUndo(menuItem)
                            },
                            onLongPress = { contextMenuItem = null },
                            liquidFocusState = if (tokens.isLiquidGlass) LiquidCardFocusState.FOCUSED else LiquidCardFocusState.NONE,
                            isOverlayPreview = true
                        )
                    }
                }

                val menuCorner = when {
                    tokens.isLiquidGlass -> 22.dp
                    tokens.isDark -> 12.dp
                    else -> 8.dp
                }
                val menuTextAlpha = remember(menuItem.id) { Animatable(0f) }
                LaunchedEffect(menuItem.id, contextMenuItem != null) {
                    if (contextMenuItem != null) {
                        delay(36L)
                        menuTextAlpha.animateTo(1f, EchoMotion.effectsFast())
                    } else {
                        menuTextAlpha.animateTo(0f, EchoMotion.effectsFast())
                    }
                }
                val menuTransformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, if (placeMenuAbove) 1f else 0f)
                val menuCard: @Composable () -> Unit = {
                    Surface(
                        color = if (tokens.isLiquidGlass) Color.White.copy(alpha = 0.40f) else tokens.bgSurfaceSolid,
                        shape = RoundedCornerShape(menuCorner),
                        border = if (tokens.isLiquidGlass) null else arcGlassBorder(tokens),
                        shadowElevation = if (tokens.isLiquidGlass) 0.dp else 12.dp,
                        modifier = Modifier
                            .width(248.dp)
                            .animateEnterExit(
                                enter = scaleIn(
                                    animationSpec = EchoMotion.appleSpring(durationSec = 0.24f, bounce = 0.14f),
                                    initialScale = 0.88f,
                                    transformOrigin = menuTransformOrigin
                                ) + fadeIn(EchoMotion.effectsFast()),
                                exit = scaleOut(
                                    animationSpec = EchoMotion.spatialExit(),
                                    targetScale = 0.90f,
                                    transformOrigin = menuTransformOrigin
                                ) + fadeOut(EchoMotion.effectsFast())
                            )
                            .echoLiquidGlass(
                                cornerRadius = menuCorner,
                                enabled = tokens.isLiquidGlass,
                                tintAlpha = 0.58f,
                                blurRadius = 20.dp,
                                lensHeight = 16.dp,
                                lensAmount = 32.dp,
                                shadowRadius = 24.dp,
                                shadowAlpha = 0.16f,
                                shadowOffsetY = 10.dp,
                                backdropOverride = menuBackdrop
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .graphicsLayer { alpha = menuTextAlpha.value }
                        ) {
                            ContextMenuActionRow("查看详情") {
                                contextDismissForNav = true
                                contextMenuItem = null
                                activeDetailItem = menuItem
                            }
                            ContextMenuActionRow("复制全文") {
                                contextMenuItem = null
                                copyToClipboard(context, fullCopyText)
                                echoToast.show("已复制全文", EchoToastKind.SUCCESS)
                            }
                            if (!menuItem.isClipboard) {
                                ContextMenuActionRow("打开原应用") {
                                    contextMenuItem = null
                                    handleJump(menuItem)
                                }
                            }
                            ContextMenuActionRow(if (menuItem.isStarred) "取消标星" else "标星") {
                                contextMenuItem = null
                                viewModel.toggleStar(menuItem)
                            }
                            if (!menuItem.isClipboard) {
                                ContextMenuActionRow("为这类通知建规则") {
                                    contextDismissForNav = true
                                    contextMenuItem = null
                                    rulePrefill = RulePrefill(
                                        name = "处理 ${menuItem.appName} 类似通知",
                                        packageFilter = menuItem.packageName,
                                        pattern = menuItem.title.take(18)
                                    )
                                    showSettings = true
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = tokens.borderHairline)
                            ContextMenuActionRow("删除", destructive = true) {
                                contextDismissForNav = true
                                contextMenuItem = null
                                deleteWithUndo(menuItem)
                            }
                        }
                    }
                }

                val splitProgress by animateFloatAsState(
                    targetValue = if (contextMenuItem != null) 1f else 0f,
                    animationSpec = EchoMotion.spatialDefault(),
                    label = "mercury_menu_split"
                )
                val liftShiftProgress = remember(menuItem.id) { Animatable(0f) }
                LaunchedEffect(menuItem.id, contextMenuItem != null) {
                    if (contextMenuItem != null) {
                        liftShiftProgress.animateTo(1f, EchoMotion.spatialDefault())
                    } else {
                        liftShiftProgress.animateTo(0f, EchoMotion.spatialExit())
                    }
                }
                Layout(
                    content = {
                        liftedCard()
                        Column(horizontalAlignment = Alignment.Start) {
                            if (placeMenuAbove) {
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        if (tokens.isLiquidGlass) {
                                            translationY = 22.dp.toPx() * (1f - splitProgress)
                                        }
                                    }
                                ) {
                                    menuCard()
                                }
                                Box(
                                    modifier = Modifier.width(248.dp).height(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (tokens.isLiquidGlass) {
                                        MercurySplitBridge(splitProgress = splitProgress)
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier.width(248.dp).height(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (tokens.isLiquidGlass) {
                                        MercurySplitBridge(splitProgress = splitProgress)
                                    }
                                }
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        if (tokens.isLiquidGlass) {
                                            translationY = -22.dp.toPx() * (1f - splitProgress)
                                        }
                                    }
                                ) {
                                    menuCard()
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) { measurables, constraints ->
                    val loose = constraints.copy(minWidth = 0, minHeight = 0)
                    val cardPlaceable = measurables[0].measure(loose)
                    val menuPlaceable = measurables[1].measure(loose)
                    val totalH = cardPlaceable.height + menuPlaceable.height
                    val x = cardLeftPx.roundToInt()
                    val minY = statusTopPx.roundToInt()
                    val maxBottom = (screenH - navBottomPx).roundToInt()
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        val shiftT = liftShiftProgress.value
                        if (placeMenuAbove) {
                            val desiredBottom = (anchor?.bottom ?: (screenH * 0.72f)).roundToInt()
                            val groupTop = (desiredBottom - totalH).coerceIn(minY, (maxBottom - totalH).coerceAtLeast(minY))
                            val finalCardY = groupTop + menuPlaceable.height
                            val startCardY = (anchor?.top ?: finalCardY.toFloat()).roundToInt()
                            val cardY = (startCardY + (finalCardY - startCardY) * shiftT).roundToInt()
                            menuPlaceable.placeRelative(x, cardY - menuPlaceable.height)
                            cardPlaceable.placeRelative(x, cardY)
                        } else {
                            val desiredTop = (anchor?.top ?: (screenH * 0.22f)).roundToInt()
                            val groupTop = desiredTop.coerceIn(minY, (maxBottom - totalH).coerceAtLeast(minY))
                            val startCardY = (anchor?.top ?: groupTop.toFloat()).roundToInt()
                            val cardY = (startCardY + (groupTop - startCardY) * shiftT).roundToInt()
                            cardPlaceable.placeRelative(x, cardY)
                            menuPlaceable.placeRelative(x, cardY + cardPlaceable.height)
                        }
                    }
                }
            }
        }
    }

    FullscreenImageDialog(
        relativePath = previewImagePath,
        onDismiss = { previewImagePath = null }
    )
    }
}

@Composable
private fun InlineDrilldownPane(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    trailingActions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val backInteraction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (tokens.isLiquidGlass) 12.dp else 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (tokens.isLiquidGlass) 8.dp else 10.dp)
        ) {
            Surface(
                onClick = onBack,
                interactionSource = backInteraction,
                color = if (tokens.isLiquidGlass) Color.Transparent else tokens.bgSurface,
                shape = CircleShape,
                border = if (tokens.isLiquidGlass) null else BorderStroke(0.75.dp, tokens.borderHairline),
                modifier = Modifier
                    .echoLiquidGlass(
                        cornerRadius = 17.dp,
                        enabled = tokens.isLiquidGlass,
                        tintAlpha = 0.24f,
                        blurRadius = 4.dp,
                        lensHeight = 8.dp,
                        lensAmount = 16.dp,
                        shadowRadius = 8.dp,
                        shadowAlpha = 0.10f,
                        innerSheenAlpha = 0.10f,
                        interactionSource = backInteraction
                    )
            ) {
                Box(
                    modifier = Modifier.size(34.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = EchoIcons.ArrowLeft,
                        contentDescription = "返回",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = title,
                color = tokens.textPrimary,
                fontSize = if (tokens.isLiquidGlass) 16.5.sp else 18.sp,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (trailingActions != null) {
                if (tokens.isLiquidGlass) {
                    Row(
                        modifier = Modifier
                            .echoLiquidGlass(
                                cornerRadius = 17.dp,
                                enabled = true,
                                tintAlpha = 0.42f,
                                blurRadius = 12.dp,
                                lensHeight = 10.dp,
                                lensAmount = 20.dp,
                                shadowRadius = 8.dp
                            )
                            .padding(horizontal = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        content = trailingActions
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        content = trailingActions
                    )
                }
            }
        }
        Box(
            modifier = if (scrollable) {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .verticalFadingEdge(topFade = if (tokens.isLiquidGlass) 14.dp else 0.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(top = if (tokens.isLiquidGlass) 10.dp else 2.dp)
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            }
        ) {
            content()
        }
    }
}

@Composable
private fun NotificationDetailTopActions(
    item: NotificationEntity,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onToggleStar: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    if (tokens.isLiquidGlass) {
        if (!item.isClipboard) {
            val muteInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onToggleMute,
                interactionSource = muteInteraction,
                modifier = Modifier
                    .size(34.dp)
                    .echoGelPress(muteInteraction)
            ) {
                Icon(
                    imageVector = EchoIcons.BellOff,
                    contentDescription = if (isMuted) "恢复记录" else "不再记录此应用",
                    tint = if (isMuted) tokens.amber else tokens.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        val starInteraction = remember { MutableInteractionSource() }
        IconButton(
            onClick = onToggleStar,
            interactionSource = starInteraction,
            modifier = Modifier
                .size(34.dp)
                .echoGelPress(starInteraction)
        ) {
            Icon(
                imageVector = if (item.isStarred) EchoIcons.StarFilled else EchoIcons.StarOutline,
                contentDescription = "标星",
                tint = if (item.isStarred) tokens.amber else tokens.textSecondary,
                modifier = Modifier.size(17.dp)
            )
        }
        val delInteraction = remember { MutableInteractionSource() }
        IconButton(
            onClick = onDelete,
            interactionSource = delInteraction,
            modifier = Modifier
                .size(34.dp)
                .echoGelPress(delInteraction)
        ) {
            Icon(
                imageVector = EchoIcons.Trash,
                contentDescription = "删除",
                tint = tokens.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
        return
    }
    if (!item.isClipboard) {
        Surface(
            onClick = onToggleMute,
            color = tokens.bgSurface,
            shape = CircleShape,
            border = BorderStroke(0.75.dp, tokens.borderHairline)
        ) {
            Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = EchoIcons.BellOff,
                    contentDescription = if (isMuted) "恢复记录" else "不再记录此应用",
                    tint = if (isMuted) tokens.amber else tokens.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
    Surface(
        onClick = onToggleStar,
        color = tokens.bgSurface,
        shape = CircleShape,
        border = BorderStroke(0.75.dp, tokens.borderHairline)
    ) {
        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (item.isStarred) EchoIcons.StarFilled else EchoIcons.StarOutline,
                contentDescription = "标星",
                tint = if (item.isStarred) tokens.amber else tokens.textSecondary,
                modifier = Modifier.size(17.dp)
            )
        }
    }
    Surface(
        onClick = onDelete,
        color = tokens.bgSurface,
        shape = CircleShape,
        border = BorderStroke(0.75.dp, tokens.borderHairline)
    ) {
        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = EchoIcons.Trash,
                contentDescription = "删除",
                tint = tokens.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun FullscreenImageDialog(
    relativePath: String?,
    onDismiss: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val view = LocalView.current
    val echoToast = LocalEchoToast.current
    val scope = rememberCoroutineScope()
    var lastPath by remember { mutableStateOf<String?>(null) }
    if (relativePath != null) {
        lastPath = relativePath
    }
    val activePath = relativePath ?: lastPath
    val bitmap by produceState<ImageBitmap?>(initialValue = null, activePath) {
        value = if (activePath == null) null else withContext(Dispatchers.IO) {
            val file = NotificationMediaStore.resolveFile(context, activePath) ?: return@withContext null
            NotificationMediaStore.decodeSampledBitmap(file, maxEdge = 1800)?.asImageBitmap()
        }
    }

    val zoomAnim = remember { Animatable(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val dragDismissY = remember { Animatable(0f) }

    LaunchedEffect(relativePath) {
        if (relativePath != null) {
            zoomAnim.snapTo(1f)
            offset = Offset.Zero
            dragDismissY.snapTo(0f)
        }
    }

    val useGlassViewer = tokens.isLiquidGlass &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        LocalLiquidGlassBackdrop.current != null

    val viewerContent: @Composable () -> Unit = {
        val currentPath = activePath
        val dampedY = EchoMotion.rubberBand(dragDismissY.value, 900f, coeff = 0.65f)
        val dragProgress = (abs(dragDismissY.value) / 520f).coerceIn(0f, 1f)
        val dragScale = 1f - 0.18f * dragProgress
        val dragAlpha = (1f - 0.72f * dragProgress).coerceIn(0.25f, 1f)
        val backdropColor = when {
            useGlassViewer -> Color(0xECEEF2F8).copy(alpha = 0.92f * dragAlpha)
            else -> tokens.bgCanvas.copy(alpha = 0.96f * dragAlpha)
        }
        val controlFg = tokens.textPrimary
        val controlBg = if (useGlassViewer) Color.Transparent else tokens.bgSurface
        val saveInteraction = remember { MutableInteractionSource() }
        val closeInteraction = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            scope.launch {
                                val target = if (zoomAnim.value > 1.25f) 1f else 2.2f
                                if (target == 1f) offset = Offset.Zero
                                zoomAnim.animateTo(target, EchoMotion.spatialDefault())
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    val velocityTracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = { velocityTracker.resetTracking() },
                        onDragEnd = {
                            if (zoomAnim.value > 1.02f) return@detectVerticalDragGestures
                            val vy = velocityTracker.calculateVelocity().y
                            val projected = dragDismissY.value + EchoMotion.project(vy, 0.992f)
                            if (abs(projected) > 160f || abs(dragDismissY.value) > 140f) {
                                EchoHaptics.confirm(view)
                                val flyTarget = (if (projected >= 0f) 1f else -1f) * 920f
                                scope.launch {
                                    dragDismissY.animateTo(flyTarget, EchoMotion.spatialExit(), initialVelocity = vy)
                                    onDismiss()
                                }
                            } else {
                                if (abs(dragDismissY.value) > 40f) {
                                    EchoHaptics.rubberBandBounce(view)
                                }
                                scope.launch {
                                    dragDismissY.animateTo(0f, EchoMotion.spatialDefault())
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                dragDismissY.animateTo(0f, EchoMotion.spatialDefault())
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            if (zoomAnim.value > 1.02f) return@detectVerticalDragGestures
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            scope.launch {
                                dragDismissY.snapTo(dragDismissY.value + dragAmount)
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (zoomAnim.value * zoom).coerceIn(1f, 4f)
                        scope.launch { zoomAnim.snapTo(nextScale) }
                        offset = if (nextScale > 1.01f) offset + pan else Offset.Zero
                    }
                }
        ) {
            val currentBitmap = bitmap
            if (currentBitmap != null) {
                val effectiveScale = zoomAnim.value * dragScale
                Image(
                    bitmap = currentBitmap,
                    contentDescription = "通知大图预览",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 28.dp)
                        .graphicsLayer {
                            scaleX = effectiveScale
                            scaleY = effectiveScale
                            translationX = offset.x
                            translationY = offset.y + dampedY
                        }
                        .clip(echoG2Shape(16.dp))
                )
            } else {
                Text(
                    text = "图片加载中…",
                    color = tokens.textMuted,
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .graphicsLayer { alpha = dragAlpha },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        EchoHaptics.tick(view)
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                runCatching {
                                    val path = currentPath ?: return@runCatching false
                                    val srcFile = NotificationMediaStore.resolveFile(context, path) ?: return@runCatching false
                                    val values = ContentValues().apply {
                                        put(MediaStore.Images.Media.DISPLAY_NAME, "Echo_${System.currentTimeMillis()}.jpg")
                                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Echo")
                                        }
                                    }
                                    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
                                    val stream = context.contentResolver.openOutputStream(uri)
                                    if (stream == null) {
                                        runCatching { context.contentResolver.delete(uri, null, null) }
                                        return@runCatching false
                                    }
                                    try {
                                        stream.use { out ->
                                            srcFile.inputStream().use { inp -> inp.copyTo(out) }
                                        }
                                    } catch (t: Throwable) {
                                        runCatching { context.contentResolver.delete(uri, null, null) }
                                        throw t
                                    }
                                    true
                                }.getOrDefault(false)
                            }
                            if (ok) {
                                echoToast.show("已保存到相册", EchoToastKind.SUCCESS)
                            } else {
                                echoToast.show("保存失败", EchoToastKind.WARNING)
                            }
                        }
                    },
                    interactionSource = saveInteraction,
                    color = controlBg,
                    shape = CircleShape,
                    border = if (useGlassViewer) null else BorderStroke(0.75.dp, tokens.borderHairline),
                    modifier = Modifier
                        .echoLiquidGlass(
                            cornerRadius = 20.dp,
                            enabled = useGlassViewer,
                            tintAlpha = 0.34f,
                            blurRadius = 6.dp,
                            lensHeight = 10.dp,
                            lensAmount = 20.dp,
                            shadowRadius = 10.dp,
                            shadowAlpha = 0.08f,
                            interactionSource = saveInteraction
                        )
                ) {
                    Text(
                        text = "保存",
                        color = controlFg,
                        fontSize = 13.sp,
                        fontFamily = EchoUiZhFontFamily,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
                    )
                }
                Surface(
                    onClick = onDismiss,
                    interactionSource = closeInteraction,
                    color = controlBg,
                    shape = CircleShape,
                    border = if (useGlassViewer) null else BorderStroke(0.75.dp, tokens.borderHairline),
                    modifier = Modifier
                        .echoLiquidGlass(
                            cornerRadius = 18.dp,
                            enabled = useGlassViewer,
                            tintAlpha = 0.34f,
                            blurRadius = 6.dp,
                            lensHeight = 10.dp,
                            lensAmount = 20.dp,
                            shadowRadius = 10.dp,
                            shadowAlpha = 0.08f,
                            interactionSource = closeInteraction
                        )
                ) {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = EchoIcons.Close,
                            contentDescription = "关闭预览",
                            tint = controlFg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (useGlassViewer) {
        PredictiveBackHandler(enabled = relativePath != null) { progressFlow ->
        try {
            progressFlow.collect { }
            onDismiss()
        } catch (_: CancellationException) {
        }
    }
        AnimatedVisibility(
            visible = relativePath != null,
            enter = fadeIn(EchoMotion.effectsDefault()) + scaleIn(EchoMotion.spatialDefault(), initialScale = 0.92f),
            exit = fadeOut(EchoMotion.effectsFast()) + scaleOut(EchoMotion.spatialExit(), targetScale = 0.94f),
            modifier = Modifier.fillMaxSize()
        ) {
            viewerContent()
        }
    } else if (relativePath != null) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            viewerContent()
        }
    }
}

private val echoThumbnailCache = android.util.LruCache<String, ImageBitmap>(32)

@Composable
private fun NotificationThumbnail(
    relativePath: String,
    maxHeightDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val cachedBitmap = remember(relativePath) { echoThumbnailCache.get(relativePath) }
    val bitmap by produceState<ImageBitmap?>(initialValue = cachedBitmap, relativePath) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            val file = NotificationMediaStore.resolveFile(context, relativePath) ?: return@withContext null
            NotificationMediaStore.decodeSampledBitmap(file, maxEdge = 640)?.asImageBitmap()?.also {
                echoThumbnailCache.put(relativePath, it)
            }
        }
    }

    val bmp = bitmap ?: return
    Box(
        modifier = modifier
            .widthIn(max = 300.dp)
            .fillMaxWidth()
            .heightIn(max = maxHeightDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.bgSubtle)
            .border(0.5.dp, tokens.borderHairline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Image(
            bitmap = bmp,
            contentDescription = "通知图片预览",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeightDp.dp)
        )
    }
}

@Composable
private fun MutedAppsSheet(
    mutedApps: List<MutedAppEntity>,
    applyNavPadding: Boolean = true,
    onUnmute: (MutedAppEntity) -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyNavPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "已屏蔽应用规则",
            color = tokens.textPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        if (mutedApps.isEmpty()) {
            Text(
                text = "暂无屏蔽规则。长按通知卡片或点「···」展开详情后可一键屏蔽对应应用。",
                color = tokens.textMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            mutedApps.forEach { app ->
                Surface(
                    color = tokens.bgSubtle,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.5.dp, tokens.borderHairline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AppIconBadge(packageName = app.packageName, appName = app.appName, sizeDp = 28)
                            Column {
                                Text(app.appName, color = tokens.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(app.packageName, color = tokens.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Surface(
                            onClick = { onUnmute(app) },
                            color = tokens.accentSoft,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "恢复记录",
                                color = tokens.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationDetailSheet(
    item: NotificationEntity,
    isMuted: Boolean,
    threadCount: Int,
    onOpenThread: () -> Unit,
    onCreateRuleFromItem: () -> Unit,
    onDismiss: () -> Unit,
    onDirectJump: () -> Unit,
    onOpenImage: (String) -> Unit,
    onToggleMute: () -> Unit,
    onToggleStar: () -> Unit,
    onTogglePickedUp: () -> Unit,
    onDelete: () -> Unit,
    showInlineHeaderActions: Boolean = false
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val echoToast = LocalEchoToast.current
    val haptic = LocalHapticFeedback.current
    var copiedFull by remember(item.id) { mutableStateOf(false) }
    val hasDirect = remember(item.id) { PendingIntentCache.hasDirectIntent(item.id) }
    val categoryLabel = remember(item.category) { AppCategory.fromCode(item.category).label }

    LaunchedEffect(copiedFull) {
        if (copiedFull) {
            delay(1500)
            copiedFull = false
        }
    }

    val fullTime = remember(item.timestamp) {
        val nowCal = java.util.Calendar.getInstance()
        val itemCal = java.util.Calendar.getInstance().apply { timeInMillis = item.timestamp }
        val pattern = if (nowCal.get(java.util.Calendar.YEAR) == itemCal.get(java.util.Calendar.YEAR)) {
            "MM-dd HH:mm"
        } else {
            "yyyy-MM-dd HH:mm"
        }
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(item.timestamp))
    }

    // Trim redundant "Title: " prefix in body display when Android notifications repeat the title verbatim
    val displayBody = remember(item.title, item.content) {
        val raw = item.content.trim()
        val t = item.title.trim()
        if (t.isNotEmpty() && raw.startsWith(t) && raw.length > t.length) {
            val rest = raw.substring(t.length).trimStart()
            when {
                rest.startsWith("：") -> rest.drop(1).trimStart()
                rest.startsWith(":") -> rest.drop(1).trimStart()
                else -> raw
            }
        } else {
            raw
        }
    }

    val cachedActions = remember(item.id) { NotificationActionCache.get(item.id) }
    val replyAction = remember(cachedActions) { cachedActions.firstOrNull { it.remoteInput != null } }
    val buttonActions = remember(cachedActions) { cachedActions.filter { it.remoteInput == null } }
    var replyDraft by remember(item.id) { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppIconBadge(packageName = item.packageName, appName = item.appName, sizeDp = 36)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.appName,
                        color = tokens.textPrimary,
                        fontSize = 14.5.sp,
                        fontFamily = EchoUiZhFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$categoryLabel · $fullTime",
                        color = tokens.textMuted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showInlineHeaderActions) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NotificationDetailTopActions(
                            item = item,
                            isMuted = isMuted,
                            onToggleMute = onToggleMute,
                            onToggleStar = onToggleStar,
                            onDelete = onDelete
                        )
                    }
                }
            }

            // Unified Pure Arc white content card (title + image + body + native notification actions)
            Surface(
                color = tokens.bgSurface,
                shape = RoundedCornerShape(20.dp),
                border = arcGlassBorder(tokens),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (item.title.isNotBlank()) {
                            SelectionContainer {
                                Text(
                                    text = item.title,
                                    color = tokens.textPrimary,
                                    fontSize = 16.5.sp,
                                    fontFamily = EchoUiZhFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 23.sp
                                )
                            }
                        }

                        if (item.imagePath != null) {
                            NotificationThumbnail(
                                relativePath = item.imagePath,
                                maxHeightDp = 240,
                                onClick = { onOpenImage(item.imagePath) }
                            )
                        }

                        SelectionContainer {
                            Text(
                                text = displayBody.ifEmpty { "(无正文内容)" },
                                color = tokens.textPrimary.copy(alpha = 0.90f),
                                fontSize = 14.5.sp,
                                lineHeight = 22.5.sp
                            )
                        }
                    }

                    if (buttonActions.isNotEmpty()) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = tokens.borderHairline,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Text(
                            text = "原通知按钮",
                            color = tokens.textMuted,
                            fontSize = 11.sp,
                            fontFamily = EchoUiZhFontFamily,
                            modifier = Modifier.padding(start = 16.dp, top = 8.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            buttonActions.forEach { act ->
                                Surface(
                                    onClick = {
                                        val ok = NotificationActionCache.triggerAction(act)
                                        if (!ok) {
                                            echoToast.show("原通知动作已过期")
                                        }
                                    },
                                    color = tokens.bgSubtle,
                                    shape = CircleShape,
                                    border = BorderStroke(0.5.dp, tokens.borderHairline)
                                ) {
                                    Text(
                                        text = act.title,
                                        color = tokens.textPrimary,
                                        fontSize = 12.sp,
                                        fontFamily = EchoUiZhFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (item.otpCode != null) {
                Surface(
                    onClick = {
                        copyToClipboard(context, item.otpCode)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        echoToast.show("已复制验证码 ${item.otpCode}")
                    },
                    color = tokens.bgSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, tokens.textPrimary.copy(alpha = 0.20f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 15.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("验证码", color = tokens.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = item.otpCode,
                            color = tokens.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }

            if (item.pickupCode != null) {
                Surface(
                    onClick = onTogglePickedUp,
                    color = tokens.bgSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, tokens.amber.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 15.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (item.isPickedUp) "已标记取件" else "取件码",
                                color = tokens.textMuted,
                                fontSize = 11.5.sp
                            )
                            Text(
                                text = item.pickupCode,
                                color = tokens.textPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = if (item.isPickedUp) "取消标记" else "标记已取",
                            color = tokens.accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (!item.isClipboard && threadCount >= 2 && item.category != AppCategory.SYSTEM.code) {
                Surface(
                    onClick = onOpenThread,
                    color = tokens.bgSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, tokens.borderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "查看同会话上下文",
                            color = tokens.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "共 $threadCount 条 ›",
                            color = tokens.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            if (replyAction != null) {
                Surface(
                    color = tokens.bgSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.75.dp, tokens.borderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (replyDraft.isEmpty()) {
                                Text("直接快捷回复（无需打开原应用）…", color = tokens.textMuted, fontSize = 13.5.sp)
                            }
                            BasicTextField(
                                value = replyDraft,
                                onValueChange = { replyDraft = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = tokens.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontFamily = EchoUiZhFontFamily
                                ),
                                cursorBrush = SolidColor(tokens.accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Surface(
                            onClick = {
                                if (replyDraft.isNotBlank()) {
                                    val ok = NotificationActionCache.sendReply(context, replyAction, replyDraft)
                                    if (ok) {
                                        echoToast.show("快捷回复已发送")
                                        replyDraft = ""
                                    } else {
                                        echoToast.show("快捷回复通道已过期，请直接打开原对话")
                                    }
                                }
                            },
                            color = tokens.accent,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "发送",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (!item.isClipboard) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val restoreInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            val ok = AlertDispatcher.restoreToShade(context, item)
                            echoToast.show(
                                if (ok) "已重新挂回系统通知栏" else "请先在系统设置中开启 Echo 通知权限"
                            )
                        },
                        interactionSource = restoreInteraction,
                        color = tokens.bgSurface,
                        shape = CircleShape,
                        border = BorderStroke(0.75.dp, tokens.borderHairline),
                        modifier = Modifier.echoGelPress(restoreInteraction)
                    ) {
                        Text(
                            text = "挂回通知栏",
                            color = tokens.textSecondary,
                            fontSize = 12.sp,
                            fontFamily = EchoUiZhFontFamily,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                    val ruleInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onCreateRuleFromItem,
                        interactionSource = ruleInteraction,
                        color = tokens.bgSurface,
                        shape = CircleShape,
                        border = BorderStroke(0.75.dp, tokens.borderHairline),
                        modifier = Modifier.echoGelPress(ruleInteraction)
                    ) {
                        Text(
                            text = "为这类通知建规则",
                            color = tokens.textSecondary,
                            fontSize = 12.sp,
                            fontFamily = EchoUiZhFontFamily,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Pinned bottom action bar
        if (!tokens.isLiquidGlass) {
            HorizontalDivider(thickness = 0.5.dp, color = tokens.borderHairline)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val copyInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = {
                    copyToClipboard(context, item.content)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    copiedFull = true
                },
                interactionSource = copyInteraction,
                color = when {
                    copiedFull -> tokens.greenSoft
                    tokens.isLiquidGlass -> Color.Transparent
                    else -> tokens.bgSurface
                },
                shape = CircleShape,
                border = if (tokens.isLiquidGlass && !copiedFull) null else BorderStroke(0.75.dp, tokens.borderHairline),
                modifier = Modifier
                    .weight(1f)
                    .echoLiquidGlass(
                        cornerRadius = 24.dp,
                        enabled = tokens.isLiquidGlass && !copiedFull,
                        tintAlpha = 0.24f,
                        blurRadius = 6.dp,
                        lensHeight = 12.dp,
                        lensAmount = 24.dp,
                        shadowRadius = 10.dp,
                        shadowAlpha = 0.11f,
                        innerSheenAlpha = 0.10f,
                        interactionSource = copyInteraction
                    )
                    .echoGelPress(copyInteraction)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (copiedFull) EchoIcons.Check else EchoIcons.Copy,
                        contentDescription = null,
                        tint = if (copiedFull) tokens.green else tokens.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (copiedFull) "已复制全文" else "复制全文",
                        color = if (copiedFull) tokens.green else tokens.textPrimary,
                        fontSize = 13.5.sp,
                        fontFamily = EchoUiZhFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!item.isClipboard) {
                val jumpInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onDirectJump,
                    interactionSource = jumpInteraction,
                    color = tokens.textPrimary,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .echoGelPress(jumpInteraction)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = EchoIcons.ExternalLink,
                            contentDescription = null,
                            tint = tokens.bgSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val isConversationJump = hasDirect && (item.category == AppCategory.SOCIAL.code || replyAction != null)
                        Text(
                            text = if (isConversationJump) "直达原对话" else "打开原应用",
                            color = tokens.bgSurface,
                            fontSize = 13.5.sp,
                            fontFamily = EchoUiZhFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconBadge(packageName: String, appName: String, sizeDp: Int) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val cached = remember(packageName) { iconCache.get(packageName) }
    val bitmap by produceState<ImageBitmap?>(initialValue = cached, key1 = packageName) {
        if (value != null || missingIconPackages.contains(packageName)) return@produceState
        val loaded = withContext(Dispatchers.IO) {
            try {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                drawableToBitmap(drawable)?.asImageBitmap()
            } catch (_: Throwable) {
                null
            }
        }
        if (loaded != null) {
            iconCache.put(packageName, loaded)
            value = loaded
        } else {
            if (missingIconPackages.size > 128) missingIconPackages.clear()
            missingIconPackages.add(packageName)
        }
    }

    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = appName,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
                .background(tokens.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = appName.take(1).uppercase(),
                color = tokens.accent,
                fontSize = (sizeDp * 0.42f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun drawableToBitmap(drawable: Drawable): Bitmap? {
    if (drawable is BitmapDrawable) {
        val src = drawable.bitmap
        if (src != null && !src.isRecycled && src.width > 0 && src.height > 0) {
            if (src.width <= 128 && src.height <= 128) {
                return src.copy(Bitmap.Config.ARGB_8888, false)
            }
            val scale = 128f / maxOf(src.width, src.height)
            return Bitmap.createScaledBitmap(
                src,
                (src.width * scale).toInt().coerceAtLeast(1),
                (src.height * scale).toInt().coerceAtLeast(1),
                true
            )
        }
    }
    val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
    val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
    val bmp = Bitmap.createBitmap(w.coerceAtMost(128), h.coerceAtMost(128), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}

@Composable
private fun PermissionOnboardingScreen(
    onGrantPermission: () -> Unit,
    onSkipToBrowse: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    var attemptedGrant by remember { mutableStateOf(false) }
    var showRestrictedTip by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<AboutDoc?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 380.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = arcGlassBorder(tokens),
                shadowElevation = if (!tokens.isDark) 4.dp else 0.dp,
                modifier = Modifier.size(72.dp)
            ) {
                Image(
                    painter = painterResource(id = top.uxjl.echo.R.drawable.ic_icon_preview_default),
                    contentDescription = "Echo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)) {
                        append("欢迎使用 ")
                    }
                    withStyle(SpanStyle(fontFamily = EchoBrandFontFamily, fontWeight = FontWeight.Medium)) {
                        append("Echo")
                    }
                },
                color = tokens.textPrimary,
                fontSize = 27.sp,
                letterSpacing = (-0.3).sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "静默归档通知，提取验证码和账单。\n通知和本机应用信息仅用于本地归类过滤，默认仅存于本机。",
                color = tokens.textSecondary,
                fontSize = 13.5.sp,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            Spacer(modifier = Modifier.height(34.dp))

            Surface(
                onClick = {
                    attemptedGrant = true
                    onGrantPermission()
                },
                color = tokens.textPrimary,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "开启通知使用权",
                    color = tokens.bgSurface,
                    fontSize = 15.5.sp,
                    fontFamily = EchoUiZhFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "稍后设置",
                color = tokens.textSecondary,
                fontSize = 14.sp,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onSkipToBrowse)
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "隐私政策",
                    color = tokens.textMuted,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { activeLegalDoc = AboutDoc.PRIVACY }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
                Text("·", color = tokens.textMuted, fontSize = 12.sp)
                Text(
                    text = "使用条款",
                    color = tokens.textMuted,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { activeLegalDoc = AboutDoc.TERMS }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }

            if (attemptedGrant) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (showRestrictedTip) "收起受限设置说明" else "开关呈灰色无法开启？",
                    color = tokens.textMuted,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showRestrictedTip = !showRestrictedTip }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )

                AnimatedVisibility(
                    visible = showRestrictedTip,
                    enter = expandVertically(EchoMotion.spatialDefault()) + fadeIn(EchoMotion.effectsFast()),
                    exit = shrinkVertically(EchoMotion.spatialExit()) + fadeOut(EchoMotion.effectsFast())
                ) {
                    Surface(
                        color = tokens.bgSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = arcGlassBorder(tokens),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Android 13 及以上系统会限制侧载应用开启敏感权限。前往 Echo 应用详情，轻点右上角菜单并选择「允许受限设置」，验证后即可开启。",
                                color = tokens.textSecondary,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp
                            )
                            Text(
                                text = "前往 Echo 应用详情",
                                color = tokens.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val detailsIntent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        ).apply {
                                            if (context !is android.app.Activity) {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        }
                                        runCatching { context.startActivity(detailsIntent) }
                                    }
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        activeLegalDoc?.let { doc ->
            Dialog(
                onDismissRequest = { activeLegalDoc = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                val docScroll = rememberScrollState()
                Surface(
                    color = tokens.bgSurface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(0.75.dp, tokens.borderHairline),
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .widthIn(max = 460.dp)
                        .heightIn(max = 580.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = doc.title,
                                color = tokens.textPrimary,
                                fontSize = 17.5.sp,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                onClick = { activeLegalDoc = null },
                                color = tokens.bgSubtle,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "关闭",
                                    color = tokens.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontFamily = EchoUiZhFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = tokens.borderHairline)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalFadingEdge(
                                    topFade = if (docScroll.canScrollBackward) 16.dp else 0.dp,
                                    bottomFade = if (docScroll.canScrollForward) 24.dp else 0.dp
                                )
                                .verticalScroll(docScroll)
                                .padding(top = 2.dp, bottom = 8.dp)
                        ) {
                            AboutDocumentView(doc = doc, framed = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionBanner(onGrant: () -> Unit) {
    val tokens = LocalUxjlTokens.current
    Surface(
        color = tokens.bgSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.5.dp, tokens.borderHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("需要开启通知使用权", color = tokens.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("仅在本地记录通知与验证码，不上传任何数据", color = tokens.textMuted, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(onClick = onGrant, color = tokens.accent, shape = when { tokens.isLiquidGlass -> CircleShape; tokens.isDark -> RoundedCornerShape(8.dp); else -> RoundedCornerShape(6.dp) }) {
                Text(
                    text = "去开启",
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

private enum class LiquidCardFocusState { NONE, FOCUSED, ABOVE_FOCUSED, BELOW_FOCUSED }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotificationCard(
    item: NotificationEntity,
    tapToOpenApp: Boolean,
    isSelected: Boolean = false,
    isParallelMode: Boolean = false,
    isFirstInGroup: Boolean = true,
    isLastInGroup: Boolean = true,
    onOpenDetail: () -> Unit,
    onDirectJump: () -> Unit,
    onOpenImage: (String) -> Unit,
    onToggleStar: () -> Unit,
    onTogglePickedUp: () -> Unit,
    onDelete: () -> Unit,
    onLongPress: () -> Unit = onOpenDetail,
    onLongPressWithBounds: ((Rect?) -> Unit)? = null,
    liquidFocusState: LiquidCardFocusState = LiquidCardFocusState.NONE,
    onLiquidPressChange: (Boolean) -> Unit = {},
    isHiddenForOverlay: Boolean = false,
    isOverlayPreview: Boolean = false
) {
    val tokens = LocalUxjlTokens.current
    val glassTuning = LocalSpatialGlassTuning.current
    var cardBounds by remember { mutableStateOf<Rect?>(null) }
    val context = LocalContext.current
    val echoToast = LocalEchoToast.current
    val haptic = LocalHapticFeedback.current
    var copiedOtp by remember(item.id) { mutableStateOf(false) }
    val categoryLabel = remember(item.category) { AppCategory.fromCode(item.category).label }

    LaunchedEffect(copiedOtp) {
        if (copiedOtp) {
            delay(1600)
            copiedOtp = false
        }
    }

    val timeStr = remember(item.timestamp) {
        formatCardTimestamp(item.timestamp)
    }

    val view = LocalView.current
    val isLiquidFocused = tokens.isLiquidGlass && liquidFocusState == LiquidCardFocusState.FOCUSED
    val isAboveFocused = tokens.isLiquidGlass && liquidFocusState == LiquidCardFocusState.ABOVE_FOCUSED
    val isBelowFocused = tokens.isLiquidGlass && liquidFocusState == LiquidCardFocusState.BELOW_FOCUSED
    // Effects spring (bounce = 0f) for layout padding, corners, and elevation: prevents negative-Dp crash & jitter.
    val layoutSplitSpec = EchoMotion.appleSpring<Dp>(durationSec = 0.30f, bounce = 0f)
    // Spatial spring (subtle bounce) strictly for GPU graphicsLayer scale & repel translation.
    val repelSpec = EchoMotion.appleSpring<Dp>(durationSec = 0.32f, bounce = 0.18f)
    // Apple iOS 26 insetGrouped style: seamless unified sheet at rest, liquid split on press/long-press.
    val restInnerCorner = 0.dp
    val restInnerGap = 0.dp
    val topCorner by animateDpAsState(
        targetValue = if (isFirstInGroup || isLiquidFocused || isBelowFocused) tokens.containerCorner else restInnerCorner,
        animationSpec = layoutSplitSpec,
        label = "card_top_corner"
    )
    val bottomCorner by animateDpAsState(
        targetValue = if (isLastInGroup || isLiquidFocused || isAboveFocused) tokens.containerCorner else restInnerCorner,
        animationSpec = layoutSplitSpec,
        label = "card_bottom_corner"
    )
    val topGap by animateDpAsState(
        targetValue = when {
            isFirstInGroup -> 0.dp
            isLiquidFocused -> 9.dp
            else -> restInnerGap
        },
        animationSpec = layoutSplitSpec,
        label = "card_top_gap"
    )
    val bottomGap by animateDpAsState(
        targetValue = when {
            isLastInGroup -> 0.dp
            isLiquidFocused -> 9.dp
            else -> restInnerGap
        },
        animationSpec = layoutSplitSpec,
        label = "card_bottom_gap"
    )
    // Apple iOS 26 coiled-spring physics: compress slightly inward (0.982x) while pressed in-list
    // so it NEVER clips LazyColumn horizontal bounds, then pop outward (1.018x) in full-screen Overlay.
    val liquidScale by animateFloatAsState(
        targetValue = if (isLiquidFocused && !isOverlayPreview) 0.982f else 1f,
        animationSpec = EchoMotion.effectsFast(),
        label = "card_liquid_scale"
    )
    val liquidRepelY by animateDpAsState(
        targetValue = when {
            isAboveFocused -> (-4).dp
            isBelowFocused -> 4.dp
            else -> 0.dp
        },
        animationSpec = repelSpec,
        label = "card_liquid_repel"
    )
    val liquidElevation by animateDpAsState(
        targetValue = if (isOverlayPreview) 24.dp else 0.dp,
        animationSpec = EchoMotion.effectsFast(),
        label = "card_liquid_elev"
    )

    val safeTopCorner = topCorner.coerceAtLeast(0.dp)
    val safeBottomCorner = bottomCorner.coerceAtLeast(0.dp)
    val safeTopGap = topGap.coerceAtLeast(0.dp)
    val safeBottomGap = bottomGap.coerceAtLeast(0.dp)
    val safeElevation = liquidElevation.coerceAtLeast(0.dp)

    val rowShape = RoundedCornerShape(
        topStart = safeTopCorner,
        topEnd = safeTopCorner,
        bottomStart = safeBottomCorner,
        bottomEnd = safeBottomCorner
    )
    val surfaceBg = when {
        isSelected -> tokens.bgSubtle
        isOverlayPreview || isLiquidFocused -> Color.White.copy(alpha = (glassTuning.cardAlpha + 0.13f).coerceIn(0.92f, 0.98f))
        tokens.isLiquidGlass -> Color.White.copy(alpha = glassTuning.cardAlpha.coerceIn(0.45f, 0.98f))
        else -> tokens.bgSurface
    }
    val borderCol = tokens.borderHairline
    val topHighlight = when {
        tokens.isDark -> tokens.borderSpecularTop
        tokens.isLiquidGlass -> Color.White.copy(alpha = 0.95f)
        else -> tokens.borderHairline
    }
    val cardInteraction = remember { MutableInteractionSource() }
    val isCardPressed by cardInteraction.collectIsPressedAsState()
    LaunchedEffect(isCardPressed, tokens.isLiquidGlass, isOverlayPreview) {
        if (!isOverlayPreview && tokens.isLiquidGlass && isCardPressed) {
            delay(80L)
            EchoHaptics.tick(view)
            onLiquidPressChange(true)
        } else if (!isOverlayPreview) {
            onLiquidPressChange(false)
        }
    }

    Surface(
        color = surfaceBg,
        shape = rowShape,
        border = if (tokens.isLiquidGlass && (isOverlayPreview || isLiquidFocused)) {
            BorderStroke(
                width = 0.85.dp,
                color = Color.White.copy(alpha = 0.96f)
            )
        } else null,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isHiddenForOverlay) 0f else 1f)
            .zIndex(if (isLiquidFocused || isOverlayPreview) 2f else 0f)
            .padding(top = safeTopGap, bottom = safeBottomGap)
            .onGloballyPositioned { coords ->
                if (!isOverlayPreview) {
                    cardBounds = coords.boundsInRoot()
                }
            }
            .graphicsLayer {
                scaleX = if (isOverlayPreview) 1.012f else liquidScale
                scaleY = if (isOverlayPreview) 1.012f else liquidScale
                translationY = if (isOverlayPreview) 0f else liquidRepelY.toPx()
            }
            .then(
                if (tokens.isLiquidGlass && safeElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = safeElevation,
                        shape = rowShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.24f)
                    )
                } else Modifier
            )
            .clip(rowShape)
            .drawBehind {
                if (tokens.isLiquidGlass) {
                    if (isFirstInGroup || isLiquidFocused || isBelowFocused || isOverlayPreview) {
                        val sheenHeight = 1.8.dp.toPx()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isLiquidFocused || isOverlayPreview) 0.88f else 0.62f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = sheenHeight
                            )
                        )
                    }
                } else {
                    val strokePx = 0.75.dp.toPx()
                    drawLine(borderCol, Offset(0f, 0f), Offset(0f, size.height), strokePx)
                    drawLine(borderCol, Offset(size.width - strokePx / 2f, 0f), Offset(size.width - strokePx / 2f, size.height), strokePx)
                    if (isFirstInGroup) {
                        drawLine(topHighlight, Offset(0f, strokePx / 2f), Offset(size.width, strokePx / 2f), strokePx)
                    }
                    if (isLastInGroup) {
                        drawLine(borderCol, Offset(0f, size.height - strokePx / 2f), Offset(size.width, size.height - strokePx / 2f), strokePx)
                    }
                }
            }
            .then(if (tokens.isLiquidGlass) Modifier else Modifier.echoGelPress(cardInteraction))
            .combinedClickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = {
                    if (!item.isClipboard && tapToOpenApp) {
                        onDirectJump()
                    } else {
                        onOpenDetail()
                    }
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (onLongPressWithBounds != null) {
                        onLongPressWithBounds(cardBounds)
                    } else {
                        onLongPress()
                    }
                }
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Box(
                        modifier = if (isParallelMode && !item.isClipboard) {
                            Modifier.clickable(onClick = onDirectJump)
                        } else {
                            Modifier
                        }
                    ) {
                        AppIconBadge(packageName = item.packageName, appName = item.appName, sizeDp = 36)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = item.title,
                                color = tokens.textPrimary,
                                fontSize = 15.sp,
                                fontFamily = EchoBrandFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (item.isStarred) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onToggleStar),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = EchoIcons.StarFilled,
                                        contentDescription = "已标星",
                                        tint = tokens.amber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = timeStr,
                                color = tokens.textMuted,
                                fontSize = 11.5.sp,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                        }
                        Text(
                            text = "${item.appName} · $categoryLabel",
                            color = tokens.textMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (item.wasFiltered && !item.matchedRuleName.isNullOrBlank()) {
                    Surface(
                        color = tokens.amberSoft,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.5.dp, tokens.amber.copy(alpha = 0.24f)),
                        modifier = Modifier.padding(start = 47.dp)
                    ) {
                        Text(
                            text = "已自动划掉 · ${item.matchedRuleName}",
                            color = tokens.amber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                        )
                    }
                }

                if (item.imagePath != null) {
                    Box(modifier = Modifier.padding(start = 47.dp)) {
                        NotificationThumbnail(
                            relativePath = item.imagePath,
                            maxHeightDp = 176,
                            onClick = { onOpenImage(item.imagePath) }
                        )
                    }
                }

                if (item.billAmountCents != null) {
                    val isIncome = item.billType == "INCOME"
                    Surface(
                        color = if (isIncome) tokens.greenSoft else tokens.bgSubtle,
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(0.75.dp, if (isIncome) tokens.green.copy(alpha = 0.28f) else tokens.borderHairline),
                        modifier = Modifier.padding(start = 47.dp)
                    ) {
                        Text(
                            text = if (isIncome) "收入 +¥${BillExtractor.formatYuan(item.billAmountCents)}" else "支出 ¥${BillExtractor.formatYuan(item.billAmountCents)}",
                            color = if (isIncome) tokens.green else tokens.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EchoUiZhFontFamily,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (!item.pickupCode.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 47.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (item.isPickedUp) tokens.bgSubtle else tokens.amberSoft,
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(0.75.dp, if (item.isPickedUp) tokens.borderHairline else tokens.amber.copy(alpha = 0.30f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .clickable {
                                    copyToClipboard(context, item.pickupCode)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    echoToast.show("已复制取件码: ${item.pickupCode}")
                                }
                        ) {
                            Text(
                                text = "取件码 ${item.pickupCode}",
                                color = if (item.isPickedUp) tokens.textMuted else tokens.amber,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                softWrap = false,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp)
                            )
                        }
                        Surface(
                            onClick = onTogglePickedUp,
                            color = if (item.isPickedUp) tokens.greenSoft else tokens.bgSurface,
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(0.75.dp, if (item.isPickedUp) tokens.green.copy(alpha = 0.28f) else tokens.borderHairline)
                        ) {
                            Text(
                                text = if (item.isPickedUp) "已取件" else "标记已取",
                                color = if (item.isPickedUp) tokens.green else tokens.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 47.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.content,
                        color = tokens.textSecondary,
                        fontSize = 13.5.sp,
                        fontFamily = EchoBrandFontFamily,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 19.5.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (item.otpCode != null) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            color = if (copiedOtp) tokens.greenSoft else tokens.bgSubtle,
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(
                                0.75.dp,
                                if (copiedOtp) tokens.green.copy(alpha = 0.30f) else tokens.textPrimary.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .clickable {
                                    copyToClipboard(context, item.otpCode)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    copiedOtp = true
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (copiedOtp) {
                                    Icon(
                                        imageVector = EchoIcons.Check,
                                        contentDescription = null,
                                        tint = tokens.green,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text("已复制", color = tokens.green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                } else {
                                    Text(
                                        text = item.otpCode,
                                        color = tokens.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isLastInGroup && !isLiquidFocused && !isAboveFocused && !isOverlayPreview) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = tokens.borderHairline,
                    modifier = Modifier.padding(start = 61.dp, end = 14.dp)
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    runCatching { cm.setPrimaryClip(ClipData.newPlainText("Echo", text.take(100_000))) }
}


@Composable
private fun ThreadSummaryCard(
    thread: NotificationThread,
    isSelected: Boolean = false,
    isFirstInGroup: Boolean = true,
    isLastInGroup: Boolean = true,
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val timeStr = remember(thread.latestItem.timestamp) {
        formatCardTimestamp(thread.latestItem.timestamp)
    }
    val rowShape = RoundedCornerShape(
        topStart = if (isFirstInGroup) tokens.containerCorner else 0.dp,
        topEnd = if (isFirstInGroup) tokens.containerCorner else 0.dp,
        bottomStart = if (isLastInGroup) tokens.containerCorner else 0.dp,
        bottomEnd = if (isLastInGroup) tokens.containerCorner else 0.dp
    )
    val surfaceBg = when {
        isSelected -> tokens.bgSubtle
        tokens.isLiquidGlass -> Color.White.copy(alpha = 0.84f)
        else -> tokens.bgSurface
    }
    val borderCol = tokens.borderHairline
    val topHighlight = when {
        tokens.isDark -> tokens.borderSpecularTop
        tokens.isLiquidGlass -> Color.White.copy(alpha = 0.94f)
        else -> tokens.borderHairline
    }

    Surface(
        onClick = onClick,
        color = surfaceBg,
        shape = rowShape,
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .drawBehind {
                val strokePx = 0.75.dp.toPx()
                drawLine(borderCol, Offset(0f, 0f), Offset(0f, size.height), strokePx)
                drawLine(borderCol, Offset(size.width - strokePx / 2f, 0f), Offset(size.width - strokePx / 2f, size.height), strokePx)
                if (isFirstInGroup) {
                    drawLine(topHighlight, Offset(0f, strokePx / 2f), Offset(size.width, strokePx / 2f), strokePx)
                }
                if (isLastInGroup) {
                    drawLine(borderCol, Offset(0f, size.height - strokePx / 2f), Offset(size.width, size.height - strokePx / 2f), strokePx)
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    AppIconBadge(packageName = thread.packageName, appName = thread.appName, sizeDp = 36)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = thread.title,
                                color = tokens.textPrimary,
                                fontSize = 15.sp,
                                fontFamily = EchoBrandFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = timeStr,
                                color = tokens.textMuted,
                                fontSize = 11.5.sp,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                        }
                        Text(
                            text = if (thread.count >= 2) "${thread.appName} · ${thread.count} 条" else thread.appName,
                            color = tokens.textMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = thread.latestItem.content,
                    color = tokens.textSecondary,
                    fontSize = 13.5.sp,
                    fontFamily = EchoBrandFontFamily,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 19.5.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 47.dp)
                )
            }

            if (!isLastInGroup) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = tokens.borderHairline,
                    modifier = Modifier.padding(start = 61.dp, end = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun ThreadConversationSheet(
    thread: NotificationThread,
    onDirectJump: () -> Unit,
    onOpenImage: (String) -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val echoToast = LocalEchoToast.current
    val haptic = LocalHapticFeedback.current
    val timeFmt = remember { SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppIconBadge(packageName = thread.packageName, appName = thread.appName, sizeDp = 36)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = thread.title,
                    color = tokens.textPrimary,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${thread.appName} · ${thread.count} 条消息",
                    color = tokens.textMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(onClick = onDirectJump, color = tokens.textPrimary, shape = when { tokens.isLiquidGlass -> CircleShape; tokens.isDark -> RoundedCornerShape(8.dp); else -> RoundedCornerShape(6.dp) }) {
                Text(
                    text = "打开原对话",
                    color = tokens.bgSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            thread.items.forEach { msg ->
                Surface(
                    color = tokens.bgSubtle,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.5.dp, tokens.borderHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            copyToClipboard(context, msg.content)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            echoToast.show("已复制该条内容")
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = timeFmt.format(Date(msg.timestamp)),
                                color = tokens.textMuted,
                                fontSize = 11.sp
                            )
                            if (msg.wasFiltered) {
                                Text("已降噪", color = tokens.amber, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        if (msg.imagePath != null) {
                            NotificationThumbnail(
                                relativePath = msg.imagePath,
                                maxHeightDp = 160,
                                onClick = { onOpenImage(msg.imagePath) }
                            )
                        }
                        Text(
                            text = msg.content.ifEmpty { "(无正文)" },
                            color = tokens.textPrimary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }
    }
}

private data class AppDirectoryEntry(
    val appKey: String,
    val packageName: String,
    val appName: String,
    val isCloneApp: Boolean,
    val latestTimestamp: Long,
    val count: Int
)

private data class SidebarViewDef(
    val nav: NavView,
    val label: String,
    @DrawableRes val iconRes: Int,
    val badgeColor: Color,
    val count: Int
)

@Composable
private fun LargeScreenAppDirectoryPane(
    state: UiState,
    selectedAppKey: String?,
    hasListenerPermission: Boolean,
    settingsActive: Boolean,
    compactRows: Boolean,
    allowWholeScroll: Boolean,
    showSearchButton: Boolean = true,
    isOverlayDrawer: Boolean = false,
    searchExpanded: Boolean = false,
    onSearchExpandedChange: (Boolean) -> Unit = {},
    onRetapActive: () -> Unit = {},
    onSelectAppKey: (String?) -> Unit,
    onGrantPermission: () -> Unit,
    viewModel: EchoViewModel,
    onOpenRulesSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val view = LocalView.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val secondaryNavSet = remember {
        setOf(NavView.OTP, NavView.STARRED, NavView.MEDIA, NavView.CLIPBOARD, NavView.FILTERED)
    }
    var othersExpanded by remember { mutableStateOf(state.view in secondaryNavSet) }

    val appEntries = remember(state.allItems) {
        state.allItems
            .filter { !it.isClipboard }
            .groupBy { "${it.packageName}::${if (it.isCloneApp) 1 else 0}" }
            .map { (key, list) ->
                val latest = list.maxBy { it.timestamp }
                AppDirectoryEntry(
                    appKey = key,
                    packageName = latest.packageName,
                    appName = latest.appName,
                    isCloneApp = latest.isCloneApp,
                    latestTimestamp = latest.timestamp,
                    count = list.size
                )
            }
            .sortedByDescending { it.latestTimestamp }
    }

    val primaryViews = remember(state.allItems, state.threads, tokens.isDark) {
        val nonClip = state.allItems.filter { !it.isClipboard }
        val dark = tokens.isDark
        listOf(
            SidebarViewDef(NavView.ALL, "全部", top.uxjl.echo.R.drawable.ic_ph_inbox, if (dark) Color(0xFF60A5FA) else Color(0xFF2563EB), nonClip.count { !it.wasFiltered }),
            SidebarViewDef(NavView.THREADS, "会话", top.uxjl.echo.R.drawable.ic_ph_chat, if (dark) Color(0xFF34D399) else Color(0xFF059669), state.threads.size),
            SidebarViewDef(NavView.PICKUP, "取件码", top.uxjl.echo.R.drawable.ic_ph_package, if (dark) Color(0xFFFBBF24) else Color(0xFFD97706), nonClip.count { it.pickupCode != null }),
            SidebarViewDef(NavView.BILLS, "账单", top.uxjl.echo.R.drawable.ic_ph_receipt, if (dark) Color(0xFF818CF8) else Color(0xFF6366F1), nonClip.count { it.billAmountCents != null })
        )
    }

    val secondaryViews = remember(state.allItems, tokens.isDark) {
        val nonClip = state.allItems.filter { !it.isClipboard }
        val dark = tokens.isDark
        listOf(
            SidebarViewDef(NavView.OTP, "验证码", top.uxjl.echo.R.drawable.ic_ph_key, if (dark) Color(0xFF38BDF8) else Color(0xFF0284C7), nonClip.count { it.otpCode != null }),
            SidebarViewDef(NavView.STARRED, "标星", top.uxjl.echo.R.drawable.ic_ph_star, if (dark) Color(0xFFFACC15) else Color(0xFFCA8A04), state.allItems.count { it.isStarred }),
            SidebarViewDef(NavView.MEDIA, "图片", top.uxjl.echo.R.drawable.ic_ph_image, if (dark) Color(0xFFFB7185) else Color(0xFFE11D48), nonClip.count { it.imagePath != null }),
            SidebarViewDef(NavView.CLIPBOARD, "剪贴板", top.uxjl.echo.R.drawable.ic_ph_clipboard, if (dark) Color(0xFFA78BFA) else Color(0xFF7C3AED), state.allItems.count { it.isClipboard }),
            SidebarViewDef(NavView.FILTERED, "已拦截", top.uxjl.echo.R.drawable.ic_ph_shield_off, if (dark) Color(0xFF94A3B8) else Color(0xFF64748B), nonClip.count { it.wasFiltered })
        )
    }

    val isSecondaryActive = selectedAppKey == null && state.view in secondaryNavSet
    val rowVerticalPad = if (compactRows) 6.dp else 7.dp

    val sidebarListState = rememberLazyListState()
    val sbEdgeDepth = if (tokens.isLiquidGlass) 40.dp else 28.dp
    val topFade by animateDpAsState(
        targetValue = if (sidebarListState.canScrollBackward) sbEdgeDepth else 0.dp,
        animationSpec = EchoMotion.effectsFast(),
        label = "sidebar_top_fade"
    )
    val bottomFade by animateDpAsState(
        targetValue = if (sidebarListState.canScrollForward) sbEdgeDepth else 0.dp,
        animationSpec = EchoMotion.effectsFast(),
        label = "sidebar_bottom_fade"
    )

    Column(
        modifier = if (tokens.isLiquidGlass) {
            modifier
                .padding(start = 14.dp, end = 2.dp, top = 12.dp, bottom = navBottom + 12.dp)
                .echoLiquidGlass(
                    cornerRadius = 26.dp,
                    enabled = true,
                    tintAlpha = if (isOverlayDrawer) 0.66f else 0.30f,
                    blurRadius = if (isOverlayDrawer) 26.dp else 10.dp,
                    lensHeight = if (isOverlayDrawer) 12.dp else 18.dp,
                    lensAmount = if (isOverlayDrawer) 16.dp else 36.dp,
                    minTintAlpha = if (isOverlayDrawer) 0.66f else 0f,
                    minBlurRadius = if (isOverlayDrawer) 26.dp else 0.dp,
                    maxLensAmount = if (isOverlayDrawer) 16.dp else androidx.compose.ui.unit.Dp.Unspecified,
                    allowChromatic = !isOverlayDrawer,
                    shadowRadius = if (isOverlayDrawer) 24.dp else 16.dp,
                    shadowAlpha = if (isOverlayDrawer) 0.12f else 0.06f,
                    shadowOffsetY = 5.dp
                )
                .padding(horizontal = 10.dp, vertical = 10.dp)
        } else {
            modifier
                .padding(start = 14.dp, end = 4.dp, top = 12.dp)
        }
    ) {
        // 1. Minimal Top Bar: Editorial Serif Echo + status pill + magnifying glass search toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 11.dp, end = 2.dp, top = 2.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Echo",
                color = tokens.textPrimary,
                fontSize = 25.sp,
                fontFamily = EchoBrandFontFamily,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.5).sp
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!hasListenerPermission) {
                    Surface(
                        onClick = { onGrantPermission() },
                        color = if (tokens.isLiquidGlass) Color.White.copy(alpha = 0.78f) else tokens.amberSoft,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "未开启监听",
                            color = tokens.amber,
                            fontSize = 11.sp,
                            fontFamily = EchoUiZhFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                if (showSearchButton) {
                    IconButton(
                        onClick = {
                            val next = !(searchExpanded || state.query.isNotEmpty())
                            onSearchExpandedChange(next)
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        if (showSearchButton && (searchExpanded || state.query.isNotEmpty())) {
                            Icon(
                                imageVector = EchoIcons.Close,
                                contentDescription = "关闭搜索",
                                tint = tokens.accent,
                                modifier = Modifier.size(19.dp)
                            )
                        } else {
                            Icon(
                                painter = painterResource(id = top.uxjl.echo.R.drawable.ic_ph_search),
                                contentDescription = "搜索",
                                tint = tokens.iconDefault,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Expandable search bar: Echo 2024 splits from top-right search icon via MercurySplitBridge
        val searchVisible = showSearchButton && (searchExpanded || state.query.isNotEmpty())
        val searchMercuryMorph by animateFloatAsState(
            targetValue = if (searchVisible) 1f else 0f,
            animationSpec = EchoMotion.appleSpring(durationSec = 0.30f, bounce = 0.24f),
            label = "sidebar_search_mercury_morph"
        )
        val searchOrigin = androidx.compose.ui.graphics.TransformOrigin(0.92f, 0f)
        AnimatedVisibility(
            visible = searchVisible,
            enter = expandVertically(EchoMotion.spatialFast()) +
                (if (tokens.isLiquidGlass) {
                    scaleIn(
                        animationSpec = EchoMotion.appleSpring(durationSec = 0.28f, bounce = 0.22f),
                        initialScale = 0.84f,
                        transformOrigin = searchOrigin
                    )
                } else EnterTransition.None) +
                fadeIn(EchoMotion.effectsFast()),
            exit = shrinkVertically(EchoMotion.spatialExit()) +
                (if (tokens.isLiquidGlass) {
                    scaleOut(
                        animationSpec = EchoMotion.spatialExit(),
                        targetScale = 0.86f,
                        transformOrigin = searchOrigin
                    )
                } else ExitTransition.None) +
                fadeOut(EchoMotion.effectsFast())
        ) {
            val sidebarFocusRequester = remember { FocusRequester() }
            LaunchedEffect(searchExpanded) {
                if (searchExpanded) {
                    runCatching { sidebarFocusRequester.requestFocus() }
                }
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                if (tokens.isLiquidGlass && searchMercuryMorph in 0.04f..0.96f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .padding(end = 6.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Box(modifier = Modifier.width(36.dp).height(6.dp), contentAlignment = Alignment.Center) {
                            MercurySplitBridge(splitProgress = searchMercuryMorph)
                        }
                    }
                }
                Surface(
                    color = if (tokens.isLiquidGlass) Color.White.copy(alpha = 0.88f) else tokens.bgSurface,
                    shape = if (tokens.isLiquidGlass) CircleShape else RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        0.6.dp,
                        if (tokens.isLiquidGlass) Color.Black.copy(alpha = 0.06f) else tokens.borderHairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .graphicsLayer {
                            if (tokens.isLiquidGlass) {
                                val stretch = (1f - searchMercuryMorph).coerceIn(0f, 1f)
                                scaleY = 1f + 0.05f * stretch
                                scaleX = 1f - 0.03f * stretch
                            }
                        }
                ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = EchoIcons.Search,
                        contentDescription = null,
                        tint = tokens.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (state.query.isEmpty()) {
                            Text("搜索内容或验证码...", color = tokens.textMuted, fontSize = 13.sp, maxLines = 1)
                        }
                        BasicTextField(
                            value = state.query,
                            onValueChange = viewModel::updateQuery,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = tokens.textPrimary,
                                fontSize = 13.sp,
                                fontFamily = EchoUiZhFontFamily
                            ),
                            cursorBrush = SolidColor(tokens.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(sidebarFocusRequester)
                        )
                    }
                    if (state.query.isNotEmpty()) {
                        Icon(
                            imageVector = EchoIcons.Close,
                            contentDescription = "清空搜索",
                            tint = tokens.textMuted,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { viewModel.updateQuery("") }
                        )
                    }
                }
                }
            }
        }

        // 2. Unified Smooth Scrollable Sidebar with zero-scroll-lag spring sliding active pill
        val activeSidebarKey: String? = when {
            settingsActive -> null
            selectedAppKey != null -> "app:$selectedAppKey"
            else -> "nav:${state.view.name}"
        }
        val density = LocalDensity.current
        var listBoxCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        val itemBoundsMap = remember { mutableStateMapOf<String, Triple<Float, Float, Float>>() }
        val pillDeltaY = remember { Animatable(0f) }
        val pillDeltaH = remember { Animatable(0f) }
        val pillDeltaX = remember { Animatable(0f) }
        val pillPopScale = remember { Animatable(1f) }
        val pillPopAlpha = remember { Animatable(1f) }
        var committedPillKey by remember { mutableStateOf<String?>(activeSidebarKey) }
        var committedPillBounds by remember { mutableStateOf<Triple<Float, Float, Float>?>(null) }

        val activeBounds = activeSidebarKey?.let { itemBoundsMap[it] }
        val prevKeyStillVisible = committedPillKey != null && itemBoundsMap.containsKey(committedPillKey)
        val pendingSwitch = activeSidebarKey != null &&
            activeBounds != null &&
            committedPillKey != null &&
            committedPillKey != activeSidebarKey &&
            committedPillBounds != null &&
            prevKeyStillVisible
        val syncDeltaY = if (pendingSwitch) committedPillBounds!!.first - activeBounds!!.first else 0f
        val syncDeltaH = if (pendingSwitch) committedPillBounds!!.second - activeBounds!!.second else 0f
        val syncDeltaX = if (pendingSwitch) committedPillBounds!!.third - activeBounds!!.third else 0f

        LaunchedEffect(activeSidebarKey, activeBounds) {
            if (activeSidebarKey != null && activeBounds != null) {
                val prevKey = committedPillKey
                val prevBounds = committedPillBounds
                if (prevKey != null && prevKey != activeSidebarKey && prevBounds != null && itemBoundsMap.containsKey(prevKey)) {
                    pillPopScale.snapTo(1f)
                    pillPopAlpha.snapTo(1f)
                    pillDeltaY.snapTo(prevBounds.first - activeBounds.first + pillDeltaY.value)
                    pillDeltaH.snapTo(prevBounds.second - activeBounds.second + pillDeltaH.value)
                    pillDeltaX.snapTo(prevBounds.third - activeBounds.third + pillDeltaX.value)
                    committedPillKey = activeSidebarKey
                    committedPillBounds = activeBounds
                    // Gate 2 asymmetric leading (spatialFast) vs trailing (spatialTrailing k=420, z=0.78 -> 1.64x peak)
                    launch { pillDeltaY.animateTo(0f, EchoMotion.spatialFast()) }
                    launch { pillDeltaH.animateTo(0f, EchoMotion.spatialTrailing()) }
                    launch { pillDeltaX.animateTo(0f, EchoMotion.spatialFast()) }
                } else if (prevKey != null && prevKey != activeSidebarKey) {
                    // Previous active item was scrolled off-screen: subtle in-place 0.96 -> 1.0 settle instead of flying from off-screen
                    pillDeltaY.snapTo(0f)
                    pillDeltaH.snapTo(0f)
                    pillDeltaX.snapTo(0f)
                    committedPillKey = activeSidebarKey
                    committedPillBounds = activeBounds
                    pillPopScale.snapTo(0.96f)
                    pillPopAlpha.snapTo(0f)
                    launch { pillPopScale.animateTo(1f, EchoMotion.spatialFast()) }
                    launch { pillPopAlpha.animateTo(1f, EchoMotion.effectsFast()) }
                } else {
                    committedPillKey = activeSidebarKey
                    committedPillBounds = activeBounds
                }
            } else if (activeSidebarKey == null) {
                committedPillKey = null
                committedPillBounds = null
            }
        }
        val pillAlpha by animateFloatAsState(
            targetValue = if (activeSidebarKey != null && activeBounds != null) 1f else 0f,
            animationSpec = EchoMotion.effectsFast(),
            label = "sidebar_sliding_pill_alpha"
        )
        val sidebarItemsBackdrop = rememberLiquidGlassBackdropState()
        val combinedSidebarBackdrop = rememberCombinedGlassBackdrop(LocalLiquidGlassBackdrop.current, sidebarItemsBackdrop)
        val lensCombinedBackdrop = if (isOverlayDrawer) sidebarItemsBackdrop else combinedSidebarBackdrop
        val lensScope = rememberCoroutineScope()
        var isLensPressed by remember { mutableStateOf(false) }
        var isDraggingLens by remember { mutableStateOf(false) }
        var dragLensTop by remember { mutableFloatStateOf(0f) }
        var dragLensHeight by remember { mutableFloatStateOf(0f) }
        var dragLensStart by remember { mutableFloatStateOf(0f) }
        var dragFingerY by remember { mutableFloatStateOf(0f) }
        var dragVelStretch by remember { mutableFloatStateOf(0f) }
        var brakeBulgePulse by remember { mutableFloatStateOf(0f) }
        var hoveredSidebarKey by remember { mutableStateOf<String?>(null) }
        val useSlidingPill = activeBounds != null || isDraggingLens || isLensPressed
        var releaseSyncY by remember { mutableFloatStateOf(0f) }
        var releaseSyncH by remember { mutableFloatStateOf(0f) }
        var releaseSyncX by remember { mutableFloatStateOf(0f) }

        val lensMorph by animateFloatAsState(
            targetValue = if (isLensPressed || isDraggingLens) 1f else 0f,
            animationSpec = EchoMotion.appleSpring(durationSec = 0.28f, bounce = 0.38f),
            label = "sidebar_lens_morph"
        )
        val smoothGelStretch by animateFloatAsState(
            targetValue = if (isDraggingLens) dragVelStretch else 0f,
            animationSpec = EchoMotion.appleSpring(durationSec = 0.22f, bounce = 0.40f),
            label = "sidebar_lens_gel_stretch"
        )
        val smoothBrakeBulge by animateFloatAsState(
            targetValue = brakeBulgePulse,
            animationSpec = EchoMotion.appleSpring(durationSec = 0.24f, bounce = 0.45f),
            label = "sidebar_lens_brake_bulge"
        )
        LaunchedEffect(brakeBulgePulse) {
            if (brakeBulgePulse > 0.01f) {
                delay(95L)
                brakeBulgePulse = 0f
            }
        }
        val smoothDragStart by animateFloatAsState(
            targetValue = dragLensStart,
            animationSpec = EchoMotion.spatialFast(),
            label = "sidebar_lens_start"
        )
        val smoothDragHeight by animateFloatAsState(
            targetValue = dragLensHeight,
            animationSpec = EchoMotion.spatialFast(),
            label = "sidebar_lens_height"
        )

        // 60fps edge auto-scroll while dragging the Liquid Glass lens near top/bottom of a long sidebar
        val edgeZonePx = with(density) { 56.dp.toPx() }
        LaunchedEffect(isDraggingLens) {
            while (isDraggingLens) {
                delay(16L)
                // Decay instantaneous velocity stretch smoothly & trigger mercury brake bulge on sharp stop
                val prevStretch = dragVelStretch
                dragVelStretch = (dragVelStretch * 0.82f).let { if (it < 0.01f) 0f else it }
                if (prevStretch > 0.38f && dragVelStretch < prevStretch * 0.85f && brakeBulgePulse < 0.05f) {
                    brakeBulgePulse = (prevStretch * 0.26f).coerceIn(0.06f, 0.20f)
                }
                val viewportH = listBoxCoords?.size?.height?.toFloat() ?: 0f
                if (viewportH > edgeZonePx * 2f) {
                    val scrollDelta = when {
                        dragFingerY > viewportH - edgeZonePx && sidebarListState.canScrollForward -> {
                            val depth = ((dragFingerY - (viewportH - edgeZonePx)) / edgeZonePx).coerceIn(0.18f, 1.5f)
                            depth * 14f
                        }
                        dragFingerY < edgeZonePx && sidebarListState.canScrollBackward -> {
                            val depth = ((edgeZonePx - dragFingerY) / edgeZonePx).coerceIn(0.18f, 1.5f)
                            -depth * 14f
                        }
                        else -> 0f
                    }
                    if (scrollDelta != 0f) {
                        sidebarListState.scrollBy(scrollDelta)
                        dragVelStretch = (abs(scrollDelta) / 18f).coerceIn(0.25f, 0.9f)
                        val entries = itemBoundsMap.entries.toList()
                        val centerY = dragLensTop + dragLensHeight * 0.5f
                        val best = entries.minByOrNull { (_, b) ->
                            abs((b.first + b.second * 0.5f) - centerY)
                        }
                        if (best != null) {
                            dragLensHeight = best.value.second
                            dragLensStart = best.value.third
                            if (best.key != hoveredSidebarKey) {
                                hoveredSidebarKey = best.key
                                EchoHaptics.tick(view)
                            }
                        }
                    }
                }
            }
        }

        fun commitSidebarKey(key: String) {
            when {
                key.startsWith("nav:") -> {
                    val navName = key.removePrefix("nav:")
                    val targetNav = runCatching { NavView.valueOf(navName) }.getOrNull() ?: return
                    onSelectAppKey(null)
                    viewModel.selectView(targetNav)
                }
                key.startsWith("app:") -> {
                    val appKey = key.removePrefix("app:")
                    onSelectAppKey(appKey)
                }
            }
        }

        val touchSlopPx = with(density) { 6.dp.toPx() }
        val totalDeltaY = pillDeltaY.value + syncDeltaY + releaseSyncY
        val effectiveBounds = activeBounds ?: committedPillBounds
        val restingTop = if (effectiveBounds != null) effectiveBounds.first + totalDeltaY else dragLensTop
        val restingHeight = if (effectiveBounds != null) (effectiveBounds.second + pillDeltaH.value + syncDeltaH + releaseSyncH).coerceAtLeast(1f) else dragLensHeight.coerceAtLeast(1f)
        val restingStart = if (effectiveBounds != null) (effectiveBounds.third + pillDeltaX.value + syncDeltaX + releaseSyncX).coerceAtLeast(0f) else dragLensStart.coerceAtLeast(0f)
        val drawTop = if (isDraggingLens) dragLensTop else restingTop
        val smoothLensTop by animateFloatAsState(
            targetValue = drawTop,
            animationSpec = EchoMotion.appleSpring(durationSec = 0.11f, bounce = 0.24f),
            label = "sidebar_lens_lag_top"
        )
        val lagStretch = if (isDraggingLens) (abs(drawTop - smoothLensTop) / 26f).coerceIn(0f, 1f) else 0f
        val totalLiquidStretch = maxOf(lagStretch, smoothGelStretch)
        val drawHeight = if (isDraggingLens) smoothDragHeight.coerceAtLeast(1f) else restingHeight
        val drawStart = if (isDraggingLens) smoothDragStart.coerceAtLeast(0f) else restingStart
        val flightStretch = if (isDraggingLens) totalLiquidStretch else (abs(totalDeltaY) / 360f).coerceIn(0f, 1f)

        val latestActiveSidebarKey by rememberUpdatedState(activeSidebarKey)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .systemGestureExclusion()
                .onGloballyPositioned { listBoxCoords = it }
                .pointerInput(tokens.isLiquidGlass) {
                    val velocityTracker = VelocityTracker()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val curKey = latestActiveSidebarKey ?: return@awaitEachGesture
                        val curBounds = itemBoundsMap[curKey] ?: return@awaitEachGesture
                        val inActivePill = down.position.y >= curBounds.first - 4f &&
                            down.position.y <= curBounds.first + curBounds.second + 4f
                        if (!inActivePill) return@awaitEachGesture

                        // Press on active pill: immediately swell into transparent mercury refracting lens
                        try {
                            velocityTracker.resetTracking()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)
                            isLensPressed = true
                            hoveredSidebarKey = curKey
                            dragLensTop = curBounds.first
                            dragLensHeight = curBounds.second
                            dragLensStart = curBounds.third
                            dragFingerY = down.position.y
                            dragVelStretch = 0f
                            val grabOffsetY = down.position.y - curBounds.first
                            var totalDy = 0f
                            var dragged = false

                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (dragged) {
                                    event.changes.forEach { if (it.id != down.id) it.consume() }
                                }
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    if (dragged) {
                                        change.consume()
                                        val vy = velocityTracker.calculateVelocity().y
                                        val projectedCenterY = dragLensTop + dragLensHeight * 0.5f + EchoMotion.project(vy, 0.99f) * 0.35f
                                        val entriesNow = itemBoundsMap.entries.toList()
                                        val projectedKey = entriesNow.minByOrNull { (_, b) ->
                                            abs((b.first + b.second * 0.5f) - projectedCenterY)
                                        }?.key
                                        val finalKey = projectedKey ?: hoveredSidebarKey ?: curKey
                                        val targetBounds = itemBoundsMap[finalKey]
                                        if (targetBounds != null) {
                                            val releaseOffsetY = dragLensTop - targetBounds.first
                                            val releaseOffsetH = dragLensHeight - targetBounds.second
                                            val releaseOffsetX = dragLensStart - targetBounds.third
                                            committedPillKey = finalKey
                                            committedPillBounds = targetBounds
                                            releaseSyncY = releaseOffsetY
                                            releaseSyncH = releaseOffsetH
                                            releaseSyncX = releaseOffsetX
                                            lensScope.launch {
                                                pillDeltaY.snapTo(releaseOffsetY)
                                                pillDeltaH.snapTo(releaseOffsetH)
                                                pillDeltaX.snapTo(releaseOffsetX)
                                                releaseSyncY = 0f
                                                releaseSyncH = 0f
                                                releaseSyncX = 0f
                                                launch { pillDeltaY.animateTo(0f, EchoMotion.spatialBouncy()) }
                                                launch { pillDeltaH.animateTo(0f, EchoMotion.spatialBouncy()) }
                                                launch { pillDeltaX.animateTo(0f, EchoMotion.spatialBouncy()) }
                                            }
                                        }
                                        if (finalKey != curKey) {
                                            commitSidebarKey(finalKey)
                                        }
                                    }
                                    break
                                }
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val dy = change.position.y - change.previousPosition.y
                                totalDy += dy
                                if (!dragged && abs(totalDy) > touchSlopPx) {
                                    dragged = true
                                    isDraggingLens = true
                                    EchoHaptics.dragStart(view)
                                }
                                if (dragged) {
                                    change.consume()
                                    dragFingerY = change.position.y
                                    val entries = itemBoundsMap.entries.toList()
                                    if (entries.isNotEmpty()) {
                                        val viewportH = listBoxCoords?.size?.height?.toFloat() ?: 0f
                                        val topPadPx = with(density) { 2.dp.toPx() }
                                        val bottomClearancePx = with(density) { 40.dp.toPx() }
                                        val overscrollCapPx = with(density) { 4.dp.toPx() }
                                        val firstEntryTop = entries.minOf { it.value.first }
                                        val lastEntryTop = entries.maxOf { it.value.first }
                                        val minTop = maxOf(topPadPx, firstEntryTop)
                                        val maxTop = if (viewportH > dragLensHeight + bottomClearancePx) {
                                            minOf(viewportH - dragLensHeight - bottomClearancePx, lastEntryTop).coerceAtLeast(minTop)
                                        } else {
                                            lastEntryTop.coerceAtLeast(minTop)
                                        }
                                        val rawTop = change.position.y - grabOffsetY
                                        dragLensTop = when {
                                            rawTop < minTop -> minTop - EchoMotion.rubberBand(minTop - rawTop, 28f).coerceAtMost(overscrollCapPx)
                                            rawTop > maxTop -> maxTop + EchoMotion.rubberBand(rawTop - maxTop, 28f).coerceAtMost(overscrollCapPx)
                                            else -> rawTop
                                        }
                                        dragVelStretch = maxOf(dragVelStretch * 0.72f, (abs(dy) / 14f).coerceIn(0f, 1f))
                                        val centerY = dragLensTop + dragLensHeight * 0.5f
                                        val best = entries.minByOrNull { (_, b) ->
                                            abs((b.first + b.second * 0.5f) - centerY)
                                        }
                                        if (best != null) {
                                            dragLensHeight = best.value.second
                                            dragLensStart = best.value.third
                                            if (best.key != hoveredSidebarKey) {
                                                hoveredSidebarKey = best.key
                                                EchoHaptics.tick(view)
                                            }
                                        }
                                    }
                                }
                            }
                        } finally {
                            isDraggingLens = false
                            isLensPressed = false
                            dragVelStretch = 0f
                            hoveredSidebarKey = null
                        }
                    }
                }
        ) {
            // Layer 1 (resting): Clean milky/solid pill behind sidebar text (fades out as Liquid Glass lens morphs in)
            val restingPillAlpha = if (tokens.isLiquidGlass) {
                val solidify = ((0.45f - lensMorph) / 0.45f).coerceIn(0f, 1f)
                if (isDraggingLens) 0f else pillAlpha * solidify
            } else {
                pillAlpha
            }
            if (activeBounds != null && restingPillAlpha > 0.01f) {
                val heightDp = with(density) { drawHeight.toDp() }
                val startDp = with(density) { drawStart.toDp() }
                val pillShape = echoG2Shape(tokens.navPillCorner)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .verticalFadingEdge(topFade = topFade, bottomFade = bottomFade)
                ) {
                    Surface(
                        color = if (tokens.isLiquidGlass) Color.White.copy(alpha = 0.90f) else tokens.bgSubtle,
                        shape = pillShape,
                        border = if (tokens.isLiquidGlass) BorderStroke(0.6.dp, Color.Black.copy(alpha = 0.06f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = startDp)
                            .height(heightDp)
                            .graphicsLayer {
                                translationY = drawTop
                                alpha = restingPillAlpha * pillPopAlpha.value
                                scaleY = (1f + 0.10f * flightStretch) * pillPopScale.value
                                scaleX = (1f - 0.03f * flightStretch) * pillPopScale.value
                            }
                            .then(
                                if (tokens.isLiquidGlass) {
                                    Modifier.shadow(
                                        elevation = 4.dp,
                                        shape = pillShape,
                                        clip = false,
                                        ambientColor = Color.Black.copy(alpha = 0.05f),
                                        spotColor = Color.Black.copy(alpha = 0.08f)
                                    )
                                } else Modifier
                            )
                    ) {}
                }
            }

            // Layer 2: Sidebar items (clipped inside LazyColumn & captured into sidebarItemsBackdrop)
            LazyColumn(
                state = sidebarListState,
                userScrollEnabled = !isDraggingLens,
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .liquidGlassBackdropSource(sidebarItemsBackdrop, enabled = tokens.isLiquidGlass)
                    .verticalFadingEdge(topFade = topFade, bottomFade = bottomFade),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 56.dp)
            ) {
                items(primaryViews, key = { it.nav.name }) { def ->
                    val itemKey = "nav:${def.nav.name}"
                    DisposableEffect(itemKey) { onDispose { itemBoundsMap.remove(itemKey) } }
                    val isSelected = !settingsActive && selectedAppKey == null && state.view == def.nav
                    SidebarNavItemRow(
                        label = def.label,
                        iconRes = def.iconRes,
                        accentColor = def.badgeColor,
                        count = def.count,
                        selected = if (isDraggingLens) hoveredSidebarKey == itemKey else isSelected,
                        drawOwnSelectionPill = !useSlidingPill,
                        verticalPad = rowVerticalPad,
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val parent = listBoxCoords ?: return@onGloballyPositioned
                            if (parent.isAttached && coords.isAttached) {
                                val pos = parent.localPositionOf(coords, Offset.Zero)
                                itemBoundsMap[itemKey] = Triple(pos.y, coords.size.height.toFloat(), 0f)
                            }
                        },
                        onClick = {
                            if (isSelected) {
                                onRetapActive()
                            } else {
                                onSelectAppKey(null)
                                viewModel.selectView(def.nav)
                            }
                        }
                    )
                }

                item(key = "__others_toggle__") {
                    SidebarOthersToggleRow(
                        expanded = othersExpanded,
                        hasActiveChild = isSecondaryActive && !othersExpanded,
                        verticalPad = rowVerticalPad,
                        onClick = { othersExpanded = !othersExpanded }
                    )
                }

                item(key = "__others_expanded_group__") {
                    SidebarExpandableGroup(visible = othersExpanded) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val indentPx = with(density) { 12.dp.toPx() }
                            secondaryViews.forEach { def ->
                                val itemKey = "nav:${def.nav.name}"
                                DisposableEffect(itemKey) { onDispose { itemBoundsMap.remove(itemKey) } }
                                val isSelected = !settingsActive && selectedAppKey == null && state.view == def.nav
                                SidebarNavItemRow(
                                    label = def.label,
                                    iconRes = def.iconRes,
                                    accentColor = def.badgeColor,
                                    count = def.count,
                                    selected = if (isDraggingLens) hoveredSidebarKey == itemKey else isSelected,
                                    drawOwnSelectionPill = !useSlidingPill,
                                    verticalPad = rowVerticalPad,
                                    indented = true,
                                    modifier = Modifier.onGloballyPositioned { coords ->
                                        val parent = listBoxCoords ?: return@onGloballyPositioned
                                        if (parent.isAttached && coords.isAttached) {
                                            val pos = parent.localPositionOf(coords, Offset.Zero)
                                            itemBoundsMap[itemKey] = Triple(pos.y, coords.size.height.toFloat(), indentPx)
                                        }
                                    },
                                    onClick = {
                                        if (isSelected) {
                                            onRetapActive()
                                        } else {
                                            onSelectAppKey(null)
                                            viewModel.selectView(def.nav)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                if (appEntries.isNotEmpty()) {
                    item(key = "__apps_header__") {
                        Text(
                            text = "应用",
                            color = tokens.textMuted,
                            fontSize = 12.sp,
                            fontFamily = EchoUiZhFontFamily,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 10.dp, top = 14.dp, bottom = 4.dp)
                        )
                    }
                    items(appEntries, key = { it.appKey }) { entry ->
                        val itemKey = "app:${entry.appKey}"
                        DisposableEffect(itemKey) { onDispose { itemBoundsMap.remove(itemKey) } }
                        val isAppSelected = !settingsActive && selectedAppKey == entry.appKey
                        SidebarAppItemRow(
                            entry = entry,
                            selected = if (isDraggingLens) hoveredSidebarKey == itemKey else isAppSelected,
                            drawOwnSelectionPill = !useSlidingPill,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                val parent = listBoxCoords ?: return@onGloballyPositioned
                                if (parent.isAttached && coords.isAttached) {
                                    val pos = parent.localPositionOf(coords, Offset.Zero)
                                    itemBoundsMap[itemKey] = Triple(pos.y, coords.size.height.toFloat(), 0f)
                                }
                            },
                            onClick = {
                                if (isAppSelected) {
                                    onRetapActive()
                                } else {
                                    onSelectAppKey(entry.appKey)
                                }
                            }
                        )
                    }
                }
            }

            // Layer 3 (interactive press/drag): Razor-sharp refracting Apple Liquid Glass lens with spring-lag deformation
            if (tokens.isLiquidGlass && lensMorph > 0.01f && (isDraggingLens || isLensPressed || (activeBounds != null && pillAlpha > 0.01f))) {
                val heightDp = with(density) { drawHeight.toDp() }
                val startDp = with(density) { drawStart.toDp() }
                val renderLensY = if (isDraggingLens) smoothLensTop else drawTop
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = startDp)
                        .height(heightDp)
                        .graphicsLayer {
                            translationY = renderLensY
                        }
                        .echoLiquidGlassLens(
                            backdrop = lensCombinedBackdrop,
                            cornerRadius = tokens.navPillCorner,
                            morph = lensMorph,
                            scaleXBoost = 0.05f,
                            scaleYBoost = 0.10f,
                            extraScaleX = -0.06f * totalLiquidStretch + 0.10f * smoothBrakeBulge,
                            extraScaleY = 0.18f * totalLiquidStretch - 0.10f * smoothBrakeBulge
                        )
                )
            }
        }

        // 3. Fixed Bottom Footer: Settings gear pinned at bottom-right of left pane
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = if (tokens.isLiquidGlass) 2.dp else navBottom + 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val gearInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = onOpenRulesSheet,
                interactionSource = gearInteraction,
                color = when {
                    settingsActive && tokens.isLiquidGlass -> Color.White.copy(alpha = 0.90f)
                    tokens.isLiquidGlass -> Color.White.copy(alpha = 0.56f)
                    settingsActive -> tokens.bgSubtle
                    else -> Color.Transparent
                },
                shape = CircleShape,
                border = if (tokens.isLiquidGlass) BorderStroke(0.75.dp, Color.White.copy(alpha = 0.85f)) else null,
                modifier = Modifier
                    .size(40.dp)
                    .echoGelPress(gearInteraction)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        painter = painterResource(id = top.uxjl.echo.R.drawable.ic_ph_settings),
                        contentDescription = "设置",
                        tint = if (settingsActive) tokens.textPrimary else tokens.iconDefault,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SidebarExpandableGroup(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(EchoMotion.spatialDefault()) + fadeIn(EchoMotion.effectsFast()),
        exit = shrinkVertically(EchoMotion.spatialExit()) + fadeOut(EchoMotion.effectsFast())
    ) {
        content()
    }
}

@Composable
private fun SidebarNavItemRow(
    label: String,
    @DrawableRes iconRes: Int,
    accentColor: Color,
    count: Int,
    selected: Boolean,
    verticalPad: androidx.compose.ui.unit.Dp,
    indented: Boolean = false,
    drawOwnSelectionPill: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val iconTint by animateColorAsState(
        targetValue = if (selected) tokens.textPrimary else tokens.textSecondary,
        animationSpec = EchoMotion.effectsFast(),
        label = "sidebar_icon_tint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1.0f,
        animationSpec = EchoMotion.spatialBouncy(),
        label = "sidebar_icon_scale"
    )
    val rowInteraction = remember { MutableInteractionSource() }
    val showPill = selected && drawOwnSelectionPill
    Surface(
        color = when {
            !showPill -> Color.Transparent
            tokens.isLiquidGlass -> Color.White.copy(alpha = 0.56f)
            else -> tokens.bgSubtle
        },
        shape = RoundedCornerShape(tokens.navPillCorner),
        border = if (showPill && tokens.isLiquidGlass) BorderStroke(0.75.dp, Color.White) else null,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = if (indented) 12.dp else 0.dp)
            .echoGelPress(rowInteraction)
            .clickable(
                interactionSource = rowInteraction,
                indication = null,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = verticalPad + 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier
                    .size(if (indented) 17.dp else 18.5.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
            Text(
                text = label,
                color = if (selected) tokens.textPrimary else tokens.textPrimary.copy(alpha = 0.86f),
                fontSize = 14.sp,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (count > 0) {
                Text(
                    text = if (count > 99) "99+" else count.toString(),
                    color = if (selected) tokens.textPrimary else tokens.textMuted,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun SidebarOthersToggleRow(
    expanded: Boolean,
    hasActiveChild: Boolean,
    verticalPad: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = EchoMotion.spatialFast(),
        label = "others_chevron_rotation"
    )
    val iconTint by animateColorAsState(
        targetValue = if (hasActiveChild || expanded) tokens.textPrimary else tokens.textSecondary,
        animationSpec = EchoMotion.effectsFast(),
        label = "others_icon_tint"
    )
    val rowInteraction = remember { MutableInteractionSource() }
    Surface(
        color = if (hasActiveChild) tokens.bgSurface else Color.Transparent,
        shape = RoundedCornerShape(tokens.navPillCorner),
        border = if (hasActiveChild) arcGlassBorder(tokens) else null,
        modifier = Modifier
            .fillMaxWidth()
            .echoGelPress(rowInteraction)
            .clickable(
                interactionSource = rowInteraction,
                indication = null,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = verticalPad + 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Icon(
                painter = painterResource(id = top.uxjl.echo.R.drawable.ic_ph_more_grid),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.5.dp)
            )
            Text(
                text = "其他",
                color = tokens.textPrimary,
                fontSize = 14.sp,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = if (hasActiveChild || expanded) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = EchoIcons.ChevronRight,
                contentDescription = if (expanded) "收起" else "展开",
                tint = tokens.textMuted,
                modifier = Modifier
                    .size(17.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }
    }
}

@Composable
private fun SidebarAppItemRow(
    entry: AppDirectoryEntry,
    selected: Boolean,
    drawOwnSelectionPill: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val rowInteraction = remember { MutableInteractionSource() }
    val showPill = selected && drawOwnSelectionPill
    Surface(
        color = when {
            !showPill -> Color.Transparent
            tokens.isLiquidGlass -> Color.White.copy(alpha = 0.56f)
            else -> tokens.bgSubtle
        },
        shape = RoundedCornerShape(tokens.navPillCorner),
        border = if (showPill && tokens.isLiquidGlass) BorderStroke(0.75.dp, Color.White) else null,
        modifier = modifier
            .fillMaxWidth()
            .echoGelPress(rowInteraction)
            .clickable(
                interactionSource = rowInteraction,
                indication = null,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppIconBadge(packageName = entry.packageName, appName = entry.appName, sizeDp = 26)
            Text(
                text = entry.appName,
                color = if (selected) tokens.textPrimary else tokens.textSecondary,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (entry.count > 99) "99+" else entry.count.toString(),
                color = if (selected) tokens.textPrimary else tokens.textMuted,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun LargeScreenContentFeedPane(
    state: UiState,
    selectedAppKey: String?,
    selectedItemId: Long? = null,
    selectedThreadKey: String? = null,
    hasListenerPermission: Boolean,
    onGrantPermission: () -> Unit,
    viewModel: EchoViewModel,
    listStateForKey: (String) -> LazyListState,
    onScrollToTop: () -> Unit = {},
    onDeleteItem: (NotificationEntity) -> Unit = { viewModel.deleteItem(it) },
    activeContextItemId: Long? = null,
    onOpenDetail: (NotificationEntity) -> Unit,
    onLongPressItem: (NotificationEntity, Rect?) -> Unit = { item, _ -> onOpenDetail(item) },
    onOpenThread: (NotificationThread) -> Unit,
    onDirectJump: (NotificationEntity) -> Unit,
    onOpenImage: (String) -> Unit,
    onToggleMuteApp: (pkg: String, appName: String, currentlyMuted: Boolean) -> Unit,
    startPadding: Dp = 10.dp,
    endPadding: Dp = 14.dp,
    topPadding: Dp = 12.dp,
    compactTopInset: Boolean = false,
    hideFloatingHeader: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val density = LocalDensity.current
    var floatingHeaderHeightPx by remember { mutableIntStateOf(0) }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val visibleItems = remember(state.allItems, state.filteredItems, state.query, selectedAppKey) {
        if (selectedAppKey == null) {
            state.filteredItems
        } else {
            val q = state.query.trim()
            state.allItems.filter { item ->
                !item.isClipboard &&
                    "${item.packageName}::${if (item.isCloneApp) 1 else 0}" == selectedAppKey &&
                    (q.isEmpty() ||
                        item.title.contains(q, ignoreCase = true) ||
                        item.content.contains(q, ignoreCase = true) ||
                        item.appName.contains(q, ignoreCase = true) ||
                        (item.otpCode?.contains(q, ignoreCase = true) == true) ||
                        (item.pickupCode?.contains(q, ignoreCase = true) == true))
            }
        }
    }
    val selectedAppPkg = remember(selectedAppKey) {
        selectedAppKey?.substringBefore("::")
    }
    val visibleThreads = remember(state.threads, selectedAppKey, state.query) {
        val q = state.query.trim()
        state.threads.filter { thread ->
            (selectedAppKey == null || "${thread.packageName}::${if (thread.latestItem.isCloneApp) 1 else 0}" == selectedAppKey) &&
                (q.isEmpty() ||
                    thread.title.contains(q, ignoreCase = true) ||
                    thread.appName.contains(q, ignoreCase = true) ||
                    thread.latestItem.content.contains(q, ignoreCase = true) ||
                    thread.items.any { it.content.contains(q, ignoreCase = true) || it.title.contains(q, ignoreCase = true) })
        }
    }
    val selectedAppName = remember(state.allItems, selectedAppKey) {
        selectedAppKey?.let { key ->
            state.allItems.firstOrNull { "${it.packageName}::${if (it.isCloneApp) 1 else 0}" == key }?.appName
        }
    }
    val isAppMuted = selectedAppPkg != null && state.mutedApps.any { it.packageName == selectedAppPkg }
    val feedBackdrop = rememberLiquidGlassBackdropState()
    val headerBackdrop = rememberCombinedGlassBackdrop(LocalLiquidGlassBackdrop.current, feedBackdrop)
    val headerContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onScrollToTop
                )
                .padding(
                    horizontal = if (tokens.isLiquidGlass) 14.dp else 4.dp,
                    vertical = if (tokens.isLiquidGlass) 9.dp else 2.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (selectedAppPkg != null && selectedAppName != null) {
                    AppIconBadge(packageName = selectedAppPkg, appName = selectedAppName, sizeDp = 28)
                }
                Column {
                    Text(
                        text = selectedAppName ?: when (state.view) {
                            NavView.ALL -> "全部最新"
                            NavView.THREADS -> "会话聚合"
                            NavView.OTP -> "验证码"
                            NavView.PICKUP -> "取件码"
                            NavView.BILLS -> "收支账单"
                            NavView.MEDIA -> "图片归档"
                            NavView.STARRED -> "已标星"
                            NavView.CLIPBOARD -> "剪贴板"
                            NavView.FILTERED -> "已拦截"
                        },
                        color = tokens.textPrimary,
                        fontSize = 18.sp,
                        fontFamily = if (selectedAppName == null) EchoUiZhFontFamily else null,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val countNum = if (state.view == NavView.THREADS && selectedAppKey == null) visibleThreads.size else visibleItems.size
                    Text(
                        text = if (state.view == NavView.THREADS && selectedAppKey == null) "$countNum 个会话" else "$countNum 条记录",
                        color = tokens.textMuted,
                        fontSize = 11.5.sp
                    )
                }
            }

            if (selectedAppPkg != null && selectedAppName != null) {
                val muteInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = { onToggleMuteApp(selectedAppPkg, selectedAppName, isAppMuted) },
                    interactionSource = muteInteraction,
                    color = if (isAppMuted) tokens.amberSoft else tokens.bgSurface,
                    shape = CircleShape,
                    border = BorderStroke(0.5.dp, tokens.borderHairline),
                    modifier = Modifier.echoGelPress(muteInteraction)
                ) {
                    Text(
                        text = if (isAppMuted) "已忽略" else "不再记录此应用",
                        color = if (isAppMuted) tokens.amber else tokens.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .padding(
                top = if (tokens.isLiquidGlass) (if (compactTopInset) 2.dp else 12.dp) else topPadding
            )
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .liquidGlassBackdropSource(feedBackdrop, enabled = tokens.isLiquidGlass),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!tokens.isLiquidGlass) {
            Box(modifier = Modifier.padding(start = startPadding, end = endPadding)) {
                headerContent()
            }
        }



        val feedCategoryKey = "${state.view.name}::${selectedAppKey.orEmpty()}"
        AnimatedContent(
            targetState = feedCategoryKey,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            transitionSpec = {
                fadeIn(animationSpec = EchoMotion.effectsFast())
                    .togetherWith(fadeOut(animationSpec = EchoMotion.effectsFast()))
            },
            label = "feed_category_crossfade"
        ) { targetCategoryKey ->
        // Freeze exiting page snapshot so category switch never feeds new items into the fading-out LazyColumn
        val snapshotThreadsState = remember(targetCategoryKey) { mutableStateOf(visibleThreads) }
        val snapshotItemsState = remember(targetCategoryKey) { mutableStateOf(visibleItems) }
        val snapshotViewState = remember(targetCategoryKey) { mutableStateOf(state.view) }
        val snapshotAppKeyState = remember(targetCategoryKey) { mutableStateOf(selectedAppKey) }
        if (targetCategoryKey == feedCategoryKey) {
            snapshotThreadsState.value = visibleThreads
            snapshotItemsState.value = visibleItems
            snapshotViewState.value = state.view
            snapshotAppKeyState.value = selectedAppKey
        }
        val pageThreads = snapshotThreadsState.value
        val pageItems = snapshotItemsState.value
        val pageView = snapshotViewState.value
        val pageAppKey = snapshotAppKeyState.value
        val isEmpty = if (pageView == NavView.THREADS && pageAppKey == null) pageThreads.isEmpty() else pageItems.isEmpty()
        if (isEmpty) {
            val showListenerCta = !hasListenerPermission && state.query.isBlank() && pageView != NavView.CLIPBOARD
            val (emptyMood, emptyTitle, emptySubtitle) = when {
                showListenerCta -> Triple(
                    EchoCloudMood.CALM,
                    "还未开启通知监听",
                    "开启后，新通知会自动收在这里"
                )
                state.query.isNotBlank() -> Triple(
                    EchoCloudMood.CURIOUS,
                    "没翻到相关记录",
                    "换个关键词试试"
                )
                pageView == NavView.FILTERED -> Triple(
                    EchoCloudMood.SERENE,
                    "通知栏很清净",
                    "还没拦到广告或推广"
                )
                pageView == NavView.PICKUP -> Triple(
                    EchoCloudMood.CALM,
                    "还没有取件码",
                    "有新快递通知会自动收在这里"
                )
                pageView == NavView.OTP -> Triple(
                    EchoCloudMood.CALM,
                    "还没有验证码",
                    "收到短信验证码会自动提取"
                )
                pageView == NavView.BILLS -> Triple(
                    EchoCloudMood.CALM,
                    "还没有账单记录",
                    "支付和银行动账会自动汇总"
                )
                pageView == NavView.STARRED -> Triple(
                    EchoCloudMood.CALM,
                    "还没有标星内容",
                    "重要通知点一下星标就会留在这里"
                )
                pageView == NavView.MEDIA -> Triple(
                    EchoCloudMood.CALM,
                    "还没有通知附图",
                    "带图通知和截屏会自动收在这里"
                )
                pageView == NavView.CLIPBOARD -> Triple(
                    EchoCloudMood.CALM,
                    "剪贴板记录为空",
                    "复制过的内容会留在这里方便找回"
                )
                pageView == NavView.THREADS -> Triple(
                    EchoCloudMood.CALM,
                    "还没有会话记录",
                    "同一应用的连续消息会自动归并"
                )
                else -> Triple(
                    EchoCloudMood.CALM,
                    "这里还空着",
                    "新通知进来时，Echo 会自动收好"
                )
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    EchoCloudEmptyState(
                        title = emptyTitle,
                        subtitle = emptySubtitle,
                        mood = emptyMood
                    )
                    if (showListenerCta) {
                        val grantInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = onGrantPermission,
                            interactionSource = grantInteraction,
                            color = tokens.textPrimary,
                            shape = when { tokens.isLiquidGlass -> CircleShape; tokens.isDark -> RoundedCornerShape(8.dp); else -> RoundedCornerShape(6.dp) },
                            modifier = Modifier.echoGelPress(grantInteraction)
                        ) {
                            Text(
                                text = "去开启监听",
                                color = tokens.bgSurface,
                                fontSize = 13.5.sp,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        } else {
            val isThreadsMode = pageView == NavView.THREADS && pageAppKey == null
            val groupedThreads = remember(isThreadsMode, pageThreads) {
                if (isThreadsMode) {
                    pageThreads.groupBy { resolveTimeGroupLabel(it.latestItem.timestamp) }.entries.toList()
                } else emptyList()
            }
            val groupedItems = remember(isThreadsMode, pageItems) {
                if (!isThreadsMode) {
                    pageItems.groupBy { resolveTimeGroupLabel(it.timestamp) }.entries.toList()
                } else emptyList()
            }
            val measuredHeaderDp = with(density) { floatingHeaderHeightPx.toDp() }
            val feedTopPad = when {
                !tokens.isLiquidGlass -> 2.dp
                hideFloatingHeader -> 4.dp
                else -> maxOf(84.dp, measuredHeaderDp + 16.dp)
            }
            val feedTopFade = when {
                !tokens.isLiquidGlass -> 0.dp
                hideFloatingHeader -> 16.dp
                else -> maxOf(80.dp, measuredHeaderDp + 12.dp)
            }
            val categoryListState = listStateForKey(targetCategoryKey)
            var pressedCardId by remember { mutableStateOf<Long?>(null) }
            val focusedCardId = activeContextItemId ?: pressedCardId
            LazyColumn(
                state = categoryListState,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalFadingEdge(topFade = if (tokens.isLiquidGlass) 0.dp else feedTopFade),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                contentPadding = PaddingValues(
                    start = startPadding,
                    end = endPadding,
                    top = feedTopPad,
                    bottom = navBottom + 24.dp
                )
            ) {
                if (isThreadsMode) {
                    groupedThreads.forEachIndexed { groupIdx, (label, groupList) ->
                        item(key = "thread_hdr_$label", contentType = "hdr") {
                            Text(
                                text = label,
                                color = tokens.textMuted,
                                fontSize = 12.sp,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(
                                    start = 4.dp,
                                    top = if (groupIdx == 0) 4.dp else 14.dp,
                                    bottom = 6.dp
                                )
                            )
                        }
                        itemsIndexed(groupList, key = { _, thread -> thread.key }, contentType = { _, _ -> "thread" }) { idx, thread ->
                            Box(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = EchoMotion.effectsFast(),
                                    placementSpec = EchoMotion.spatialDefault(),
                                    fadeOutSpec = EchoMotion.effectsFast()
                                )
                            ) {
                                ThreadSummaryCard(
                                    thread = thread,
                                    isSelected = thread.key == selectedThreadKey,
                                    isFirstInGroup = idx == 0,
                                    isLastInGroup = idx == groupList.lastIndex,
                                    onClick = { onOpenThread(thread) }
                                )
                            }
                        }
                    }
                } else {
                    groupedItems.forEachIndexed { groupIdx, (label, groupList) ->
                        item(key = "item_hdr_$label", contentType = "hdr") {
                            Text(
                                text = label,
                                color = tokens.textMuted,
                                fontSize = 12.sp,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(
                                    start = 4.dp,
                                    top = if (groupIdx == 0) 4.dp else 14.dp,
                                    bottom = 6.dp
                                )
                            )
                        }
                        itemsIndexed(groupList, key = { _, item -> item.id }, contentType = { _, _ -> "item" }) { idx, item ->
                            val cardFocusState = when {
                                !tokens.isLiquidGlass || focusedCardId == null -> LiquidCardFocusState.NONE
                                item.id == focusedCardId -> LiquidCardFocusState.FOCUSED
                                idx + 1 < groupList.size && groupList[idx + 1].id == focusedCardId -> LiquidCardFocusState.ABOVE_FOCUSED
                                idx - 1 >= 0 && groupList[idx - 1].id == focusedCardId -> LiquidCardFocusState.BELOW_FOCUSED
                                else -> LiquidCardFocusState.NONE
                            }
                            Box(
                                modifier = Modifier
                                    .zIndex(if (cardFocusState == LiquidCardFocusState.FOCUSED) 3f else 0f)
                                    .animateItem(
                                        fadeInSpec = EchoMotion.effectsFast(),
                                        placementSpec = EchoMotion.spatialDefault(),
                                        fadeOutSpec = EchoMotion.effectsFast()
                                    )
                            ) {
                                NotificationCard(
                                    item = item,
                                    tapToOpenApp = state.flags.tapCardToOpenApp,
                                    isSelected = item.id == selectedItemId,
                                    isParallelMode = false,
                                    isFirstInGroup = idx == 0,
                                    isLastInGroup = idx == groupList.lastIndex,
                                    onOpenDetail = { onOpenDetail(item) },
                                    onDirectJump = { onDirectJump(item) },
                                    onOpenImage = { path -> onOpenImage(path) },
                                    onToggleStar = { viewModel.toggleStar(item) },
                                    onTogglePickedUp = { viewModel.togglePickedUp(item) },
                                    onDelete = { onDeleteItem(item) },
                                    onLongPressWithBounds = { rect -> onLongPressItem(item, rect) },
                                    liquidFocusState = cardFocusState,
                                    onLiquidPressChange = { pressed ->
                                        if (pressed) {
                                            pressedCardId = item.id
                                        } else if (pressedCardId == item.id) {
                                            pressedCardId = null
                                        }
                                    },
                                    isHiddenForOverlay = activeContextItemId == item.id
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
    if (tokens.isLiquidGlass && !hideFloatingHeader) {
        EchoProgressiveTopScrim(
            height = maxOf(80.dp, with(LocalDensity.current) { floatingHeaderHeightPx.toDp() } + 14.dp),
            modifier = Modifier.align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(start = startPadding, end = endPadding)
                .onSizeChanged { floatingHeaderHeightPx = it.height }
                .echoLiquidGlass(
                    cornerRadius = 24.dp,
                    enabled = true,
                    tintAlpha = 0.46f,
                    blurRadius = 16.dp,
                    lensHeight = 14.dp,
                    lensAmount = 22.dp,
                    shadowRadius = 18.dp,
                    shadowAlpha = 0.09f,
                    shadowOffsetY = 5.dp,
                    minTintAlpha = 0.42f,
                    minBlurRadius = 14.dp,
                    maxLensAmount = 20.dp,
                    backdropOverride = headerBackdrop
                )
        ) {
            headerContent()
        }
    }
    }
}


private fun formatCardTimestamp(timestamp: Long): String {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val itemZdt = Instant.ofEpochMilli(timestamp).atZone(zone)
    val itemDate = itemZdt.toLocalDate()
    val timeOnly = TIME_ONLY_FMT.format(itemZdt)
    return when {
        itemDate == today -> timeOnly
        itemDate == today.minusDays(1) -> "昨天 $timeOnly"
        itemDate.year == today.year -> SAME_YEAR_FMT.format(itemZdt)
        else -> FULL_DATE_FMT.format(itemZdt)
    }
}

private fun resolveTimeGroupLabel(timestamp: Long): String {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val itemDate = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    return when {
        itemDate == today -> "今天"
        itemDate == today.minusDays(1) -> "昨天"
        else -> "更早"
    }
}

@Composable
private fun ContextMenuActionRow(
    label: String,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val rowInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .echoGelPress(rowInteraction)
            .clickable(
                interactionSource = rowInteraction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (destructive) (if (tokens.isDark) Color(0xFFF87171) else Color(0xFFDC2626)) else tokens.textPrimary,
            fontSize = 14.5.sp,
            fontFamily = EchoUiZhFontFamily,
            fontWeight = FontWeight.Medium
        )
    }
}
