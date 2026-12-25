package com.yifang.timetable.feature.settings.permission

import android.Manifest
import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class PermissionState {
    GRANTED,
    NOT_GRANTED,
    NOT_APPLICABLE,
    UNKNOWN,
}

data class NotificationPermissionInfo(
    val state: PermissionState,
    val statusText: String,
    val detail: String,
    val runtimePermissionGranted: Boolean,
)

data class ExactAlarmPermissionInfo(
    val state: PermissionState,
    val statusText: String,
    val detail: String,
    val applicable: Boolean,
)

data class BatteryOptimizationInfo(
    val state: PermissionState,
    val statusText: String,
    val detail: String,
)

data class AutoStartInfo(
    val state: PermissionState,
    val statusText: String,
    val detail: String,
    val manufacturer: String,
)

data class PermissionSnapshot(
    val packageName: String,
    val sdkInt: Int,
    val notification: NotificationPermissionInfo,
    val exactAlarm: ExactAlarmPermissionInfo,
    val batteryOptimization: BatteryOptimizationInfo,
    val autoStart: AutoStartInfo,
)

/**
 * 权限状态检查与系统设置入口的集中出口。
 * Composable 只消费 PermissionSnapshot，不直接调用系统权限检查 API。
 */
@Singleton
class PermissionChecker @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val packageManager: PackageManager
        get() = context.packageManager

    fun snapshot(): PermissionSnapshot = PermissionSnapshot(
        packageName = context.packageName,
        sdkInt = Build.VERSION.SDK_INT,
        notification = notificationInfo(),
        exactAlarm = exactAlarmInfo(),
        batteryOptimization = batteryOptimizationInfo(),
        autoStart = autoStartInfo(),
    )

    fun isNotificationGranted(): Boolean = notificationInfo().state == PermissionState.GRANTED

    fun isExactAlarmAllowed(): Boolean = exactAlarmInfo().state == PermissionState.GRANTED

    fun isIgnoringBatteryOptimizations(): Boolean =
        batteryOptimizationInfo().state == PermissionState.GRANTED

    /**
     * Android 13+ 且尚未授予运行时通知权限时，优先发起 POST_NOTIFICATIONS 系统授权框。
     */
    fun shouldRequestNotificationRuntimePermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        return !hasRuntimeNotificationPermission()
    }

    fun openNotificationSettings(): Boolean {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivityWithFallback(intent, appDetailsIntent())
    }

    fun openExactAlarmSettings(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return startActivityWithFallback(appDetailsIntent(), null)
        }
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivityWithFallback(intent, appDetailsIntent())
    }

    fun openBatteryOptimizationSettings(): Boolean {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivityWithFallback(intent, appDetailsIntent())
    }

    /**
     * 尝试打开厂商自启动页面；若当前机型没有可解析的入口，则回退到应用详情页，
     * 并保留页面中的厂商引导文案。
     */
    fun openAutoStartSettings(): Boolean {
        for (component in autoStartCandidates()) {
            val intent = Intent().apply {
                this.component = component
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) == null) {
                continue
            }
            if (startActivityWithFallback(intent, appDetailsIntent())) return true
        }
        return startActivityWithFallback(appDetailsIntent(), null)
    }

    fun openAppDetailsSettings(): Boolean = startActivityWithFallback(appDetailsIntent(), null)

    private fun notificationInfo(): NotificationPermissionInfo {
        val runtimeGranted = hasRuntimeNotificationPermission()
        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val granted = notificationsEnabled && runtimeGranted
        val applicableRuntime = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val state = when {
            granted -> PermissionState.GRANTED
            else -> PermissionState.NOT_GRANTED
        }
        val statusText = when {
            granted -> "已开启"
            applicableRuntime && !runtimeGranted -> "未授权"
            else -> "通知已关闭"
        }
        val detail = when {
            granted -> "通知已开启，提醒到点可正常弹出。若收不到，请检查系统免打扰模式与通知渠道设置。"
            applicableRuntime && !runtimeGranted ->
                "Android 13+ 需要授予 POST_NOTIFICATIONS 权限。点击「去设置」会先请求系统授权；若不再弹出授权框，会跳转到系统通知设置。"
            else ->
                "应用通知开关未开启，提醒无法在状态栏显示。点击「去设置」前往系统通知设置开启。"
        }
        return NotificationPermissionInfo(
            state = state,
            statusText = statusText,
            detail = detail,
            runtimePermissionGranted = runtimeGranted,
        )
    }

    private fun hasRuntimeNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun exactAlarmInfo(): ExactAlarmPermissionInfo {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return ExactAlarmPermissionInfo(
                state = PermissionState.NOT_APPLICABLE,
                statusText = "无需授权",
                detail = "Android 12 以下系统无需精确闹钟授权，「一方课表」可直接使用精确闹钟。",
                applicable = false,
            )
        }
        val allowed = try {
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            alarmManager?.canScheduleExactAlarms() == true
        } catch (_: SecurityException) {
            false
        }
        return ExactAlarmPermissionInfo(
            state = if (allowed) PermissionState.GRANTED else PermissionState.NOT_GRANTED,
            statusText = if (allowed) "已开启" else "未开启（已降级）",
            detail = if (allowed) {
                "Android 12+ 精确闹钟已授权，作业提醒和课前提醒可由 AlarmManager 准点触发。"
            } else {
                "Android 12+ 使用 SCHEDULE_EXACT_ALARM 让作业提醒和课前提醒准点触发；未授权时自动降级为 setAndAllowWhileIdle，并由 WorkManager 兜底，不会阻断创建提醒。点击「去设置」在系统页面允许「闹钟和提醒」。"
            },
            applicable = true,
        )
    }

    private fun batteryOptimizationInfo(): BatteryOptimizationInfo {
        val ignoring = try {
            val powerManager = context.getSystemService(PowerManager::class.java)
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
        } catch (_: Exception) {
            false
        }
        return BatteryOptimizationInfo(
            state = if (ignoring) PermissionState.GRANTED else PermissionState.NOT_GRANTED,
            statusText = if (ignoring) "已关闭优化（不受限制）" else "正在优化",
            detail = if (ignoring) {
                "「一方课表」已不受电池优化限制；仍建议在厂商省电设置中允许后台运行。"
            } else {
                "系统电池优化可能延迟后台和提醒触发。可在系统电池优化列表中将「一方课表」设为「不优化 / 不受限制」，不会阻断主流程。"
            },
        )
    }

    private fun autoStartInfo(): AutoStartInfo {
        val manufacturer = Build.MANUFACTURER.orEmpty().ifBlank { "Android" }
        return AutoStartInfo(
            state = PermissionState.UNKNOWN,
            statusText = "系统不支持自动检测",
            detail = autoStartGuidance(manufacturer),
            manufacturer = manufacturer,
        )
    }

    private fun autoStartGuidance(manufacturer: String): String = when (manufacturer.uppercase()) {
        "XIAOMI", "REDMI", "POCO" ->
            "小米 / Redmi：系统设置 → 应用设置 → 授权管理 → 自启动管理，允许「一方课表」自启动，并将省电策略设为「无限制」。"
        "HUAWEI", "HONOR" ->
            "华为 / 荣耀：系统设置 → 应用 → 应用启动管理，关闭「一方课表」的自动管理，并允许自启动、关联启动和后台活动。"
        "OPPO", "REALME", "ONEPLUS" ->
            "OPPO / 一加 / realme：系统设置 → 电池 → 应用耗电管理，允许「一方课表」自启动和后台运行。"
        "VIVO", "IQOO" ->
            "vivo / iQOO：系统设置 → 电池 → 后台耗电管理，允许「一方课表」自启动和后台高耗电。"
        "SAMSUNG" ->
            "三星：系统设置 → 应用程序 → 一方课表 → 电池，设为「不受限制」。"
        else ->
            "不同厂商的省电与自启动策略不同，系统无法自动检测自启动状态：请前往系统设置 → 应用 → 一方课表 → 电池 / 自启动，允许后台运行并手动确认。"
    }

    private fun autoStartCandidates(): List<ComponentName> = when (Build.MANUFACTURER.uppercase()) {
        "XIAOMI", "REDMI", "POCO" -> listOf(
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity",
            ),
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.powerkeeper.ui.HiddenAppsConfigActivity",
            ),
        )
        "HUAWEI", "HONOR" -> listOf(
            ComponentName(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            ),
            ComponentName(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity",
            ),
        )
        "OPPO", "REALME", "ONEPLUS" -> listOf(
            ComponentName(
                "com.coloros.safecenter",
                "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            ),
            ComponentName(
                "com.oplus.safecenter",
                "com.oplus.safecenter.permission.startup.StartupAppListActivity",
            ),
        )
        "VIVO", "IQOO" -> listOf(
            ComponentName(
                "com.vivo.permissionmanager",
                "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
            ),
            ComponentName(
                "com.iqoo.secure",
                "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager",
            ),
        )
        "MEIZU" -> listOf(
            ComponentName(
                "com.meizu.safe",
                "com.meizu.safe.permission.SmartBGActivity",
            ),
        )
        else -> emptyList()
    }

    private fun appDetailsIntent(): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}"),
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun startActivityWithFallback(primary: Intent, fallback: Intent?): Boolean {
        return try {
            context.startActivity(primary)
            true
        } catch (_: Exception) {
            if (fallback == null) {
                false
            } else {
                try {
                    context.startActivity(fallback)
                    true
                } catch (_: Exception) {
                    false
                }
            }
        }
    }
}