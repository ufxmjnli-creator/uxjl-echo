package top.uxjl.echo.ui

import androidx.compose.runtime.Immutable

import kotlinx.coroutines.CancellationException

import android.app.Application
import android.net.Uri
import java.io.File
import android.provider.MediaStore
import android.os.Environment
import android.os.Build
import android.content.ContentValues
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.uxjl.echo.EchoApp
import top.uxjl.echo.config.EchoFeatureConfig
import top.uxjl.echo.config.EchoFeatureFlags
import top.uxjl.echo.data.FilterRuleEntity
import top.uxjl.echo.data.MutedAppEntity
import top.uxjl.echo.data.NotiDatabase
import top.uxjl.echo.data.NotificationEntity
import top.uxjl.echo.data.RuleAction
import top.uxjl.echo.util.AppCategory
import top.uxjl.echo.util.NotificationMediaStore
import top.uxjl.echo.util.PendingIntentCache
import top.uxjl.echo.util.OnlineRuleUpdater
import top.uxjl.echo.util.PresetRules
import top.uxjl.echo.util.CsvExporter
import top.uxjl.echo.util.EchoBackupManager
import top.uxjl.echo.util.LanMirrorServer
import top.uxjl.echo.util.LocalStressTestGenerator
import top.uxjl.echo.util.StressTestReport
import top.uxjl.echo.util.LanMirrorState
import androidx.room.withTransaction
import top.uxjl.echo.util.NotificationActionCache
import top.uxjl.echo.widget.EchoWidgetProvider
import top.uxjl.echo.util.WebhookDispatcher

enum class NavView { ALL, THREADS, OTP, PICKUP, BILLS, MEDIA, FILTERED, CLIPBOARD, STARRED }

private data class FilterCriteria(
    val view: NavView,
    val selectedCategory: AppCategory?,
    val selectedPackage: String?,
    val query: String
)

@Immutable
data class AppNoiseStat(
    val packageName: String,
    val appName: String,
    val totalCount: Int,
    val filteredCount: Int
)

@Immutable
data class BillSummary(
    val todayExpenseCents: Long = 0L,
    val todayIncomeCents: Long = 0L,
    val monthExpenseCents: Long = 0L,
    val monthIncomeCents: Long = 0L
)

@Immutable
data class RulePrefill(
    val name: String,
    val packageFilter: String,
    val pattern: String
)

@Immutable
data class NotificationThread(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val category: String,
    val latestItem: NotificationEntity,
    val count: Int,
    val items: List<NotificationEntity>
)

@Immutable
data class UiState(
    val allItems: List<NotificationEntity> = emptyList(),
    val filteredItems: List<NotificationEntity> = emptyList(),
    val threads: List<NotificationThread> = emptyList(),
    val billSummary: BillSummary = BillSummary(),
    val lanMirror: LanMirrorState = LanMirrorState(),
    val mutedApps: List<MutedAppEntity> = emptyList(),
    val rules: List<FilterRuleEntity> = emptyList(),
    val noiseStats: List<AppNoiseStat> = emptyList(),
    val flags: EchoFeatureFlags = EchoFeatureFlags(),
    val view: NavView = NavView.ALL,
    val selectedCategory: AppCategory? = null,
    val selectedPackage: String? = null,
    val query: String = "",
    val isLoading: Boolean = true,
    val hasLoaded: Boolean = false,
    val loadError: String? = null,
    val totalArchiveCount: Int = 0,
    val loadedLimit: Int = 2000
)

class EchoViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = (application as EchoApp).database.notificationDao()

    private val _view = MutableStateFlow(NavView.ALL)
    private val _selectedCategory = MutableStateFlow<AppCategory?>(null)
    private val _selectedPackage = MutableStateFlow<String?>(null)
    private val _query = MutableStateFlow("")
    private val _loadedLimit = MutableStateFlow(2000)

    init {
        EchoFeatureConfig.init(application)
        viewModelScope.launch(Dispatchers.IO) {
            PresetRules.syncPresetsIfNeeded(application, dao)
            val days = EchoFeatureConfig.current(application).retentionDays
            if (days > 0) {
                purgeExpiredInternal(days)
            }
        }
    }

    @OptIn(FlowPreview::class)
    private val debouncedQuery = _query
        .debounce { if (it.isBlank()) 0L else 150L }
        .distinctUntilChanged()

    private val filterCriteria = combine(
        _view,
        _selectedCategory,
        _selectedPackage,
        debouncedQuery
    ) { view, category, pkg, query ->
        FilterCriteria(view, category, pkg, query)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val itemsStream = _loadedLimit
        .flatMapLatest { limit -> dao.observeRecent(limit) }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    private val totalCountStream = dao.observeTotalCount()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    private fun currentMonthStartMs(): Long {
        val zone = ZoneId.systemDefault()
        return LocalDate.now(zone).withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    private fun msUntilNextDayCheck(): Long {
        val zone = ZoneId.systemDefault()
        val nowMs = System.currentTimeMillis()
        val nextMidnightMs = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return (nextMidnightMs - nowMs + 1_500L).coerceIn(60_000L, 3_600_000L)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val billsStream = flow {
        while (true) {
            emit(currentMonthStartMs())
            delay(msUntilNextDayCheck())
        }
    }
        .distinctUntilChanged()
        .flatMapLatest { sinceMs -> dao.observeBillsSince(sinceMs) }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    private val statsAndBillsFlow = combine(itemsStream, billsStream) { items, monthBills ->
        val stats = items
            .filterNot { it.isClipboard }
            .groupBy { it.packageName }
            .map { (pkg, list) ->
                AppNoiseStat(
                    packageName = pkg,
                    appName = list.first().appName,
                    totalCount = list.size,
                    filteredCount = list.count { it.wasFiltered }
                )
            }
            .sortedByDescending { it.totalCount }
            .take(10)

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        var tExp = 0L; var tInc = 0L; var mExp = 0L; var mInc = 0L
        for (it in monthBills) {
            val cents = it.billAmountCents ?: continue
            val d = Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate()
            if (d.year == today.year && d.monthValue == today.monthValue) {
                val isInc = it.billType == "INCOME"
                if (isInc) mInc += cents else mExp += cents
                if (d.dayOfMonth == today.dayOfMonth) {
                    if (isInc) tInc += cents else tExp += cents
                }
            }
        }
        Triple(items, stats, BillSummary(tExp, tInc, mExp, mInc))
    }.flowOn(Dispatchers.Default)

    private val threadsFlow = combine(itemsStream, debouncedQuery) { items, rawQ ->
        val q = rawQ.trim().lowercase()
        items
            .filter { isEligibleForThread(it) }
            .filter { item ->
                q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.content.lowercase().contains(q) ||
                    item.appName.lowercase().contains(q)
            }
            .groupBy { "${it.packageName}::${it.title.trim()}" }
            .map { (key, list) ->
                val chrono = list.sortedBy { it.timestamp }
                val latest = chrono.last()
                NotificationThread(
                    key = key,
                    packageName = latest.packageName,
                    appName = latest.appName,
                    title = latest.title,
                    category = latest.category,
                    latestItem = latest,
                    count = chrono.size,
                    items = chrono
                )
            }
            .sortedByDescending { it.latestItem.timestamp }
    }.flowOn(Dispatchers.Default)

    private val cjkQueryRegex = Regex("[\u4E00-\u9FFF\u3400-\u4DBF\u3040-\u30FF\uAC00-\uD7AF]")

    private fun buildFtsPrefixQuery(raw: String): String? {
        // Default SQLite FTS4 uses the `simple` tokenizer, which misses unsegmented CJK substrings.
        // Route queries containing CJK characters directly to SQLite LIKE (`dao.searchAll`) to prevent silent drops.
        if (cjkQueryRegex.containsMatchIn(raw)) return null
        val tokens = raw
            .replace(Regex("[\"'*()^:+-]"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }
        if (tokens.isEmpty()) return null
        return tokens.joinToString(" ") { "${it}*" }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val activeSourceItemsFlow = filterCriteria.flatMapLatest { criteria ->
        val trimmed = criteria.query.trim()
        when {
            trimmed.isNotEmpty() -> {
                val ftsQuery = buildFtsPrefixQuery(trimmed)
                if (ftsQuery != null) {
                    dao.searchFts(ftsQuery).flatMapLatest { ftsHits ->
                        if (ftsHits.isNotEmpty()) kotlinx.coroutines.flow.flowOf(ftsHits)
                        else dao.searchAll(trimmed)
                    }
                } else {
                    dao.searchAll(trimmed)
                }
            }
            criteria.view == NavView.STARRED -> dao.observeStarred(limit = _loadedLimit.value.coerceAtLeast(2000))
            else -> itemsStream
        }
    }

    private val filteredSliceFlow = combine(
        activeSourceItemsFlow,
        EchoFeatureConfig.flags,
        filterCriteria
    ) { items, flags, criteria ->
        val q = criteria.query.trim().lowercase()
        val effectiveCategory = if (flags.enableAutoCategorize) criteria.selectedCategory else null
        val rawFiltered = items.filter { item ->
            val matchView = when (criteria.view) {
                NavView.ALL -> !item.isClipboard && !item.wasFiltered
                NavView.THREADS -> !item.isClipboard
                NavView.OTP -> item.otpCode != null
                NavView.PICKUP -> !item.pickupCode.isNullOrBlank()
                NavView.BILLS -> item.billAmountCents != null
                NavView.MEDIA -> item.imagePath != null
                NavView.FILTERED -> item.wasFiltered
                NavView.CLIPBOARD -> item.isClipboard
                NavView.STARRED -> item.isStarred
            }
            val matchCategory = effectiveCategory == null ||
                item.category == effectiveCategory.code
            val matchPkg = criteria.selectedPackage == null ||
                item.packageName == criteria.selectedPackage
            val matchQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.content.lowercase().contains(q) ||
                item.appName.lowercase().contains(q) ||
                (item.otpCode?.contains(q) == true) ||
                (item.pickupCode?.lowercase()?.contains(q) == true)
            matchView && matchCategory && matchPkg && matchQuery
        }
        val filtered = if (criteria.view == NavView.PICKUP) {
            rawFiltered.sortedWith(compareBy<NotificationEntity> { it.isPickedUp }.thenByDescending { it.timestamp })
        } else {
            rawFiltered
        }
        Triple(filtered, flags, criteria.copy(selectedCategory = effectiveCategory))
    }.flowOn(Dispatchers.Default)

    private val coreUiState = combine(
        statsAndBillsFlow,
        threadsFlow,
        filteredSliceFlow,
        dao.observeMutedApps(),
        dao.observeRules()
    ) { statsAndBills, threads, filteredSlice, mutedApps, rules ->
        val (items, stats, billSummary) = statsAndBills
        val (filtered, flags, criteria) = filteredSlice
        UiState(
            allItems = items,
            filteredItems = filtered,
            threads = threads,
            billSummary = billSummary,
            mutedApps = mutedApps,
            rules = rules,
            noiseStats = stats,
            flags = flags,
            view = criteria.view,
            selectedCategory = criteria.selectedCategory,
            selectedPackage = criteria.selectedPackage,
            query = criteria.query,
            isLoading = false,
            hasLoaded = true,
            loadError = null
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<UiState> = combine(
        coreUiState,
        _query,
        LanMirrorServer.state,
        totalCountStream,
        _loadedLimit
    ) { core, rawQuery, lanMirror, totalCount, loadedLimit ->
        core.copy(
            query = rawQuery,
            lanMirror = lanMirror,
            totalArchiveCount = totalCount,
            loadedLimit = loadedLimit
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun loadMoreArchive() {
        val total = uiState.value.totalArchiveCount
        val nextLimit = _loadedLimit.value + 2000
        _loadedLimit.value = if (total > 0) minOf(nextLimit, total) else nextLimit
    }

    fun updateFeatureFlags(transform: (EchoFeatureFlags) -> EchoFeatureFlags) {
        val before = EchoFeatureConfig.current(getApplication())
        EchoFeatureConfig.update(getApplication(), transform)
        val after = EchoFeatureConfig.current(getApplication())
        if (before.enableBiometricLock != after.enableBiometricLock) {
            EchoWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun selectView(view: NavView) {
        _view.value = view
        _selectedCategory.value = null
        _selectedPackage.value = null
    }

    fun toggleCategory(category: AppCategory) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
        _selectedPackage.value = null
        _view.value = NavView.ALL
    }

    fun togglePackage(pkg: String) {
        _selectedPackage.value = if (_selectedPackage.value == pkg) null else pkg
        _selectedCategory.value = null
        _view.value = NavView.ALL
    }

    fun updateQuery(q: String) {
        _query.value = q
    }

    fun toggleStar(item: NotificationEntity) {
        viewModelScope.launch {
            dao.setStarred(item.id, !item.isStarred)
        }
    }

    fun deleteItem(item: NotificationEntity, purgeMediaImmediately: Boolean = false) {
        viewModelScope.launch {
            dao.deleteById(item.id)
            PendingIntentCache.remove(item.id)
            NotificationActionCache.remove(item.id)
            if (purgeMediaImmediately) {
                withContext(Dispatchers.IO) {
                    NotificationMediaStore.deleteFile(getApplication(), item.imagePath)
                }
            }
            EchoWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun restoreItem(item: NotificationEntity) {
        viewModelScope.launch {
            dao.insert(item)
            EchoWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun muteApp(packageName: String, appName: String) {
        viewModelScope.launch {
            dao.muteApp(MutedAppEntity(packageName = packageName, appName = appName))
        }
    }

    fun unmuteApp(packageName: String) {
        viewModelScope.launch {
            dao.unmuteApp(packageName)
        }
    }

    fun toggleRule(rule: FilterRuleEntity) {
        viewModelScope.launch {
            dao.setRuleEnabled(rule.id, !rule.enabled)
        }
    }

    fun addCustomRule(
        name: String,
        packageFilter: String,
        pattern: String,
        action: String,
        cooldownSec: Int,
        activeTimeRange: String = ""
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            dao.insertRule(
                FilterRuleEntity(
                    name = cleanName,
                    enabled = true,
                    packageFilter = packageFilter.trim().ifEmpty { "*" },
                    pattern = pattern.trim(),
                    isRegex = true,
                    action = action.ifBlank { RuleAction.DISMISS_ARCHIVE },
                    cooldownSec = cooldownSec.coerceAtLeast(0),
                    isPreset = false,
                    activeTimeRange = activeTimeRange.trim()
                )
            )
        }
    }

    fun testWebhook(url: String, method: String, onlyOtp: Boolean, onDone: (Boolean, String) -> Unit) {
        updateFeatureFlags {
            it.copy(
                webhookUrl = url.trim(),
                webhookMethod = method,
                webhookOnlyOtp = onlyOtp
            )
        }
        viewModelScope.launch {
            val res = WebhookDispatcher.dispatch(
                rawUrl = url,
                method = method,
                appName = "Echo 回声",
                packageName = "top.uxjl.echo",
                title = "Webhook 测试通知",
                content = "你的验证码是 849201，这是一条来自 Echo 26.12.59 的转发测试。",
                otpCode = "849201",
                category = AppCategory.TOOLS.code,
                timestamp = System.currentTimeMillis()
            )
            onDone(res.ok, res.message)
        }
    }

    fun deleteRule(ruleId: Long) {
        viewModelScope.launch {
            dao.deleteRuleById(ruleId)
        }
    }

    fun importRulesFromJson(rawJson: String, onResult: (Int, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val parsed = PresetRules.importFromJson(rawJson)
                if (parsed.isEmpty()) {
                    onResult(0, "未解析到有效规则")
                } else {
                    dao.insertRules(parsed)
                    onResult(parsed.size, null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                onResult(0, "JSON 格式错误：${t.message ?: "无法解析"}")
            }
        }
    }

    fun exportRulesJson(): String {
        return PresetRules.exportToJson(uiState.value.rules)
    }

    fun syncRulesOnline(url: String, onDone: (Boolean, String) -> Unit) {
        updateFeatureFlags { it.copy(ruleSyncUrl = url.trim()) }
        viewModelScope.launch {
            val res = OnlineRuleUpdater.fetchRules(url)
            if (!res.ok) {
                onDone(false, res.message)
                return@launch
            }
            val db = NotiDatabase.getInstance(getApplication())
            var added = 0
            var updated = 0
            db.withTransaction {
                val existingByName = LinkedHashMap<String, FilterRuleEntity>()
                for (r in dao.getAllRules()) {
                    existingByName.putIfAbsent(r.name.trim(), r)
                }
                for (incoming in res.rules) {
                    val key = incoming.name.trim()
                    val prev = existingByName[key]
                    if (prev != null) {
                        val merged = incoming.copy(id = prev.id, isPreset = prev.isPreset)
                        dao.insertRule(merged)
                        existingByName[key] = merged
                        updated++
                    } else {
                        val newId = dao.insertRule(incoming)
                        existingByName[key] = incoming.copy(id = newId)
                        added++
                    }
                }
            }
            onDone(true, "规则同步完成：新增 $added 条，更新 $updated 条")
        }
    }

    fun syncDictOnline(url: String, onDone: (Boolean, String) -> Unit) {
        updateFeatureFlags { it.copy(dictSyncUrl = url.trim()) }
        viewModelScope.launch {
            val res = OnlineRuleUpdater.fetchAppDict(getApplication(), url)
            onDone(res.ok, res.message)
        }
    }

    fun addClipboardNote(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            dao.insert(
                NotificationEntity(
                    packageName = "top.uxjl.clipboard",
                    appName = "剪贴板",
                    title = "剪贴板记录",
                    content = clean,
                    isClipboard = true,
                    sourceDevice = "本机",
                    category = AppCategory.TOOLS.code
                )
            )
        }
    }

    private suspend fun purgeExpiredInternal(days: Int): Int {
        val cutoff = System.currentTimeMillis() - days * 86_400_000L
        val expiredImages = dao.getExpiredImagePaths(cutoff)
        if (expiredImages.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                expiredImages.forEach { path ->
                    NotificationMediaStore.deleteFile(getApplication(), path)
                }
            }
        }
        val removed = dao.purgeOlderThan(cutoff)
        if (removed > 0) {
            EchoWidgetProvider.requestUpdate(getApplication())
        }
        return removed
    }

    fun runRetentionCleanup(days: Int, onDone: (String) -> Unit) {
        updateFeatureFlags { it.copy(retentionDays = days) }
        if (days <= 0) {
            onDone("已设为永久保留")
            return
        }
        viewModelScope.launch {
            val removed = purgeExpiredInternal(days)
            onDone("已清理 $removed 条过期记录")
        }
    }

    fun getMediaCacheBytes(): Long {
        return NotificationMediaStore.totalCacheBytes(getApplication())
    }

    fun clearMediaCache(onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) {
                NotificationMediaStore.clearAllCache(getApplication())
            }
            dao.clearAllImagePaths()
            onDone(count)
        }
    }

    private suspend fun loadAllNotificationsForExport(): List<NotificationEntity> {
        val db = NotiDatabase.getInstance(getApplication())
        return db.withTransaction {
            val all = ArrayList<NotificationEntity>(512)
            val pageSize = 500
            var lastTs = Long.MAX_VALUE
            var lastId = Long.MAX_VALUE
            while (true) {
                val page = dao.getExportPageKeyset(lastTimestamp = lastTs, lastId = lastId, limit = pageSize)
                if (page.isEmpty()) break
                all.addAll(page)
                if (page.size < pageSize) break
                val tail = page.last()
                lastTs = tail.timestamp
                lastId = tail.id
            }
            all
        }
    }

    fun exportCsvToUri(uri: Uri, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = try {
                val allItems = loadAllNotificationsForExport()
                CsvExporter.exportToUri(getApplication(), uri, allItems)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                false to "导出失败：${t.message ?: "未知错误"}"
            }
            withContext(Dispatchers.Main) { onDone(res.first, res.second) }
        }
    }

    fun togglePickedUp(item: NotificationEntity) {
        viewModelScope.launch {
            dao.setPickedUp(item.id, !item.isPickedUp)
            EchoWidgetProvider.requestUpdate(getApplication())
        }
    }

    private suspend fun loadBackupSnapshot(): Triple<List<NotificationEntity>, List<FilterRuleEntity>, List<MutedAppEntity>> {
        val db = NotiDatabase.getInstance(getApplication())
        return db.withTransaction {
            val all = ArrayList<NotificationEntity>(512)
            val pageSize = 500
            var lastTs = Long.MAX_VALUE
            var lastId = Long.MAX_VALUE
            while (true) {
                val page = dao.getExportPageKeyset(lastTimestamp = lastTs, lastId = lastId, limit = pageSize)
                if (page.isEmpty()) break
                all.addAll(page)
                if (page.size < pageSize) break
                val tail = page.last()
                lastTs = tail.timestamp
                lastId = tail.id
            }
            Triple(all, dao.getAllRules(), dao.getAllMutedApps())
        }
    }

    fun exportBackupToUri(uri: Uri, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = try {
                val (allItems, rules, mutedApps) = loadBackupSnapshot()
                EchoBackupManager.exportBackup(getApplication(), uri, allItems, rules, mutedApps)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                false to "备份失败：${t.message ?: "未知错误"}"
            }
            withContext(Dispatchers.Main) { onDone(res.first, res.second) }
        }
    }

    fun exportCsvToDownloads(fileName: String, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = try {
                val uri = createDownloadsUri(fileName, "text/csv")
                if (uri == null) {
                    false to "无法创建导出文件"
                } else {
                    val allItems = loadAllNotificationsForExport()
                    val r = CsvExporter.exportToUri(getApplication(), uri, allItems)
                    if (r.first) true to "已保存至下载目录/Echo/$fileName" else false to r.second
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                false to "导出失败：${t.message ?: "未知错误"}"
            }
            withContext(Dispatchers.Main) { onDone(res.first, res.second) }
        }
    }

    fun exportBackupToDownloads(fileName: String, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = try {
                val uri = createDownloadsUri(fileName, "application/json")
                if (uri == null) {
                    false to "无法创建备份文件"
                } else {
                    val (allItems, rules, mutedApps) = loadBackupSnapshot()
                    val r = EchoBackupManager.exportBackup(getApplication(), uri, allItems, rules, mutedApps)
                    if (r.first) true to "已保存至下载目录/Echo/$fileName" else false to r.second
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                false to "备份失败：${t.message ?: "未知错误"}"
            }
            withContext(Dispatchers.Main) { onDone(res.first, res.second) }
        }
    }

    private fun createDownloadsUri(fileName: String, mimeType: String): Uri? {
        val ctx = getApplication<Application>()
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Echo")
                }
                ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            } else {
                val dir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: ctx.filesDir
                val target = File(dir, fileName)
                Uri.fromFile(target)
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun importBackupFromUri(uri: Uri, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val res = EchoBackupManager.importBackup(getApplication(), uri, dao, uiState.value.rules)
            EchoWidgetProvider.requestUpdate(getApplication())
            onDone(res.first, res.second)
        }
    }

    fun toggleLanMirror() {
        if (LanMirrorServer.state.value.running) {
            LanMirrorServer.stop()
        } else {
            LanMirrorServer.start(getApplication())
        }
    }

    fun runLocalStressTest(count: Int, onDone: (StressTestReport) -> Unit) {
        viewModelScope.launch {
            val report = withContext(Dispatchers.IO) {
                val enabledRules = dao.getEnabledRules()
                val t0 = System.currentTimeMillis()
                val (records, stats) = LocalStressTestGenerator.generateBatch(
                    count = count,
                    enabledRules = enabledRules,
                    nowMs = t0
                )
                val t1 = System.currentTimeMillis()
                records.chunked(500).forEach { chunk ->
                    dao.insertAll(chunk)
                }
                val t2 = System.currentTimeMillis()
                val totalInDb = dao.countAll()
                StressTestReport(
                    requestedCount = count,
                    insertedCount = records.size,
                    uniqueCompaniesUsed = stats.uniqueCompaniesUsed,
                    totalCompanyPoolSize = LocalStressTestGenerator.enterprisePool.size,
                    generateAndParseMs = (t1 - t0).coerceAtLeast(1L),
                    dbInsertMs = (t2 - t1).coerceAtLeast(1L),
                    otpHits = stats.otpHits,
                    pickupHits = stats.pickupHits,
                    billHits = stats.billHits,
                    filteredHits = stats.filteredHits,
                    totalInDb = totalInDb
                )
            }
            EchoWidgetProvider.requestUpdate(getApplication())
            onDone(report)
        }
    }

    fun clearLocalStressTestData(onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val deleted = withContext(Dispatchers.IO) {
                dao.deleteBySourceDevice(LocalStressTestGenerator.STRESS_TEST_SOURCE)
            }
            EchoWidgetProvider.requestUpdate(getApplication())
            onDone(deleted)
        }
    }

    fun countLocalStressTestData(onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) {
                dao.countBySourceDevice(LocalStressTestGenerator.STRESS_TEST_SOURCE)
            }
            onDone(count)
        }
    }

    private val smsServiceNoiseRegex = Regex(
        """包裹|单号|派送|快递|驿站|快递柜|兔喜|丰巢|菜鸟|退订|验证码|动态密码|订单号|会员|积分|限时福利|服务通知|官方|客服"""
    )

    private fun isEligibleForThread(item: NotificationEntity): Boolean {
        if (item.isClipboard || item.wasFiltered) return false
        val pkgLower = item.packageName.lowercase()
        val isSmsApp = pkgLower.contains("mms") ||
            pkgLower.contains("messaging") ||
            pkgLower.contains(".sms") ||
            item.appName == "信息" ||
            item.appName == "短信"
        if (isSmsApp) {
            if (item.otpCode != null || !item.pickupCode.isNullOrBlank() || item.billAmountCents != null) {
                return false
            }
            val titleTrim = item.title.trim()
            val contentTrim = item.content.trim()
            val combined = "$titleTrim $contentTrim"
            if (combined.contains("【") && combined.contains("】")) return false
            if (smsServiceNoiseRegex.containsMatchIn(combined)) return false
            return titleTrim.isNotEmpty()
        }
        return item.category == AppCategory.SOCIAL.code
    }
}
