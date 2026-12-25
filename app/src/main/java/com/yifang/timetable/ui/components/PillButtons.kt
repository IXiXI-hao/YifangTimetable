package com.yifang.timetable.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val PillContentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)

/** 描边胶囊按钮：次要 / 取消 / 返回 / 关闭类操作。 */
@Composable
fun PillOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    contentPadding: PaddingValues = PillContentPadding,
    content: @Composable () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 36.dp),
        enabled = enabled,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
        colors = colors,
        contentPadding = contentPadding,
        content = { content() },
    )
}

/** 浅底 tonal 胶囊按钮：主操作 / 保存 / 确认类操作。 */
@Composable
fun PillTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    contentPadding: PaddingValues = PillContentPadding,
    content: @Composable () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 36.dp),
        enabled = enabled,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
        colors = colors,
        contentPadding = contentPadding,
        content = { content() },
    )
}

/** 破坏性描边胶囊按钮：删除 / 移除类操作，error 色描边与文字。 */
@Composable
fun PillErrorOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PillContentPadding,
    content: @Composable () -> Unit,
) {
    val colors = ButtonDefaults.outlinedButtonColors(
        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.error,
    )
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 36.dp),
        enabled = enabled,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
        colors = colors,
        contentPadding = contentPadding,
        content = { content() },
    )
}
