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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import top.uxjl.echo.data.NotificationEntity
import top.uxjl.echo.ui.theme.LocalUxjlTokens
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
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isExpanded = widthSizeClass == WindowWidthSizeClass.Expanded
    var activeDetailItem by remember { mutableStateOf<NotificationEntity?>(null) }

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
                    onTogglePackage = viewModel::togglePackage,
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
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    val detail = activeDetailItem
    if (detail != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeDetailItem = null },
            sheetState = sheetState,
            containerColor = tokens.bgSurface,
            contentColor = tokens.textPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            NotificationDetailSheet(
                item = detail,
                onDismiss = { activeDetailItem = null },
                onToggleStar = {
                    viewModel.toggleStar(detail)
                    activeDetailItem = detail.copy(isStarred = !detail.isStarred)
                },
                onDelete = {
                    viewModel.deleteItem(detail.id)
                    activeDetailItem = null
                }
            )
        }
    }
}

@Composable
private fun NotificationDetailSheet(
    item: NotificationEntity,
    onDismiss: () -> Unit,
    onToggleStar: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var copiedFull by remember(item.id) { mutableStateOf(false) }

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
                    text = "${item.appName} · $fullTime",
                    color = tokens.textMuted,
                    fontSize = 12.sp
                )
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

        Surface(
            color = tokens.bgSubtle,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.5.dp, tokens.borderHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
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
                    onClick = {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
                        if (launchIntent != null) {
                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(launchIntent)
                            onDismiss()
                        }
                    },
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
                            text = "打开原应用",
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
    onTogglePackage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
            Surface(color = tokens.greenSoft, shape = CircleShape) {
                Text(
                    text = "本地存储",
                    color = tokens.green,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SidebarNavItem("全部记录", state.allItems.size, state.view == NavView.ALL && state.selectedPackage == null) {
                onSelectView(NavView.ALL)
            }
            SidebarNavItem("验证码", state.allItems.count { it.otpCode != null }, state.view == NavView.OTP) {
                onSelectView(NavView.OTP)
            }
            SidebarNavItem("剪贴板", state.allItems.count { it.isClipboard }, state.view == NavView.CLIPBOARD) {
                onSelectView(NavView.CLIPBOARD)
            }
            SidebarNavItem("已标星", state.allItems.count { it.isStarred }, state.view == NavView.STARRED) {
                onSelectView(NavView.STARRED)
            }
        }

        if (apps.isNotEmpty()) {
            Text(
                text = "应用来源",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textMuted,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(apps, key = { it.first }) { (pkg, name, count) ->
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
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    var clipDraft by remember { mutableStateOf("") }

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
                    FilterChipPill("全部", state.view == NavView.ALL && state.selectedPackage == null) {
                        viewModel.selectView(NavView.ALL)
                    }
                    FilterChipPill("验证码", state.view == NavView.OTP) {
                        viewModel.selectView(NavView.OTP)
                    }
                    FilterChipPill("剪贴板", state.view == NavView.CLIPBOARD) {
                        viewModel.selectView(NavView.CLIPBOARD)
                    }
                    FilterChipPill("已标星", state.view == NavView.STARRED) {
                        viewModel.selectView(NavView.STARRED)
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

            if (state.filteredItems.isEmpty()) {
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
                        onOpenDetail = { onOpenDetail(item) },
                        onToggleStar = { viewModel.toggleStar(item) },
                        onDelete = { viewModel.deleteItem(item.id) }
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

@Composable
private fun NotificationCard(
    item: NotificationEntity,
    onOpenDetail: () -> Unit,
    onToggleStar: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var copiedOtp by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(copiedOtp) {
        if (copiedOtp) {
            delay(1600)
            copiedOtp = false
        }
    }

    val timeStr = remember(item.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    }

    Surface(
        onClick = onOpenDetail,
        color = tokens.bgSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.5.dp, tokens.borderHairline)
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
                            text = "${item.appName} · ${item.sourceDevice}",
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
