package top.uxjl.echo.ui

import androidx.compose.material3.MaterialTheme

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.HapticFeedbackConstants
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import kotlinx.coroutines.CancellationException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.widthIn
import top.uxjl.echo.R
import top.uxjl.echo.config.EchoFeatureFlags
import top.uxjl.echo.config.EchoUiTheme
import top.uxjl.echo.data.FilterRuleEntity
import top.uxjl.echo.data.RuleAction
import top.uxjl.echo.ui.theme.EchoUiZhFontFamily
import top.uxjl.echo.ui.theme.LightUxjlTokens
import top.uxjl.echo.ui.theme.DarkUxjlTokens
import top.uxjl.echo.ui.theme.LiquidGlassUxjlTokens
import top.uxjl.echo.ui.theme.LocalUxjlTokens
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.layout
import top.uxjl.echo.ui.theme.EchoProgressiveTopScrim
import top.uxjl.echo.ui.theme.LocalSpatialGlassMotionDriver
import top.uxjl.echo.ui.theme.LocalSpatialGlassTuning
import top.uxjl.echo.ui.theme.verticalFadingEdge
import kotlin.math.roundToInt
import top.uxjl.echo.ui.theme.EchoLiquidSlider
import top.uxjl.echo.ui.theme.MercuryMetaballPreview
import top.uxjl.echo.ui.theme.echoGelPress
import top.uxjl.echo.ui.theme.LocalLiquidGlassBackdrop
import top.uxjl.echo.ui.backdrop.Backdrop
import top.uxjl.echo.ui.theme.EchoGlassModalHost
import top.uxjl.echo.ui.theme.EchoLiquidSwitch
import top.uxjl.echo.ui.theme.EchoHaptics
import top.uxjl.echo.ui.theme.EchoMotion
import top.uxjl.echo.ui.theme.EchoPressExpandButtonGroup
import top.uxjl.echo.ui.theme.EchoTextStyles
import top.uxjl.echo.ui.theme.echoG2Shape
import top.uxjl.echo.ui.theme.SpatialGlassTuning
import top.uxjl.echo.ui.theme.echoLiquidGlass
import top.uxjl.echo.ui.theme.liquidGlassBackdropSource
import top.uxjl.echo.ui.theme.rememberCombinedGlassBackdrop
import top.uxjl.echo.ui.theme.rememberLiquidGlassBackdropState
import top.uxjl.echo.util.EchoAppIcon
import top.uxjl.echo.util.EchoIconCategory
import top.uxjl.echo.util.LocalStressTestGenerator
import top.uxjl.echo.util.StressTestReport
import top.uxjl.echo.util.EchoIconManager
import top.uxjl.echo.util.RuleEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SettingsSection(val title: String) {
    NOISE_RULES("过滤规则"),
    SMART_FILTER("内容识别"),
    INTERACTION("交互操作"),
    PRIVACY("隐私安全"),
    SYNC_EXTENSIONS("跨屏同步"),
    APPEARANCE("外观"),
    APP_ICON("应用图标"),
    DATA_BACKUP("备份管理"),
    ABOUT("关于 Echo")
}

internal enum class AboutDoc(val title: String) {
    PRIVACY("隐私政策"),
    TERMS("使用条款"),
    LICENSES("开源许可")
}

private data class SettingsRoute(
    val section: SettingsSection? = null,
    val aboutDoc: AboutDoc? = null
) {
    val depth: Int
        get() = when {
            aboutDoc != null -> 2
            section != null -> 1
            else -> 0
        }
}

@Composable
fun RulesCenterSheet(
    state: UiState,
    onUpdateFlags: ((EchoFeatureFlags) -> EchoFeatureFlags) -> Unit,
    onToggleRule: (FilterRuleEntity) -> Unit,
    onAddRule: (name: String, packageFilter: String, pattern: String, action: String, cooldownSec: Int, activeTimeRange: String) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String, (Int, String?) -> Unit) -> Unit,
    onSyncRulesOnline: (String, (Boolean, String) -> Unit) -> Unit,
    onSyncDictOnline: (String, (Boolean, String) -> Unit) -> Unit,
    onTestWebhook: (String, String, Boolean, (Boolean, String) -> Unit) -> Unit,
    onRunRetentionCleanup: (Int, (String) -> Unit) -> Unit,
    onGetMediaCacheBytes: () -> Long,
    onClearMediaCache: ((Int) -> Unit) -> Unit,
    onExportCsv: (Uri, (Boolean, String) -> Unit) -> Unit,
    onExportCsvFallback: (String, (Boolean, String) -> Unit) -> Unit,
    onExportBackup: (Uri, (Boolean, String) -> Unit) -> Unit,
    onExportBackupFallback: (String, (Boolean, String) -> Unit) -> Unit,
    onImportBackup: (Uri, (Boolean, String) -> Unit) -> Unit,
    onToggleLanMirror: () -> Unit,
    onRunStressTest: (Int, (StressTestReport) -> Unit) -> Unit = { _, _ -> },
    onClearStressTest: ((Int) -> Unit) -> Unit = { _ -> },
    onCountStressTest: ((Int) -> Unit) -> Unit = { _ -> },
    prefillRule: RulePrefill? = null,
    onClearPrefill: () -> Unit = {},
    embedded: Boolean = false,
    onBack: () -> Unit = {},
    onShowWhatsNew: ((String, Int) -> Unit)? = null,
    onOpenImportRules: (() -> Unit)? = null
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val echoToast = LocalEchoToast.current
    var activeSection by remember { mutableStateOf<SettingsSection?>(null) }
    var activeAboutDoc by remember { mutableStateOf<AboutDoc?>(null) }
    var showAddForm by remember { mutableStateOf(false) }
    var showImportBox by remember { mutableStateOf(false) }
    var whatsNewPayload by remember { mutableStateOf<Pair<String, Int>?>(null) }

    val navigateBack: () -> Unit = {
        when {
            whatsNewPayload != null -> whatsNewPayload = null
            activeAboutDoc != null -> activeAboutDoc = null
            showAddForm || showImportBox -> {
                showAddForm = false
                showImportBox = false
            }
            activeSection != null -> {
                activeSection = null
            }
            else -> onBack()
        }
    }

    // Intercept system edge-swipe back (IME-guarded): Modal -> About Doc -> Inner Form -> Section -> Settings -> Feed
    val sheetImeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val sheetBackProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    var sheetBackEdge by remember { mutableFloatStateOf(1f) }
    val sheetBackScope = rememberCoroutineScope()
    val sheetHapticView = LocalView.current
    PredictiveBackHandler(
        enabled = !sheetImeOpen && (whatsNewPayload != null ||
            activeAboutDoc != null ||
            showAddForm ||
            showImportBox ||
            activeSection != null ||
            embedded)
    ) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                sheetBackEdge = if (backEvent.swipeEdge == 0) 1f else -1f
                sheetBackProgress.snapTo(backEvent.progress.coerceIn(0f, 1f))
            }
            sheetBackProgress.snapTo(0f)
            EchoHaptics.tick(sheetHapticView)
            navigateBack()
        } catch (_: CancellationException) {
            sheetBackScope.launch {
                sheetBackProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = 0.86f,
                        stiffness = 500f,
                        visibilityThreshold = 0.001f
                    )
                )
            }
        }
    }

    var draftName by remember { mutableStateOf("") }
    var draftScope by remember { mutableStateOf("*") }
    var draftPattern by remember { mutableStateOf("") }
    var draftTimeRange by remember { mutableStateOf("") }
    var draftAction by remember { mutableStateOf(RuleAction.DISMISS_ARCHIVE) }

    LaunchedEffect(prefillRule) {
        if (prefillRule != null) {
            activeAboutDoc = null
            activeSection = SettingsSection.NOISE_RULES
            showAddForm = true
            showImportBox = false
            draftName = prefillRule.name
            draftScope = prefillRule.packageFilter
            draftPattern = prefillRule.pattern
            draftTimeRange = ""
            draftAction = RuleAction.DISMISS_ARCHIVE
            onClearPrefill()
        }
    }
    var draftImportJson by remember { mutableStateOf("") }
    var draftRuleUrl by remember(state.flags.ruleSyncUrl) { mutableStateOf(state.flags.ruleSyncUrl) }
    var draftDictUrl by remember(state.flags.dictSyncUrl) { mutableStateOf(state.flags.dictSyncUrl) }
    var draftWebhookUrl by remember(state.flags.webhookUrl) { mutableStateOf(state.flags.webhookUrl) }
    var draftWebhookMethod by remember(state.flags.webhookMethod) { mutableStateOf(state.flags.webhookMethod) }
    var draftWebhookOnlyOtp by remember(state.flags.webhookOnlyOtp) { mutableStateOf(state.flags.webhookOnlyOtp) }
    var syncing by remember { mutableStateOf(false) }
    var mediaCacheBytes by remember { mutableStateOf(onGetMediaCacheBytes()) }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            onExportCsv(uri) { _, msg -> echoToast.show(msg) }
        }
    }
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            onExportBackup(uri) { _, msg -> echoToast.show(msg) }
        }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportBackup(uri) { _, msg -> echoToast.show(msg) }
        }
    }
    val backupImportFallbackLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            onImportBackup(uri) { _, msg -> echoToast.show(msg) }
        }
    }

    val currentRoute = SettingsRoute(section = activeSection, aboutDoc = activeAboutDoc)
    val headerTitle = activeAboutDoc?.title ?: activeSection?.title ?: "设置"

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val settingsBackdrop = rememberLiquidGlassBackdropState()
    val settingsHeaderBackdrop = rememberCombinedGlassBackdrop(LocalLiquidGlassBackdrop.current, settingsBackdrop)
    val settingsDensity = LocalDensity.current
    var settingsHeaderHeightPx by remember { mutableIntStateOf(0) }
    val backInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = (if (embedded) {
            Modifier
                .fillMaxSize()
                .padding(start = 0.dp, end = 16.dp, top = 12.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        }).graphicsLayer {
            val p = sheetBackProgress.value
            if (p > 0.001f) {
                val s = 1f - 0.06f * p
                scaleX = s
                scaleY = s
                translationX = sheetBackEdge * 18.dp.toPx() * p
            }
        }
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (embedded) Modifier.fillMaxHeight() else Modifier)
            .liquidGlassBackdropSource(settingsBackdrop, enabled = tokens.isLiquidGlass),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!tokens.isLiquidGlass) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .height(52.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = navigateBack,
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
                    text = headerTitle,
                    color = tokens.textPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = EchoUiZhFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val contentModifier = if (embedded) {
            Modifier
                .weight(1f)
                .fillMaxWidth()
        } else {
            Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp)
        }

        AnimatedContent(
            targetState = currentRoute,
            modifier = contentModifier,
            transitionSpec = {
                if (targetState.depth > initialState.depth) {
                    (slideInHorizontally(EchoMotion.spatialDefault()) { it / 6 } + fadeIn(EchoMotion.effectsFast()))
                        .togetherWith(slideOutHorizontally(EchoMotion.spatialExit()) { -it / 8 } + fadeOut(EchoMotion.effectsFast()))
                } else {
                    (slideInHorizontally(EchoMotion.spatialDefault()) { -it / 6 } + fadeIn(EchoMotion.effectsFast()))
                        .togetherWith(slideOutHorizontally(EchoMotion.spatialExit()) { it / 8 } + fadeOut(EchoMotion.effectsFast()))
                }
            },
            label = "settingsDrilldown"
        ) { route ->
            val sectionScroll = rememberScrollState()
            val measuredHeaderDp = with(settingsDensity) { settingsHeaderHeightPx.toDp() }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalFadingEdge(
                        topFade = if (sectionScroll.canScrollBackward) {
                            if (tokens.isLiquidGlass) 56.dp else 20.dp
                        } else 0.dp,
                        bottomFade = if (embedded && sectionScroll.canScrollForward) 24.dp else 0.dp
                    )
                    .verticalScroll(sectionScroll)
                    .padding(
                        top = if (tokens.isLiquidGlass) maxOf(72.dp, measuredHeaderDp + 20.dp) else 0.dp,
                        bottom = navBarBottom + 24.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (route.aboutDoc != null) {
                    AboutDocumentView(doc = route.aboutDoc)
                } else when (route.section) {
                    null -> {
                        SettingsGroupHeader("通知", isFirst = true)
                        SettingsGroupCard {
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_shield,
                                title = "过滤规则",
                                onClick = { activeSection = SettingsSection.NOISE_RULES }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_scan,
                                title = "内容识别",
                                onClick = { activeSection = SettingsSection.SMART_FILTER }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_sliders,
                                title = "交互操作",
                                onClick = { activeSection = SettingsSection.INTERACTION }
                            )
                        }

                        SettingsGroupHeader("偏好")
                        SettingsGroupCard {
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_privacy,
                                title = "隐私安全",
                                onClick = { activeSection = SettingsSection.PRIVACY }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_devices,
                                title = "跨屏同步",
                                onClick = { activeSection = SettingsSection.SYNC_EXTENSIONS }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_appearance,
                                title = "外观",
                                onClick = { activeSection = SettingsSection.APPEARANCE }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_appicon,
                                title = "应用图标",
                                onClick = { activeSection = SettingsSection.APP_ICON }
                            )
                        }

                        SettingsGroupHeader("系统")
                        SettingsGroupCard {
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_backup,
                                title = "备份管理",
                                onClick = {
                                    mediaCacheBytes = onGetMediaCacheBytes()
                                    activeSection = SettingsSection.DATA_BACKUP
                                }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_about,
                                title = "关于 Echo",
                                onClick = { activeSection = SettingsSection.ABOUT }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    SettingsSection.APPEARANCE -> {
                        val f = state.flags
                        val systemDark = isSystemInDarkTheme()
                        val availableThemes = remember { EchoUiTheme.availableThemes() }
                        val effectiveTheme = EchoUiTheme.resolveEffectiveTheme(
                            selectedKey = f.uiThemeKey,
                            followSystemDark = f.followSystemDark,
                            isSystemDark = systemDark
                        )

                        SettingsGroupCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                availableThemes.forEach { theme ->
                                    val isSelected = effectiveTheme == theme
                                    EchoThemeGalleryCard(
                                        theme = theme,
                                        selected = isSelected,
                                        onClick = {
                                            val disableFollowDark = f.followSystemDark && systemDark && theme != EchoUiTheme.ECHO_2022
                                            onUpdateFlags {
                                                it.copy(
                                                    uiThemeKey = theme.key,
                                                    followSystemDark = if (disableFollowDark) false else it.followSystemDark
                                                )
                                            }
                                            if (disableFollowDark) {
                                                echoToast.show("已切为 ${theme.label}，已关闭跟随系统深色")
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        val showGlassTuning = effectiveTheme == EchoUiTheme.ECHO_2024 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        val echo2024Reveal by animateFloatAsState(
                            targetValue = if (showGlassTuning) 1f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = 420f,
                                visibilityThreshold = 0.001f
                            ),
                            label = "echo2024Reveal"
                        )
                        if (echo2024Reveal > 0.001f || showGlassTuning) {
                            val revealAlpha = if (showGlassTuning) {
                                ((echo2024Reveal - 0.18f) / 0.62f).coerceIn(0f, 1f)
                            } else {
                                ((echo2024Reveal - 0.35f) / 0.45f).coerceIn(0f, 1f)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(constraints.copy(minHeight = 0))
                                        val animatedH = (placeable.height * echo2024Reveal).roundToInt()
                                            .coerceIn(0, placeable.height)
                                        layout(placeable.width, animatedH) {
                                            placeable.placeRelative(0, 0)
                                        }
                                    }
                                    .graphicsLayer {
                                        clip = true
                                        compositingStrategy = CompositingStrategy.Offscreen
                                        alpha = revealAlpha
                                        translationY = -(1f - echo2024Reveal) * 8.dp.toPx()
                                    }
                            ) {
                                SpatialGlassTuningCard(
                                    tuning = SpatialGlassTuning(
                                        frost = f.glassFrost,
                                        tint = f.glassTint,
                                        refraction = f.glassRefraction,
                                        lensHeight = f.glassLensHeight,
                                        cardAlpha = f.glassCardAlpha,
                                        depthEffect = f.glassDepthEffect,
                                        chromatic = f.glassChromatic,
                                        vibrancy = f.glassVibrancy,
                                        darkEdge = f.glassDarkEdge,
                                        experimentalAdaptive = f.glassExperimentalAdaptive
                                    ),
                                    onUpdate = { next ->
                                        onUpdateFlags {
                                            it.copy(
                                                glassFrost = next.frost.coerceIn(0f, 1f),
                                                glassTint = next.tint.coerceIn(0f, 1f),
                                                glassRefraction = next.refraction.coerceIn(0f, 1f),
                                                glassLensHeight = next.lensHeight.coerceIn(0f, 1f),
                                                glassCardAlpha = next.cardAlpha.coerceIn(0.45f, 0.98f),
                                                glassDepthEffect = next.depthEffect,
                                                glassChromatic = next.chromatic,
                                                glassVibrancy = next.vibrancy,
                                                glassDarkEdge = next.darkEdge,
                                                glassExperimentalAdaptive = next.experimentalAdaptive
                                            )
                                        }
                                    }
                                )
                            }
                        }

                        FeatureToggleRow(
                            title = "夜间自动深色",
                            subtitle = "跟随系统切换至 Echo 2022",
                            checked = f.followSystemDark,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(followSystemDark = v) } }
                        )
                    }

                    SettingsSection.APP_ICON -> {
                        val f = state.flags
                        val currentKey = f.selectedIconKey
                        val activeHoliday = remember { EchoIconManager.resolveHolidayIcon() }
                        val activeAnnual = remember { EchoIconManager.resolveAnnualIcon() }
                        val effectiveIcon = if (f.enableHolidayAutoIcon) (activeHoliday ?: activeAnnual) else EchoAppIcon.fromKey(currentKey)
                        val displayKey = effectiveIcon.key
                        FeatureToggleRow(
                            title = "自动更换图标",
                            subtitle = "平日显示年度典藏，节日期间自动换为节日图标",
                            checked = f.enableHolidayAutoIcon,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableHolidayAutoIcon = v) } }
                        )
                        if (f.enableHolidayAutoIcon) {
                            val hintText = if (activeHoliday != null) {
                                "当前处于节日期间，桌面将优先显示「${activeHoliday.label}」，节后自动恢复为「${activeAnnual.label}」。"
                            } else {
                                "当前自动显示当年年度典藏「${activeAnnual.label}」，跨年后将自动更新。"
                            }
                            Surface(
                                color = tokens.bgSubtle,
                                shape = echoG2Shape(10.dp),
                                border = BorderStroke(0.5.dp, tokens.borderHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = hintText,
                                    color = tokens.textSecondary,
                                    style = MaterialTheme.typography.labelMedium,
                                    lineHeight = 17.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                        val classicIcons = remember { EchoAppIcon.entries.filter { it.category == EchoIconCategory.CLASSIC } }
                        val annualIcons = remember { EchoAppIcon.entries.filter { it.category == EchoIconCategory.ANNUAL } }
                        val festiveIcons = remember { EchoAppIcon.entries.filter { it.category == EchoIconCategory.FESTIVE } }

                        val handleSelectIcon: (EchoAppIcon) -> Unit = { icon ->
                            val shouldPauseAuto = f.enableHolidayAutoIcon && icon != effectiveIcon
                            onUpdateFlags {
                                it.copy(
                                    selectedIconKey = icon.key,
                                    enableHolidayAutoIcon = if (shouldPauseAuto) false else it.enableHolidayAutoIcon
                                )
                            }
                            if (shouldPauseAuto) {
                                echoToast.show("已选「${icon.label}」，已暂停自动换标")
                            }
                        }

                        SettingsGroupHeader("经典图标")
                        AppIconGrid(
                            icons = classicIcons,
                            selectedKey = displayKey,
                            onSelect = handleSelectIcon
                        )

                        SettingsGroupHeader("年度典藏 · 2019–2026")
                        AppIconStoryList(
                            icons = annualIcons,
                            selectedKey = displayKey,
                            onSelect = handleSelectIcon
                        )

                        SettingsGroupHeader("节日限定")
                        AppIconGrid(
                            icons = festiveIcons,
                            selectedKey = displayKey,
                            onSelect = handleSelectIcon
                        )
                    }

                    SettingsSection.ABOUT -> {
                        val versionName = remember {
                            runCatching {
                                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "26.12.60"
                            }.getOrDefault("26.12.60")
                        }
                        val heroIcon = remember(state.flags.selectedIconKey, state.flags.enableHolidayAutoIcon) {
                            EchoIconManager.resolveTargetIcon(state.flags)
                        }
                        var versionTapCount by remember { mutableIntStateOf(0) }
                        var showStressLab by remember { mutableStateOf(false) }
                        var stressRunning by remember { mutableStateOf(false) }
                        var stressDataCount by remember { mutableIntStateOf(0) }
                        var lastStressReport by remember { mutableStateOf<StressTestReport?>(null) }

                        LaunchedEffect(Unit) {
                            onCountStressTest { existing ->
                                stressDataCount = existing
                                if (existing > 0) showStressLab = true
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = heroIcon.previewRes),
                                contentDescription = "Echo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(echoG2Shape(12.dp))
                                    .border(0.75.dp, tokens.borderHairline, echoG2Shape(12.dp))
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Echo",
                                    color = tokens.textPrimary,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "版本 $versionName",
                                    color = tokens.textMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier
                                        .clip(echoG2Shape(8.dp))
                                        .clickable {
                                            versionTapCount += 1
                                            if (versionTapCount >= 5 && !showStressLab) {
                                                showStressLab = true
                                                echoToast.show("已开启本地压测实验室")
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        val copyrightYear = remember {
                            maxOf(2026, java.util.Calendar.getInstance().get(java.util.Calendar.YEAR))
                        }

                        SettingsGroupCard {
                            AboutLinkRow("更新内容") {
                                if (onShowWhatsNew != null) {
                                    onShowWhatsNew(versionName, heroIcon.previewRes)
                                } else {
                                    whatsNewPayload = versionName to heroIcon.previewRes
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 0.5.dp,
                                color = tokens.borderHairline
                            )
                            AboutLinkRow("隐私与数据") { activeAboutDoc = AboutDoc.PRIVACY }
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 0.5.dp,
                                color = tokens.borderHairline
                            )
                            AboutLinkRow("使用条款") { activeAboutDoc = AboutDoc.TERMS }
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 0.5.dp,
                                color = tokens.borderHairline
                            )
                            AboutLinkRow("开源许可") { activeAboutDoc = AboutDoc.LICENSES }
                        }

                        if (showStressLab) {
                            Spacer(modifier = Modifier.height(6.dp))
                            SettingsGroupHeader("本地压测实验室")
                            SettingsGroupCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "内置 ${LocalStressTestGenerator.enterprisePool.size} 家国内企业与公共服务仿真模板，全程本地生成并走真实提取器与规则引擎，不影响真实通知。",
                                        color = tokens.textSecondary,
                                        style = MaterialTheme.typography.labelMedium,
                                        lineHeight = 18.sp,
                                        fontFamily = EchoUiZhFontFamily
                                    )
                                    Text(
                                        text = "当前模拟数据：$stressDataCount 条",
                                        color = tokens.textPrimary,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = EchoUiZhFontFamily
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(100 to "100 条", 1000 to "1,000 条", 10000 to "10,000 条").forEach { (qty, label) ->
                                            Surface(
                                                onClick = {
                                                    if (!stressRunning) {
                                                        stressRunning = true
                                                        onRunStressTest(qty) { report ->
                                                            stressRunning = false
                                                            lastStressReport = report
                                                            onCountStressTest { c -> stressDataCount = c }
                                                            echoToast.show("已注入 ${report.insertedCount} 条（${report.uniqueCompaniesUsed} 家企业）")
                                                        }
                                                    }
                                                },
                                                color = if (stressRunning) tokens.bgSubtle else tokens.textPrimary,
                                                shape = echoG2Shape(tokens.containerCorner),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = if (stressRunning) "注入中…" else label,
                                                    color = if (stressRunning) tokens.textMuted else tokens.bgSurface,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = EchoUiZhFontFamily,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                    modifier = Modifier.padding(vertical = 9.dp)
                                                )
                                            }
                                        }
                                    }

                                    lastStressReport?.let { rep ->
                                        Surface(
                                            color = tokens.bgSubtle,
                                            shape = echoG2Shape(tokens.containerCorner),
                                            border = BorderStroke(0.5.dp, tokens.borderHairline),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = "本次注入 ${rep.insertedCount} 条 · 覆盖 ${rep.uniqueCompaniesUsed} 家企业 · 库内总计 ${rep.totalInDb} 条",
                                                    color = tokens.textPrimary,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = EchoUiZhFontFamily
                                                )
                                                Text(
                                                    text = "生成与提取 ${rep.generateAndParseMs}ms · Room 写入 ${rep.dbInsertMs}ms",
                                                    color = tokens.textSecondary,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontFamily = EchoUiZhFontFamily
                                                )
                                                Text(
                                                    text = "命中：验证码 ${rep.otpHits} · 取件码 ${rep.pickupHits} · 账单 ${rep.billHits} · 规则拦截 ${rep.filteredHits}",
                                                    color = tokens.textSecondary,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontFamily = EchoUiZhFontFamily
                                                )
                                            }
                                        }
                                    }

                                    if (stressDataCount > 0) {
                                        Surface(
                                            onClick = {
                                                if (!stressRunning) {
                                                    stressRunning = true
                                                    onClearStressTest { deleted ->
                                                        stressRunning = false
                                                        stressDataCount = 0
                                                        lastStressReport = null
                                                        echoToast.show("已清空 $deleted 条模拟压测数据")
                                                    }
                                                }
                                            },
                                            color = tokens.bgSubtle,
                                            shape = echoG2Shape(tokens.containerCorner),
                                            border = BorderStroke(0.75.dp, tokens.borderHairline),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "一键清空全部模拟压测数据（保留真实通知）",
                                                color = tokens.textPrimary,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = EchoUiZhFontFamily,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 9.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "© 2019-$copyrightYear 神仙锦鲤",
                                color = tokens.textMuted,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }


                    }

                    SettingsSection.NOISE_RULES -> {
                        val f = state.flags
                        SettingsGroupCard {
                            GroupedToggleRow(
                                title = "自动清理广告通知",
                                subtitle = "从通知栏划掉命中的通知",
                                checked = f.enableActiveRules,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enableActiveRules = v) } }
                            )
                            SettingsGroupDivider(startIndent = 16.dp)
                            GroupedToggleRow(
                                title = "放行验证码与账单",
                                subtitle = "同时保护取件码与安全提醒",
                                checked = f.enableSafetyGuard,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enableSafetyGuard = v) } }
                            )
                        }
                        SettingsGroupHeader("过滤杂音")
                        SettingsGroupCard {
                            GroupedToggleRow(
                                title = "忽略媒体播放刷新",
                                checked = f.ignoreMediaPlayback,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(ignoreMediaPlayback = v) } }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = tokens.borderHairline)
                            GroupedToggleRow(
                                title = "忽略系统状态提示",
                                subtitle = "跳过充电、USB 和下载进度提示",
                                checked = f.ignoreSystemStatusNoise,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(ignoreSystemStatusNoise = v) } }
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (tokens.isLiquidGlass) 12.dp else 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "规则列表（已启用 ${state.rules.count { it.enabled }}/${state.rules.size}）",
                                color = tokens.textMuted,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(start = 16.dp)
                            )
                            val addRuleInteraction = remember { MutableInteractionSource() }
                            val addRulePressed by addRuleInteraction.collectIsPressedAsState()
                            Box(
                                modifier = Modifier
                                    .sizeIn(minWidth = 72.dp, minHeight = 48.dp)
                                    .clip(echoG2Shape(10.dp))
                                    .background(if (addRulePressed) tokens.accentSoft else Color.Transparent)
                                    .clickable(
                                        interactionSource = addRuleInteraction,
                                        indication = null,
                                        onClick = {
                                            showAddForm = !showAddForm
                                            showImportBox = false
                                        }
                                    )
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = if (showAddForm) "收起" else "+ 新建",
                                    color = tokens.accent,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = EchoUiZhFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (showAddForm) {
                            Surface(
                                color = tokens.bgSurface,
                                shape = echoG2Shape(tokens.containerCorner),
                                border = BorderStroke(0.75.dp, tokens.borderHairline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("新建规则", color = tokens.textPrimary, style = MaterialTheme.typography.bodyMedium, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    CompactInput(draftName, { draftName = it }, "规则名称，例如：屏蔽外卖优惠")
                                    CompactInput(draftScope, { draftScope = it }, "应用范围：留 * 表示全部应用，或填写应用包名")
                                    CompactInput(draftPattern, { draftPattern = it }, "匹配关键词，多个词用 | 分隔")
                                    CompactInput(draftTimeRange, { draftTimeRange = it }, "生效时段，例如 22:00-08:00，留空表示全天")
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            RuleAction.DISMISS_ARCHIVE to "静默收起",
                                            RuleAction.COOLDOWN to "连续提醒冷却",
                                            RuleAction.STAR to "自动标星",
                                            RuleAction.PRIORITY_ALERT to "重要提醒",
                                            RuleAction.PRIVACY_MASK to "隐藏通知正文"
                                        ).forEach { (act, label) ->
                                            val selected = draftAction == act
                                            Surface(
                                                onClick = { draftAction = act },
                                                color = if (selected) tokens.textPrimary else tokens.bgSubtle,
                                                shape = CircleShape,
                                                border = BorderStroke(0.5.dp, tokens.borderHairline)
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = if (selected) tokens.bgSurface else tokens.textSecondary,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            val patternCheck = RuleEngine.validatePattern(
                                                draftPattern,
                                                isRegex = true,
                                                allowEmpty = draftAction == RuleAction.COOLDOWN
                                            )
                                            val timeCheck = RuleEngine.validateTimeRange(draftTimeRange)
                                            when {
                                                draftName.isBlank() -> echoToast.show("请填写规则名称")
                                                !patternCheck.ok -> echoToast.show(patternCheck.errorMessage)
                                                !timeCheck.ok -> echoToast.show(timeCheck.errorMessage)
                                                else -> {
                                                    onAddRule(
                                                        draftName,
                                                        draftScope,
                                                        draftPattern,
                                                        draftAction,
                                                        if (draftAction == RuleAction.COOLDOWN) 90 else 0,
                                                        draftTimeRange
                                                    )
                                                    draftName = ""
                                                    draftScope = "*"
                                                    draftPattern = ""
                                                    draftTimeRange = ""
                                                    draftAction = RuleAction.DISMISS_ARCHIVE
                                                    showAddForm = false
                                                    echoToast.show("规则已保存")
                                                }
                                            }
                                        },
                                        color = tokens.textPrimary,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "保存规则",
                                            color = tokens.bgSurface,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (state.rules.isNotEmpty()) {
                            SettingsGroupCard {
                                state.rules.forEachIndexed { idx, rule ->
                                    if (idx > 0) {
                                        SettingsGroupDivider(startIndent = 16.dp)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = formatRuleTitle(rule),
                                                color = tokens.textPrimary,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontFamily = EchoUiZhFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = formatRuleSubtitle(rule),
                                                color = tokens.textMuted,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!rule.isPreset) {
                                            IconButton(onClick = { onDeleteRule(rule.id) }, modifier = Modifier.size(48.dp)) {
                                                Icon(
                                                    imageVector = EchoIcons.Trash,
                                                    contentDescription = "删除规则",
                                                    tint = tokens.textMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        EchoLiquidSwitch(
                                            checked = rule.enabled,
                                            onCheckedChange = { onToggleRule(rule) }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SmallActionPill("导出规则", tokens.bgSurface, tokens.textPrimary) {
                                val json = onExportJson()
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Echo Rules", json))
                                echoToast.show("规则已复制到剪贴板")
                            }
                            SmallActionPill("导入规则", tokens.bgSurface, tokens.textPrimary) {
                                showAddForm = false
                                if (onOpenImportRules != null) {
                                    onOpenImportRules()
                                } else {
                                    showImportBox = true
                                }
                            }
                        }

                        val totalCount = state.allItems.count { !it.isClipboard }
                        val filteredTotal = state.allItems.count { it.wasFiltered }
                        SettingsGroupHeader("噪音概览")
                        SettingsGroupCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("已记录", color = tokens.textMuted, style = MaterialTheme.typography.labelMedium)
                                    Text("$totalCount 条", color = tokens.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("已自动收起", color = tokens.textMuted, style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        "$filteredTotal 条",
                                        color = if (filteredTotal > 0) tokens.amber else tokens.textMuted,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (state.noiseStats.isNotEmpty()) {
                                val maxCount = state.noiseStats.maxOf { it.totalCount }.coerceAtLeast(1)
                                state.noiseStats.take(6).forEach { stat ->
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = tokens.borderHairline)
                                    val ratio = stat.totalCount.toFloat() / maxCount.toFloat()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(stat.appName, color = tokens.textPrimary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                            Text(
                                                text = if (stat.filteredCount > 0) "${stat.totalCount} 条 · 拦 ${stat.filteredCount}" else "${stat.totalCount} 条",
                                                color = tokens.textMuted,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(tokens.borderHairline)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(ratio.coerceIn(0.05f, 1f))
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (stat.filteredCount > 0) tokens.amber else tokens.textPrimary.copy(alpha = 0.7f))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSection.SMART_FILTER -> {
                        val f = state.flags
                        SettingsGroupCard {
                            GroupedToggleRow(
                                title = "自动归类应用",
                                checked = f.enableAutoCategorize,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enableAutoCategorize = v) } }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = tokens.borderHairline)
                            GroupedToggleRow(
                                title = "保存通知附图",
                                checked = f.enableImageCapture,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enableImageCapture = v) } }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = tokens.borderHairline)
                            GroupedToggleRow(
                                title = "识别验证码",
                                checked = f.enableOtpExtract,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enableOtpExtract = v) } }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = tokens.borderHairline)
                            GroupedToggleRow(
                                title = "识别取件码",
                                checked = f.enablePickupExtract,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enablePickupExtract = v) } }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = tokens.borderHairline)
                            GroupedToggleRow(
                                title = "识别收支账单",
                                checked = f.enableBillExtract,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enableBillExtract = v) } }
                            )
                        }
                    }

                    SettingsSection.INTERACTION -> {
                        val f = state.flags
                        SettingsGroupHeader("点击行为")
                        SettingsGroupCard {
                            GroupedToggleRow(
                                title = "轻点直接打开原应用",
                                subtitle = "长按可查看详情",
                                checked = f.tapCardToOpenApp,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(tapCardToOpenApp = v) } }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = tokens.borderHairline)
                            GroupedToggleRow(
                                title = "优先进入原对话",
                                checked = f.enableDirectJump,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enableDirectJump = v) } }
                            )
                        }
                        SettingsGroupHeader("快捷处理")
                        SettingsGroupCard {
                            GroupedToggleRow(
                                title = "自动复制验证码",
                                checked = f.enableAutoCopyOtp,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enableAutoCopyOtp = v) } }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = tokens.borderHairline)
                            GroupedToggleRow(
                                title = "复制后收起原通知",
                                checked = f.enableAutoDismissOtp,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enableAutoDismissOtp = v) } }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = tokens.borderHairline)
                            GroupedToggleRow(
                                title = "朗读新通知",
                                checked = f.enableVoiceReadout,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enableVoiceReadout = v) } }
                            )
                            AnimatedVisibility(visible = f.enableVoiceReadout) {
                                Column {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = tokens.borderHairline)
                                    GroupedToggleRow(
                                        title = "仅连接耳机或车载时朗读",
                                        checked = f.voiceReadoutHeadsetOnly,
                                        onCheckedChange = { v -> onUpdateFlags { it.copy(voiceReadoutHeadsetOnly = v) } }
                                    )
                                }
                            }
                        }
                    }

                    SettingsSection.PRIVACY -> {
                        val f = state.flags
                        SettingsGroupCard {
                            GroupedToggleRow(
                                title = "应用锁",
                                subtitle = "离开超过 30 秒后需验证",
                                checked = f.enableBiometricLock,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enableBiometricLock = v) } }
                            )
                        }
                    }

                    SettingsSection.SYNC_EXTENSIONS -> {
                        val f = state.flags
                        Surface(
                            color = tokens.bgSurface,
                            shape = echoG2Shape(tokens.containerCorner),
                            border = BorderStroke(0.75.dp, tokens.borderHairline)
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
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("局域网跨屏同步", color = tokens.textPrimary, style = MaterialTheme.typography.bodyMedium, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                        Text("同一 Wi-Fi 下用浏览器查看通知与剪贴板", color = tokens.textMuted, style = MaterialTheme.typography.labelMedium, lineHeight = 16.sp)
                                    }
                                    EchoLiquidSwitch(
                                        checked = state.lanMirror.running,
                                        onCheckedChange = { onToggleLanMirror() }
                                    )
                                }
                                AnimatedVisibility(visible = state.lanMirror.running) {
                                    Surface(
                                        color = tokens.bgSubtle,
                                        shape = echoG2Shape(tokens.containerCorner),
                                        border = BorderStroke(0.5.dp, tokens.borderHairline)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = state.lanMirror.url,
                                                color = tokens.accent,
                                                style = MaterialTheme.typography.bodySmall,
                                                lineHeight = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "配对码：${state.lanMirror.pin}",
                                                    color = tokens.textPrimary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                SmallActionPill("复制", tokens.bgSurface, tokens.textPrimary) {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cm?.setPrimaryClip(ClipData.newPlainText("Echo LAN", "${state.lanMirror.url}/#token=${state.lanMirror.pin}"))
                                                    echoToast.show("已复制地址与配对码")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            color = tokens.bgSurface,
                            shape = echoG2Shape(tokens.containerCorner),
                            border = BorderStroke(0.75.dp, tokens.borderHairline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Webhook 转发", color = tokens.textPrimary, style = MaterialTheme.typography.bodyMedium, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                        Text("将通知推送到指定 HTTPS 地址", color = tokens.textMuted, style = MaterialTheme.typography.labelMedium, lineHeight = 16.sp)
                                    }
                                    EchoLiquidSwitch(
                                        checked = f.enableWebhook,
                                        onCheckedChange = { v -> onUpdateFlags { it.copy(enableWebhook = v) } }
                                    )
                                }
                                AnimatedVisibility(visible = f.enableWebhook) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        HorizontalDivider(thickness = 0.5.dp, color = tokens.borderHairline)
                                        CompactInput(draftWebhookUrl, { draftWebhookUrl = it }, "HTTPS 地址（GET 支持 {title} {content} {otp}）")
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf("POST" to "POST 推送", "GET" to "GET 模板").forEach { (m, label) ->
                                                val selected = draftWebhookMethod == m
                                                Surface(
                                                    onClick = {
                                                        draftWebhookMethod = m
                                                        onUpdateFlags { it.copy(webhookUrl = draftWebhookUrl.trim(), webhookMethod = m) }
                                                    },
                                                    color = if (selected) tokens.textPrimary else tokens.bgSubtle,
                                                    shape = CircleShape,
                                                    border = BorderStroke(0.5.dp, tokens.borderHairline)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        color = if (selected) tokens.bgSurface else tokens.textSecondary,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
                                                text = "仅转发验证码",
                                                color = tokens.textPrimary,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = EchoUiZhFontFamily,
                                                fontWeight = FontWeight.Medium
                                            )
                                            EchoLiquidSwitch(
                                        checked = draftWebhookOnlyOtp,
                                        onCheckedChange = { v ->
                                                    draftWebhookOnlyOtp = v
                                                    onUpdateFlags { it.copy(webhookUrl = draftWebhookUrl.trim(), webhookOnlyOtp = v) }
                                                }
                                    )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            SmallActionPill("保存设置", tokens.textPrimary, tokens.bgSurface) {
                                                onUpdateFlags {
                                                    it.copy(
                                                        webhookUrl = draftWebhookUrl.trim(),
                                                        webhookMethod = draftWebhookMethod,
                                                        webhookOnlyOtp = draftWebhookOnlyOtp
                                                    )
                                                }
                                                echoToast.show("转发设置已保存")
                                            }
                                            SmallActionPill(if (syncing) "发送中…" else "发送测试", tokens.bgSubtle, tokens.textPrimary) {
                                                if (!syncing) {
                                                    syncing = true
                                                    onTestWebhook(draftWebhookUrl, draftWebhookMethod, draftWebhookOnlyOtp) { _, msg ->
                                                        syncing = false
                                                        echoToast.show(msg)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        FeatureToggleRow(
                            title = "订阅在线规则",
                            subtitle = "从 HTTPS 地址拉取规则和分类表",
                            checked = f.enableOnlineRuleSync,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableOnlineRuleSync = v) } }
                        )

                        if (f.enableOnlineRuleSync) {
                            Surface(
                                color = tokens.bgSurface,
                                shape = echoG2Shape(tokens.containerCorner),
                                border = BorderStroke(0.75.dp, tokens.borderHairline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("订阅源地址（仅支持 HTTPS）", color = tokens.textPrimary, style = MaterialTheme.typography.bodyMedium, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    CompactInput(draftRuleUrl, { draftRuleUrl = it }, "规则地址（如 https://echo.uxjl.top/rules.json）")
                                    CompactInput(draftDictUrl, { draftDictUrl = it }, "可选：应用分类表地址（免更新安装包）")
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SmallActionPill(if (syncing) "拉取中…" else "同步规则", tokens.textPrimary, tokens.bgSurface) {
                                            if (!syncing) {
                                                syncing = true
                                                onSyncRulesOnline(draftRuleUrl) { _, msg ->
                                                    syncing = false
                                                    echoToast.show(msg)
                                                }
                                            }
                                        }
                                        if (draftDictUrl.isNotBlank()) {
                                            SmallActionPill(if (syncing) "拉取中…" else "更新分类表", tokens.bgSubtle, tokens.textPrimary) {
                                                if (!syncing) {
                                                    syncing = true
                                                    onSyncDictOnline(draftDictUrl) { _, msg ->
                                                        syncing = false
                                                        echoToast.show(msg)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSection.DATA_BACKUP -> {
                        SettingsGroupHeader("存储空间")
                        SettingsGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("保留期限", color = tokens.textPrimary, style = MaterialTheme.typography.bodyMedium, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    Text("已标星的通知与验证码不受自动清理影响。", color = tokens.textMuted, style = MaterialTheme.typography.labelMedium)
                                }
                                Surface(
                                    color = tokens.bgSubtle,
                                    shape = echoG2Shape(tokens.containerCorner),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        listOf(0 to "永久", 7 to "7 天", 30 to "30 天", 90 to "90 天").forEach { (days, label) ->
                                            val active = state.flags.retentionDays == days
                                            Surface(
                                                onClick = {
                                                    onRunRetentionCleanup(days) { msg ->
                                                        mediaCacheBytes = onGetMediaCacheBytes()
                                                        echoToast.show(msg)
                                                    }
                                                },
                                                color = if (active) tokens.bgSurface else Color.Transparent,
                                                shape = echoG2Shape(9.dp),
                                                shadowElevation = if (active && !tokens.isDark) 1.dp else 0.dp,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = if (active) tokens.textPrimary else tokens.textSecondary,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            SettingsGroupDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text("通知图片缓存", color = tokens.textPrimary, style = MaterialTheme.typography.bodyMedium, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    val sizeLabel = if (mediaCacheBytes < 1024 * 1024) {
                                        String.format(Locale.getDefault(), "%.1f KB", mediaCacheBytes / 1024.0)
                                    } else {
                                        String.format(Locale.getDefault(), "%.2f MB", mediaCacheBytes / (1024.0 * 1024.0))
                                    }
                                    Text("当前占用 $sizeLabel", color = tokens.textMuted, style = MaterialTheme.typography.labelMedium)
                                }
                                SmallActionPill("清理", tokens.bgSubtle, tokens.textPrimary) {
                                    onClearMediaCache { removed ->
                                        mediaCacheBytes = onGetMediaCacheBytes()
                                        echoToast.show("已清理 $removed 张图片缓存")
                                    }
                                }
                            }
                        }

                        SettingsGroupHeader("导出与迁移")
                        SettingsGroupCard {
                            DataActionRow(
                                title = "导出为表格 (CSV)",
                                subtitle = "导出全部 ${state.allItems.size} 条记录，便于查看账单与取件码",
                                onClick = {
                                    val stamp = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                                    val fileName = "echo-history-$stamp.csv"
                                    try {
                                        csvLauncher.launch(fileName)
                                    } catch (_: Throwable) {
                                        onExportCsvFallback(fileName) { _, msg -> echoToast.show(msg) }
                                    }
                                }
                            )
                            SettingsGroupDivider()
                            DataActionRow(
                                title = "导出备份文件",
                                subtitle = "保存历史通知、自定义规则与偏好设置",
                                onClick = {
                                    val stamp = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                                    val fileName = "echo-backup-$stamp.json"
                                    try {
                                        backupExportLauncher.launch(fileName)
                                    } catch (_: Throwable) {
                                        onExportBackupFallback(fileName) { _, msg -> echoToast.show(msg) }
                                    }
                                }
                            )
                            SettingsGroupDivider()
                            DataActionRow(
                                title = "从备份恢复",
                                subtitle = "导入此前导出的 JSON 备份文件",
                                onClick = {
                                    try {
                                        backupImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    } catch (_: Throwable) {
                                        try {
                                            backupImportFallbackLauncher.launch("*/*")
                                        } catch (_: Throwable) {
                                            echoToast.show("未找到可用的系统文件选择器", EchoToastKind.WARNING)
                                        }
                                    }
                                }
                            )
                        }

                        SettingsGroupHeader("后台运行")
                        SettingsGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("将电池设为「不受限制」并关闭不重要通知折叠，可避免锁屏后漏记；控制中心也可添加「Echo 降噪」快捷开关。", color = tokens.textSecondary, style = MaterialTheme.typography.bodySmall, lineHeight = 18.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Surface(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                            if (context !is android.app.Activity) {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        }
                                        runCatching { context.startActivity(intent) }
                                    },
                                    color = tokens.bgSubtle,
                                    shape = echoG2Shape(10.dp),
                                    border = BorderStroke(0.5.dp, tokens.borderHairline)
                                ) {
                                    Text(
                                        text = "打开 Echo 应用信息",
                                        color = tokens.textPrimary,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (onOpenImportRules == null) {
        ImportRulesDialog(
            visible = showImportBox,
            draftImportJson = draftImportJson,
            onDraftChange = { draftImportJson = it },
            onImportJson = onImportJson,
            backdropOverride = settingsHeaderBackdrop,
            onDismiss = { showImportBox = false }
        )
    }
    if (tokens.isLiquidGlass) {
        val headerScrimHeight = maxOf(84.dp, with(settingsDensity) { settingsHeaderHeightPx.toDp() } + 20.dp)
        EchoProgressiveTopScrim(
            height = headerScrimHeight,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .graphicsLayer { alpha = tokens.glassIntensity }
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(52.dp)
                .onSizeChanged { settingsHeaderHeightPx = it.height }
                .echoLiquidGlass(
                    cornerRadius = 26.dp,
                    enabled = true,
                    tintAlpha = 0.22f,
                    blurRadius = 14.dp,
                    lensHeight = 14.dp,
                    lensAmount = 18.dp,
                    minTintAlpha = 0.08f,
                    minBlurRadius = 8.dp,
                    maxLensAmount = androidx.compose.ui.unit.Dp.Unspecified,
                    allowChromatic = false,
                    shadowRadius = 12.dp,
                    shadowAlpha = 0.07f,
                    shadowOffsetY = 3.dp,
                    backdropOverride = settingsHeaderBackdrop
                )
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = navigateBack,
                interactionSource = backInteraction,
                color = tokens.textPrimary.copy(alpha = 0.06f),
                shape = CircleShape,
                modifier = Modifier.echoGelPress(backInteraction)
            ) {
                Box(
                    modifier = Modifier.size(34.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = EchoIcons.ArrowLeft,
                        contentDescription = "返回",
                        tint = tokens.textPrimary.copy(alpha = 0.92f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = headerTitle,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    if (onShowWhatsNew == null) {
        var lastWhatsNewPayload by remember { mutableStateOf<Pair<String, Int>?>(null) }
        if (whatsNewPayload != null) {
            lastWhatsNewPayload = whatsNewPayload
        }
        lastWhatsNewPayload?.let { (ver, icon) ->
            WhatsNewDialog(
                visible = whatsNewPayload != null,
                versionName = ver,
                iconRes = icon,
                backdropOverride = settingsHeaderBackdrop,
                onDismiss = { whatsNewPayload = null }
            )
        }
    }
    }
}

@Composable
private fun AboutLinkRow(
    title: String,
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = tokens.textPrimary,
            style = MaterialTheme.typography.titleSmall,
            fontFamily = EchoUiZhFontFamily,
            fontWeight = FontWeight.Medium
        )
        Icon(
            imageVector = EchoIcons.ChevronRight,
            contentDescription = null,
            tint = tokens.textMuted.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
internal fun AboutDocumentView(doc: AboutDoc, framed: Boolean = true) {
    val tokens = LocalUxjlTokens.current
    val bodyContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (framed) Modifier.padding(16.dp) else Modifier),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (doc) {
                AboutDoc.PRIVACY -> {
                    DocParagraph("Echo 旨在保护你的信息，并可让你自主决定数据去向。")
                    DocSection(
                        heading = "本机储存",
                        body = "你的通知记录、筛选规则、剪贴板片段与偏好设置均以隔离方式储存在本机应用沙盒内，不会上传至开发者服务器或任何第三方。"
                    )
                    DocSection(
                        heading = "所需权限与用途",
                        body = "通知使用权：仅在设备本地用于读取、归类、提取验证码或账单，并按你的规则静默处理系统通知。你可以随时在系统设置中撤销此权限。\n\n已安装应用列表：仅在设备本地用于匹配通知来源应用的名称与图标，以及帮助你按应用配置过滤规则，不会收集或上传你的应用清单。\n\n生物识别：仅在你主动开启应用锁定时，调用系统安全模块验证身份，Echo 不会读取或保存任何生物特征数据。\n\n网络访问：默认处于关闭状态。仅当你主动开启局域网跨屏同步、Webhook 转发或在线同步规则时，设备才会向你指定的地址或同一局域网内的浏览器发送数据。"
                    )
                    DocSection(
                        heading = "第三方组件",
                        body = "Echo 不包含第三方广告、数据分析或崩溃追踪组件。"
                    )
                    DocSection(
                        heading = "管理与删除数据",
                        body = "你可以随时在“设置”>“数据与备份”中导出记录、调整自动清理周期或清理图片缓存。卸载应用后，本机保存的全部记录与设置将被系统一并清除。"
                    )
                    DocSection(
                        heading = "开发者与联系方式",
                        body = "开发者：神仙锦鲤\n隐私与数据问题请联系：me@uxjl.top"
                    )
                }

                AboutDoc.TERMS -> {
                    DocSection(
                        heading = "适用范围",
                        body = "本条款适用于你在个人设备上安装和使用 Echo。如有疑问，请联系 me@uxjl.top。"
                    )
                    DocSection(
                        heading = "本机运行与系统限制",
                        body = "Echo 依赖操作系统提供的通知服务在设备本地运行。受不同设备的省电策略或后台管理机制影响，应用无法保证在所有情况下都能完整捕获或即时处理每一条通知。"
                    )
                    DocSection(
                        heading = "网络与外部服务",
                        body = "当你主动开启局域网同步、通知转发或在线规则订阅功能时，相关数据将传输至你自行配置的终端或第三方服务。你需要自行评估目标网络环境与第三方服务的安全性与合规性。"
                    )
                    DocSection(
                        heading = "合理使用",
                        body = "你应仅在本人合法拥有或获得明确授权的设备上使用 Echo，不得将其用于未经授权获取、监控或传播他人信息。"
                    )
                    DocSection(
                        heading = "免责说明",
                        body = "本软件按“现状”提供，不附带任何明示或默示的担保。在适用法律允许的范围内，开发者不对因使用或无法使用本软件所引起的间接损失承担责任。"
                    )
                }

                AboutDoc.LICENSES -> {
                    DocParagraph("Echo 使用了以下开源字体、图标与软件组件。")
                    LicenseItem(
                        name = "Rubik",
                        copyright = "Copyright © 2020 The Rubik Project Authors",
                        license = "SIL Open Font License 1.1"
                    )
                    LicenseItem(
                        name = "Resource Han Rounded (资源圆体)",
                        copyright = "Copyright © 2014–2021 Adobe / CyanoHao",
                        license = "SIL Open Font License 1.1"
                    )
                    LicenseItem(
                        name = "Phosphor Icons",
                        copyright = "Copyright © 2020 Phosphor Icons",
                        license = "MIT License"
                    )
                    LicenseItem(
                        name = "AndroidX, Jetpack Compose & Room",
                        copyright = "Copyright © The Android Open Source Project",
                        license = "Apache License 2.0"
                    )
                    LicenseItem(
                        name = "Kotlin Standard Library & Coroutines",
                        copyright = "Copyright © JetBrains s.r.o.",
                        license = "Apache License 2.0"
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.borderHairline)
                    DocSection(
                        heading = "许可摘要",
                        body = "SIL Open Font License 1.1 允许在保留原始版权声明且不单独出售字体文件本身的前提下，免费嵌入、修改及分发字体。\n\nMIT License 与 Apache License 2.0 允许在保留版权声明与许可声明的前提下，自由使用、修改及分发相关软件组件，相关组件均按“现状”提供，不附带任何担保。"
                    )
                }
            }
        }
    }
    if (framed) {
        Surface(
            color = tokens.bgSurface,
            shape = echoG2Shape(tokens.containerCorner),
            border = BorderStroke(0.75.dp, tokens.borderHairline)
        ) {
            bodyContent()
        }
        Spacer(modifier = Modifier.height(6.dp))
    } else {
        bodyContent()
    }
}

@Composable
private fun DocParagraph(text: String) {
    val tokens = LocalUxjlTokens.current
    Text(
        text = text,
        color = tokens.textPrimary,
        style = MaterialTheme.typography.bodyMedium,
        lineHeight = 21.sp
    )
}

@Composable
private fun DocSection(heading: String, body: String) {
    val tokens = LocalUxjlTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = heading,
            color = tokens.textPrimary,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = EchoUiZhFontFamily,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = body,
            color = tokens.textSecondary,
            style = MaterialTheme.typography.bodySmall,
            lineHeight = 21.sp
        )
    }
}

@Composable
private fun LicenseItem(name: String, copyright: String, license: String) {
    val tokens = LocalUxjlTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = name,
            color = tokens.textPrimary,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = copyright,
            color = tokens.textMuted,
            style = MaterialTheme.typography.labelMedium
        )
        Text(
            text = license,
            color = tokens.accent,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SettingsPageIntro(text: String) {
    val tokens = LocalUxjlTokens.current
    Text(
        text = text,
        color = tokens.textSecondary,
        style = MaterialTheme.typography.bodySmall,
        lineHeight = 18.sp,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
private fun SettingsGroupHeader(title: String, isFirst: Boolean = false) {
    val tokens = LocalUxjlTokens.current
    Text(
        text = title,
        color = tokens.textMuted,
        style = MaterialTheme.typography.labelMedium,
        fontFamily = EchoUiZhFontFamily,
        fontWeight = FontWeight.Normal,
        modifier = Modifier.padding(
            start = 16.dp,
            top = if (isFirst) 0.dp else (if (tokens.isLiquidGlass) 12.dp else 8.dp)
        )
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    val tokens = LocalUxjlTokens.current
    Surface(
        color = tokens.bgSurface,
        shape = echoG2Shape(tokens.containerCorner),
        border = BorderStroke(0.75.dp, tokens.borderHairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsGroupDivider(startIndent: androidx.compose.ui.unit.Dp = 48.dp) {
    val tokens = LocalUxjlTokens.current
    HorizontalDivider(
        modifier = Modifier.padding(start = startIndent, end = 16.dp),
        thickness = 0.5.dp,
        color = tokens.borderHairline
    )
}

@Composable
private fun SettingsNavRow(
    @DrawableRes iconRes: Int,
    title: String,
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = tokens.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            color = tokens.textPrimary,
            style = MaterialTheme.typography.bodyLarge,
            fontFamily = EchoUiZhFontFamily,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = EchoIcons.ChevronRight,
            contentDescription = null,
            tint = tokens.textMuted.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun GroupedToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.Normal
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = tokens.textMuted,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
        EchoLiquidSwitch(
                                        checked = checked,
                                        onCheckedChange = onCheckedChange
                                    )
    }
}

@Composable
private fun FeatureToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Surface(
        color = tokens.bgSurface,
        shape = echoG2Shape(tokens.containerCorner),
        border = BorderStroke(0.75.dp, tokens.borderHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = tokens.textPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = EchoUiZhFontFamily,
                    fontWeight = FontWeight.Normal
                )
                Text(subtitle, color = tokens.textMuted, style = MaterialTheme.typography.labelMedium, lineHeight = 16.sp)
            }
            EchoLiquidSwitch(
                                        checked = checked,
                                        onCheckedChange = onCheckedChange
                                    )
        }
    }
}

@Composable
private fun SmallActionPill(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    val tokens = LocalUxjlTokens.current
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        color = bg,
        shape = CircleShape,
        border = BorderStroke(0.5.dp, tokens.borderHairline),
        modifier = Modifier.echoGelPress(interaction)
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun CompactInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true
) {
    val tokens = LocalUxjlTokens.current
    Surface(
        color = tokens.bgSubtle,
        shape = echoG2Shape(tokens.containerCorner),
        border = BorderStroke(0.5.dp, tokens.borderHairline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(placeholder, color = tokens.textMuted, style = MaterialTheme.typography.bodySmall)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = tokens.textPrimary, fontFamily = EchoUiZhFontFamily),
                cursorBrush = SolidColor(tokens.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun formatRuleScope(scope: String): String = when (scope.trim().uppercase(Locale.getDefault())) {
    "*", "" -> "全部应用"
    "CAT:SOCIAL" -> "社交应用"
    "CAT:SHOPPING" -> "购物应用"
    "CAT:FINANCE" -> "金融应用"
    "CAT:DELIVERY" -> "快递与外卖"
    "CAT:SYSTEM" -> "系统应用"
    "CAT:MEDIA" -> "影音应用"
    else -> scope
}

private fun formatRuleActionLabel(action: String): String = when (action) {
    RuleAction.DISMISS_ARCHIVE -> "静默收起"
    RuleAction.COOLDOWN -> "连续提醒冷却"
    RuleAction.STAR -> "自动标星"
    RuleAction.PRIORITY_ALERT -> "重要提醒"
    RuleAction.PRIVACY_MASK -> "隐藏通知正文"
    else -> RuleAction.label(action)
}

private fun formatRuleTitle(rule: FilterRuleEntity): String {
    if (!rule.isPreset) return rule.name
    return when {
        rule.name.contains("国内营销") || rule.name.contains("营销与推广") -> "屏蔽营销与推广通知"
        rule.name.contains("国际应用促销") -> "屏蔽国际应用促销通知"
        rule.name.contains("快递取件") || rule.name.contains("取件与账单") -> "自动标星取件与账单"
        rule.name.contains("社交群聊") -> "合并社交群聊连续提醒"
        rule.name.contains("应用更新") -> "屏蔽应用更新与清理提醒"
        else -> rule.name
    }
}

private fun formatRuleSubtitle(rule: FilterRuleEntity): String {
    if (rule.isPreset) {
        return when {
            rule.name.contains("国内营销") || rule.name.contains("营销与推广") ->
                "自动收起促销、优惠券和活动类推送，仍可在「已拦截」中查看。"
            rule.name.contains("国际应用促销") ->
                "自动收起外语应用的促销、折扣与推广通知。"
            rule.name.contains("快递取件") || rule.name.contains("取件与账单") ->
                "取件码、快递签收、动账"
            rule.name.contains("社交群聊") ->
                "90 秒内合并重复推送"
            rule.name.contains("应用更新") ->
                "版本升级、内存清理"
            else -> "${formatRuleActionLabel(rule.action)} · ${formatRuleScope(rule.packageFilter)}"
        }
    }
    return buildString {
        append("${formatRuleActionLabel(rule.action)} · ${formatRuleScope(rule.packageFilter)}")
        if (rule.activeTimeRange.isNotBlank()) append(" · ${rule.activeTimeRange}")
        if (rule.pattern.isNotBlank()) append(" · 关键词：${rule.pattern}")
    }
}

@Composable
private fun AppIconStoryList(
    icons: List<EchoAppIcon>,
    selectedKey: String,
    onSelect: (EchoAppIcon) -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        icons.forEach { icon ->
            val isSelected = icon.key == selectedKey
            Surface(
                onClick = { onSelect(icon) },
                color = tokens.bgSurface,
                shape = echoG2Shape(tokens.containerCorner),
                border = BorderStroke(
                    width = if (isSelected) 1.75.dp else 0.75.dp,
                    color = if (isSelected) tokens.textPrimary else tokens.borderHairline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(echoG2Shape(13.dp))
                            .border(0.5.dp, tokens.borderHairline, echoG2Shape(13.dp))
                    ) {
                        Image(
                            painter = painterResource(id = icon.previewRes),
                            contentDescription = icon.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = icon.label,
                                color = tokens.textPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = tokens.bgSubtle,
                                shape = CircleShape,
                                border = BorderStroke(0.5.dp, tokens.borderHairline)
                            ) {
                                Text(
                                    text = icon.subtitle,
                                    color = tokens.textSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = EchoUiZhFontFamily,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (icon.stamp != null) {
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = icon.stamp,
                                    color = tokens.textMuted,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = EchoUiZhFontFamily,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = icon.story,
                            color = tokens.textSecondary,
                            style = MaterialTheme.typography.labelMedium,
                            lineHeight = 17.sp,
                            fontFamily = EchoUiZhFontFamily
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconGrid(
    icons: List<EchoAppIcon>,
    selectedKey: String,
    onSelect: (EchoAppIcon) -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        icons.chunked(3).forEach { rowIcons ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowIcons.forEach { icon ->
                    val isSelected = icon.key == selectedKey
                    Surface(
                        onClick = { onSelect(icon) },
                        color = tokens.bgSurface,
                        shape = echoG2Shape(tokens.containerCorner),
                        border = BorderStroke(
                            width = if (isSelected) 1.75.dp else 0.75.dp,
                            color = if (isSelected) tokens.textPrimary else tokens.borderHairline
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(echoG2Shape(10.dp))
                                    .border(0.5.dp, tokens.borderHairline, echoG2Shape(10.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = icon.previewRes),
                                    contentDescription = icon.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(
                                text = icon.label,
                                color = tokens.textPrimary,
                                style = MaterialTheme.typography.labelMedium,
                                letterSpacing = (-0.2).sp,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = icon.subtitle,
                                color = tokens.textMuted,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = EchoUiZhFontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(3 - rowIcons.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DataActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = tokens.textMuted,
                style = MaterialTheme.typography.labelMedium,
                lineHeight = 16.sp
            )
        }
        Icon(
            imageVector = EchoIcons.ChevronRight,
            contentDescription = null,
            tint = tokens.textMuted.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
internal fun ImportRulesDialog(
    visible: Boolean,
    draftImportJson: String,
    onDraftChange: (String) -> Unit,
    onImportJson: (String, (Int, String?) -> Unit) -> Unit,
    backdropOverride: Backdrop? = null,
    onDismiss: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val echoToast = LocalEchoToast.current
    val modalBackdrop = backdropOverride ?: LocalLiquidGlassBackdrop.current
    val useGlassImport = tokens.isLiquidGlass &&
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
        modalBackdrop != null
    if (!visible && !useGlassImport) return

    val importCardBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "导入规则",
                color = tokens.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.SemiBold
            )
            CompactInput(
                value = draftImportJson,
                onValueChange = onDraftChange,
                placeholder = "粘贴 JSON 格式的规则文本",
                singleLine = false
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallActionPill("取消", tokens.bgSubtle, tokens.textSecondary) {
                    onDismiss()
                }
                Spacer(modifier = Modifier.size(8.dp))
                SmallActionPill("确认导入", tokens.textPrimary, tokens.bgSurface) {
                    onImportJson(draftImportJson) { count, err ->
                        if (err != null) {
                            echoToast.show(err, EchoToastKind.WARNING)
                        } else {
                            echoToast.show("已导入 $count 条规则", EchoToastKind.SUCCESS)
                            onDraftChange("")
                            onDismiss()
                        }
                    }
                }
            }
        }
    }

    if (useGlassImport) {
        EchoGlassModalHost(
            visible = visible,
            onDismiss = onDismiss,
            alignment = Alignment.Center,
            fromBottom = false,
            scrimAlpha = 0.08f,
            modifier = Modifier.imePadding()
        ) {
            Surface(
                color = Color.Transparent,
                shape = echoG2Shape(26.dp),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 440.dp)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {}
                    )
                    .echoLiquidGlass(
                        cornerRadius = 26.dp,
                        enabled = true,
                        tintAlpha = 0.64f,
                        blurRadius = 22.dp,
                        lensHeight = 12.dp,
                        lensAmount = 18.dp,
                        chromaticAberration = false,
                        shadowRadius = 26.dp,
                        shadowAlpha = 0.14f,
                        shadowOffsetY = 10.dp,
                        innerSheenAlpha = 0.14f,
                        minTintAlpha = 0.56f,
                        minBlurRadius = 18.dp,
                        maxLensAmount = 18.dp,
                        allowChromatic = false,
                        backdropOverride = modalBackdrop
                    )
            ) {
                importCardBody()
            }
        }
    } else {
        EchoGlassModalHost(
            visible = visible,
            onDismiss = onDismiss,
            fromBottom = false
        ) {
            Surface(
                color = tokens.bgSurface,
                shape = echoG2Shape(tokens.containerCorner),
                border = BorderStroke(0.75.dp, tokens.borderHairline),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 440.dp)
            ) {
                importCardBody()
            }
        }
    }
}

@Composable
internal fun WhatsNewDialog(
    versionName: String,
    @DrawableRes iconRes: Int,
    visible: Boolean = true,
    backdropOverride: Backdrop? = null,
    onDismiss: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val seasonalSubtitle = remember {
        val cal = java.util.Calendar.getInstance()
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val mmdd = month * 100 + day
        val cnyMmdd = when (year) {
            2026 -> 217
            2027 -> 206
            2028 -> 126
            2029 -> 213
            2030 -> 203
            else -> 201
        }
        when {
            month == 12 || mmdd < cnyMmdd -> "神仙锦鲤给大家拜早年"
            mmdd <= 301 -> "神仙锦鲤给大家拜晚年"
            else -> "新版本内容"
        }
    }
    val items = remember {
        listOf(
            "新的年度典藏图标" to "上线 Echo 2019–2026 年度典藏图标，并支持按年份自动轮换；空页面也换上了原版小白云三种表情。",
            "更新了拦截库" to "补齐网贷额度、回 R/TD 退订与推广短信拦截规则，老版本升级后会自动同步最新内置词库。",
            "优化了信息归纳" to "修复取件码误判为验证码、动态密码漏提、银行卡消费被「可用额度」误杀及会话页混入服务短信的问题。"
        )
    }
    val modalBackdrop = backdropOverride ?: LocalLiquidGlassBackdrop.current
    val useGlassModal = tokens.isLiquidGlass &&
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
        modalBackdrop != null

    val cardContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = "Echo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(echoG2Shape(13.dp))
                            .border(0.75.dp, tokens.borderHairline, echoG2Shape(13.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Echo $versionName",
                            color = tokens.textPrimary,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = EchoUiZhFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = seasonalSubtitle,
                            color = tokens.textMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = tokens.borderHairline)

                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    items.forEach { (title, desc) ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = title,
                                color = tokens.textPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = desc,
                                color = tokens.textSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }

                val dismissInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onDismiss,
                    interactionSource = dismissInteraction,
                    color = tokens.textPrimary,
                    shape = if (tokens.isLiquidGlass) CircleShape else echoG2Shape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .echoGelPress(dismissInteraction)
                ) {
                    Text(
                        text = "继续",
                        color = tokens.bgSurface,
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = EchoUiZhFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    )
                }
            }
    }

    if (useGlassModal) {
        EchoGlassModalHost(
            visible = visible,
            onDismiss = onDismiss,
            alignment = Alignment.Center,
            fromBottom = false,
            scrimAlpha = 0.08f
        ) {
            Surface(
                color = Color.Transparent,
                shape = echoG2Shape(28.dp),
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .widthIn(max = 420.dp)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {}
                    )
                    .echoLiquidGlass(
                        cornerRadius = 28.dp,
                        enabled = true,
                        tintAlpha = 0.64f,
                        blurRadius = 22.dp,
                        lensHeight = 12.dp,
                        lensAmount = 18.dp,
                        chromaticAberration = false,
                        shadowRadius = 28.dp,
                        shadowAlpha = 0.14f,
                        shadowOffsetY = 10.dp,
                        innerSheenAlpha = 0.14f,
                        minTintAlpha = 0.56f,
                        minBlurRadius = 18.dp,
                        maxLensAmount = 18.dp,
                        allowChromatic = false,
                        backdropOverride = modalBackdrop
                    )
            ) {
                cardContent()
            }
        }
    } else {
        EchoGlassModalHost(
            visible = visible,
            onDismiss = onDismiss,
            fromBottom = false
        ) {
            Surface(
                color = tokens.bgSurface,
                shape = echoG2Shape(tokens.containerCorner),
                border = BorderStroke(0.75.dp, tokens.borderHairline),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 420.dp)
            ) {
                cardContent()
            }
        }
    }
}


@Composable
private fun EchoThemeGalleryCard(
    theme: EchoUiTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val view = LocalView.current
    val cardInteraction = remember { MutableInteractionSource() }
    val frameShape = echoG2Shape(15.dp)

    val previewTokens = when (theme) {
        EchoUiTheme.ECHO_2019 -> LightUxjlTokens
        EchoUiTheme.ECHO_2022 -> DarkUxjlTokens
        EchoUiTheme.ECHO_2024 -> LiquidGlassUxjlTokens
    }
    val canvasBrush = when (theme) {
        EchoUiTheme.ECHO_2019 -> Brush.verticalGradient(
            listOf(previewTokens.bgCanvas, previewTokens.bgSubtle)
        )
        EchoUiTheme.ECHO_2022 -> Brush.verticalGradient(
            listOf(previewTokens.bgCanvas, previewTokens.bgSurfaceSolid)
        )
        EchoUiTheme.ECHO_2024 -> Brush.linearGradient(
            listOf(previewTokens.bloomTopLeft, previewTokens.bloomTopRight, previewTokens.bloomLower)
        )
    }
    val headerFill = if (theme == EchoUiTheme.ECHO_2024) {
        Color.White.copy(alpha = 0.62f)
    } else {
        previewTokens.bgSurfaceSolid
    }
    val cardFill = previewTokens.bgSurface
    val primaryBar = previewTokens.textPrimary
    val mutedBar = previewTokens.textMuted.copy(alpha = 0.35f)
    val accentDot = previewTokens.accent
    val cardRadius = if (theme == EchoUiTheme.ECHO_2024) 8.dp else 6.dp

    Column(
        modifier = modifier
            .echoGelPress(cardInteraction)
            .clickable(interactionSource = cardInteraction, indication = null) {
                EchoHaptics.tick(view)
                onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.74f)
                .clip(frameShape)
                .background(canvasBrush)
                .border(
                    width = if (selected) 1.5.dp else 0.5.dp,
                    color = when {
                        selected -> tokens.accent.copy(alpha = 0.85f)
                        theme == EchoUiTheme.ECHO_2022 -> Color.White.copy(alpha = 0.14f)
                        theme == EchoUiTheme.ECHO_2024 -> Color.Black.copy(alpha = 0.08f)
                        else -> Color.Black.copy(alpha = 0.08f)
                    },
                    shape = frameShape
                )
                .padding(7.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Miniature top floating header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(echoG2Shape(if (theme == EchoUiTheme.ECHO_2024) 7.dp else 5.dp))
                        .background(headerFill)
                        .then(
                            if (theme == EchoUiTheme.ECHO_2024) {
                                Modifier.border(0.75.dp, Color.White.copy(alpha = 0.90f), echoG2Shape(7.dp))
                            } else if (theme == EchoUiTheme.ECHO_2022) {
                                Modifier.border(0.5.dp, Color.White.copy(alpha = 0.14f), echoG2Shape(5.dp))
                            } else {
                                Modifier.border(0.5.dp, Color.Black.copy(alpha = 0.07f), echoG2Shape(5.dp))
                            }
                        )
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(primaryBar.copy(alpha = 0.78f))
                    )
                }

                // Miniature notification card 1
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(echoG2Shape(cardRadius))
                        .background(cardFill)
                        .then(
                            if (theme == EchoUiTheme.ECHO_2022) {
                                Modifier.border(0.5.dp, Color.White.copy(alpha = 0.11f), echoG2Shape(cardRadius))
                            } else {
                                Modifier.border(0.5.dp, Color.Black.copy(alpha = 0.055f), echoG2Shape(cardRadius))
                            }
                        )
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(echoG2Shape(2.dp))
                                .background(accentDot)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.62f)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(primaryBar.copy(alpha = 0.75f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(mutedBar)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(mutedBar.copy(alpha = 0.7f))
                    )
                }

                // Miniature notification card 2
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.72f)
                        .clip(echoG2Shape(cardRadius))
                        .background(cardFill)
                        .then(
                            if (theme == EchoUiTheme.ECHO_2022) {
                                Modifier.border(0.5.dp, Color.White.copy(alpha = 0.11f), echoG2Shape(cardRadius))
                            } else {
                                Modifier.border(0.5.dp, Color.Black.copy(alpha = 0.055f), echoG2Shape(cardRadius))
                            }
                        )
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.52f)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(primaryBar.copy(alpha = 0.72f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.80f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(mutedBar)
                    )
                }
            }
        }

        Text(
            text = theme.label,
            color = if (selected) tokens.textPrimary else tokens.textSecondary,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = EchoUiZhFontFamily,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )

        val radioProgress by animateFloatAsState(
            targetValue = if (selected) 1f else 0f,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = 580f,
                visibilityThreshold = 0.001f
            ),
            label = "echo_theme_radio_${theme.key}"
        )
        Box(
            modifier = Modifier
                .size(19.dp)
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    color = androidx.compose.ui.graphics.lerp(
                        tokens.textMuted.copy(alpha = 0.38f),
                        tokens.accent,
                        radioProgress
                    ),
                    shape = CircleShape
                )
                .background(tokens.accent.copy(alpha = radioProgress)),
            contentAlignment = Alignment.Center
        ) {
            if (radioProgress > 0.05f) {
                Icon(
                    imageVector = EchoIcons.Check,
                    contentDescription = "已选中",
                    tint = Color.White,
                    modifier = Modifier
                        .size(11.dp)
                        .graphicsLayer {
                            val s = 0.35f + 0.65f * radioProgress
                            scaleX = s
                            scaleY = s
                            alpha = radioProgress
                        }
                )
            }
        }
    }
}


private data class SpatialGlassPreset(
    val label: String,
    val tuning: SpatialGlassTuning
)

@Composable
private fun SpatialGlassSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = valueText,
                color = tokens.textMuted,
                fontFamily = EchoUiZhFontFamily,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
            )
        }
        EchoLiquidSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            contentDescription = label
        )
    }
}

@Composable
private fun SpatialGlassSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = tokens.textPrimary,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = tokens.textMuted,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = EchoUiZhFontFamily
                )
            }
        }
        EchoLiquidSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SpatialGlassTuningCard(
    tuning: SpatialGlassTuning,
    onUpdate: (SpatialGlassTuning) -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val tuningView = LocalView.current
    val motionDriver = LocalSpatialGlassMotionDriver.current
    val displayTuning = LocalSpatialGlassTuning.current
    // Gate 2 calibrated optical presets: 透亮 (Clear), 默认 (Default), 柔雾 (Frost)
    val presets = remember {
        listOf(
            SpatialGlassPreset(
                "透亮",
                SpatialGlassTuning(
                    frost = 0.10f,
                    tint = 0.12f,
                    refraction = 0.36f,
                    lensHeight = 0.26f,
                    cardAlpha = 0.84f,
                    depthEffect = true,
                    chromatic = true,
                    vibrancy = true,
                    darkEdge = true
                )
            ),
            SpatialGlassPreset(
                "默认",
                SpatialGlassTuning(
                    frost = 0.28f,
                    tint = 0.24f,
                    refraction = 0.28f,
                    lensHeight = 0.22f,
                    cardAlpha = 0.88f,
                    depthEffect = true,
                    chromatic = true,
                    vibrancy = true,
                    darkEdge = true
                )
            ),
            SpatialGlassPreset(
                "柔雾",
                SpatialGlassTuning(
                    frost = 0.68f,
                    tint = 0.50f,
                    refraction = 0.14f,
                    lensHeight = 0.12f,
                    cardAlpha = 0.94f,
                    depthEffect = true,
                    chromatic = false,
                    vibrancy = true,
                    darkEdge = false
                )
            )
        )
    }

    val selectedPresetIndex = presets.indexOfFirst { preset ->
        val p = preset.tuning
        kotlin.math.abs(tuning.frost - p.frost) < 0.06f &&
            kotlin.math.abs(tuning.tint - p.tint) < 0.06f &&
            kotlin.math.abs(tuning.refraction - p.refraction) < 0.08f &&
            tuning.darkEdge == p.darkEdge
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsGroupHeader("透明水银")
        Surface(
            color = tokens.bgSurface,
            shape = echoG2Shape(tokens.containerCorner),
            border = BorderStroke(0.5.dp, tokens.borderHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Echo 2024 exclusive interactive Mercury Metaball optical ruler preview (reads live animated tuning)
                MercuryMetaballPreview(tuning = displayTuning)

                // Liquid Glass shared sliding capsule preset group (triggers synchronized 120Hz spring transition)
                EchoPressExpandButtonGroup(
                    labels = presets.map { it.label },
                    selectedIndex = selectedPresetIndex,
                    onSelect = { idx ->
                        EchoHaptics.mercuryFuse(tuningView)
                        motionDriver?.triggerPresetAnimation()
                        val p = presets[idx].tuning
                        onUpdate(p.copy(experimentalAdaptive = tuning.experimentalAdaptive))
                    }
                )

                var showAdvancedTuning by remember { mutableStateOf(false) }
                val isCustomized = selectedPresetIndex < 0

                HorizontalDivider(thickness = 0.5.dp, color = tokens.borderHairline)

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(echoG2Shape(tokens.navPillCorner))
                            .clickable { EchoHaptics.tick(tuningView); showAdvancedTuning = !showAdvancedTuning }
                            .padding(vertical = 2.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "高级光学微调",
                            color = tokens.textPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 44.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = if (showAdvancedTuning) "收起" else "展开",
                                color = tokens.textMuted,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }

                    AnimatedVisibility(visible = isCustomized) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                color = tokens.bgSubtle,
                                shape = echoG2Shape(tokens.tagCorner)
                            ) {
                                Text(
                                    text = "● 已自定义",
                                    color = tokens.textSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 44.dp)
                                    .clip(echoG2Shape(tokens.tagCorner))
                                    .clickable {
                                        EchoHaptics.confirm(tuningView)
                                        motionDriver?.triggerPresetAnimation()
                                        onUpdate(presets[1].tuning.copy(experimentalAdaptive = tuning.experimentalAdaptive))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = "重置默认",
                                    color = tokens.accent,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showAdvancedTuning) {
                    val cardAlphaProgress = ((displayTuning.cardAlpha - 0.45f) / 0.53f).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SpatialGlassSliderRow(
                            label = "背景模糊",
                            valueText = "${(displayTuning.frost * 100f).roundToInt()}%",
                            value = displayTuning.frost,
                            onValueChange = {
                                motionDriver?.cancelPresetAnimation()
                                onUpdate(tuning.copy(frost = it))
                            }
                        )
                        SpatialGlassSliderRow(
                            label = "白雾程度",
                            valueText = "${(displayTuning.tint * 100f).roundToInt()}%",
                            value = displayTuning.tint,
                            onValueChange = {
                                motionDriver?.cancelPresetAnimation()
                                onUpdate(tuning.copy(tint = it))
                            }
                        )
                        SpatialGlassSliderRow(
                            label = "边缘弯曲程度",
                            valueText = if (displayTuning.refraction <= 0.01f) "关闭" else "${(displayTuning.refraction * 100f).roundToInt()}%",
                            value = displayTuning.refraction,
                            onValueChange = {
                                motionDriver?.cancelPresetAnimation()
                                onUpdate(tuning.copy(refraction = it))
                            }
                        )
                        SpatialGlassSliderRow(
                            label = "边缘厚度",
                            valueText = "${(displayTuning.lensHeight * 100f).roundToInt()}%",
                            value = displayTuning.lensHeight,
                            onValueChange = {
                                motionDriver?.cancelPresetAnimation()
                                onUpdate(tuning.copy(lensHeight = it))
                            }
                        )
                        SpatialGlassSliderRow(
                            label = "卡片不透明度",
                            valueText = "${(cardAlphaProgress * 100f).roundToInt()}%",
                            value = cardAlphaProgress,
                            valueRange = 0f..1f,
                            onValueChange = { pVal ->
                                motionDriver?.cancelPresetAnimation()
                                onUpdate(tuning.copy(cardAlpha = (0.45f + pVal.coerceIn(0f, 1f) * 0.53f).coerceIn(0.45f, 0.98f)))
                            }
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = tokens.borderHairline)

                        SpatialGlassSwitchRow(
                            title = "边缘立体感",
                            checked = tuning.depthEffect,
                            onCheckedChange = { onUpdate(tuning.copy(depthEffect = it)) }
                        )
                        SpatialGlassSwitchRow(
                            title = "边缘彩边",
                            checked = tuning.chromatic,
                            onCheckedChange = { onUpdate(tuning.copy(chromatic = it)) }
                        )
                        SpatialGlassSwitchRow(
                            title = "提亮背后颜色",
                            checked = tuning.vibrancy,
                            onCheckedChange = { onUpdate(tuning.copy(vibrancy = it)) }
                        )
                        SpatialGlassSwitchRow(
                            title = "边缘明暗描边",
                            checked = tuning.darkEdge,
                            onCheckedChange = { onUpdate(tuning.copy(darkEdge = it)) }
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = tokens.borderHairline)

                        SpatialGlassSwitchRow(
                            title = "随背景明暗自动调节",
                            subtitle = "实验功能，会多耗点电",
                            checked = tuning.experimentalAdaptive,
                            onCheckedChange = { onUpdate(tuning.copy(experimentalAdaptive = it)) }
                        )
                    }
                }
            }
        }
        Text(
            text = "早年玩《明日之后》挖到水银，一直想把这种质感做进界面。",
            color = tokens.textMuted,
            style = MaterialTheme.typography.labelMedium,
            lineHeight = 17.sp,
            fontFamily = EchoUiZhFontFamily,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
