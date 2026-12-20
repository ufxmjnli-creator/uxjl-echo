package top.uxjl.echo.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import top.uxjl.echo.ui.theme.LocalUxjlTokens
import top.uxjl.echo.util.AlertDispatcher
import top.uxjl.echo.util.AppCategory
import top.uxjl.echo.util.NotificationActionCache
import top.uxjl.echo.util.JumpOutcome
import top.uxjl.echo.util.NotificationMediaStore
import top.uxjl.echo.util.PendingIntentCache
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val iconCache = mutableMapOf<String, ImageBitmap?>()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: EchoViewModel,
    widthSizeClass: WindowWidthSizeClass,
    hasListenerPermission: Boolean
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isExpanded = widthSizeClass == WindowWidthSizeClass.Expanded
    var activeDetailItem by remember { mutableStateOf<NotificationEntity?>(null) }
    var activeThreadKey by remember { mutableStateOf<String?>(null) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }
    var showMutedSheet by remember { mutableStateOf(false) }
    var showRulesSheet by remember { mutableStateOf(false) }

    val handleJump: (NotificationEntity) -> Unit = { item ->
        if (!state.flags.enableDirectJump) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
            } else {
                Toast.makeText(context, "无法打开 ${item.appName}", Toast.LENGTH_SHORT).show()
            }
        } else {
            when (PendingIntentCache.launch(context, item.id, item.packageName)) {
                JumpOutcome.DIRECT_THREAD -> Unit
                JumpOutcome.APP_FALLBACK -> {
                    Toast.makeText(context, "直达会话已过期，已为你打开原应用", Toast.LENGTH_SHORT).show()
                }
                JumpOutcome.FAILED -> {
                    Toast.makeText(context, "无法打开 ${item.appName}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgCanvas)
            .statusBarsPadding()
    ) {
        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                SidebarPane(
                    state = state,
                    onSelectView = viewModel::selectView,
                    onToggleCategory = viewModel::toggleCategory,
                    onTogglePackage = viewModel::togglePackage,
                    onOpenMutedSheet = { showMutedSheet = true },
                    onOpenRulesSheet = { showRulesSheet = true },
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(268.dp)
                )
                FeedPane(
                    state = state,
                    showCompactStrip = false,
                    hasListenerPermission = hasListenerPermission,
                    viewModel = viewModel,
                    onOpenDetail = { activeDetailItem = it },
                onOpenThread = { activeThreadKey = it.key },
                    onOpenThread = { activeThreadKey = it.key },
                    onDirectJump = handleJump,
                    onOpenImage = { previewImagePath = it },
                    onOpenMutedSheet = { showMutedSheet = true },
                    onOpenRulesSheet = { showRulesSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            FeedPane(
                state = state,
                showCompactStrip = true,
                hasListenerPermission = hasListenerPermission,
                viewModel = viewModel,
                onOpenDetail = { activeDetailItem = it },
                onDirectJump = handleJump,
                onOpenImage = { previewImagePath = it },
                onOpenMutedSheet = { showMutedSheet = true },
                onOpenRulesSheet = { showRulesSheet = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    val detail = activeDetailItem
    if (detail != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isMuted = state.mutedApps.any { it.packageName == detail.packageName }
        ModalBottomSheet(
            onDismissRequest = { activeDetailItem = null },
            sheetState = sheetState,
            containerColor = tokens.bgSurface,
            contentColor = tokens.textPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            val detailThreadKey = "${detail.packageName}::${detail.title.trim()}"
            val detailThreadCount = state.threads.firstOrNull { it.key == detailThreadKey }?.count ?: 0
            NotificationDetailSheet(
                item = detail,
                isMuted = isMuted,
                threadCount = detailThreadCount,
                onOpenThread = {
                    activeDetailItem = null
                    activeThreadKey = detailThreadKey
                },
                onDismiss = { activeDetailItem = null },
                onDirectJump = {
                    handleJump(detail)
                    activeDetailItem = null
                },
                onOpenImage = { path -> previewImagePath = path },
                onToggleMute = {
                    if (isMuted) {
                        viewModel.unmuteApp(detail.packageName)
                        Toast.makeText(context, "已恢复记录 ${detail.appName}", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.muteApp(detail.packageName, detail.appName)
                        Toast.makeText(context, "已屏蔽 ${detail.appName} 的后续通知", Toast.LENGTH_SHORT).show()
                    }
                },
                onToggleStar = {
                    viewModel.toggleStar(detail)
                    activeDetailItem = detail.copy(isStarred = !detail.isStarred)
                },
                onDelete = {
                    viewModel.deleteItem(detail)
                    activeDetailItem = null
                }
            )
        }
    }

    val selectedThread = activeThreadKey?.let { key -> state.threads.firstOrNull { it.key == key } }
    if (selectedThread != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeThreadKey = null },
            sheetState = sheetState,
            containerColor = tokens.bgSurface,
            contentColor = tokens.textPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            ThreadConversationSheet(
                thread = selectedThread,
                onDirectJump = {
                    handleJump(selectedThread.latestItem)
                    activeThreadKey = null
                },
                onOpenImage = { path -> previewImagePath = path }
            )
        }
    }

    if (showMutedSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMutedSheet = false },
            sheetState = sheetState,
            containerColor = tokens.bgSurface,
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

    if (showRulesSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showRulesSheet = false },
            sheetState = sheetState,
            containerColor = tokens.bgSurface,
            contentColor = tokens.textPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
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
                onImportBackup = viewModel::importBackupFromUri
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

@Composable
private fun FullscreenImageDialog(
    relativePath: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, relativePath) {
        value = withContext(Dispatchers.IO) {
            val file = NotificationMediaStore.resolveFile(context, relativePath) ?: return@withContext null
            NotificationMediaStore.decodeSampledBitmap(file, maxEdge = 1600)?.asImageBitmap()
        }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale > 1f) offset + pan else Offset.Zero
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
                        .padding(16.dp)
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                )
            } else {
                Text(
                    text = "图片加载中…",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Surface(
                onClick = onDismiss,
                color = Color.White.copy(alpha = 0.16f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = EchoIcons.Close,
                    contentDescription = "关闭预览",
                    tint = Color.White,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(20.dp)
                )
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
            .fillMaxWidth()
            .heightIn(max = maxHeightDp.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.bgSubtle)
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
        Surface(
            color = Color.Black.copy(alpha = 0.56f),
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
        ) {
            Text(
                text = "点击查看大图",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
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
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(item.timestamp))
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
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppIconBadge(packageName = item.packageName, appName = item.appName, sizeDp = 40)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = tokens.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${item.appName} · $categoryLabel · $fullTime",
                    color = tokens.textMuted,
                    fontSize = 12.sp
                )
            }
            if (!item.isClipboard) {
                IconButton(onClick = onToggleMute, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = EchoIcons.BellOff,
                        contentDescription = if (isMuted) "恢复记录" else "屏蔽此应用",
                        tint = if (isMuted) tokens.amber else tokens.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            IconButton(onClick = onToggleStar, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (item.isStarred) EchoIcons.StarFilled else EchoIcons.StarOutline,
                    contentDescription = "标星",
                    tint = if (item.isStarred) tokens.amber else tokens.textMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = EchoIcons.Trash,
                    contentDescription = "删除",
                    tint = tokens.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (!item.isClipboard && threadCount >= 2) {
            Surface(
                onClick = onOpenThread,
                color = tokens.accentSoft,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("无痕查看同会话上下文（防撤回连贯视图）", color = tokens.accent, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    Text("共 $threadCount 条 ›", color = tokens.accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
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
                Text(
                    text = item.content.ifEmpty { "(无正文内容)" },
                    color = tokens.textPrimary,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp
                )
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
                    Box(modifier = Modifier.weight(1f)) {
                        if (replyDraft.isEmpty()) {
                            Text("直接快捷回复（无需打开原应用）…", color = tokens.textMuted, fontSize = 13.sp)
                        }
                        BasicTextField(
                            value = replyDraft,
                            onValueChange = { replyDraft = it },
                            singleLine = true,
                            textStyle = TextStyle(color = tokens.textPrimary, fontSize = 13.5.sp),
                            cursorBrush = SolidColor(tokens.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Surface(
                        onClick = {
                            if (replyDraft.isNotBlank()) {
                                val ok = NotificationActionCache.sendReply(context, replyAction, replyDraft)
                                if (ok) {
                                    Toast.makeText(context, "快捷回复已发送", Toast.LENGTH_SHORT).show()
                                    replyDraft = ""
                                } else {
                                    Toast.makeText(context, "快捷回复通道已过期，请直接打开原对话", Toast.LENGTH_SHORT).show()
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
                            Toast.makeText(
                                context,
                                if (ok) "已执行：${act.title}" else "原通知动作已过期",
                                Toast.LENGTH_SHORT
                            ).show()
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
                            Toast.makeText(
                                context,
                                if (ok) "已重新挂回系统通知栏" else "请先在系统设置中开启 Echo 通知权限",
                                Toast.LENGTH_SHORT
                            ).show()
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
                    color = tokens.accent,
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
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasDirect) "直达原对话" else "打开原应用",
                            color = Color.White,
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
private fun SidebarPane(
    state: UiState,
    onSelectView: (NavView) -> Unit,
    onToggleCategory: (AppCategory) -> Unit,
    onTogglePackage: (String) -> Unit,
    onOpenMutedSheet: () -> Unit,
    onOpenRulesSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val categories = remember(state.allItems) {
        AppCategory.entries
            .map { cat -> cat to state.allItems.count { it.category == cat.code } }
            .filter { it.second > 0 }
    }
    val apps = remember(state.allItems) {
        state.allItems
            .groupBy { it.packageName }
            .map { (pkg, list) -> Triple(pkg, list.first().appName, list.size) }
            .sortedByDescending { it.third }
    }

    Column(
        modifier = modifier
            .background(tokens.bgSubtle)
            .padding(horizontal = 14.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Echo",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(onClick = onOpenRulesSheet, color = tokens.accentSoft, shape = CircleShape) {
                    Text(
                        text = "规则 ${state.rules.count { it.enabled }}",
                        color = tokens.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (state.mutedApps.isNotEmpty()) {
                    Surface(onClick = onOpenMutedSheet, color = tokens.amberSoft, shape = CircleShape) {
                        Text(
                            text = "屏蔽 ${state.mutedApps.size}",
                            color = tokens.amber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            item(key = "nav_all") {
                SidebarNavItem("全部记录", state.allItems.size, state.view == NavView.ALL && state.selectedCategory == null && state.selectedPackage == null) {
                    onSelectView(NavView.ALL)
                }
            }
            item(key = "nav_threads") {
                SidebarNavItem("会话聚合", state.threads.size, state.view == NavView.THREADS) {
                    onSelectView(NavView.THREADS)
                }
            }
            item(key = "nav_otp") {
                SidebarNavItem("验证码", state.allItems.count { it.otpCode != null }, state.view == NavView.OTP) {
                    onSelectView(NavView.OTP)
                }
            }
            item(key = "nav_pickup") {
                SidebarNavItem("取件码", state.allItems.count { !it.pickupCode.isNullOrBlank() && !it.isPickedUp }, state.view == NavView.PICKUP) {
                    onSelectView(NavView.PICKUP)
                }
            }
            item(key = "nav_media") {
                SidebarNavItem("截屏与图片", state.allItems.count { it.imagePath != null }, state.view == NavView.MEDIA) {
                    onSelectView(NavView.MEDIA)
                }
            }
            item(key = "nav_filtered") {
                SidebarNavItem("已拦截降噪", state.allItems.count { it.wasFiltered }, state.view == NavView.FILTERED) {
                    onSelectView(NavView.FILTERED)
                }
            }
            item(key = "nav_clip") {
                SidebarNavItem("剪贴板", state.allItems.count { it.isClipboard }, state.view == NavView.CLIPBOARD) {
                    onSelectView(NavView.CLIPBOARD)
                }
            }
            item(key = "nav_star") {
                SidebarNavItem("已标星", state.allItems.count { it.isStarred }, state.view == NavView.STARRED) {
                    onSelectView(NavView.STARRED)
                }
            }

            if (state.flags.enableAutoCategorize && categories.isNotEmpty()) {
                item(key = "header_cat") {
                    Text(
                        text = "智能分类",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textMuted,
                        modifier = Modifier.padding(start = 10.dp, top = 12.dp, bottom = 4.dp)
                    )
                }
                items(categories, key = { "cat_${it.first.code}" }) { (cat, count) ->
                    SidebarNavItem(
                        label = cat.label,
                        count = count,
                        active = state.selectedCategory == cat,
                        onClick = { onToggleCategory(cat) }
                    )
                }
            }

            if (apps.isNotEmpty()) {
                item(key = "header_apps") {
                    Text(
                        text = "应用来源",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textMuted,
                        modifier = Modifier.padding(start = 10.dp, top = 12.dp, bottom = 4.dp)
                    )
                }
                items(apps, key = { "pkg_${it.first}" }) { (pkg, name, count) ->
                    SidebarNavItem(
                        label = name,
                        count = count,
                        active = state.selectedPackage == pkg,
                        onClick = { onTogglePackage(pkg) }
                    )
                }
            }
        }
    }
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
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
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
                        Surface(color = tokens.greenSoft, shape = CircleShape) {
                            Text(
                                text = if (hasListenerPermission) "监听中" else "未授权",
                                color = if (hasListenerPermission) tokens.green else tokens.amber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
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
                    Box(modifier = Modifier.weight(1f)) {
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
                            textStyle = TextStyle(color = tokens.textPrimary, fontSize = 14.sp),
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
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
                            Box(modifier = Modifier.weight(1f)) {
                                if (clipDraft.isEmpty()) {
                                    Text("输入或粘贴文本存入剪贴板历史…", color = tokens.textMuted, fontSize = 13.5.sp)
                                }
                                BasicTextField(
                                    value = clipDraft,
                                    onValueChange = { clipDraft = it },
                                    textStyle = TextStyle(color = tokens.textPrimary, fontSize = 13.5.sp),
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
                        tapToOpenApp = state.flags.tapCardToOpenApp,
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
    onOpenDetail: () -> Unit,
    onDirectJump: () -> Unit,
    onOpenImage: (String) -> Unit,
    onToggleStar: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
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
        border = BorderStroke(0.5.dp, tokens.borderHairline),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppIconBadge(packageName = item.packageName, appName = item.appName, sizeDp = 30)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            color = tokens.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.appName} · $categoryLabel",
                            color = tokens.textMuted,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = timeStr,
                        color = tokens.textMuted,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    if (!item.isClipboard) {
                        if (tapToOpenApp) {
                            IconButton(onClick = onOpenDetail, modifier = Modifier.size(30.dp)) {
                                Icon(
                                    imageVector = EchoIcons.MoreHoriz,
                                    contentDescription = "查看详情与规则",
                                    tint = if (hasDirect) tokens.accent else tokens.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            IconButton(onClick = onDirectJump, modifier = Modifier.size(30.dp)) {
                                Icon(
                                    imageVector = EchoIcons.ExternalLink,
                                    contentDescription = if (hasDirect) "直达原对话" else "打开原应用",
                                    tint = if (hasDirect) tokens.accent else tokens.textMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            copyToClipboard(context, item.content)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = EchoIcons.Copy,
                            contentDescription = "复制",
                            tint = tokens.textMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(onClick = onToggleStar, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = if (item.isStarred) EchoIcons.StarFilled else EchoIcons.StarOutline,
                            contentDescription = "标星",
                            tint = if (item.isStarred) tokens.amber else tokens.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = EchoIcons.Trash,
                            contentDescription = "删除",
                            tint = tokens.textMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (item.wasFiltered && !item.matchedRuleName.isNullOrBlank()) {
                Surface(
                    color = tokens.amberSoft,
                    shape = CircleShape,
                    modifier = Modifier.padding(start = 40.dp)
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
                    maxHeightDp = 168,
                    onClick = { onOpenImage(item.imagePath) },
                    modifier = Modifier.padding(start = 40.dp)
                )
            }

            if (!item.pickupCode.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 40.dp),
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
                                Toast.makeText(context, "已复制取件码: ${item.pickupCode}", Toast.LENGTH_SHORT).show()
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 40.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.content,
                    color = tokens.textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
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
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val timeStr = remember(thread.latestItem.timestamp) {
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(thread.latestItem.timestamp))
    }
    Surface(
        onClick = onClick,
        color = tokens.bgSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.5.dp, tokens.borderHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppIconBadge(packageName = thread.packageName, appName = thread.appName, sizeDp = 36)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = thread.title,
                        color = tokens.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = timeStr, color = tokens.textMuted, fontSize = 11.5.sp)
                }
                Text(
                    text = thread.latestItem.content,
                    color = tokens.textSecondary,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = thread.appName, color = tokens.textMuted, fontSize = 11.5.sp)
                    Surface(color = tokens.accentSoft, shape = CircleShape) {
                        Text(
                            text = "${thread.count} 条消息",
                            color = tokens.accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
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
                    text = "${thread.appName} · 共 ${thread.count} 条无痕留档",
                    color = tokens.textMuted,
                    fontSize = 12.sp
                )
            }
            Surface(onClick = onDirectJump, color = tokens.accent, shape = CircleShape) {
                Text(
                    text = "打开原对话",
                    color = Color.White,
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
                            Toast.makeText(context, "已复制该条内容", Toast.LENGTH_SHORT).show()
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
