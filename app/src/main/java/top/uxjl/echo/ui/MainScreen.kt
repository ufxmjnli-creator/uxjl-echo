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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.shrinkVertically
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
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
import top.uxjl.echo.ui.theme.arcGlassBorder
import top.uxjl.echo.ui.theme.verticalFadingEdge
import top.uxjl.echo.util.AlertDispatcher
import top.uxjl.echo.util.AppCategory
import top.uxjl.echo.util.BillExtractor
import top.uxjl.echo.util.NotificationActionCache
import top.uxjl.echo.util.JumpOutcome
import top.uxjl.echo.util.NotificationMediaStore
import top.uxjl.echo.util.PendingIntentCache
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars

private val iconCache = mutableMapOf<String, ImageBitmap?>()

private fun openNotificationListenerSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        try {
            val detailIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
                putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    ComponentName(context, EchoListenerService::class.java).flattenToString()
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(detailIntent)
            return
        } catch (_: Throwable) {
            // Fall through to standard notification listener list
        }
    }
    try {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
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
    var activeThreadKey by remember { mutableStateOf<String?>(null) }
    var selectedAppPkg by remember { mutableStateOf<String?>(null) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }
    var showMutedSheet by remember { mutableStateOf(false) }
    var showRulesSheet by remember { mutableStateOf(false) }
    var showCompactSidebar by remember { mutableStateOf(false) }
    var showSettingsPane by remember { mutableStateOf(false) }
    var rulePrefill by remember { mutableStateOf<RulePrefill?>(null) }
    var browseWithoutPermission by remember { mutableStateOf(false) }
    val echoToast = remember { EchoToastState() }

    val handleJump: (NotificationEntity) -> Unit = { item ->
        if (!state.flags.enableDirectJump) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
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

    BackHandler(enabled = previewImagePath != null || showCompactSidebar || activeDetailItem != null || activeThreadKey != null || showRulesSheet) {
        when {
            previewImagePath != null -> previewImagePath = null
            showCompactSidebar -> showCompactSidebar = false
            activeDetailItem != null -> activeDetailItem = null
            activeThreadKey != null -> activeThreadKey = null
            showRulesSheet -> showRulesSheet = false
        }
    }

    CompositionLocalProvider(LocalEchoToast provides echoToast) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .arcAmbientCanvas(tokens)
            .statusBarsPadding()
    ) {
        val windowWidth = maxWidth
        val windowHeight = maxHeight
        val isLargeWindow = windowWidth >= 550.dp && windowHeight >= 480.dp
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
                    val leftMod = when {
                        isFoldablePortrait -> Modifier.weight(0.40f).fillMaxHeight()
                        isTabletLandscape3Pane -> Modifier.width(240.dp).fillMaxHeight()
                        else -> Modifier.width(if (windowWidth >= 760.dp) 248.dp else 232.dp).fillMaxHeight()
                    }
                    LargeScreenAppDirectoryPane(
                        state = state,
                        selectedAppKey = selectedAppPkg,
                        hasListenerPermission = hasListenerPermission,
                        settingsActive = showSettingsPane,
                        compactRows = compactSidebarRows,
                        allowWholeScroll = allowWholeSidebarScroll,
                        onSelectAppKey = { appKey ->
                            showSettingsPane = false
                            activeDetailItem = null
                            activeThreadKey = null
                            selectedAppPkg = appKey
                            if (appKey != null && state.view == NavView.CLIPBOARD) {
                                viewModel.selectView(NavView.ALL)
                            }
                        },
                        onGrantPermission = { openNotificationListenerSettings(context) },
                        viewModel = viewModel,
                        onOpenRulesSheet = { activeDetailItem = null; activeThreadKey = null; showSettingsPane = !showSettingsPane },
                        modifier = leftMod
                    )

                    if (isFoldablePortrait) {
                        Spacer(modifier = Modifier.weight(0.10f))
                    } else {
                        Spacer(modifier = Modifier.width(if (isTabletLandscape3Pane) 16.dp else 20.dp))
                    }

                    if (showSettingsPane) {
                        val settingsMod = if (isFoldablePortrait) {
                            Modifier.weight(0.50f).fillMaxHeight()
                        } else {
                            Modifier.weight(1f).fillMaxHeight()
                        }
                        Box(modifier = settingsMod) {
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
                                onExportBackup = viewModel::exportBackupToUri,
                                onImportBackup = viewModel::importBackupFromUri,
                                onToggleLanMirror = viewModel::toggleLanMirror,
                                prefillRule = rulePrefill,
                                onClearPrefill = { rulePrefill = null },
                                embedded = true,
                                onBack = { showSettingsPane = false }
                            )
                        }
                    } else if (!isTabletLandscape3Pane && syncedDetail != null) {
                        val detail = syncedDetail
                        val rightMod = if (isFoldablePortrait) Modifier.weight(0.50f).fillMaxHeight() else Modifier.weight(1f).fillMaxHeight()
                        val isMuted = state.mutedApps.any { it.packageName == detail.packageName }
                        val dThreadKey = "${detail.packageName}::${detail.title.trim()}"
                        val dThreadCount = state.threads.firstOrNull { it.key == dThreadKey }?.count ?: 0
                        InlineDrilldownPane(
                            title = "通知详情",
                            onBack = { activeDetailItem = null },
                            modifier = rightMod
                        ) {
                            NotificationDetailSheet(
                                item = detail,
                                isMuted = isMuted,
                                threadCount = dThreadCount,
                                onOpenThread = {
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
                                    showSettingsPane = true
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
                                    viewModel.deleteItem(detail)
                                    activeDetailItem = null
                                    echoToast.show("已删除该条通知", EchoToastKind.INFO)
                                }
                            )
                        }
                    } else if (selectedThread != null) {
                        val rightMod = if (isFoldablePortrait) Modifier.weight(0.50f).fillMaxHeight() else Modifier.weight(1f).fillMaxHeight()
                        InlineDrilldownPane(
                            title = "会话",
                            onBack = { activeThreadKey = null },
                            modifier = rightMod
                        ) {
                            ThreadConversationSheet(
                                thread = selectedThread,
                                onDirectJump = { handleJump(selectedThread.latestItem) },
                                onOpenImage = { path -> previewImagePath = path }
                            )
                        }
                    } else {
                        val feedMod = when {
                            isFoldablePortrait -> Modifier.weight(0.50f).fillMaxHeight()
                            isTabletLandscape3Pane -> Modifier.width(380.dp).fillMaxHeight()
                            else -> Modifier.weight(1f).fillMaxHeight()
                        }
                        LargeScreenContentFeedPane(
                            state = state,
                            selectedAppKey = selectedAppPkg,
                            viewModel = viewModel,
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
                                    shape = RoundedCornerShape(22.dp),
                                    border = arcGlassBorder(tokens),
                                                                        modifier = Modifier.fillMaxSize()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(top = 10.dp)
                                    ) {
                                        NotificationDetailSheet(
                                            item = paneDetail,
                                            isMuted = isMuted,
                                            threadCount = dThreadCount,
                                            onOpenThread = { activeThreadKey = dThreadKey },
                                            onCreateRuleFromItem = {
                                                rulePrefill = RulePrefill(
                                                    name = "处理 ${paneDetail.appName} 类似通知",
                                                    packageFilter = paneDetail.packageName,
                                                    pattern = paneDetail.title.take(18)
                                                )
                                                showSettingsPane = true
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
                                                viewModel.deleteItem(paneDetail)
                                                activeDetailItem = null
                                            }
                                        )
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("暂无记录", color = tokens.textMuted, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily)
                                }
                            }
                        }
                    }
                    }
                }
            }
            else -> {
                when {
                    showRulesSheet -> {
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
                            onExportBackup = viewModel::exportBackupToUri,
                            onImportBackup = viewModel::importBackupFromUri,
                            onToggleLanMirror = viewModel::toggleLanMirror,
                            prefillRule = rulePrefill,
                            onClearPrefill = { rulePrefill = null },
                            embedded = true,
                            onBack = { showRulesSheet = false }
                        )
                    }
                    syncedDetail != null -> {
                        val detail = syncedDetail
                        val isMuted = state.mutedApps.any { it.packageName == detail.packageName }
                        val dThreadKey = "${detail.packageName}::${detail.title.trim()}"
                        val dThreadCount = state.threads.firstOrNull { it.key == dThreadKey }?.count ?: 0
                        InlineDrilldownPane(
                            title = "通知详情",
                            onBack = { activeDetailItem = null },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            NotificationDetailSheet(
                                item = detail,
                                isMuted = isMuted,
                                threadCount = dThreadCount,
                                onOpenThread = {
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
                                    showRulesSheet = true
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
                                    viewModel.deleteItem(detail)
                                    activeDetailItem = null
                                    echoToast.show("已删除该条通知", EchoToastKind.INFO)
                                }
                            )
                        }
                    }
                    selectedThread != null -> {
                        InlineDrilldownPane(
                            title = "会话",
                            onBack = { activeThreadKey = null },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            ThreadConversationSheet(
                                thread = selectedThread,
                                onDirectJump = { handleJump(selectedThread.latestItem) },
                                onOpenImage = { path -> previewImagePath = path }
                            )
                        }
                    }
                    else -> {
                        var compactSearchOpen by remember { mutableStateOf(false) }
                        val activeAppLabel = remember(selectedAppPkg, state.allItems) {
                            selectedAppPkg?.let { key ->
                                val parts = key.split("::")
                                val pkg = parts[0]
                                val isClone = parts.getOrNull(1) == "1"
                                val match = state.allItems.firstOrNull { !it.isClipboard && it.packageName == pkg && it.isCloneApp == isClone }
                                match?.let { if (isClone) "${it.appName} (分身)" else it.appName }
                            }
                        }
                        val compactTitle = activeAppLabel ?: when (state.view) {
                            NavView.ALL -> "Echo"
                            NavView.THREADS -> "会话"
                            NavView.PICKUP -> "取件码"
                            NavView.BILLS -> "账单"
                            NavView.OTP -> "验证码"
                            NavView.STARRED -> "标星"
                            NavView.MEDIA -> "图片"
                            NavView.CLIPBOARD -> "剪贴板"
                            NavView.FILTERED -> "已拦截"
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(showCompactSidebar) {
                                    var totalDrag = 0f
                                    var triggered = false
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            totalDrag = 0f
                                            triggered = false
                                        },
                                        onHorizontalDrag = { _, dragAmount ->
                                            totalDrag += dragAmount
                                            if (!triggered && !showCompactSidebar && kotlin.math.abs(totalDrag) > 120f) {
                                                triggered = true
                                                showCompactSidebar = true
                                            }
                                        }
                                    )
                                }
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IconButton(
                                        onClick = { showCompactSidebar = true },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = EchoIcons.Sidebar,
                                            contentDescription = "打开侧边栏",
                                            tint = tokens.iconDefault,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Text(
                                        text = compactTitle,
                                        fontSize = if (compactTitle == "Echo") 22.sp else 19.sp,
                                        fontFamily = if (compactTitle == "Echo") EchoBrandFontFamily else EchoUiZhFontFamily,
                                        fontWeight = if (compactTitle == "Echo") FontWeight.Medium else FontWeight.SemiBold,
                                        letterSpacing = (-0.3).sp,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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
                                    IconButton(
                                        onClick = {
                                            if (compactSearchOpen || state.query.isNotEmpty()) {
                                                viewModel.updateQuery("")
                                                compactSearchOpen = false
                                            } else {
                                                compactSearchOpen = true
                                            }
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        if (compactSearchOpen || state.query.isNotEmpty()) {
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
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showRulesSheet = true },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = top.uxjl.echo.R.drawable.ic_ph_settings),
                                            contentDescription = "设置",
                                            tint = tokens.iconDefault,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = compactSearchOpen || state.query.isNotEmpty()) {
                                    Surface(
                                        color = tokens.bgSurface,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(0.5.dp, tokens.borderHairline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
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
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }

                                LargeScreenContentFeedPane(
                                    state = state,
                                    selectedAppKey = selectedAppPkg,
                                    viewModel = viewModel,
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                            }

                            AnimatedVisibility(
                                visible = showCompactSidebar,
                                enter = fadeIn(tween(200)),
                                exit = fadeOut(tween(180))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = if (tokens.isDark) 0.54f else 0.26f))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { showCompactSidebar = false }
                                        )
                                )
                            }

                            AnimatedVisibility(
                                visible = showCompactSidebar,
                                enter = slideInHorizontally(
                                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                                    initialOffsetX = { -it }
                                ),
                                exit = slideOutHorizontally(
                                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                                    targetOffsetX = { -it }
                                ),
                                modifier = Modifier.align(Alignment.CenterStart)
                            ) {
                                val overlayWidth = minOf(windowWidth * 0.84f, 304.dp)
                                Surface(
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                                    border = BorderStroke(0.75.dp, tokens.borderHairline),
                                    shadowElevation = if (!tokens.isDark) 12.dp else 0.dp,
                                    modifier = Modifier
                                        .width(overlayWidth)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp))
                                        .arcAmbientCanvas(tokens)
                                        .pointerInput(Unit) {
                                            var closeDrag = 0f
                                            detectHorizontalDragGestures(
                                                onDragStart = { closeDrag = 0f },
                                                onHorizontalDrag = { _, dragAmount ->
                                                    closeDrag += dragAmount
                                                    if (closeDrag < -90f) {
                                                        showCompactSidebar = false
                                                    }
                                                }
                                            )
                                        }
                                ) {
                                    LargeScreenAppDirectoryPane(
                                        state = state,
                                        selectedAppKey = selectedAppPkg,
                                        hasListenerPermission = hasListenerPermission,
                                        settingsActive = showRulesSheet,
                                        compactRows = compactSidebarRows,
                                        allowWholeScroll = allowWholeSidebarScroll,
                                        onSelectAppKey = { appKey ->
                                            selectedAppPkg = appKey
                                            if (appKey != null && state.view == NavView.CLIPBOARD) {
                                                viewModel.selectView(NavView.ALL)
                                            }
                                            showCompactSidebar = false
                                        },
                                        onGrantPermission = {
                                            showCompactSidebar = false
                                            openNotificationListenerSettings(context)
                                        },
                                        viewModel = viewModel,
                                        onOpenRulesSheet = {
                                            showCompactSidebar = false
                                            showRulesSheet = true
                                        },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(end = 10.dp)
                                    )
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
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    if (showMutedSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMutedSheet = false },
            sheetState = sheetState,
            containerColor = tokens.bgSurfaceSolid,
            contentColor = tokens.textPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            MutedAppsSheet(
                mutedApps = state.mutedApps,
                onUnmute = { app ->
                    viewModel.unmuteApp(app.packageName)
                }
            )
        }
    }

    val imgPath = previewImagePath
    if (imgPath != null) {
        FullscreenImageDialog(
            relativePath = imgPath,
            onDismiss = { previewImagePath = null }
        )
    }
    }
}

@Composable
private fun InlineDrilldownPane(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Column(
        modifier = modifier
            .padding(top = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onBack,
                color = tokens.bgSurface,
                shape = CircleShape,
                border = BorderStroke(0.75.dp, tokens.borderHairline)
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
                fontSize = 18.sp,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            content()
        }
    }
}

@Composable
private fun FullscreenImageDialog(
    relativePath: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val echoToast = LocalEchoToast.current
    val scope = rememberCoroutineScope()
    val bitmap by produceState<ImageBitmap?>(initialValue = null, relativePath) {
        value = withContext(Dispatchers.IO) {
            val file = NotificationMediaStore.resolveFile(context, relativePath) ?: return@withContext null
            NotificationMediaStore.decodeSampledBitmap(file, maxEdge = 1800)?.asImageBitmap()
        }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var dragDismissY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (1f - (kotlin.math.abs(dragDismissY) / 900f)).coerceIn(0.45f, 1f)))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale > 1f) offset + pan else Offset.Zero
                    }
                }
                .pointerInput(scale) {
                    if (scale <= 1.02f) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (kotlin.math.abs(dragDismissY) > 160f) {
                                    onDismiss()
                                } else {
                                    dragDismissY = 0f
                                }
                            },
                            onDragCancel = { dragDismissY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dragDismissY += dragAmount
                            }
                        )
                    }
                }
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!,
                    contentDescription = "通知大图预览",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 24.dp)
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y + dragDismissY
                        )
                )
            } else {
                Text(
                    text = "图片加载中…",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                runCatching {
                                    val srcFile = NotificationMediaStore.resolveFile(context, relativePath) ?: return@runCatching false
                                    val values = ContentValues().apply {
                                        put(MediaStore.Images.Media.DISPLAY_NAME, "Echo_${System.currentTimeMillis()}.jpg")
                                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Echo")
                                        }
                                    }
                                    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
                                    context.contentResolver.openOutputStream(uri)?.use { out ->
                                        srcFile.inputStream().use { inp -> inp.copyTo(out) }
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
                    color = Color.White.copy(alpha = 0.16f),
                    shape = CircleShape
                ) {
                    Text(
                        text = "保存",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontFamily = EchoUiZhFontFamily,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                Surface(
                    onClick = onDismiss,
                    color = Color.White.copy(alpha = 0.16f),
                    shape = CircleShape
                ) {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = EchoIcons.Close,
                            contentDescription = "关闭预览",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationThumbnail(
    relativePath: String,
    maxHeightDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, relativePath) {
        value = withContext(Dispatchers.IO) {
            val file = NotificationMediaStore.resolveFile(context, relativePath) ?: return@withContext null
            NotificationMediaStore.decodeSampledBitmap(file, maxEdge = 640)?.asImageBitmap()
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
    onUnmute: (MutedAppEntity) -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .padding(bottom = 18.dp),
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
    onDelete: () -> Unit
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppIconBadge(packageName = item.packageName, appName = item.appName, sizeDp = 34)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.appName,
                    color = tokens.textPrimary,
                    fontSize = 14.sp,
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
            if (!item.isClipboard) {
                IconButton(onClick = onToggleMute, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = EchoIcons.BellOff,
                        contentDescription = if (isMuted) "恢复记录" else "屏蔽此应用",
                        tint = if (isMuted) tokens.amber else tokens.textMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            IconButton(onClick = onToggleStar, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (item.isStarred) EchoIcons.StarFilled else EchoIcons.StarOutline,
                    contentDescription = "标星",
                    tint = if (item.isStarred) tokens.amber else tokens.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = EchoIcons.Trash,
                    contentDescription = "删除",
                    tint = tokens.textMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        SelectionContainer {
            Text(
                text = item.title,
                color = tokens.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 23.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!item.isClipboard && threadCount >= 2 && item.category != AppCategory.SYSTEM.code) {
            Surface(
                onClick = onOpenThread,
                color = tokens.bgSubtle,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.5.dp, tokens.borderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "查看同会话上下文",
                        color = tokens.textPrimary,
                        fontSize = 12.5.sp,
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

        if (item.imagePath != null) {
            NotificationThumbnail(
                relativePath = item.imagePath,
                maxHeightDp = 240,
                onClick = { onOpenImage(item.imagePath) }
            )
        }

        Surface(
            color = tokens.bgSubtle,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.5.dp, tokens.borderHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                SelectionContainer {
                    Text(
                        text = item.content.ifEmpty { "(无正文内容)" },
                        color = tokens.textPrimary,
                        fontSize = 14.5.sp,
                        lineHeight = 22.sp
                    )
                }
            }
        }

        if (item.otpCode != null) {
            Surface(
                onClick = {
                    copyToClipboard(context, item.otpCode)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                color = tokens.accentSoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("识别到验证码", color = tokens.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = item.otpCode,
                        color = tokens.accent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        val cachedActions = remember(item.id) { NotificationActionCache.get(item.id) }
        val replyAction = remember(cachedActions) { cachedActions.firstOrNull { it.remoteInput != null } }
        val buttonActions = remember(cachedActions) { cachedActions.filter { it.remoteInput == null } }
        var replyDraft by remember(item.id) { mutableStateOf("") }

        if (replyAction != null) {
            Surface(
                color = tokens.bgSubtle,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.5.dp, tokens.borderHairline),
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

        if (buttonActions.isNotEmpty() || !item.isClipboard) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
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
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                if (!item.isClipboard) {
                    Surface(
                        onClick = {
                            val ok = AlertDispatcher.restoreToShade(context, item)
                            echoToast.show(
                                if (ok) "已重新挂回系统通知栏" else "请先在系统设置中开启 Echo 通知权限"
                            )
                        },
                        color = tokens.bgSubtle,
                        shape = CircleShape,
                        border = BorderStroke(0.5.dp, tokens.borderHairline)
                    ) {
                        Text(
                            text = "挂回通知栏",
                            color = tokens.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        onClick = onCreateRuleFromItem,
                        color = tokens.bgSubtle,
                        shape = CircleShape,
                        border = BorderStroke(0.5.dp, tokens.borderHairline)
                    ) {
                        Text(
                            text = "按此条建规则",
                            color = tokens.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = {
                    copyToClipboard(context, item.content)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    copiedFull = true
                },
                color = if (copiedFull) tokens.greenSoft else tokens.bgSubtle,
                shape = CircleShape,
                border = BorderStroke(0.5.dp, tokens.borderHairline),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 11.dp),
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
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!item.isClipboard) {
                Surface(
                    onClick = onDirectJump,
                    color = tokens.textPrimary,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 11.dp),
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
                        Text(
                            text = if (hasDirect) "直达原对话" else "打开原应用",
                            color = tokens.bgSurface,
                            fontSize = 13.5.sp,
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
    val bitmap = remember(packageName) {
        iconCache.getOrPut(packageName) {
            try {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                drawableToBitmap(drawable)?.asImageBitmap()
            } catch (_: Throwable) {
                null
            }
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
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
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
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
private fun SidebarNavItem(
    label: String,
    count: Int,
    active: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Surface(
        onClick = onClick,
        color = if (active) tokens.bgSurface else tokens.bgSubtle,
        shape = RoundedCornerShape(12.dp),
        border = if (active) BorderStroke(0.5.dp, tokens.borderHairline) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (active) tokens.textPrimary else tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = count.toString(),
                fontSize = 12.sp,
                color = if (active) tokens.accent else tokens.textMuted,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun FeedPane(
    state: UiState,
    showCompactStrip: Boolean,
    isParallelMode: Boolean,
    selectedItemId: Long?,
    selectedThreadKey: String?,
    hasListenerPermission: Boolean,
    viewModel: EchoViewModel,
    onOpenDetail: (NotificationEntity) -> Unit,
    onOpenThread: (NotificationThread) -> Unit,
    onDirectJump: (NotificationEntity) -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenMutedSheet: () -> Unit,
    onOpenRulesSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    var clipDraft by remember { mutableStateOf("") }
    val activeCategories = remember(state.allItems) {
        AppCategory.entries.filter { cat -> state.allItems.any { it.category == cat.code } }
    }

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showCompactStrip) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Echo",
                        fontSize = 23.sp,
                        fontFamily = EchoBrandFontFamily,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.4).sp,
                        color = tokens.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(onClick = onOpenRulesSheet, color = tokens.accentSoft, shape = CircleShape) {
                            Text(
                                text = "控制中心",
                                color = tokens.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        if (state.mutedApps.isNotEmpty()) {
                            Surface(onClick = onOpenMutedSheet, color = tokens.amberSoft, shape = CircleShape) {
                                Text(
                                    text = "已屏蔽 ${state.mutedApps.size}",
                                    color = tokens.amber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (!hasListenerPermission) {
                            Surface(
                                onClick = { openNotificationListenerSettings(context) },
                                color = tokens.amberSoft,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "未开启监听",
                                    color = tokens.amber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = tokens.bgSurface,
                shape = CircleShape,
                border = BorderStroke(0.5.dp, tokens.borderHairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = EchoIcons.Search,
                        contentDescription = null,
                        tint = tokens.textMuted,
                        modifier = Modifier.size(17.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (state.query.isEmpty()) {
                            Text(
                                text = "搜索发件人、内容或验证码…",
                                color = tokens.textMuted,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = state.query,
                            onValueChange = viewModel::updateQuery,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = tokens.textPrimary,
                                fontSize = 14.sp,
                                fontFamily = EchoUiZhFontFamily
                            ),
                            cursorBrush = SolidColor(tokens.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (showCompactStrip) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipPill("全部", state.view == NavView.ALL && state.selectedCategory == null && state.selectedPackage == null) {
                        viewModel.selectView(NavView.ALL)
                    }
                    FilterChipPill("会话", state.view == NavView.THREADS) {
                        viewModel.selectView(NavView.THREADS)
                    }
                    FilterChipPill("验证码", state.view == NavView.OTP) {
                        viewModel.selectView(NavView.OTP)
                    }
                    FilterChipPill("取件码", state.view == NavView.PICKUP) {
                        viewModel.selectView(NavView.PICKUP)
                    }
                    FilterChipPill("账单", state.view == NavView.BILLS) {
                        viewModel.selectView(NavView.BILLS)
                    }
                    FilterChipPill("图片", state.view == NavView.MEDIA) {
                        viewModel.selectView(NavView.MEDIA)
                    }
                    FilterChipPill("已拦截", state.view == NavView.FILTERED) {
                        viewModel.selectView(NavView.FILTERED)
                    }
                    FilterChipPill("剪贴板", state.view == NavView.CLIPBOARD) {
                        viewModel.selectView(NavView.CLIPBOARD)
                    }
                    FilterChipPill("已标星", state.view == NavView.STARRED) {
                        viewModel.selectView(NavView.STARRED)
                    }
                    if (state.flags.enableAutoCategorize) activeCategories.forEach { cat ->
                        FilterChipPill(cat.label, state.selectedCategory == cat) {
                            viewModel.toggleCategory(cat)
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!hasListenerPermission) {
                item(key = "perm_banner") {
                    PermissionBanner(
                        onGrant = {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    )
                }
            }

            if (state.view == NavView.BILLS) {
                item(key = "bill_summary") {
                    val b = state.billSummary
                    BillSummaryCard(summary = b)
                }
            }

            if (state.view == NavView.CLIPBOARD) {
                item(key = "clip_composer") {
                    Surface(
                        color = tokens.bgSurface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(0.5.dp, tokens.borderHairline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (clipDraft.isEmpty()) {
                                    Text("输入或粘贴文本存入剪贴板历史…", color = tokens.textMuted, fontSize = 13.5.sp)
                                }
                                BasicTextField(
                                    value = clipDraft,
                                    onValueChange = { clipDraft = it },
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
                                    viewModel.addClipboardNote(clipDraft)
                                    clipDraft = ""
                                },
                                color = tokens.accent,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "记录",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (state.view == NavView.THREADS) {
                if (state.threads.isEmpty()) {
                    item(key = "empty_threads") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("暂无会话聚合记录", color = tokens.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("同一联系人或群聊的多条通知将自动归拢于此", color = tokens.textMuted, fontSize = 12.5.sp)
                        }
                    }
                } else {
                    items(state.threads, key = { "thread_${it.key}" }) { thread ->
                        ThreadSummaryCard(
                            thread = thread,
                            isSelected = thread.key == selectedThreadKey,
                            onClick = { onOpenThread(thread) }
                        )
                    }
                }
            } else if (state.filteredItems.isEmpty()) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("暂无通知记录", color = tokens.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("开启通知使用权后，收到的新消息会自动在此留档", color = tokens.textMuted, fontSize = 12.5.sp)
                    }
                }
            } else {
                items(state.filteredItems, key = { it.id }) { item ->
                    NotificationCard(
                        item = item,
                        tapToOpenApp = if (isParallelMode) false else state.flags.tapCardToOpenApp,
                        isSelected = item.id == selectedItemId,
                        isParallelMode = isParallelMode,
                        onOpenDetail = { onOpenDetail(item) },
                        onDirectJump = { onDirectJump(item) },
                        onOpenImage = { path -> onOpenImage(path) },
                        onToggleStar = { viewModel.toggleStar(item) },
                        onTogglePickedUp = { viewModel.togglePickedUp(item) },
                        onDelete = { viewModel.deleteItem(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(label: String, active: Boolean, onClick: () -> Unit) {
    val tokens = LocalUxjlTokens.current
    Surface(
        onClick = onClick,
        color = if (active) tokens.textPrimary else tokens.bgSurface,
        shape = CircleShape,
        border = if (active) null else BorderStroke(0.5.dp, tokens.borderHairline)
    ) {
        Text(
            text = label,
            color = if (active) tokens.bgSurface else tokens.textSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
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
                text = "静默归档通知、提取验证码与账单。读取通知与本机应用信息仅用于本地归类与过滤，所有数据仅存于本机。",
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
                    text = "隐私与数据",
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
                    enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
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
                                        context.startActivity(
                                            Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null)
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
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
                Surface(
                    color = tokens.bgCanvas,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(0.75.dp, tokens.borderHairline),
                    modifier = Modifier
                        .fillMaxWidth(0.90f)
                        .widthIn(max = 460.dp)
                        .heightIn(max = 560.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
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
                                fontSize = 17.sp,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "关闭",
                                color = tokens.textSecondary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { activeLegalDoc = null }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            AboutDocumentView(doc = doc)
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
            Surface(onClick = onGrant, color = tokens.accent, shape = CircleShape) {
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotificationCard(
    item: NotificationEntity,
    tapToOpenApp: Boolean,
    isSelected: Boolean = false,
    isParallelMode: Boolean = false,
    onOpenDetail: () -> Unit,
    onDirectJump: () -> Unit,
    onOpenImage: (String) -> Unit,
    onToggleStar: () -> Unit,
    onTogglePickedUp: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val echoToast = LocalEchoToast.current
    val haptic = LocalHapticFeedback.current
    var copiedOtp by remember(item.id) { mutableStateOf(false) }
    val hasDirect = remember(item.id) { PendingIntentCache.hasDirectIntent(item.id) }
    val categoryLabel = remember(item.category) { AppCategory.fromCode(item.category).label }

    LaunchedEffect(copiedOtp) {
        if (copiedOtp) {
            delay(1600)
            copiedOtp = false
        }
    }

    val timeStr = remember(item.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    }

    val cardShape = RoundedCornerShape(18.dp)
    Surface(
        color = tokens.bgSurface,
        shape = cardShape,
        border = arcGlassBorder(tokens, isSelected = isSelected),
                modifier = Modifier
            .clip(cardShape)
            .combinedClickable(
                onClick = {
                    if (!item.isClipboard && tapToOpenApp) {
                        onDirectJump()
                    } else {
                        onOpenDetail()
                    }
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onOpenDetail()
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Icon(
                                imageVector = EchoIcons.StarFilled,
                                contentDescription = "已标星",
                                tint = tokens.amber,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable(onClick = onToggleStar)
                            )
                        }
                        Text(
                            text = timeStr,
                            color = tokens.textMuted,
                            fontSize = 11.5.sp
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
                    shape = CircleShape
                ) {
                    Text(
                        text = "已自动划掉 · ${item.matchedRuleName}",
                        color = tokens.amber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            if (item.imagePath != null) {
                NotificationThumbnail(
                    relativePath = item.imagePath,
                    maxHeightDp = 176,
                    onClick = { onOpenImage(item.imagePath) }
                )
            }

            if (item.billAmountCents != null) {
                val isIncome = item.billType == "INCOME"
                Surface(
                    color = if (isIncome) tokens.greenSoft else tokens.bgSubtle,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, if (isIncome) tokens.green.copy(alpha = 0.25f) else tokens.borderHairline)
                ) {
                    Text(
                        text = if (isIncome) "收入 +¥${BillExtractor.formatYuan(item.billAmountCents)}" else "支出 ¥${BillExtractor.formatYuan(item.billAmountCents)}",
                        color = if (isIncome) tokens.green else tokens.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EchoUiZhFontFamily,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            if (!item.pickupCode.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (item.isPickedUp) tokens.bgSubtle else tokens.amberSoft,
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        onClick = onTogglePickedUp,
                        color = if (item.isPickedUp) tokens.greenSoft else tokens.bgSubtle,
                        shape = CircleShape,
                        border = BorderStroke(0.5.dp, tokens.borderHairline)
                    ) {
                        Text(
                            text = if (item.isPickedUp) "✓ 已取件" else "标记已取",
                            color = if (item.isPickedUp) tokens.green else tokens.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        color = if (copiedOtp) tokens.greenSoft else tokens.accentSoft,
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                copyToClipboard(context, item.otpCode)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                copiedOtp = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (copiedOtp) {
                                Icon(
                                    imageVector = EchoIcons.Check,
                                    contentDescription = null,
                                    tint = tokens.green,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text("已复制", color = tokens.green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            } else {
                                Text(
                                    text = item.otpCode,
                                    color = tokens.accent,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Echo", text))
}


@Composable
private fun ThreadSummaryCard(
    thread: NotificationThread,
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val timeStr = remember(thread.latestItem.timestamp) {
        val nowCal = java.util.Calendar.getInstance()
        val itemCal = java.util.Calendar.getInstance().apply { timeInMillis = thread.latestItem.timestamp }
        val sameDay = nowCal.get(java.util.Calendar.YEAR) == itemCal.get(java.util.Calendar.YEAR) &&
            nowCal.get(java.util.Calendar.DAY_OF_YEAR) == itemCal.get(java.util.Calendar.DAY_OF_YEAR)
        val pattern = if (sameDay) "HH:mm" else "MM-dd HH:mm"
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(thread.latestItem.timestamp))
    }
    Surface(
        onClick = onClick,
        color = tokens.bgSurface,
        shape = RoundedCornerShape(18.dp),
        border = arcGlassBorder(tokens, isSelected = isSelected)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            fontSize = 11.5.sp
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
                overflow = TextOverflow.Ellipsis
            )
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
            Surface(onClick = onDirectJump, color = tokens.textPrimary, shape = CircleShape) {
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
    onSelectAppKey: (String?) -> Unit,
    onGrantPermission: () -> Unit,
    viewModel: EchoViewModel,
    onOpenRulesSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var searchExpanded by remember { mutableStateOf(false) }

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
    val topFade by animateDpAsState(
        targetValue = if (sidebarListState.canScrollBackward) 28.dp else 0.dp,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "sidebar_top_fade"
    )
    val bottomFade by animateDpAsState(
        targetValue = if (sidebarListState.canScrollForward) 28.dp else 0.dp,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "sidebar_bottom_fade"
    )

    Column(
        modifier = modifier
            .padding(start = 14.dp, end = 4.dp, top = 12.dp)
    ) {
        // 1. Minimal Top Bar: Editorial Serif Echo + status pill + magnifying glass search toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, bottom = 10.dp),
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
                        color = tokens.amberSoft,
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
                IconButton(
                    onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded && state.query.isNotEmpty()) {
                            viewModel.updateQuery("")
                        }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    if (searchExpanded || state.query.isNotEmpty()) {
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

        // Expandable search bar (hidden by default)
        if (searchExpanded || state.query.isNotEmpty()) {
            Surface(
                color = tokens.bgSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.5.dp, tokens.borderHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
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
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 2. Unified Smooth Scrollable Sidebar with non-linear DstIn fading edges
        LazyColumn(
            state = sidebarListState,
            modifier = Modifier
                .weight(1f)
                .verticalFadingEdge(topFade = topFade, bottomFade = bottomFade),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            contentPadding = PaddingValues(top = 2.dp, bottom = 14.dp)
        ) {
            items(primaryViews, key = { it.nav.name }) { def ->
                val isSelected = !settingsActive && selectedAppKey == null && state.view == def.nav
                SidebarNavItemRow(
                    label = def.label,
                    iconRes = def.iconRes,
                    accentColor = def.badgeColor,
                    count = def.count,
                    selected = isSelected,
                    verticalPad = rowVerticalPad,
                    onClick = {
                        onSelectAppKey(null)
                        viewModel.selectView(def.nav)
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
                AnimatedVisibility(
                    visible = othersExpanded,
                    enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        secondaryViews.forEach { def ->
                            val isSelected = !settingsActive && selectedAppKey == null && state.view == def.nav
                            SidebarNavItemRow(
                                label = def.label,
                                iconRes = def.iconRes,
                                accentColor = def.badgeColor,
                                count = def.count,
                                selected = isSelected,
                                verticalPad = rowVerticalPad,
                                indented = true,
                                onClick = {
                                    onSelectAppKey(null)
                                    viewModel.selectView(def.nav)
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
                    SidebarAppItemRow(
                        entry = entry,
                        selected = !settingsActive && selectedAppKey == entry.appKey,
                        onClick = { onSelectAppKey(entry.appKey) }
                    )
                }
            }
        }

        // 3. Fixed Bottom Footer: Settings gear pinned at bottom-right of left pane
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = navBottom + 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onOpenRulesSheet,
                color = if (settingsActive) tokens.bgSurface else Color.Transparent,
                shape = CircleShape,
                border = if (settingsActive) arcGlassBorder(tokens) else null,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        painter = painterResource(id = top.uxjl.echo.R.drawable.ic_ph_settings),
                        contentDescription = "设置与控制中心",
                        tint = if (settingsActive) tokens.accent else tokens.iconDefault,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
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
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val badgeBg by animateColorAsState(
        targetValue = accentColor.copy(alpha = if (selected) 0.15f else 0.09f),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "sidebar_badge_bg"
    )
    val badgeBorder by animateColorAsState(
        targetValue = accentColor.copy(alpha = if (selected) 0.22f else 0.12f),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "sidebar_badge_border"
    )
    val iconTint by animateColorAsState(
        targetValue = accentColor.copy(alpha = if (selected) 1.0f else 0.85f),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "sidebar_icon_tint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sidebar_icon_scale"
    )
    val badgeSize = if (indented) 26.dp else 28.dp
    val badgeShape = RoundedCornerShape(9.dp)
    Surface(
        onClick = onClick,
        color = if (selected) tokens.bgSurface else Color.Transparent,
        shape = RoundedCornerShape(13.dp),
        border = if (selected) arcGlassBorder(tokens) else null,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) 10.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = verticalPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .background(badgeBg, badgeShape)
                    .border(0.5.dp, badgeBorder, badgeShape)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(if (indented) 16.5.dp else 18.dp)
                )
            }
            Text(
                text = label,
                color = if (selected) accentColor else tokens.textPrimary,
                fontSize = 14.sp,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (count > 0) {
                Text(
                    text = if (count > 99) "99+" else count.toString(),
                    color = if (selected) accentColor else tokens.textMuted,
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
    val othersAccent = if (hasActiveChild) tokens.accent else if (tokens.isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "others_chevron_rotation"
    )
    val badgeBg by animateColorAsState(
        targetValue = othersAccent.copy(alpha = if (hasActiveChild || expanded) 0.14f else 0.09f),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "others_badge_bg"
    )
    val badgeBorder by animateColorAsState(
        targetValue = othersAccent.copy(alpha = if (hasActiveChild || expanded) 0.22f else 0.12f),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "others_badge_border"
    )
    val iconTint by animateColorAsState(
        targetValue = othersAccent.copy(alpha = if (hasActiveChild || expanded) 1.0f else 0.85f),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "others_icon_tint"
    )
    val badgeShape = RoundedCornerShape(9.dp)
    Surface(
        onClick = onClick,
        color = if (hasActiveChild) tokens.bgSurface else Color.Transparent,
        shape = RoundedCornerShape(13.dp),
        border = if (hasActiveChild) arcGlassBorder(tokens) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = verticalPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(badgeBg, badgeShape)
                    .border(0.5.dp, badgeBorder, badgeShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = top.uxjl.echo.R.drawable.ic_ph_more_grid),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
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
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Surface(
        onClick = onClick,
        color = if (selected) tokens.bgSurface else Color.Transparent,
        shape = RoundedCornerShape(13.dp),
        border = if (selected) arcGlassBorder(tokens) else null,
                modifier = Modifier.fillMaxWidth()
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
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (entry.count > 99) "99+" else entry.count.toString(),
                color = if (selected) tokens.accent else tokens.textMuted,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun LargeScreenContentFeedPane(
    state: UiState,
    selectedAppKey: String?,
    viewModel: EchoViewModel,
    onOpenDetail: (NotificationEntity) -> Unit,
    onOpenThread: (NotificationThread) -> Unit,
    onDirectJump: (NotificationEntity) -> Unit,
    onOpenImage: (String) -> Unit,
    onToggleMuteApp: (pkg: String, appName: String, currentlyMuted: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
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
    val visibleThreads = remember(state.threads, selectedAppKey) {
        if (selectedAppKey == null) state.threads
        else state.threads.filter { "${it.packageName}::${if (it.latestItem.isCloneApp) 1 else 0}" == selectedAppKey }
    }
    val selectedAppName = remember(state.allItems, selectedAppKey) {
        selectedAppKey?.let { key ->
            state.allItems.firstOrNull { "${it.packageName}::${if (it.isCloneApp) 1 else 0}" == key }?.appName
        }
    }
    val isAppMuted = selectedAppPkg != null && state.mutedApps.any { it.packageName == selectedAppPkg }

    Column(
        modifier = modifier
            .padding(start = 4.dp, end = 16.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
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
                Surface(
                    onClick = { onToggleMuteApp(selectedAppPkg, selectedAppName, isAppMuted) },
                    color = if (isAppMuted) tokens.amberSoft else tokens.bgSurface,
                    shape = CircleShape,
                    border = BorderStroke(0.5.dp, tokens.borderHairline)
                ) {
                    Text(
                        text = if (isAppMuted) "已屏蔽" else "屏蔽此应用",
                        color = if (isAppMuted) tokens.amber else tokens.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (state.view == NavView.BILLS && selectedAppKey == null) {
            BillSummaryCard(summary = state.billSummary)
        }

        val isEmpty = if (state.view == NavView.THREADS && selectedAppKey == null) visibleThreads.isEmpty() else visibleItems.isEmpty()
        if (isEmpty) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "暂无记录",
                    color = tokens.textMuted,
                    fontSize = 13.5.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = navBottom + 24.dp)
            ) {
                if (state.view == NavView.THREADS && selectedAppKey == null) {
                    items(visibleThreads, key = { it.key }) { thread ->
                        ThreadSummaryCard(
                            thread = thread,
                            isSelected = false,
                            onClick = { onOpenThread(thread) }
                        )
                    }
                } else {
                    items(visibleItems, key = { it.id }) { item ->
                        NotificationCard(
                            item = item,
                            tapToOpenApp = state.flags.tapCardToOpenApp,
                            isSelected = false,
                            isParallelMode = false,
                            onOpenDetail = { onOpenDetail(item) },
                            onDirectJump = { onDirectJump(item) },
                            onOpenImage = { path -> onOpenImage(path) },
                            onToggleStar = { viewModel.toggleStar(item) },
                            onTogglePickedUp = { viewModel.togglePickedUp(item) },
                            onDelete = { viewModel.deleteItem(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BillSummaryCard(summary: BillSummary) {
    val tokens = LocalUxjlTokens.current
    Surface(
        color = tokens.bgSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.75.dp, tokens.borderHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "今日支出",
                    color = tokens.textMuted,
                    fontSize = 12.sp,
                    fontFamily = EchoUiZhFontFamily
                )
                Text(
                    text = "¥${BillExtractor.formatYuan(summary.todayExpenseCents)}",
                    color = tokens.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EchoUiZhFontFamily,
                    maxLines = 1
                )
                Text(
                    text = "收入 ¥${BillExtractor.formatYuan(summary.todayIncomeCents)}",
                    color = if (summary.todayIncomeCents > 0L) tokens.green else tokens.textMuted,
                    fontSize = 12.sp,
                    fontFamily = EchoUiZhFontFamily
                )
            }
            Box(
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .width(0.75.dp)
                    .height(48.dp)
                    .background(tokens.borderHairline)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "本月支出",
                    color = tokens.textMuted,
                    fontSize = 12.sp,
                    fontFamily = EchoUiZhFontFamily
                )
                Text(
                    text = "¥${BillExtractor.formatYuan(summary.monthExpenseCents)}",
                    color = tokens.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EchoUiZhFontFamily,
                    maxLines = 1
                )
                Text(
                    text = "收入 ¥${BillExtractor.formatYuan(summary.monthIncomeCents)}",
                    color = if (summary.monthIncomeCents > 0L) tokens.green else tokens.textMuted,
                    fontSize = 12.sp,
                    fontFamily = EchoUiZhFontFamily
                )
            }
        }
    }
}

