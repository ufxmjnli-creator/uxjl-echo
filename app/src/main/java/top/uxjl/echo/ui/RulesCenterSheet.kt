package top.uxjl.echo.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import top.uxjl.echo.data.FilterRuleEntity
import top.uxjl.echo.data.RuleAction
import top.uxjl.echo.ui.theme.EchoUiZhFontFamily
import top.uxjl.echo.ui.theme.LocalUxjlTokens
import top.uxjl.echo.ui.theme.verticalFadingEdge
import top.uxjl.echo.util.EchoAppIcon
import top.uxjl.echo.util.EchoIconCategory
import top.uxjl.echo.util.LocalStressTestGenerator
import top.uxjl.echo.util.StressTestReport
import top.uxjl.echo.util.EchoIconManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SettingsSection(val title: String) {
    NOISE_RULES("降噪与规则"),
    SMART_FILTER("过滤与识别"),
    NOISE_STATS("噪音统计"),
    INTERACTION_PRIVACY("交互与安全"),
    SYNC_EXTENSIONS("同步与转发"),
    APP_ICON("应用图标"),
    KEEP_ALIVE("后台运行"),
    DATA_BACKUP("数据与备份"),
    ABOUT("关于 Echo")
}

internal enum class AboutDoc(val title: String) {
    PRIVACY("隐私与数据"),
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
    onBack: () -> Unit = {}
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
    val echoToast = LocalEchoToast.current
    var activeSection by remember { mutableStateOf<SettingsSection?>(null) }
    var activeAboutDoc by remember { mutableStateOf<AboutDoc?>(null) }
    var showAddForm by remember { mutableStateOf(false) }
    var showImportBox by remember { mutableStateOf(false) }

    val navigateBack: () -> Unit = {
        when {
            activeAboutDoc != null -> activeAboutDoc = null
            activeSection != null -> {
                activeSection = null
                showAddForm = false
                showImportBox = false
            }
            else -> onBack()
        }
    }

    // Intercept system edge-swipe back: Level 3 (About Doc) -> Level 2 (Section) -> Level 1 (Settings) -> Feed
    BackHandler(enabled = activeAboutDoc != null || activeSection != null || embedded) {
        navigateBack()
    }

    var draftName by remember { mutableStateOf("") }
    var draftScope by remember { mutableStateOf("*") }
    var draftPattern by remember { mutableStateOf("") }
    var draftTimeRange by remember { mutableStateOf("") }

    LaunchedEffect(prefillRule) {
        if (prefillRule != null) {
            activeAboutDoc = null
            activeSection = SettingsSection.NOISE_RULES
            showAddForm = true
            showImportBox = false
            draftName = prefillRule.name
            draftScope = prefillRule.packageFilter
            draftPattern = prefillRule.pattern
            onClearPrefill()
        }
    }
    var draftAction by remember { mutableStateOf(RuleAction.DISMISS_ARCHIVE) }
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

    Column(
        modifier = if (embedded) {
            Modifier
                .fillMaxSize()
                .padding(start = 4.dp, end = 16.dp, top = 12.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp)
        },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Clean top header with explicit back button + title
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                fontSize = 18.sp,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
                    (slideInHorizontally(tween(180)) { it / 6 } + fadeIn(tween(180)))
                        .togetherWith(slideOutHorizontally(tween(160)) { -it / 8 } + fadeOut(tween(140)))
                } else {
                    (slideInHorizontally(tween(180)) { -it / 6 } + fadeIn(tween(180)))
                        .togetherWith(slideOutHorizontally(tween(160)) { it / 8 } + fadeOut(tween(140)))
                }
            },
            label = "settingsDrilldown"
        ) { route ->
            val sectionScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalFadingEdge(topFade = if (sectionScroll.canScrollBackward) 20.dp else 0.dp)
                    .verticalScroll(sectionScroll)
                    .padding(top = 2.dp, bottom = navBarBottom + 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (route.aboutDoc != null) {
                    AboutDocumentView(doc = route.aboutDoc)
                } else when (route.section) {
                    null -> {
                        SettingsGroupHeader("通知")
                        SettingsGroupCard {
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_shield,
                                iconTint = Color(0xFF2563EB),
                                title = "降噪与规则",
                                onClick = { activeSection = SettingsSection.NOISE_RULES }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_sliders,
                                iconTint = Color(0xFF0284C7),
                                title = "过滤与识别",
                                onClick = { activeSection = SettingsSection.SMART_FILTER }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_chart,
                                iconTint = Color(0xFFD97706),
                                title = "噪音统计",
                                onClick = { activeSection = SettingsSection.NOISE_STATS }
                            )
                        }

                        SettingsGroupHeader("使用与连接")
                        SettingsGroupCard {
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_privacy,
                                iconTint = Color(0xFF6366F1),
                                title = "交互与安全",
                                onClick = { activeSection = SettingsSection.INTERACTION_PRIVACY }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_devices,
                                iconTint = Color(0xFF059669),
                                title = "同步与转发",
                                onClick = { activeSection = SettingsSection.SYNC_EXTENSIONS }
                            )
                        }

                        SettingsGroupHeader("通用")
                        SettingsGroupCard {
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_image,
                                iconTint = if (tokens.isDark) Color(0xFFFB7185) else Color(0xFFE11D48),
                                title = "应用图标",
                                onClick = { activeSection = SettingsSection.APP_ICON }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_keepalive,
                                iconTint = if (tokens.isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488),
                                title = "后台运行",
                                onClick = { activeSection = SettingsSection.KEEP_ALIVE }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_backup,
                                iconTint = if (tokens.isDark) Color(0xFF94A3B8) else Color(0xFF475569),
                                title = "数据与备份",
                                onClick = {
                                    mediaCacheBytes = onGetMediaCacheBytes()
                                    activeSection = SettingsSection.DATA_BACKUP
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        SettingsGroupCard {
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_about,
                                iconTint = Color(0xFF64748B),
                                title = "关于 Echo",
                                onClick = { activeSection = SettingsSection.ABOUT }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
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
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.5.dp, tokens.borderHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = hintText,
                                    color = tokens.textSecondary,
                                    fontSize = 12.sp,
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

                        SettingsGroupHeader("年度典藏 · 2020–2027")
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
                                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "26.12.6"
                            }.getOrDefault("26.12.6")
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
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(0.75.dp, tokens.borderHairline, RoundedCornerShape(16.dp))
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Echo",
                                    color = tokens.textPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "版本 $versionName",
                                    color = tokens.textMuted,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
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

                        var showWhatsNewDialog by remember { mutableStateOf(false) }
                        val copyrightYear = remember {
                            maxOf(2026, java.util.Calendar.getInstance().get(java.util.Calendar.YEAR))
                        }

                        SettingsGroupCard {
                            AboutLinkRow("更新内容") { showWhatsNewDialog = true }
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
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        fontFamily = EchoUiZhFontFamily
                                    )
                                    Text(
                                        text = "当前模拟数据：$stressDataCount 条",
                                        color = tokens.textPrimary,
                                        fontSize = 12.5.sp,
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
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = if (stressRunning) "注入中…" else label,
                                                    color = if (stressRunning) tokens.textMuted else tokens.bgSurface,
                                                    fontSize = 12.sp,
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
                                            shape = RoundedCornerShape(12.dp),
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
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = EchoUiZhFontFamily
                                                )
                                                Text(
                                                    text = "生成与提取 ${rep.generateAndParseMs}ms · Room 写入 ${rep.dbInsertMs}ms",
                                                    color = tokens.textSecondary,
                                                    fontSize = 11.5.sp,
                                                    fontFamily = EchoUiZhFontFamily
                                                )
                                                Text(
                                                    text = "命中：验证码 ${rep.otpHits} · 取件码 ${rep.pickupHits} · 账单 ${rep.billHits} · 规则拦截 ${rep.filteredHits}",
                                                    color = tokens.textSecondary,
                                                    fontSize = 11.5.sp,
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
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(0.75.dp, tokens.borderHairline),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "一键清空全部模拟压测数据（保留真实通知）",
                                                color = tokens.textPrimary,
                                                fontSize = 12.sp,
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
                                text = "© 2020-$copyrightYear 神仙锦鲤",
                                color = tokens.textMuted,
                                fontSize = 11.5.sp
                            )
                        }

                        if (showWhatsNewDialog) {
                            WhatsNewDialog(
                                versionName = versionName,
                                iconRes = heroIcon.previewRes,
                                onDismiss = { showWhatsNewDialog = false }
                            )
                        }
                    }

                    SettingsSection.NOISE_RULES -> {
                        val f = state.flags
                        FeatureToggleRow(
                            title = "自动清理广告通知",
                            subtitle = "命中下方规则时从通知栏划掉，Echo 内仍可查看",
                            checked = f.enableActiveRules,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableActiveRules = v) } }
                        )
                        SettingsGroupCard {
                            GroupedToggleRow(
                                title = "放行验证码与账单",
                                subtitle = "验证码、取件码、账单和安全提醒不被误拦",
                                checked = f.enableSafetyGuard,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(enableSafetyGuard = v) } }
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "规则列表（已启用 ${state.rules.count { it.enabled }}/${state.rules.size}）",
                                color = tokens.textMuted,
                                fontSize = 12.sp,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                            Surface(
                                onClick = {
                                    showAddForm = !showAddForm
                                    showImportBox = false
                                },
                                color = Color.Transparent,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = if (showAddForm) "收起" else "+ 新建",
                                    color = tokens.textPrimary,
                                    fontSize = 13.sp,
                                    fontFamily = EchoUiZhFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (showAddForm) {
                            Surface(
                                color = tokens.bgSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.75.dp, tokens.borderHairline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("新建规则", color = tokens.textPrimary, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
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
                                                    fontSize = 11.5.sp,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            if (draftName.isBlank()) {
                                                echoToast.show("请填写规则名称")
                                            } else {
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
                                                showAddForm = false
                                                echoToast.show("规则已保存并生效")
                                            }
                                        },
                                        color = tokens.textPrimary,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "保存规则",
                                            color = tokens.bgSurface,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        state.rules.forEach { rule ->
                            Surface(
                                color = tokens.bgSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.75.dp, tokens.borderHairline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = formatRuleTitle(rule),
                                            color = tokens.textPrimary,
                                            fontSize = 14.sp,
                                            fontFamily = EchoUiZhFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = formatRuleSubtitle(rule),
                                            color = tokens.textMuted,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!rule.isPreset) {
                                        IconButton(onClick = { onDeleteRule(rule.id) }, modifier = Modifier.size(30.dp)) {
                                            Icon(
                                                imageVector = EchoIcons.Trash,
                                                contentDescription = "删除规则",
                                                tint = tokens.textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = rule.enabled,
                                        onCheckedChange = { onToggleRule(rule) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = tokens.bgSurface,
                                            checkedTrackColor = tokens.textPrimary,
                                            uncheckedThumbColor = tokens.bgSurface,
                                            uncheckedTrackColor = tokens.borderHairline,
                                            uncheckedBorderColor = Color.Transparent
                                        )
                                    )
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
                                showImportBox = true
                            }
                        }
                    }

                    SettingsSection.SMART_FILTER -> {
                        val f = state.flags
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
                                subtitle = "过滤充电、USB 与下载进度，保留截屏",
                                checked = f.ignoreSystemStatusNoise,
                                onCheckedChange = { v -> onUpdateFlags { it.copy(ignoreSystemStatusNoise = v) } }
                            )
                        }
                        SettingsGroupHeader("归类与识别")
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

                    SettingsSection.NOISE_STATS -> {
                        val total = state.allItems.count { !it.isClipboard }
                        val filteredTotal = state.allItems.count { it.wasFiltered }
                        SettingsPageIntro("查看各应用发送通知的频率，以及按规则自动收起的数量。")
                        Surface(
                            color = tokens.bgSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(0.75.dp, tokens.borderHairline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("已记录通知", color = tokens.textMuted, fontSize = 12.sp)
                                    Text("$total 条", color = tokens.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("已自动收起", color = tokens.textMuted, fontSize = 12.sp)
                                    Text("$filteredTotal 条", color = tokens.amber, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (state.noiseStats.isEmpty()) {
                            Text("暂无通知记录。收到新通知后，这里会显示各应用的分布情况。", color = tokens.textMuted, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                        } else {
                            val maxCount = state.noiseStats.maxOf { it.totalCount }.coerceAtLeast(1)
                            state.noiseStats.forEach { stat ->
                                val ratio = stat.totalCount.toFloat() / maxCount.toFloat()
                                Surface(
                                    color = tokens.bgSurface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(0.75.dp, tokens.borderHairline)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(stat.appName, color = tokens.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                text = if (stat.filteredCount > 0) "${stat.totalCount} 条（拦 ${stat.filteredCount}）" else "${stat.totalCount} 条",
                                                color = tokens.textSecondary,
                                                fontSize = 12.sp
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(tokens.borderHairline)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(ratio.coerceIn(0.05f, 1f))
                                                    .height(6.dp)
                                                    .clip(CircleShape)
                                                    .background(if (stat.filteredCount > 0) tokens.amber else tokens.accent)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSection.INTERACTION_PRIVACY -> {
                        val f = state.flags
                        SettingsGroupHeader("交互")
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
                        SettingsGroupHeader("验证码与语音")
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
                        SettingsGroupHeader("隐私")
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
                        SettingsPageIntro("在局域网内查看通知，或通过 HTTPS 转发通知与同步规则。以下功能默认关闭。")
                        Surface(
                            color = tokens.bgSurface,
                            shape = RoundedCornerShape(16.dp),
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
                                        Text("局域网跨屏同步", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                        Text("在同一 Wi-Fi 下通过浏览器查看通知与剪贴板。所有数据仅在局域网内传输。", color = tokens.textMuted, fontSize = 11.5.sp, lineHeight = 16.sp)
                                    }
                                    Switch(
                                        checked = state.lanMirror.running,
                                        onCheckedChange = { onToggleLanMirror() },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = tokens.bgSurface,
                                            checkedTrackColor = tokens.textPrimary,
                                            uncheckedThumbColor = tokens.bgSurface,
                                            uncheckedTrackColor = tokens.borderHairline,
                                            uncheckedBorderColor = Color.Transparent
                                        )
                                    )
                                }
                                AnimatedVisibility(visible = state.lanMirror.running) {
                                    Surface(
                                        color = tokens.bgSubtle,
                                        shape = RoundedCornerShape(12.dp),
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
                                                fontSize = 13.sp,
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
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                SmallActionPill("复制", tokens.bgSurface, tokens.textPrimary) {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cm?.setPrimaryClip(ClipData.newPlainText("Echo LAN", "${state.lanMirror.url} (PIN: ${state.lanMirror.pin})"))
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
                            shape = RoundedCornerShape(16.dp),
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
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Webhook 转发", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                        Text("通过 HTTPS 将通知转发到你指定的服务。", color = tokens.textMuted, fontSize = 11.5.sp, lineHeight = 16.sp)
                                    }
                                    Switch(
                                        checked = f.enableWebhook,
                                        onCheckedChange = { v -> onUpdateFlags { it.copy(enableWebhook = v) } },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = tokens.bgSurface,
                                            checkedTrackColor = tokens.textPrimary,
                                            uncheckedThumbColor = tokens.bgSurface,
                                            uncheckedTrackColor = tokens.borderHairline,
                                            uncheckedBorderColor = Color.Transparent
                                        )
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
                                                        fontSize = 12.sp,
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
                                                fontSize = 13.sp,
                                                fontFamily = EchoUiZhFontFamily,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Switch(
                                                checked = draftWebhookOnlyOtp,
                                                onCheckedChange = { v ->
                                                    draftWebhookOnlyOtp = v
                                                    onUpdateFlags { it.copy(webhookUrl = draftWebhookUrl.trim(), webhookOnlyOtp = v) }
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = tokens.bgSurface,
                                                    checkedTrackColor = tokens.textPrimary,
                                                    uncheckedThumbColor = tokens.bgSurface,
                                                    uncheckedTrackColor = tokens.borderHairline,
                                                    uncheckedBorderColor = Color.Transparent
                                                )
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
                            title = "在线同步规则与分类",
                            subtitle = "从你提供的 HTTPS 地址单向获取规则与分类表，不会上传本机通知数据。",
                            checked = f.enableOnlineRuleSync,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableOnlineRuleSync = v) } }
                        )

                        if (f.enableOnlineRuleSync) {
                            Surface(
                                color = tokens.bgSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.75.dp, tokens.borderHairline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("订阅源地址（仅支持 HTTPS）", color = tokens.textPrimary, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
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

                    SettingsSection.KEEP_ALIVE -> {
                        SettingsPageIntro("为避免系统在锁屏或省电模式下暂停通知记录，建议在系统设置中完成以下调整。")
                        Surface(
                            color = tokens.bgSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(0.75.dp, tokens.borderHairline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("建议设置", color = tokens.textPrimary, fontSize = 14.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                Text("1. 将 Echo 的电池使用设为「不受限制」，并允许后台自启动。", color = tokens.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                Text("2. 若系统开启了不重要通知折叠，建议关闭，以确保所有通知都能正常送达 Echo。", color = tokens.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                Text("3. 在近期任务中锁定 Echo，有助于保持对话直达通道更长时间有效。", color = tokens.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                            if (context !is android.app.Activity) {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        }
                                        context.startActivity(intent)
                                    },
                                    color = tokens.textPrimary,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "打开应用信息",
                                        color = tokens.bgSurface,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            color = tokens.bgSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(0.75.dp, tokens.borderHairline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("控制中心快捷开关", color = tokens.textPrimary, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                Text("可在系统控制中心添加「Echo 降噪」快捷开关，随时暂停或恢复规则过滤。", color = tokens.textMuted, fontSize = 12.sp, lineHeight = 17.sp)
                            }
                        }
                    }

                    SettingsSection.DATA_BACKUP -> {
                        SettingsPageIntro("管理本机记录保留期限、图片缓存以及数据导出与恢复。")

                        SettingsGroupHeader("存储空间")
                        SettingsGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("保留期限", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    Text("已标星的通知与验证码不受自动清理影响。", color = tokens.textMuted, fontSize = 11.5.sp)
                                }
                                Surface(
                                    color = tokens.bgSubtle,
                                    shape = RoundedCornerShape(12.dp),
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
                                                shape = RoundedCornerShape(9.dp),
                                                shadowElevation = if (active && !tokens.isDark) 1.dp else 0.dp,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = if (active) tokens.textPrimary else tokens.textSecondary,
                                                    fontSize = 12.sp,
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
                                    Text("通知图片缓存", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    val sizeLabel = if (mediaCacheBytes < 1024 * 1024) {
                                        String.format(Locale.getDefault(), "%.1f KB", mediaCacheBytes / 1024.0)
                                    } else {
                                        String.format(Locale.getDefault(), "%.2f MB", mediaCacheBytes / (1024.0 * 1024.0))
                                    }
                                    Text("当前占用 $sizeLabel", color = tokens.textMuted, fontSize = 11.5.sp)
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
                    }
                }
            }
        }
    }

    if (showImportBox) {
        Dialog(
            onDismissRequest = { showImportBox = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = tokens.bgSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(0.75.dp, tokens.borderHairline),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 440.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "导入规则",
                        color = tokens.textPrimary,
                        fontSize = 16.5.sp,
                        fontFamily = EchoUiZhFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                    CompactInput(
                        value = draftImportJson,
                        onValueChange = { draftImportJson = it },
                        placeholder = "粘贴 JSON 格式的规则文本",
                        singleLine = false
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SmallActionPill("取消", tokens.bgSubtle, tokens.textSecondary) {
                            showImportBox = false
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        SmallActionPill("确认导入", tokens.textPrimary, tokens.bgSurface) {
                            onImportJson(draftImportJson) { count, err ->
                                if (err != null) {
                                    echoToast.show(err, EchoToastKind.WARNING)
                                } else {
                                    echoToast.show("已导入 $count 条规则", EchoToastKind.SUCCESS)
                                    draftImportJson = ""
                                    showImportBox = false
                                }
                            }
                        }
                    }
                }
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
            fontSize = 14.5.sp,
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
            shape = RoundedCornerShape(18.dp),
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
        fontSize = 13.5.sp,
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
            fontSize = 14.sp,
            fontFamily = EchoUiZhFontFamily,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = body,
            color = tokens.textSecondary,
            fontSize = 13.sp,
            lineHeight = 20.5.sp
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
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = copyright,
            color = tokens.textMuted,
            fontSize = 11.5.sp
        )
        Text(
            text = license,
            color = tokens.accent,
            fontSize = 11.5.sp,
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
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
private fun SettingsGroupHeader(title: String) {
    val tokens = LocalUxjlTokens.current
    Text(
        text = title,
        color = tokens.textMuted,
        fontSize = 12.sp,
        fontFamily = EchoUiZhFontFamily,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 6.dp, top = 2.dp)
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    val tokens = LocalUxjlTokens.current
    Surface(
        color = tokens.bgSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.75.dp, tokens.borderHairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsGroupDivider() {
    val tokens = LocalUxjlTokens.current
    HorizontalDivider(
        modifier = Modifier.padding(start = 52.dp, end = 14.dp),
        thickness = 0.5.dp,
        color = tokens.borderHairline
    )
}

@Composable
private fun SettingsNavRow(
    @DrawableRes iconRes: Int,
    iconTint: Color,
    title: String,
    onClick: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.11f))
                .border(0.5.dp, iconTint.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Text(
            text = title,
            color = tokens.textPrimary,
            fontSize = 14.5.sp,
            fontFamily = EchoUiZhFontFamily,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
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
            .padding(horizontal = 16.dp, vertical = if (subtitle == null) 9.dp else 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = tokens.textPrimary,
                fontSize = 14.sp,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = tokens.textMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.bgSurface,
                checkedTrackColor = tokens.textPrimary,
                uncheckedThumbColor = tokens.bgSurface,
                uncheckedTrackColor = tokens.borderHairline,
                uncheckedBorderColor = Color.Transparent
            )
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
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.75.dp, tokens.borderHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = tokens.textPrimary,
                    fontSize = 14.sp,
                    fontFamily = EchoUiZhFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
                Text(subtitle, color = tokens.textMuted, fontSize = 11.5.sp, lineHeight = 16.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = tokens.bgSurface,
                    checkedTrackColor = tokens.textPrimary,
                    uncheckedThumbColor = tokens.bgSurface,
                    uncheckedTrackColor = tokens.borderHairline,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
private fun SmallActionPill(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    val tokens = LocalUxjlTokens.current
    Surface(
        onClick = onClick,
        color = bg,
        shape = CircleShape,
        border = BorderStroke(0.5.dp, tokens.borderHairline)
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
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
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.5.dp, tokens.borderHairline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(placeholder, color = tokens.textMuted, fontSize = 13.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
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
                "收到取件码、快递签收或收付款动账时自动标星。"
            rule.name.contains("社交群聊") ->
                "90 秒内同一社交应用连续推送多条消息时减少重复提醒。"
            rule.name.contains("应用更新") ->
                "自动收起版本升级、内存清理与系统优化提醒。"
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
                shape = RoundedCornerShape(18.dp),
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
                            .clip(RoundedCornerShape(13.dp))
                            .border(0.5.dp, tokens.borderHairline, RoundedCornerShape(13.dp))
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
                                fontSize = 14.sp,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Surface(
                                color = tokens.bgSubtle,
                                shape = CircleShape,
                                border = BorderStroke(0.5.dp, tokens.borderHairline)
                            ) {
                                Text(
                                    text = icon.subtitle,
                                    color = tokens.textSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = EchoUiZhFontFamily,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (icon.stamp != null) {
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = icon.stamp,
                                    color = tokens.textMuted,
                                    fontSize = 10.5.sp,
                                    fontFamily = EchoUiZhFontFamily,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Text(
                            text = icon.story,
                            color = tokens.textSecondary,
                            fontSize = 12.sp,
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
                        shape = RoundedCornerShape(18.dp),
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
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(0.5.dp, tokens.borderHairline, RoundedCornerShape(14.dp))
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
                                fontSize = 11.5.sp,
                                letterSpacing = (-0.2).sp,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = icon.subtitle,
                                color = tokens.textMuted,
                                fontSize = 10.5.sp,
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
                fontSize = 14.sp,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = tokens.textMuted,
                fontSize = 11.5.sp,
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
internal fun WhatsNewDialog(
    versionName: String,
    @DrawableRes iconRes: Int,
    onDismiss: () -> Unit
) {
    val tokens = LocalUxjlTokens.current
    val items = remember {
        listOf(
            "画布与侧栏去模板化" to "去掉蓝紫渐变背景，改用中性浅灰画布与纯白卡片；侧栏分类去掉彩色底块，改为干净的单色线框图标。",
            "设置页分级与精简文案" to "普通开关收进分组白卡改为紧凑单行，与核心总开关拉开主次，精简多余说明并去掉拔高命名。",
            "合并重复预设规则" to "将中文与国际应用促销拦截合并为同一条「屏蔽营销与促销」，预设列表更精炼。"
        )
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = tokens.bgSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(0.75.dp, tokens.borderHairline),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
        ) {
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
                            .clip(RoundedCornerShape(13.dp))
                            .border(0.75.dp, tokens.borderHairline, RoundedCornerShape(13.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Echo $versionName",
                            color = tokens.textPrimary,
                            fontSize = 18.sp,
                            fontFamily = EchoUiZhFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "新版本内容",
                            color = tokens.textMuted,
                            fontSize = 12.5.sp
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
                                fontSize = 14.sp,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = desc,
                                color = tokens.textSecondary,
                                fontSize = 12.5.sp,
                                lineHeight = 18.5.sp
                            )
                        }
                    }
                }

                Surface(
                    onClick = onDismiss,
                    color = tokens.textPrimary,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "继续",
                        color = tokens.bgSurface,
                        fontSize = 14.5.sp,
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
    }
}
