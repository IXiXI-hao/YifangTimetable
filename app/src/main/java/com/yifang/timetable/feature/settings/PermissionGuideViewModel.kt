package com.yifang.timetable.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yifang.timetable.feature.reminder.scheduler.ReminderNotificationBuilder
import com.yifang.timetable.feature.reminder.scheduler.ReminderScheduler
import com.yifang.timetable.feature.settings.model.NotificationPrimaryAction
import com.yifang.timetable.feature.settings.model.PermissionEvent
import com.yifang.timetable.feature.settings.model.PermissionGuideUiState
import com.yifang.timetable.feature.settings.permission.PermissionChecker
import com.yifang.timetable.feature.settings.permission.PermissionState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class PermissionGuideViewModel @Inject constructor(
    private val permissionChecker: PermissionChecker,
    private val notificationBuilder: ReminderNotificationBuilder,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PermissionGuideUiState())
    val uiState: StateFlow<PermissionGuideUiState> = _uiState.asStateFlow()

    init {
        refreshState()
    }

    fun onEvent(event: PermissionEvent) {
        when (event) {
            PermissionEvent.RefreshRequested -> refreshState()

            PermissionEvent.NotificationRuntimeRequestStarted -> {
                _uiState.update { it.copy(notificationRequestedThisSession = true) }
                refreshState()
            }

            is PermissionEvent.NotificationPermissionResult -> onNotificationPermissionResult(event.granted)

            PermissionEvent.NotificationSettingsClicked -> {
                val opened = permissionChecker.openNotificationSettings()
                refreshState()
                updateMessage(if (opened) "已打开系统通知设置，修改后返回本页会自动刷新" else "无法打开系统通知设置，请手动前往系统设置")
            }

            PermissionEvent.ExactAlarmSettingsClicked -> {
                val opened = permissionChecker.openExactAlarmSettings()
                refreshState()
                updateMessage(if (opened) "已打开精确闹钟设置，开启后返回本页会自动刷新" else "无法打开精确闹钟设置，请手动前往系统设置")
            }

            PermissionEvent.BatteryOptimizationSettingsClicked -> {
                val opened = permissionChecker.openBatteryOptimizationSettings()
                refreshState()
                updateMessage(if (opened) "已打开电池优化列表，请找到「一方课表」并设置为不优化" else "无法打开电池优化设置，请手动前往系统设置")
            }

            PermissionEvent.AutoStartSettingsClicked -> {
                val opened = permissionChecker.openAutoStartSettings()
                refreshState()
                updateMessage(
                    if (opened) {
                        "已尝试打开厂商自启动 / 应用详情页，请按本页厂商引导确认「一方课表」自启动权限"
                    } else {
                        "无法打开系统页面，请按本页厂商引导手动设置"
                    },
                )
            }

            PermissionEvent.AppDetailsClicked -> {
                val opened = permissionChecker.openAppDetailsSettings()
                refreshState()
                updateMessage(if (opened) "已打开系统应用详情页" else "无法打开应用详情页，请手动前往系统设置")
            }

            PermissionEvent.TestNotificationClicked -> sendTestNotification()

            PermissionEvent.TestExactAlarmClicked -> scheduleTestExactAlarm()

            PermissionEvent.MessageDismissed -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun refreshState() {
        val snapshot = permissionChecker.snapshot()
        val requested = _uiState.value.notificationRequestedThisSession
        val notificationAction = if (
            permissionChecker.shouldRequestNotificationRuntimePermission() && !requested
        ) {
            NotificationPrimaryAction.REQUEST_RUNTIME
        } else {
            NotificationPrimaryAction.OPEN_SETTINGS
        }
        _uiState.update { state ->
            state.copy(
                snapshot = snapshot,
                notificationAction = notificationAction,
            )
        }
    }

    private fun onNotificationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(notificationRequestedThisSession = true) }
        refreshState()
        val notification = _uiState.value.snapshot?.notification
        val message = when {
            notification?.state == PermissionState.GRANTED ->
                "通知权限已开启，可点击「发送测试通知」验证，通知标题为「一方课表」"
            granted ->
                "系统已授予权限，但应用通知仍被关闭，请点击「去设置」在系统通知设置中开启"
            else ->
                "通知权限未授予；可再次点击「去设置」前往系统通知设置开启"
        }
        updateMessage(message)
    }

    private fun sendTestNotification() {
        val posted = notificationBuilder.showTestReminder()
        updateMessage(
            if (posted) {
                "测试通知已发送：通知栏标题为「一方课表」，正文含测试提醒文案"
            } else {
                "测试通知未发送：请先开启通知权限，再点击「发送测试通知」"
            },
        )
    }

    private fun scheduleTestExactAlarm() {
        if (_uiState.value.isTestingExactAlarm) return
        _uiState.update { it.copy(isTestingExactAlarm = true) }
        viewModelScope.launch {
            try {
                reminderScheduler.scheduleTestReminder(delayMillis = TEST_DELAY_MILLIS)
                val snapshot = permissionChecker.snapshot()
                val message = when {
                    snapshot.notification.state != PermissionState.GRANTED ->
                        "测试闹钟已安排，但通知权限未开启，到点不会显示通知；请先开启通知权限"
                    snapshot.exactAlarm.applicable && snapshot.exactAlarm.state == PermissionState.GRANTED ->
                        "测试精确闹钟已安排：约 5 秒后触发，通知标题为「一方课表」"
                    snapshot.exactAlarm.applicable ->
                        "测试闹钟已安排：未获得精确闹钟权限，将以 setAndAllowWhileIdle 降级触发，可能延迟"
                    else ->
                        "测试精确闹钟已安排：约 5 秒后触发，通知标题为「一方课表」"
                }
                refreshState()
                updateMessage(message)
            } catch (error: Exception) {
                refreshState()
                updateMessage("测试精确闹钟安排失败：${error.message ?: "未知错误"}")
            } finally {
                _uiState.update { it.copy(isTestingExactAlarm = false) }
            }
        }
    }

    private fun updateMessage(message: String?) {
        _uiState.update { it.copy(message = message) }
    }

    private companion object {
        const val TEST_DELAY_MILLIS = 5_000L
    }
}