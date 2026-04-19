package com.guajunyanm.commutecheckin.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.guajunyanm.commutecheckin.data.repository.CommuteRepository
import com.guajunyanm.commutecheckin.data.store.CommuteSnapshotStore
import com.guajunyanm.commutecheckin.domain.model.CommuteType
import com.guajunyanm.commutecheckin.domain.model.ReminderTimeCalculator
import com.guajunyanm.commutecheckin.domain.model.TodayCommuteUiModel
import com.guajunyanm.commutecheckin.service.alarm.CommuteAlarmScheduler
import com.guajunyanm.commutecheckin.service.foreground.CommuteForegroundService
import com.guajunyanm.commutecheckin.service.notification.CommuteNotificationManager
import com.guajunyanm.commutecheckin.service.work.CommuteRefreshWorker
import com.guajunyanm.commutecheckin.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CommuteRepository(application)
    private val snapshotStore = CommuteSnapshotStore(application)
    private val alarmScheduler = CommuteAlarmScheduler(application)
    private val notificationManager = CommuteNotificationManager(application)

    val uiState: StateFlow<TodayCommuteUiModel> = repository.uiState.stateIn(
        scope = viewModelScope,
        started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000),
        initialValue = repository.uiState.value,
    )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _authState = MutableStateFlow(
        AuthUiState(
            isLoggedIn = repository.hasSession(),
            isLoading = false,
        ),
    )
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    init {
        if (_authState.value.isLoggedIn) {
            syncRuntimePipelines()
            refreshRemoteState(showErrorMessage = true)
        } else {
            CommuteForegroundService.stop(getApplication())
            CommuteRefreshWorker.cancelExceptionReminder(getApplication())
        }
    }

    fun login(username: String, password: String, registerIfMissing: Boolean) {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true)
            val authenticated = repository.authenticate(
                username = username,
                password = password,
                registerIfMissing = registerIfMissing,
            )
            if (!authenticated) {
                _authState.value = _authState.value.copy(isLoading = false)
                _message.value = if (registerIfMissing) {
                    "注册或登录失败，请检查账号信息"
                } else {
                    "登录失败，请检查账号密码"
                }
                return@launch
            }

            _authState.value = _authState.value.copy(isLoggedIn = true, isLoading = false)
            _message.value = if (registerIfMissing) "注册并登录成功" else "登录成功"
            refreshRemoteState(showErrorMessage = true)
        }
    }

    fun logout() {
        repository.logout()
        _authState.value = AuthUiState(isLoggedIn = false, isLoading = false)
        _message.value = "已退出登录"
        CommuteForegroundService.stop(getApplication())
        CommuteRefreshWorker.cancelExceptionReminder(getApplication())
    }

    fun startCommute() {
        viewModelScope.launch {
            val started = repository.startCommute()
            if (!started) {
                _message.value = "开始通勤失败"
                return@launch
            }
            WidgetUpdater.updateAllWidgets(getApplication())
            syncRuntimePipelines()
        }
    }

    fun completeCurrentNode() {
        viewModelScope.launch {
            val completed = repository.markNodeCompleted()
            if (!completed) {
                _message.value = "当前节点推进失败"
                return@launch
            }
            WidgetUpdater.updateAllWidgets(getApplication())
            syncRuntimePipelines()
        }
    }

    fun selectRoute(routeId: String) {
        val selected = repository.selectRoute(routeId)
        if (!selected) {
            _message.value = "路线切换失败"
            return
        }
        WidgetUpdater.updateAllWidgets(getApplication())
        _message.value = "已切换默认路线"
        syncRuntimePipelines()
    }

    fun createRouteProfile(name: String) {
        val created = repository.createRouteProfile(name)
        if (!created) {
            _message.value = "新路线名称不能为空"
            return
        }
        WidgetUpdater.updateAllWidgets(getApplication())
        _message.value = "已新增路线"
        syncRuntimePipelines()
    }

    fun renameRouteProfile(profileId: String, name: String) {
        val renamed = repository.renameRouteProfile(profileId, name)
        if (!renamed) {
            _message.value = "路线重命名失败"
            return
        }
        WidgetUpdater.updateAllWidgets(getApplication())
        _message.value = "路线名称已更新"
        syncRuntimePipelines()
    }

    fun deleteRouteProfile(profileId: String) {
        val deleted = repository.deleteRouteProfile(profileId)
        if (!deleted) {
            _message.value = "无法删除路线（至少保留一条）"
            return
        }
        WidgetUpdater.updateAllWidgets(getApplication())
        _message.value = "路线已删除"
        syncRuntimePipelines()
    }

    fun switchRouteProfile(profileId: String) {
        viewModelScope.launch {
            val switched = repository.switchRouteProfile(profileId)
            if (!switched) {
                _message.value = "路线切换失败"
                return@launch
            }
            WidgetUpdater.updateAllWidgets(getApplication())
            _message.value = "已切换路线"
            syncRuntimePipelines()
        }
    }

    fun addRoute(name: String, durationMinutes: Int, commuteType: CommuteType) {
        viewModelScope.launch {
            val added = repository.addRoute(name, durationMinutes, commuteType)
            if (!added) {
                _message.value = "新增路线失败"
                return@launch
            }
            WidgetUpdater.updateAllWidgets(getApplication())
            _message.value = "路线已新增"
            syncRuntimePipelines()
        }
    }

    fun updateRoute(routeId: String, name: String, durationMinutes: Int, commuteType: CommuteType) {
        viewModelScope.launch {
            val updated = repository.updateRoute(routeId, name, durationMinutes, commuteType)
            if (!updated) {
                _message.value = "路线更新失败"
                return@launch
            }
            WidgetUpdater.updateAllWidgets(getApplication())
            _message.value = "路线已更新"
            syncRuntimePipelines()
        }
    }

    fun deleteRoute(routeId: String) {
        viewModelScope.launch {
            val deleted = repository.deleteRoute(routeId)
            if (!deleted) {
                _message.value = "删除途经点失败"
                return@launch
            }
            WidgetUpdater.updateAllWidgets(getApplication())
            _message.value = "途经点已删除"
            syncRuntimePipelines()
        }
    }

    fun updateRouteLocation(routeId: String, locationLabel: String, latitude: Double?, longitude: Double?) {
        val updated = repository.updateRouteLocation(
            routeId = routeId,
            locationLabel = locationLabel,
            latitude = latitude,
            longitude = longitude,
        )
        if (!updated) {
            _message.value = "位置更新失败"
            return
        }
        WidgetUpdater.updateAllWidgets(getApplication())
        _message.value = "位置已更新"
        syncRuntimePipelines()
    }

    fun updateOnDutyTime(time: String) {
        val updated = repository.updateOnDutyTime(time)
        if (!updated) {
            _message.value = "打卡时间格式错误（示例 09:00）"
            return
        }
        WidgetUpdater.updateAllWidgets(getApplication())
        _message.value = "打卡时间已更新"
        syncRuntimePipelines()
    }

    fun moveRouteUp(routeId: String) {
        viewModelScope.launch {
            val moved = repository.moveRouteNodeUp(routeId)
            if (!moved) {
                _message.value = "无法上移（已在最前或操作失败）"
                return@launch
            }
            WidgetUpdater.updateAllWidgets(getApplication())
            _message.value = "途经点已上移"
            syncRuntimePipelines()
        }
    }

    fun moveRouteDown(routeId: String) {
        viewModelScope.launch {
            val moved = repository.moveRouteNodeDown(routeId)
            if (!moved) {
                _message.value = "无法下移（已在最后或操作失败）"
                return@launch
            }
            WidgetUpdater.updateAllWidgets(getApplication())
            _message.value = "途经点已下移"
            syncRuntimePipelines()
        }
    }

    fun reportException(type: String, note: String) {
        if (note.isBlank()) {
            _message.value = "异常备注不能为空"
            return
        }
        val reportedAt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date())
        viewModelScope.launch {
            val reported = repository.reportException(type = type, note = note, reportedAt = reportedAt)
            if (!reported) {
                _message.value = "异常上报失败"
                return@launch
            }
            snapshotStore.saveExceptionSnoozeUntil(0L)
            WidgetUpdater.updateAllWidgets(getApplication())
            _message.value = "异常已记录"
            val activeException = repository.uiState.value.activeException
            if (activeException != null) {
                notificationManager.showException(
                    type = activeException.type,
                    note = activeException.note,
                    reportedAt = activeException.reportedAt,
                )
            }
            syncRuntimePipelines()
        }
    }

    fun resolveException() {
        viewModelScope.launch {
            val resolved = repository.resolveException()
            if (!resolved) {
                _message.value = "异常处理失败"
                return@launch
            }
            snapshotStore.saveExceptionSnoozeUntil(0L)
            WidgetUpdater.updateAllWidgets(getApplication())
            _message.value = "异常已处理"
            notificationManager.cancelException()
            CommuteRefreshWorker.cancelExceptionReminder(getApplication())
            syncRuntimePipelines()
        }
    }

    fun endCommute() {
        viewModelScope.launch {
            val ended = repository.endCommute()
            if (!ended) {
                _message.value = "结束通勤失败"
                return@launch
            }
            snapshotStore.saveExceptionSnoozeUntil(0L)
            WidgetUpdater.updateAllWidgets(getApplication())
            _message.value = "已结束通勤"
            notificationManager.cancelException()
            CommuteRefreshWorker.cancelExceptionReminder(getApplication())
            syncRuntimePipelines()
        }
    }

    fun scheduleReminderAfter(minutes: Int) {
        val triggerAtMillis = ReminderTimeCalculator.triggerAtMillis(System.currentTimeMillis(), minutes)
        val scheduled = alarmScheduler.scheduleReminder(triggerAtMillis)
        _message.update {
            if (scheduled) {
                "已设置 ${minutes} 分钟后提醒"
            } else {
                "无法设置精确提醒，请在系统设置中开启闹钟权限"
            }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    private fun syncForegroundServiceWithState() {
        CommuteForegroundService.syncFromState(getApplication())
    }

    private fun syncWorkRefreshPolicyWithState() {
        CommuteRefreshWorker.syncPolicyFromState(getApplication())
    }

    private fun syncRuntimePipelines() {
        syncForegroundServiceWithState()
        syncWorkRefreshPolicyWithState()
    }

    private fun refreshRemoteState(showErrorMessage: Boolean) {
        viewModelScope.launch {
            val synced = repository.refreshFromRemote()
            if (!synced && showErrorMessage) {
                _message.value = "后端同步失败，请检查服务与账号"
            }
            WidgetUpdater.updateAllWidgets(getApplication())
            syncRuntimePipelines()
        }
    }
}

data class AuthUiState(
    val isLoggedIn: Boolean,
    val isLoading: Boolean,
)
