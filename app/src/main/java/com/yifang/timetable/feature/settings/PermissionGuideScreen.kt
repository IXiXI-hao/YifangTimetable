package com.yifang.timetable.feature.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.yifang.timetable.feature.settings.model.NotificationPrimaryAction
import com.yifang.timetable.feature.settings.model.PermissionEvent
import com.yifang.timetable.feature.settings.model.PermissionGuideUiState
import com.yifang.timetable.feature.settings.permission.PermissionState

@Composable
fun PermissionGuideScreen(
    onBack: () -> Unit,
    viewModel: PermissionGuideViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val onEvent = viewModel::onEvent
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onEvent(PermissionEvent.NotificationPermissionResult(granted))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onEvent(PermissionEvent.RefreshRequested)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        PermissionGuideHeader(
            state = state,
            onBack = onBack,
            onRefresh = { onEvent(PermissionEvent.RefreshRequested) },
        )
        val snapshot = state.snapshot
        if (state.isLoading || snapshot == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.message?.let { message ->
                    item(key = "message") {
                        MessageBanner(
                            message = message,
                            onDismiss = { onEvent(PermissionEvent.MessageDismissed) },
                        )
                    }
                }

                item(key = "intro") {
                    PermissionIntroCard()
                }

                item(key = "notification") {
                    PermissionCard(
                        title = "通知权限",
                        statusText = snapshot.notification.statusText,
                        state = snapshot.notification.state,
                        detail = snapshot.notification.detail,
                        onGoSettings = {
                            if (state.notificationAction == NotificationPrimaryAction.REQUEST_RUNTIME) {
                                onEvent(PermissionEvent.NotificationRuntimeRequestStarted)
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onEvent(PermissionEvent.NotificationSettingsClicked)
                            }
                        },
                    )
                }

                item(key = "exact_alarm") {
                    PermissionCard(
                        title = "精确闹钟权限",
                        statusText = snapshot.exactAlarm.statusText,
                        state = snapshot.exactAlarm.state,
                        detail = snapshot.exactAlarm.detail,
                        actionEnabled = snapshot.exactAlarm.applicable,
                        onGoSettings = { onEvent(PermissionEvent.ExactAlarmSettingsClicked) },
                    )
                }

                item(key = "battery") {
                    PermissionCard(
                        title = "电池优化",
                        statusText = snapshot.batteryOptimization.statusText,
                        state = snapshot.batteryOptimization.state,
                        detail = snapshot.batteryOptimization.detail,
                        onGoSettings = { onEvent(PermissionEvent.BatteryOptimizationSettingsClicked) },
                    )
                }

                item(key = "auto_start") {
                    PermissionCard(
                        title = "自启动",
                        statusText = snapshot.autoStart.statusText,
                        state = snapshot.autoStart.state,
                        detail = snapshot.autoStart.detail,
                        onGoSettings = { onEvent(PermissionEvent.AutoStartSettingsClicked) },
                    )
                }

                item(key = "tests") {
                    PermissionTestCard(
                        state = state,
                        onTestNotification = { onEvent(PermissionEvent.TestNotificationClicked) },
                        onTestExactAlarm = { onEvent(PermissionEvent.TestExactAlarmClicked) },
                    )
                }

                item(key = "footer") {
                    Text(
                        text = "应用：一方课表 · 包名：${snapshot.packageName} · Android API ${snapshot.sdkInt}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionGuideHeader(
    state: PermissionGuideUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) {
                Text("返回")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "权限引导",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "一方课表 · ${state.snapshot?.packageName ?: "com.yifang.timetable"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onRefresh) {
                Text("刷新")
            }
        }
        Text(
            text = "权限仅影响提醒体验，不强制阻断主流程；每项可查看当前状态并前往系统设置。",
            modifier = Modifier.padding(horizontal = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MessageBanner(
    message: String,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            TextButton(onClick = onDismiss) {
                Text("知道了")
            }
        }
    }
}

@Composable
private fun PermissionIntroCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = "提醒权限集中管理",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = "• 通知权限：Android 13+ 请求 POST_NOTIFICATIONS，决定提醒能否弹出通知。\n" +
                    "• 精确闹钟：Android 12+ 使用 SCHEDULE_EXACT_ALARM，让作业和课前提醒准点触发；未授权时自动降级并使用 WorkManager 兜底。\n" +
                    "• 电池优化 / 自启动：厂商省电策略可能延迟提醒，可按页面引导手动放行。\n" +
                    "• 所有权限仅做提醒与引导，不会阻断今日、课表、导入和设置主流程。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    statusText: String,
    state: PermissionState,
    detail: String,
    onGoSettings: () -> Unit,
    actionEnabled: Boolean = true,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                PermissionStatusPill(
                    text = statusText,
                    state = state,
                )
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = onGoSettings,
                    enabled = actionEnabled,
                ) {
                    Text("去设置")
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusPill(
    text: String,
    state: PermissionState,
) {
    val container: Color
    val content: Color
    when (state) {
        PermissionState.GRANTED -> {
            container = MaterialTheme.colorScheme.tertiaryContainer
            content = MaterialTheme.colorScheme.onTertiaryContainer
        }

        PermissionState.NOT_GRANTED -> {
            container = MaterialTheme.colorScheme.errorContainer
            content = MaterialTheme.colorScheme.onErrorContainer
        }

        PermissionState.NOT_APPLICABLE, PermissionState.UNKNOWN -> {
            container = MaterialTheme.colorScheme.secondaryContainer
            content = MaterialTheme.colorScheme.onSecondaryContainer
        }
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = container,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
        )
    }
}

@Composable
private fun PermissionTestCard(
    state: PermissionGuideUiState,
    onTestNotification: () -> Unit,
    onTestExactAlarm: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "测试提醒能力",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "测试通知立即发送一条通知；测试精确闹钟约 5 秒后触发。通知统一以「一方课表」署名，不会写入提醒列表。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onTestNotification,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("发送测试通知")
            }
            OutlinedButton(
                onClick = onTestExactAlarm,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isTestingExactAlarm,
            ) {
                Text(if (state.isTestingExactAlarm) "正在安排测试闹钟..." else "测试精确闹钟")
            }
            if (state.isTestingExactAlarm) {
                Spacer(modifier = Modifier.height(2.dp))
            }
            state.message?.let { message ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = message,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}