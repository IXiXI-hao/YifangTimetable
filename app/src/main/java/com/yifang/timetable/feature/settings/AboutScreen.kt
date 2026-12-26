package com.yifang.timetable.feature.settings

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.yifang.timetable.ui.components.PillOutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenLimitations: () -> Unit,
) {
    val context = LocalContext.current
    val versionName = rememberVersionName(context)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PillOutlinedButton(
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                ) {
                    Text("‹ 返回")
                }
                Text("关于", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("一方课表", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Yifang Timetable", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "一方课表，你的课表与提醒中心",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        "版本 $versionName",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenLimitations),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("已知限制", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "旧包迁移、图片/Excel 解析、周视图重叠等 11 项使用说明",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text("›", style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "从旧包升级说明",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "旧包 com.example.yifangtimetable 的数据不会自动迁移到当前应用，也不会被读取。需要保留旧数据时，请先在旧版导出 JSON，再到「设置 → 数据备份」选择 JSON 导入；旧版若没有导出入口，只能重新录入或重新导入课表。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "排障信息：当前应用包名 com.yifang.timetable，所有新数据从当前应用自己的数据库起步。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                    )
                }
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Text(
                    "一方课表只做手机端：不包含手表界面和桌面小组件界面；今日课程数据会以供手表读取的格式准备，但需要在手机与手表连接后同步。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    }
}

@Composable
private fun rememberVersionName(context: Context): String {
    return androidx.compose.runtime.remember(context) {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
        }.getOrDefault("1.0")
    }
}

@Composable
fun KnownLimitationsScreen(onBack: () -> Unit) {
    val limits = listOf(
        KnownLimitItem(
            title = "旧包数据不会自动迁移",
            body = "旧版（com.example.yifangtimetable）的数据保存在独立数据库中，升级到当前「一方课表」不会自动带过来。请先在旧版导出 JSON 备份，再到「设置 → 数据备份」选择该文件导入；如果旧版没有导出入口，只能重新录入或重新导入课表。",
        ),
        KnownLimitItem(
            title = "图片 / Excel 真实解析尚未接入",
            body = "目前从图片或 Excel 导入课表时，只会返回一份示例预览，用于先走通核对流程，真实识别能力待后续接入。CSV 可以真实解析（支持 UTF-8 与 GBK 编码），也可以直接手动录入。",
        ),
        KnownLimitItem(
            title = "早读 / 晚读 / 晚自习暂不承载课程",
            body = "作息方案里可以设置早读、晚读和晚自习时段，但课程表与今日视图暂时只把课程放进常规节次（第 1–24 节），这些特殊时段还不会安排课程。",
        ),
        KnownLimitItem(
            title = "周视图重叠课程未分栏",
            body = "同一天同一节次有多门课时，周视图里的课程块会叠在一起，暂时不会自动分成左右两栏。可以点开课程查看详情，或切换到其他周次或今日视图核对。",
        ),
        KnownLimitItem(
            title = "作业提醒未绑定学期",
            body = "作业提醒的触发日期按当前生效学期的开学日期推算；切换学期后，同一个作业提醒的日期也会跟着新开学日期变化。换学期后请检查一下作业提醒的日期。",
        ),
        KnownLimitItem(
            title = "旧作业提醒不跨学期迁移",
            body = "创建新学期后，旧学期的作业提醒仍按旧学期开学日期计算，过期后会被跳过，不会自动迁移到新学期；新学期需要的作业提醒请重新录入。",
        ),
        KnownLimitItem(
            title = "每门课仅一条课前提醒",
            body = "每门课目前只能保存一条课前提醒，也就是一个提前分钟数，不能同时设置「提前 30 分钟」和「提前 5 分钟」两条。需要多个提醒时，可以改成多条作业提醒。",
        ),
        KnownLimitItem(
            title = "备注备份不含图片",
            body = "导出的 JSON 只保存今日备注的文字与提醒时间，不包含本地图片；从备份恢复后备注图片路径置空，需要重新添加。",
        ),
        KnownLimitItem(
            title = "备注提醒在今日页管理",
            body = "今日「记一笔」产生的一次性提醒不在提醒页展示和管理；提醒页只管理作业截止提醒与课前提醒。",
        ),
        KnownLimitItem(
            title = "仅进行中课程可记一笔",
            body = "只有当前正在上课的非日程课程卡片会显示「记一笔」入口；其他状态的课程点按仍是只读详情，不能直接添加备注。",
        ),
        KnownLimitItem(
            title = "备注提醒依赖通知与闹钟权限",
            body = "备注提醒需要通知权限与精确闹钟权限；未授予对应权限时，一次性提醒可能不送达，请在系统设置中检查。",
        ),
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PillOutlinedButton(
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                ) {
                    Text("‹ 返回")
                }
                Text("已知限制", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "下面只列出日常使用中容易碰到的 11 件事，帮助你判断什么时候需要手动处理。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        itemsIndexed(limits) { index, item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }
                    Text(item.body, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item {
            Text(
                "另外，多学期切换界面暂未开放，当前按生效学期使用；作息方案内已支持早读、晚读、晚自习的独立设置。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private data class KnownLimitItem(
    val title: String,
    val body: String,
)