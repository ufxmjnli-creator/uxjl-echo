package top.uxjl.echo.ui

import androidx.compose.material3.MaterialTheme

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
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculatePan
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
import top.uxjl.echo.ui.theme.EchoMorphLoadingIndicator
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

@Composable
internal fun FullscreenImageDialog(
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
            useGlassViewer -> tokens.bgCanvas.copy(alpha = 0.92f * dragAlpha)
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
                .pointerInput(relativePath) {
                    val velocityTracker = VelocityTracker()
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        velocityTracker.resetTracking()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                        // 0 = IDLE, 1 = DISMISS_DRAG, 2 = PAN, 3 = PINCH_ZOOM
                        var mode = 0
                        var accumY = dragDismissY.value

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break

                            if (pressed.size >= 2) {
                                if (mode == 1 && abs(dragDismissY.value) > 0.5f) {
                                    scope.launch { dragDismissY.animateTo(0f, EchoMotion.spatialDefault()) }
                                }
                                mode = 3
                                val zoomFactor = event.calculateZoom()
                                val panDelta = event.calculatePan()
                                if (zoomFactor != 1f || panDelta != Offset.Zero) {
                                    val nextScale = (zoomAnim.value * zoomFactor).coerceIn(1f, 4f)
                                    scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                        zoomAnim.snapTo(nextScale)
                                    }
                                    offset = if (nextScale > 1.01f) offset + panDelta else Offset.Zero
                                    pressed.forEach { it.consume() }
                                }
                                continue
                            }

                            val change = pressed.first()
                            if (mode == 3) {
                                // Transitioned from 2 fingers down to 1: stay in PAN if zoomed to prevent jump
                                mode = if (zoomAnim.value > 1.02f) 2 else 0
                                continue
                            }

                            val delta = change.positionChange()
                            if (mode == 0) {
                                val totalDx = abs(change.position.x - down.position.x)
                                val totalDy = abs(change.position.y - down.position.y)
                                if (zoomAnim.value > 1.02f && (totalDx > touchSlop || totalDy > touchSlop)) {
                                    mode = 2
                                } else if (totalDy > touchSlop && totalDy > totalDx * 1.15f) {
                                    mode = 1
                                }
                            }

                            when (mode) {
                                2 -> {
                                    if (delta != Offset.Zero) {
                                        offset += delta
                                        change.consume()
                                    }
                                }
                                1 -> {
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    if (delta.y != 0f) {
                                        accumY += delta.y
                                        scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                            dragDismissY.snapTo(accumY)
                                        }
                                        change.consume()
                                    }
                                }
                            }
                        }

                        if (mode == 1) {
                            val vy = velocityTracker.calculateVelocity().y
                            val curY = dragDismissY.value
                            val projected = curY + EchoMotion.project(vy, 0.992f)
                            val flingPx = with(density) { 750.dp.toPx() }
                            if (abs(projected) > 160f || abs(curY) > 140f || abs(vy) > flingPx) {
                                EchoHaptics.confirm(view)
                                val flyTarget = (if (projected >= 0f) 1f else -1f) * 920f
                                scope.launch {
                                    dragDismissY.animateTo(flyTarget, EchoMotion.spatialExit(), initialVelocity = vy)
                                    onDismiss()
                                }
                            } else {
                                if (abs(curY) > 40f) {
                                    EchoHaptics.rubberBandBounce(view)
                                }
                                scope.launch {
                                    dragDismissY.animateTo(0f, EchoMotion.spatialDefault(), initialVelocity = vy)
                                }
                            }
                        }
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
                EchoMorphLoadingIndicator(
                    size = 32.dp,
                    color = tokens.accent,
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
                        style = MaterialTheme.typography.bodySmall,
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

    val viewerBackAnim = remember { Animatable(0f) }
    var viewerBackEdge by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(relativePath) {
        viewerBackAnim.snapTo(0f)
    }
    PredictiveBackHandler(enabled = relativePath != null) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                viewerBackEdge = if (backEvent.swipeEdge == 0) 1f else -1f
                viewerBackAnim.snapTo(backEvent.progress.coerceIn(0f, 1f))
            }
            EchoHaptics.confirm(view)
            onDismiss()
        } catch (_: CancellationException) {
            scope.launch {
                viewerBackAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 500f, visibilityThreshold = 0.001f)
                )
            }
        }
    }
    AnimatedVisibility(
        visible = relativePath != null,
        enter = fadeIn(EchoMotion.effectsDefault()) + scaleIn(EchoMotion.spatialDefault(), initialScale = 0.92f),
        exit = fadeOut(EchoMotion.effectsFast()) + scaleOut(EchoMotion.spatialExit(), targetScale = 0.94f),
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = viewerBackAnim.value
                if (p > 0.001f) {
                    val s = 1f - 0.08f * p
                    scaleX = s
                    scaleY = s
                    translationX = viewerBackEdge * 20.dp.toPx() * p
                    alpha = 1f - 0.30f * p
                }
            }
    ) {
        viewerContent()
    }
}

