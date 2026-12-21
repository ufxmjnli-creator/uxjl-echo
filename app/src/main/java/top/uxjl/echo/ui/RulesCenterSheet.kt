package top.uxjl.echo.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    DATA_BACKUP("数据与备份")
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
    var showAddForm by remember { mutableStateOf(false) }
    var showImportBox by remember { mutableStateOf(false) }

    var draftName by remember { mutableStateOf("") }
    var draftScope by remember { mutableStateOf("*") }
    var draftPattern by remember { mutableStateOf("") }
    var draftTimeRange by remember { mutableStateOf("") }

    LaunchedEffect(prefillRule) {
        if (prefillRule != null) {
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
        // Clean top header with explicit back button + title (zero status pill clutter)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = {
                    if (activeSection != null) {
                        activeSection = null
                        showAddForm = false
                        showImportBox = false
                    } else {
                        onBack()
                    }
                },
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
                        contentDescription = if (activeSection != null) "返回设置列表" else "返回",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = activeSection?.title ?: "设置",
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
            targetState = activeSection,
            modifier = contentModifier,
            transitionSpec = {
                if (targetState != null) {
                    (slideInHorizontally(tween(180)) { it / 6 } + fadeIn(tween(180)))
                        .togetherWith(slideOutHorizontally(tween(160)) { -it / 8 } + fadeOut(tween(140)))
                } else {
                    (slideInHorizontally(tween(180)) { -it / 6 } + fadeIn(tween(180)))
                        .togetherWith(slideOutHorizontally(tween(160)) { it / 8 } + fadeOut(tween(140)))
                }
            },
            label = "settingsDrilldown"
        ) { section ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (section) {
                    null -> {
                        val totalCount = state.allItems.count { !it.isClipboard }
                        val filteredCount = state.allItems.count { it.wasFiltered }
                        val enabledRuleCount = state.rules.count { it.enabled }

                        SettingsGroupHeader("通知与降噪")
                        SettingsGroupCard {
                            SettingsNavRow(
                                icon = EchoIcons.ShieldOff,
                                iconTint = tokens.accent,
                                title = "主动降噪与规则",
                                subtitle = "已启用 $enabledRuleCount 条规则 · ${if (state.flags.enableActiveRules) "拦截已开启" else "仅被动记录"}",
                                onClick = { activeSection = SettingsSection.NOISE_RULES }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                icon = EchoIcons.MoreGrid,
                                iconTint = Color(0xFF0EA5E9),
                                title = "智能过滤与识别",
                                subtitle = "切歌过滤、系统刷屏、验证码与账单提取",
                                onClick = { activeSection = SettingsSection.SMART_FILTER }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                icon = EchoIcons.Receipt,
                                iconTint = tokens.amber,
                                title = "噪音统计",
                                subtitle = "已归档 $totalCount 条 · 自动降噪 $filteredCount 条",
                                onClick = { activeSection = SettingsSection.NOISE_STATS }
                            )
                        }

                        SettingsGroupHeader("交互与同步")
                        SettingsGroupCard {
                            SettingsNavRow(
                                icon = EchoIcons.KeyCode,
                                iconTint = Color(0xFF8B5CF6),
                                title = "交互与隐私",
                                subtitle = "卡片点击直达、自动复制、语音播报与隐私锁",
                                onClick = { activeSection = SettingsSection.INTERACTION_PRIVACY }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                icon = EchoIcons.ExternalLink,
                                iconTint = tokens.green,
                                title = "同步与扩展",
                                subtitle = "${if (state.lanMirror.running) "局域网同步运行中" else "局域网跨屏"} · Webhook · 在线订阅",
                                onClick = { activeSection = SettingsSection.SYNC_EXTENSIONS }
                            )
                        }

                        SettingsGroupHeader("系统与数据")
                        SettingsGroupCard {
                            SettingsNavRow(
                                icon = EchoIcons.Check,
                                iconTint = Color(0xFF14B8A6),
                                title = "后台保活指南",
                                subtitle = "电池无限制、自启动与国产 ROM 防杀步骤",
                                onClick = { activeSection = SettingsSection.KEEP_ALIVE }
                            )
                            SettingsGroupDivider()
                            SettingsNavRow(
                                icon = EchoIcons.ClipboardNote,
                                iconTint = tokens.textSecondary,
                                title = "数据与备份",
                                subtitle = "自动清理、图片缓存、CSV 导出与换机备份",
                                onClick = {
                                    mediaCacheBytes = onGetMediaCacheBytes()
                                    activeSection = SettingsSection.DATA_BACKUP
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    SettingsSection.NOISE_RULES -> {
                        val f = state.flags
                        FeatureToggleRow(
                            title = "主动降噪与规则拦截",
                            subtitle = "关闭后完全不划掉系统通知栏，仅作为纯被动通知历史记录器",
                            checked = f.enableActiveRules,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableActiveRules = v) } }
                        )
                        FeatureToggleRow(
                            title = "验证码与安全提醒护栏",
                            subtitle = "防止通配广告规则误杀验证码、取件码、异地登录等关键通知",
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
                            SmallActionPill("导出 JSON", tokens.bgSurface, tokens.textPrimary) {
                                val json = onExportJson()
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Echo Rules", json))
                                Toast.makeText(context, "规则库 JSON 已复制到剪贴板", Toast.LENGTH_SHORT).show()
                            }
                            SmallActionPill(if (showImportBox) "收起导入" else "导入 JSON", tokens.bgSurface, tokens.textPrimary) {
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
                                    Text("新建自定义规则（支持正则）", color = tokens.textPrimary, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    CompactInput(draftName, { draftName = it }, "规则名称（如：屏蔽外卖优惠）")
                                    CompactInput(draftScope, { draftScope = it }, "范围：* 或 CAT:SHOPPING 或包名")
                                    CompactInput(draftPattern, { draftPattern = it }, "关键词或正则（如：满减|红包|立减）")
                                    CompactInput(draftTimeRange, { draftTimeRange = it }, "生效时段（可选，如 22:00-08:00，留空全天）")
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            RuleAction.DISMISS_ARCHIVE to "划掉并归档",
                                            RuleAction.COOLDOWN to "90秒冷却",
                                            RuleAction.STAR to "自动标星",
                                            RuleAction.PRIORITY_ALERT to "强提醒告警",
                                            RuleAction.PRIVACY_MASK to "隐私脱敏"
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
                                    Text("粘贴社区或备份的规则库 JSON", color = tokens.textPrimary, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    CompactInput(draftImportJson, { draftImportJson = it }, "粘贴 {\"schema\":\"uxjl-echo-rules-v1\", ...}", singleLine = false)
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

                        SettingsGroupHeader("过滤规则 (${state.rules.count { it.enabled }}/${state.rules.size})")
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
                        FeatureToggleRow(
                            title = "过滤音乐/媒体切歌通知",
                            subtitle = "自动忽略汽水音乐、网易云、QQ音乐等 MediaSession 播放控制条切歌刷新",
                            checked = f.ignoreMediaPlayback,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(ignoreMediaPlayback = v) } }
                        )
                        FeatureToggleRow(
                            title = "过滤电量/进度条等系统状态刷屏",
                            subtitle = "自动忽略低电量每 1% 掉电提醒、充电、USB 及下载进度条（保留系统截屏）",
                            checked = f.ignoreSystemStatusNoise,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(ignoreSystemStatusNoise = v) } }
                        )
                        FeatureToggleRow(
                            title = "应用智能分类（4 层防过期字典）",
                            subtitle = "按活跃表 → 系统实时分类 → 离线兜底表 → 前缀规则自动归类",
                            checked = f.enableAutoCategorize,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableAutoCategorize = v) } }
                        )
                        FeatureToggleRow(
                            title = "截屏与通知大图抓取",
                            subtitle = "提取通知内嵌图片并生成本地 WebP 缩略图；关闭后零图片占用",
                            checked = f.enableImageCapture,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableImageCapture = v) } }
                        )
                        FeatureToggleRow(
                            title = "验证码自动识别",
                            subtitle = "自动提取 4~8 位短信/应用验证码并在卡片上提供一键复制",
                            checked = f.enableOtpExtract,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableOtpExtract = v) } }
                        )
                        FeatureToggleRow(
                            title = "快递取件码专享提取",
                            subtitle = "自动提取菜鸟/丰巢/兔喜/顺丰等取件码，支持一键复制与标记已取件",
                            checked = f.enablePickupExtract,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enablePickupExtract = v) } }
                        )
                        FeatureToggleRow(
                            title = "收支账单自动流水提取",
                            subtitle = "本地正则识别微信/支付宝/银行收支通知，在「账单」视图汇总今日与本月收支",
                            checked = f.enableBillExtract,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableBillExtract = v) } }
                        )
                    }

                    SettingsSection.NOISE_STATS -> {
                        val total = state.allItems.count { !it.isClipboard }
                        val filteredTotal = state.allItems.count { it.wasFiltered }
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
                                    Text("已归档通知", color = tokens.textMuted, fontSize = 12.sp)
                                    Text("$total 条", color = tokens.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("自动划掉降噪", color = tokens.textMuted, fontSize = 12.sp)
                                    Text("$filteredTotal 条", color = tokens.amber, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (state.noiseStats.isEmpty()) {
                            Text("暂无应用通知统计数据", color = tokens.textMuted, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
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
                                                text = if (stat.filteredCount > 0) "${stat.totalCount} 条 (拦 ${stat.filteredCount})" else "${stat.totalCount} 条",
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
                        FeatureToggleRow(
                            title = "单击通知卡片直接打开应用",
                            subtitle = "开启后单击卡片直达原对话/应用，长按卡片或点右侧「···」看全文与屏蔽；关闭后单击先展开详情",
                            checked = f.tapCardToOpenApp,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(tapCardToOpenApp = v) } }
                        )
                        FeatureToggleRow(
                            title = "点击直达原对话（PendingIntent）",
                            subtitle = "内存缓存会话跳转令牌；关闭后不再缓存，仅支持打开原应用",
                            checked = f.enableDirectJump,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableDirectJump = v) } }
                        )
                        FeatureToggleRow(
                            title = "验证码自动静默复制（默认关闭）",
                            subtitle = "收到验证码时自动写入系统剪贴板，免手动点开复制",
                            checked = f.enableAutoCopyOtp,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableAutoCopyOtp = v) } }
                        )
                        FeatureToggleRow(
                            title = "自动复制后划掉原验证码通知（默认关闭）",
                            subtitle = "配合自动复制使用，复制完成后顺手清理系统通知栏（Echo 内仍完整留档）",
                            checked = f.enableAutoDismissOtp,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableAutoDismissOtp = v) } }
                        )
                        FeatureToggleRow(
                            title = "通知语音播报（默认关闭）",
                            subtitle = "调用系统原生 TTS 朗读未拦截通知，骑车/开车/做饭免掏手机",
                            checked = f.enableVoiceReadout,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableVoiceReadout = v) } }
                        )
                        FeatureToggleRow(
                            title = "仅连接蓝牙/耳机时语音播报",
                            subtitle = "开启后仅在佩戴蓝牙/有线耳机或连接车载蓝牙时播报，避免公放社死",
                            checked = f.voiceReadoutHeadsetOnly,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(voiceReadoutHeadsetOnly = v) } }
                        )
                        FeatureToggleRow(
                            title = "指纹 / 面容隐私锁（默认关闭）",
                            subtitle = "打开 Echo 或切回后台超过 30 秒需验证指纹/面容/锁屏密码",
                            checked = f.enableBiometricLock,
                            onCheckedChange = { v -> onUpdateFlags { it.copy(enableBiometricLock = v) } }
                        )
                    }

                    SettingsSection.SYNC_EXTENSIONS -> {
                        val f = state.flags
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
                                        Text("跨生态 · 局域网跨屏同步站", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                        Text("零云端、免装客户端，同 Wi-Fi 下 PC / Mac / iPad 浏览器直连看通知、复制验证码并反向推送剪贴板。", color = tokens.textMuted, fontSize = 11.5.sp, lineHeight = 16.sp)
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
                                                Text("配对 PIN：${state.lanMirror.pin}", color = tokens.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            SmallActionPill("复制地址", tokens.accentSoft, tokens.accent) {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("Echo LAN", "${state.lanMirror.url} (PIN: ${state.lanMirror.pin})"))
                                                Toast.makeText(context, "已复制地址与 PIN", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        FeatureToggleRow(
                            title = "Webhook 通知转发（默认关闭）",
                            subtitle = "仅限 HTTPS；开启后可配置 Bark / 飞书 / Telegram 转发，支持仅转发验证码",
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
                                    Text("Webhook 配置（仅限 HTTPS）", color = tokens.textPrimary, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    CompactInput(draftWebhookUrl, { draftWebhookUrl = it }, "https://...（GET 支持 {title} {content} {app} {otp}）")
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf("POST" to "POST JSON", "GET" to "GET 模板").forEach { (m, label) ->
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
                                        SmallActionPill("保存配置", tokens.bgSubtle, tokens.textPrimary) {
                                            onUpdateFlags {
                                                it.copy(
                                                    webhookUrl = draftWebhookUrl.trim(),
                                                    webhookMethod = draftWebhookMethod,
                                                    webhookOnlyOtp = draftWebhookOnlyOtp
                                                )
                                            }
                                            Toast.makeText(context, "Webhook 配置已保存", Toast.LENGTH_SHORT).show()
                                        }
                                        SmallActionPill(if (syncing) "发送中…" else "发送测试", tokens.accent, Color.White) {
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
                            title = "在线规则/字典单向拉取（默认关闭）",
                            subtitle = "填写国内直连 HTTPS 地址手动热更新规则与分类表，零上传零埋点",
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
                                    Text("在线单向订阅（仅限 HTTPS · 国内直连源）", color = tokens.textPrimary, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    CompactInput(draftRuleUrl, { draftRuleUrl = it }, "规则 JSON 地址（如 https://echo.uxjl.top/rules.json）")
                                    CompactInput(draftDictUrl, { draftDictUrl = it }, "可选：分类字典 TSV/GZ 地址（热更新免重装）")
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SmallActionPill(if (syncing) "拉取中…" else "拉取规则", tokens.accent, Color.White) {
                                            if (!syncing) {
                                                syncing = true
                                                onSyncRulesOnline(draftRuleUrl) { _, msg ->
                                                    syncing = false
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                        if (draftDictUrl.isNotBlank()) {
                                            SmallActionPill(if (syncing) "拉取中…" else "热更新分类表", tokens.bgSubtle, tokens.textPrimary) {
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
                                Text("国产 ROM 稳定运行必做 3 步", color = tokens.textPrimary, fontSize = 14.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                Text("1. 电池策略设为「无限制」并开启「自启动」，避免锁屏后系统杀掉通知监听服务。", color = tokens.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                Text("2. 小米 HyperOS / MIUI、OPPO ColorOS、vivo OriginOS 请关闭系统自带的「不重要通知过滤/智能折叠」，否则部分营销通知会被系统提前藏起。", color = tokens.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                Text("3. 多任务卡片下滑锁定 Echo，可延长微信等会话的「点击直达原对话」缓存有效期。", color = tokens.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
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
                                        text = "打开 Echo 系统应用信息设置",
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
                                Text("下拉磁贴 & 桌面小组件已就绪", color = tokens.textPrimary, fontSize = 13.5.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                Text("在手机系统下拉控制中心点击「编辑」，即可添加「Echo 降噪」磁贴，一键切换主动降噪 / 纯记录模式。", color = tokens.textMuted, fontSize = 12.sp, lineHeight = 17.sp)
                            }
                        }
                    }

                    SettingsSection.DATA_BACKUP -> {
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
                                Text("自动过期清理周期", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                Text("已标星通知与验证码将永久豁免，不会被自动清理。", color = tokens.textMuted, fontSize = 12.sp)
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
                                    Text("本地图片缩略图缓存", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                    val sizeLabel = if (mediaCacheBytes < 1024 * 1024) {
                                        String.format(Locale.getDefault(), "%.1f KB", mediaCacheBytes / 1024.0)
                                    } else {
                                        String.format(Locale.getDefault(), "%.2f MB", mediaCacheBytes / (1024.0 * 1024.0))
                                    }
                                    Text("当前占用 $sizeLabel", color = tokens.textMuted, fontSize = 12.sp)
                                }
                                SmallActionPill("清理图片缓存", tokens.bgSubtle, tokens.textPrimary) {
                                    onClearMediaCache { removed ->
                                        mediaCacheBytes = onGetMediaCacheBytes()
                                        Toast.makeText(context, "已清理 $removed 张本地图片缓存", Toast.LENGTH_SHORT).show()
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
                                Text("零权限导出历史记录 (CSV)", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                Text("带 UTF-8 BOM 编码，Excel / WPS 直接打开不乱码，支持留存账单、取件码与聊天记录。", color = tokens.textMuted, fontSize = 12.sp, lineHeight = 17.sp)
                                SmallActionPill("导出全部 ${state.allItems.size} 条为 CSV", tokens.accent, Color.White) {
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
                                Text("全量换机备份与恢复 (.json)", color = tokens.textPrimary, fontSize = 14.sp, fontFamily = EchoUiZhFontFamily, fontWeight = FontWeight.SemiBold)
                                Text("一键打包历史通知、自定义规则、屏蔽名单与全部开关配置，换手机零权限无损迁移。", color = tokens.textMuted, fontSize = 12.sp, lineHeight = 17.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SmallActionPill("导出全量备份", tokens.accent, Color.White) {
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
    icon: ImageVector,
    iconTint: Color,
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
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = tokens.textPrimary,
                fontSize = 14.5.sp,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = tokens.textMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
