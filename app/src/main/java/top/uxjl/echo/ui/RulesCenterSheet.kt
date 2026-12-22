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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import top.uxjl.echo.R
import top.uxjl.echo.config.EchoFeatureFlags
import top.uxjl.echo.data.FilterRuleEntity
import top.uxjl.echo.data.RuleAction
import top.uxjl.echo.ui.theme.EchoUiZhFontFamily
import top.uxjl.echo.ui.theme.LocalUxjlTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SettingsSection(val title: String) {
    NOISE_RULES("主动降噪与规则"),
    SMART_FILTER("智能过滤与识别"),
    NOISE_STATS("噪音统计"),
    INTERACTION_PRIVACY("交互与隐私"),
    SYNC_EXTENSIONS("同步与扩展"),
    KEEP_ALIVE("后台保活指南"),
    DATA_BACKUP("数据与备份"),
    ABOUT("关于 Echo")
}

private enum class AboutDoc(val title: String) {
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
    onExportBackup: (Uri, (Boolean, String) -> Unit) -> Unit,
    onImportBackup: (Uri, (Boolean, String) -> Unit) -> Unit,
    onToggleLanMirror: () -> Unit,
    prefillRule: RulePrefill? = null,
    onClearPrefill: () -> Unit = {},
    embedded: Boolean = false,
    onBack: () -> Unit = {}
) {
    val tokens = LocalUxjlTokens.current
    val context = LocalContext.current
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
            onExportCsv(uri) { _, msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
        }
    }
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            onExportBackup(uri) { _, msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
        }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportBackup(uri) { _, msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
        }
    }

    val currentRoute = SettingsRoute(section = activeSection, aboutDoc = activeAboutDoc)
    val headerTitle = activeAboutDoc?.title ?: activeSection?.title ?: "设置"

    Column(
        modifier = if (embedded) {
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(start = 4.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .padding(bottom = 18.dp)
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (route.aboutDoc != null) {
                    AboutDocumentView(doc = route.aboutDoc)
                } else when (route.section) {
                    null -> {
                        SettingsGroupHeader("通知与降噪")
                        SettingsGroupCard {
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_shield,
                                iconTint = Color(0xFF2563EB),
                                title = "主动降噪与规则",
                                onClick = { activeSection = SettingsSection.NOISE_RULES }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_sliders,
                                iconTint = Color(0xFF0284C7),
                                title = "智能过滤与识别",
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

                        SettingsGroupHeader("交互与同步")
                        SettingsGroupCard {
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_privacy,
                                iconTint = Color(0xFF6366F1),
                                title = "交互与隐私",
                                onClick = { activeSection = SettingsSection.INTERACTION_PRIVACY }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_devices,
                                iconTint = Color(0xFF059669),
                                title = "同步与扩展",
                                onClick = { activeSection = SettingsSection.SYNC_EXTENSIONS }
                            )
                        }

                        SettingsGroupHeader("系统与数据")
                        SettingsGroupCard {
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_keepalive,
                                iconTint = Color(0xFF0D9488),
                                title = "后台保活指南",
                                onClick = { activeSection = SettingsSection.KEEP_ALIVE }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                iconRes = R.drawable.ic_ph_set_backup,
                                iconTint = Color(0xFF475569),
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

                    SettingsSection.ABOUT -> {
                        val versionName = remember {
                            runCatching {
                                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.2"
                            }.getOrDefault("1.2")
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_art),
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
                                    fontSize = 12.5.sp
                                )
                            }
                        }

                        SettingsGroupCard {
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

                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "© 2020-2026 神仙锦鲤",
                                color = tokens.textMuted,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    SettingsSection.NOISE_RULES -> {
                        val f = state.flags
                        SettingsPageIntro("自动帮你把广告、推广等打扰消息从手机通知栏划掉，只留重要通知；被划掉的内容在 Echo 里依然随时可查。")
                        FeatureToggleRow(
                            title = "自动清理广告通知",
                            subtitle = "开启后会按下方规则自动划掉系统通知栏的推广消息；关闭后只静默记录，不清理通知栏",
                            checked = f.enableActiveRules,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableActiveRules = v) } }
                        )
                        FeatureToggleRow(
                            title = "重要消息保护锁",
                            subtitle = "优先放行验证码、取件码、账单和异地登录提醒，防止被广告规则误拦",
                            checked = f.enableSafetyGuard,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableSafetyGuard = v) } }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SmallActionPill(if (showAddForm) "收起新建" else "+ 新建规则", tokens.accent, Color.White) {
                                showAddForm = !showAddForm
                                showImportBox = false
                            }
                            SmallActionPill("导出规则", tokens.bgSurface, tokens.textPrimary) {
                                val json = onExportJson()
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Echo Rules", json))
                                Toast.makeText(context, "规则已复制到剪贴板", Toast.LENGTH_SHORT).show()
                            }
                            SmallActionPill(if (showImportBox) "收起导入" else "导入规则", tokens.bgSurface, tokens.textPrimary) {
                                showImportBox = !showImportBox
                                showAddForm = false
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
                                    Text("新建自定义规则（支持关键词或正则）", color = tokens.textPrimary, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    CompactInput(draftName, { draftName = it }, "规则名称（如：屏蔽外卖优惠）")
                                    CompactInput(draftScope, { draftScope = it }, "生效范围：* 表示全部应用，或填应用包名")
                                    CompactInput(draftPattern, { draftPattern = it }, "包含哪些词就触发（用 | 隔开，如：满减|红包|立减）")
                                    CompactInput(draftTimeRange, { draftTimeRange = it }, "生效时段（可选，如 22:00-08:00，留空表示全天）")
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            RuleAction.DISMISS_ARCHIVE to "划掉并留档",
                                            RuleAction.COOLDOWN to "90秒内防刷屏",
                                            RuleAction.STAR to "自动标星",
                                            RuleAction.PRIORITY_ALERT to "强提醒",
                                            RuleAction.PRIVACY_MASK to "隐藏敏感正文"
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
                                                Toast.makeText(context, "请填写规则名称", Toast.LENGTH_SHORT).show()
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
                                                Toast.makeText(context, "规则已保存并生效", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        color = tokens.accent,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "保存规则",
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (showImportBox) {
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
                                    Text("粘贴他人分享或备份的规则文本", color = tokens.textPrimary, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    CompactInput(draftImportJson, { draftImportJson = it }, "粘贴 JSON 规则内容...", singleLine = false)
                                    Surface(
                                        onClick = {
                                            onImportJson(draftImportJson) { count, err ->
                                                if (err != null) {
                                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, "成功导入 $count 条规则", Toast.LENGTH_SHORT).show()
                                                    draftImportJson = ""
                                                    showImportBox = false
                                                }
                                            }
                                        },
                                        color = tokens.accent,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "确认导入",
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        SettingsGroupHeader("拦截规则 (${state.rules.count { it.enabled }}/${state.rules.size})")
                        state.rules.forEach { rule ->
                            Surface(
                                color = tokens.bgSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.75.dp, tokens.borderHairline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = rule.name,
                                            color = tokens.textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = buildString {
                                                append("${RuleAction.label(rule.action)} · 范围 ${rule.packageFilter}")
                                                if (rule.activeTimeRange.isNotBlank()) append(" · 时段 ${rule.activeTimeRange}")
                                            },
                                            color = tokens.accent,
                                            fontSize = 11.5.sp
                                        )
                                        if (rule.pattern.isNotEmpty()) {
                                            Text(
                                                text = rule.pattern,
                                                color = tokens.textMuted,
                                                fontSize = 11.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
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
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = tokens.accent
                                        )
                                    )
                                }
                            }
                        }
                    }

                    SettingsSection.SMART_FILTER -> {
                        val f = state.flags
                        SettingsPageIntro("自动忽略无意义的系统状态刷屏，并帮你把验证码、取件码和收支账单单独挑出来。")
                        FeatureToggleRow(
                            title = "忽略音乐切歌提醒",
                            subtitle = "自动过滤网易云、QQ音乐、汽水音乐等播放器切歌时的通知刷新",
                            checked = f.ignoreMediaPlayback,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(ignoreMediaPlayback = v) } }
                        )
                        FeatureToggleRow(
                            title = "忽略电量与进度条刷屏",
                            subtitle = "自动过滤低电量、充电、USB 连接和下载进度条等反复弹出的提示（保留截屏）",
                            checked = f.ignoreSystemStatusNoise,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(ignoreSystemStatusNoise = v) } }
                        )
                        FeatureToggleRow(
                            title = "应用自动归类",
                            subtitle = "自动把新安装的应用分到社交、购物、快递等类别，不用手动整理",
                            checked = f.enableAutoCategorize,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableAutoCategorize = v) } }
                        )
                        FeatureToggleRow(
                            title = "保存通知图片与截屏",
                            subtitle = "自动保存通知里的图片并生成缩略图；关闭后不占任何图片空间",
                            checked = f.enableImageCapture,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableImageCapture = v) } }
                        )
                        FeatureToggleRow(
                            title = "自动提取验证码",
                            subtitle = "收到短信或应用验证码时自动高亮，卡片上一键复制",
                            checked = f.enableOtpExtract,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableOtpExtract = v) } }
                        )
                        FeatureToggleRow(
                            title = "自动提取快递取件码",
                            subtitle = "自动识别菜鸟、丰巢、兔喜、顺丰等取件码，支持一键复制和标记已取",
                            checked = f.enablePickupExtract,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enablePickupExtract = v) } }
                        )
                        FeatureToggleRow(
                            title = "自动整理收支账单",
                            subtitle = "自动识别微信、支付宝和银行的入账与扣款，在「账单」里汇总今日和本月开销",
                            checked = f.enableBillExtract,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableBillExtract = v) } }
                        )
                    }

                    SettingsSection.NOISE_STATS -> {
                        val total = state.allItems.count { !it.isClipboard }
                        val filteredTotal = state.allItems.count { it.wasFiltered }
                        SettingsPageIntro("看看哪些应用最爱发通知，以及 Echo 帮你自动拦掉了多少打扰消息。")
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
                                    Text("已自动拦截", color = tokens.textMuted, fontSize = 12.sp)
                                    Text("$filteredTotal 条", color = tokens.amber, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (state.noiseStats.isEmpty()) {
                            Text("还没有收到通知，等有新消息后这里会自动统计", color = tokens.textMuted, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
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
                        SettingsPageIntro("按你的使用习惯调整点击通知的行为、自动复制和语音播报，也可以给 Echo 加上隐私锁。")
                        FeatureToggleRow(
                            title = "点一下直接打开原应用",
                            subtitle = "开启后单击卡片直接跳进对应应用，长按或点右侧「···」看全文与屏蔽；关闭后单击先展开全文",
                            checked = f.tapCardToOpenApp,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(tapCardToOpenApp = v) } }
                        )
                        FeatureToggleRow(
                            title = "尽量直达原聊天窗口",
                            subtitle = "点击微信等聊天通知时，尽量直接打开对应对话，而不是只进应用首页",
                            checked = f.enableDirectJump,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableDirectJump = v) } }
                        )
                        FeatureToggleRow(
                            title = "收到验证码自动复制",
                            subtitle = "识别到验证码后自动存入剪贴板，切回应用直接粘贴，不用手动点开",
                            checked = f.enableAutoCopyOtp,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableAutoCopyOtp = v) } }
                        )
                        FeatureToggleRow(
                            title = "复制后顺手清理原验证码",
                            subtitle = "自动复制完成后顺手划掉手机通知栏里的原短信，Echo 里仍会完整保留",
                            checked = f.enableAutoDismissOtp,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableAutoDismissOtp = v) } }
                        )
                        FeatureToggleRow(
                            title = "语音朗读新通知",
                            subtitle = "用手机语音自动播报收到的重要通知，骑车、开车或做饭时不用掏手机",
                            checked = f.enableVoiceReadout,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableVoiceReadout = v) } }
                        )
                        FeatureToggleRow(
                            title = "仅连耳机或车机时播报",
                            subtitle = "只有在戴蓝牙/有线耳机或连接车载蓝牙时才朗读，避免公共场合外放尴尬",
                            checked = f.voiceReadoutHeadsetOnly,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(voiceReadoutHeadsetOnly = v) } }
                        )
                        FeatureToggleRow(
                            title = "指纹 / 面容隐私锁",
                            subtitle = "打开 Echo 或切回后台超过 30 秒后，需要验证指纹、面容或锁屏密码才能查看",
                            checked = f.enableBiometricLock,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableBiometricLock = v) } }
                        )
                    }

                    SettingsSection.SYNC_EXTENSIONS -> {
                        val f = state.flags
                        SettingsPageIntro("把手机通知同步到电脑、平板或其他工具。所有联网功能默认关闭，仅在你开启后运行。")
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
                                        Text("同一 Wi-Fi 下，用电脑或平板浏览器直接看手机通知、复制验证码并互传剪贴板，数据不经过云端。", color = tokens.textMuted, fontSize = 11.5.sp, lineHeight = 16.sp)
                                    }
                                    Switch(
                                        checked = state.lanMirror.running,
                                        onCheckedChange = { onToggleLanMirror() },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = tokens.accent
                                        )
                                    )
                                }
                                if (state.lanMirror.running) {
                                    Surface(
                                        color = tokens.bgSubtle,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(0.5.dp, tokens.borderHairline)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(state.lanMirror.url, color = tokens.accent, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                                Text("配对码：${state.lanMirror.pin}", color = tokens.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            SmallActionPill("复制地址", tokens.accentSoft, tokens.accent) {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("Echo LAN", "${state.lanMirror.url} (PIN: ${state.lanMirror.pin})"))
                                                Toast.makeText(context, "已复制地址与配对码", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        FeatureToggleRow(
                            title = "转发通知到其他工具 (Webhook)",
                            subtitle = "通过加密链接把通知转发到 Bark、飞书或 Telegram，支持设置只转发验证码",
                            checked = f.enableWebhook,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableWebhook = v) } }
                        )

                        if (f.enableWebhook) {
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
                                    Text("转发地址设置（仅支持 HTTPS）", color = tokens.textPrimary, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    CompactInput(draftWebhookUrl, { draftWebhookUrl = it }, "https://...（GET 模式支持 {title} {content} {app} {otp}）")
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf("POST" to "POST 推送", "GET" to "GET 链接模板").forEach { (m, label) ->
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
                                                    fontSize = 11.5.sp,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = {
                                                draftWebhookOnlyOtp = !draftWebhookOnlyOtp
                                                onUpdateFlags { it.copy(webhookUrl = draftWebhookUrl.trim(), webhookOnlyOtp = draftWebhookOnlyOtp) }
                                            },
                                            color = if (draftWebhookOnlyOtp) tokens.accentSoft else tokens.bgSubtle,
                                            shape = CircleShape,
                                            border = BorderStroke(0.5.dp, tokens.borderHairline)
                                        ) {
                                            Text(
                                                text = if (draftWebhookOnlyOtp) "仅转发验证码：开" else "转发全部通知",
                                                color = if (draftWebhookOnlyOtp) tokens.accent else tokens.textSecondary,
                                                fontSize = 11.5.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SmallActionPill("保存设置", tokens.bgSubtle, tokens.textPrimary) {
                                            onUpdateFlags {
                                                it.copy(
                                                    webhookUrl = draftWebhookUrl.trim(),
                                                    webhookMethod = draftWebhookMethod,
                                                    webhookOnlyOtp = draftWebhookOnlyOtp
                                                )
                                            }
                                            Toast.makeText(context, "转发设置已保存", Toast.LENGTH_SHORT).show()
                                        }
                                        SmallActionPill(if (syncing) "发送中…" else "发一条测试", tokens.accent, Color.White) {
                                            if (!syncing) {
                                                syncing = true
                                                onTestWebhook(draftWebhookUrl, draftWebhookMethod, draftWebhookOnlyOtp) { _, msg ->
                                                    syncing = false
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        FeatureToggleRow(
                            title = "在线更新拦截规则与分类",
                            subtitle = "填写可信的 HTTPS 地址手动同步最新规则和分类表，只下载不上传任何隐私",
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
                                        SmallActionPill(if (syncing) "拉取中…" else "同步规则", tokens.accent, Color.White) {
                                            if (!syncing) {
                                                syncing = true
                                                onSyncRulesOnline(draftRuleUrl) { _, msg ->
                                                    syncing = false
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                        if (draftDictUrl.isNotBlank()) {
                                            SmallActionPill(if (syncing) "拉取中…" else "更新分类表", tokens.bgSubtle, tokens.textPrimary) {
                                                if (!syncing) {
                                                    syncing = true
                                                    onSyncDictOnline(draftDictUrl) { _, msg ->
                                                        syncing = false
                                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
                        SettingsPageIntro("按下面 3 步设置，防止手机锁屏后系统自动休眠 Echo、漏记重要通知。")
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
                                Text("防漏记必做 3 步", color = tokens.textPrimary, fontSize = 14.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                Text("1. 把 Echo 的电池优化设为「不受限制」，并允许「自启动」，避免锁屏后被系统关停。", color = tokens.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                Text("2. 小米、OPPO、vivo 手机建议关闭系统自带的「不重要通知折叠」，防止部分通知还没到 Echo 就被藏起来。", color = tokens.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                Text("3. 在多任务后台界面把 Echo 下滑加锁，可让「点击直达聊天窗口」保持更久有效。", color = tokens.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    },
                                    color = tokens.accent,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "前往系统应用信息设置",
                                        color = Color.White,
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
                                Text("下拉快捷开关已就绪", color = tokens.textPrimary, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                Text("在手机顶部下拉控制中心点「编辑」，可添加「Echo 降噪」快捷开关，随时一键暂停或恢复自动拦截。", color = tokens.textMuted, fontSize = 12.sp, lineHeight = 17.sp)
                            }
                        }
                    }

                    SettingsSection.DATA_BACKUP -> {
                        SettingsPageIntro("管理历史通知的保留时间、清理图片空间，或一键导出表格和换机备份文件。")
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
                                Text("历史记录自动清理周期", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                Text("你标星过的通知和验证码会永久保留，不会被自动删掉。", color = tokens.textMuted, fontSize = 12.sp)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(0 to "永久保留", 7 to "7 天", 30 to "30 天", 90 to "90 天").forEach { (days, label) ->
                                        val active = state.flags.retentionDays == days
                                        Surface(
                                            onClick = {
                                                onRunRetentionCleanup(days) { msg ->
                                                    mediaCacheBytes = onGetMediaCacheBytes()
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            color = if (active) tokens.textPrimary else tokens.bgSubtle,
                                            shape = CircleShape,
                                            border = BorderStroke(0.5.dp, tokens.borderHairline)
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (active) tokens.bgSurface else tokens.textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("通知图片缓存", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    val sizeLabel = if (mediaCacheBytes < 1024 * 1024) {
                                        String.format(Locale.getDefault(), "%.1f KB", mediaCacheBytes / 1024.0)
                                    } else {
                                        String.format(Locale.getDefault(), "%.2f MB", mediaCacheBytes / (1024.0 * 1024.0))
                                    }
                                    Text("当前占用 $sizeLabel", color = tokens.textMuted, fontSize = 12.sp)
                                }
                                SmallActionPill("清理缓存", tokens.bgSubtle, tokens.textPrimary) {
                                    onClearMediaCache { removed ->
                                        mediaCacheBytes = onGetMediaCacheBytes()
                                        Toast.makeText(context, "已清理 $removed 张图片缓存", Toast.LENGTH_SHORT).show()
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
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("导出为表格 (CSV)", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                Text("可直接用 Excel 或 WPS 打开不乱码，方便留存账单、取件码和聊天记录。", color = tokens.textMuted, fontSize = 12.sp, lineHeight = 17.sp)
                                SmallActionPill("导出全部 ${state.allItems.size} 条记录", tokens.accent, Color.White) {
                                    val stamp = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                                    csvLauncher.launch("echo-history-$stamp.csv")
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
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("换机备份与恢复", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                Text("一键打包历史通知、自定义规则和全部设置，换手机或重装时可完整还原。", color = tokens.textMuted, fontSize = 12.sp, lineHeight = 17.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SmallActionPill("导出备份文件", tokens.accent, Color.White) {
                                        val stamp = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                                        backupExportLauncher.launch("echo-backup-$stamp.json")
                                    }
                                    SmallActionPill("从备份恢复", tokens.bgSubtle, tokens.textPrimary) {
                                        backupImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    }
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
private fun AboutDocumentView(doc: AboutDoc) {
    val tokens = LocalUxjlTokens.current
    Surface(
        color = tokens.bgSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.75.dp, tokens.borderHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (doc) {
                AboutDoc.PRIVACY -> {
                    DocParagraph("Echo 旨在保护你的信息，并可让你选择要共享的内容。")
                    DocSection(
                        heading = "本机储存",
                        body = "你的通知记录、筛选规则、剪贴板片段与偏好设置仅储存在你的设备上，不会发送给开发者或任何第三方。"
                    )
                    DocSection(
                        heading = "所需权限",
                        body = "通知使用权用于在你的设备上读取、归类并按规则清理系统通知。你可以随时在系统设置中关闭此权限。\n\n生物识别仅在你开启隐私锁后，用于调用系统安全模块验证身份。Echo 不会读取或保存你的生物特征数据。\n\n网络访问默认处于关闭状态。仅当你主动开启局域网跨屏同步、转发通知到其他工具或在线更新规则时，设备才会向你指定的地址或同一局域网内的浏览器发送数据。"
                    )
                    DocSection(
                        heading = "第三方组件",
                        body = "Echo 不包含第三方广告、数据分析或崩溃追踪组件。"
                    )
                    DocSection(
                        heading = "管理你的数据",
                        body = "你可以随时在“设置”>“数据与备份”中导出记录、调整自动清理周期或清理图片缓存。卸载应用后，本机保存的相关数据将被一并清除。"
                    )
                }

                AboutDoc.TERMS -> {
                    DocSection(
                        heading = "适用范围",
                        body = "本条款适用于你在个人设备上安装和使用 Echo。"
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
                        name = "Plus Jakarta Sans",
                        copyright = "Copyright © 2020 The Plus Jakarta Sans Project Authors",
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
    Spacer(modifier = Modifier.height(6.dp))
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
                    fontWeight = FontWeight.Medium
                )
                Text(subtitle, color = tokens.textMuted, fontSize = 11.5.sp, lineHeight = 16.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = tokens.accent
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
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            if (value.isEmpty()) {
                Text(placeholder, color = tokens.textMuted, fontSize = 12.5.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = TextStyle(color = tokens.textPrimary, fontSize = 13.sp),
                cursorBrush = SolidColor(tokens.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
