package top.uxjl.echo.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import top.uxjl.echo.EchoApp
import top.uxjl.echo.data.NotificationEntity

enum class NavView { ALL, OTP, CLIPBOARD, STARRED }

data class UiState(
    val allItems: List<NotificationEntity> = emptyList(),
    val filteredItems: List<NotificationEntity> = emptyList(),
    val view: NavView = NavView.ALL,
    val selectedPackage: String? = null,
    val query: String = ""
)

class EchoViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = (application as EchoApp).database.notificationDao()

    private val _view = MutableStateFlow(NavView.ALL)
    private val _selectedPackage = MutableStateFlow<String?>(null)
    private val _query = MutableStateFlow("")

    val uiState: StateFlow<UiState> = combine(
        dao.observeAll(),
        _view,
        _selectedPackage,
        _query
    ) { items, view, pkg, query ->
        val q = query.trim().lowercase()
        val filtered = items.filter { item ->
            val matchView = when (view) {
                NavView.ALL -> true
                NavView.OTP -> item.otpCode != null
                NavView.CLIPBOARD -> item.isClipboard
                NavView.STARRED -> item.isStarred
            }
            val matchPkg = pkg == null || item.packageName == pkg
            val matchQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.content.lowercase().contains(q) ||
                item.appName.lowercase().contains(q) ||
                (item.otpCode?.contains(q) == true)
            matchView && matchPkg && matchQuery
        }
        UiState(
            allItems = items,
            filteredItems = filtered,
            view = view,
            selectedPackage = pkg,
            query = query
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun selectView(view: NavView) {
        _view.value = view
        _selectedPackage.value = null
    }

    fun togglePackage(pkg: String) {
        _selectedPackage.value = if (_selectedPackage.value == pkg) null else pkg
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

    fun deleteItem(id: Long) {
        viewModelScope.launch {
            dao.deleteById(id)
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
                    sourceDevice = "本机"
                )
            )
        }
    }
}
