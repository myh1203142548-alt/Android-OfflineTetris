package com.offline.tetris.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.offline.tetris.data.GameTheme
import com.offline.tetris.data.HighScores
import com.offline.tetris.data.MatchRecord
import com.offline.tetris.data.RestoreStrategy
import com.offline.tetris.data.TetrisBackupPayload
import com.offline.tetris.data.UserSettings
import com.offline.tetris.game.GameStatus
import com.offline.tetris.game.TetrisEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsDialog(
    settings: UserSettings,
    palette: TetrisPalette,
    onUpdate: ((UserSettings) -> UserSettings) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = {
            Text(text = "游戏设置", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingToggleRow(
                    title = "音效",
                    subtitle = "离线合成复古音效",
                    checked = settings.soundEnabled,
                    palette = palette,
                    onCheckedChange = { checked -> onUpdate { it.copy(soundEnabled = checked) } }
                )
                SettingToggleRow(
                    title = "触感震动",
                    subtitle = "操作与硬降时提供轻微震动反馈",
                    checked = settings.hapticsEnabled,
                    palette = palette,
                    onCheckedChange = { checked -> onUpdate { it.copy(hapticsEnabled = checked) } }
                )
                SettingToggleRow(
                    title = "幽灵投影",
                    subtitle = "预览当前方块最终落点",
                    checked = settings.showGhostPiece,
                    palette = palette,
                    onCheckedChange = { checked -> onUpdate { it.copy(showGhostPiece = checked) } }
                )
                SettingToggleRow(
                    title = "棋盘触控手势",
                    subtitle = "轻点旋转、左右滑动移动、快速下滑硬降",
                    checked = settings.touchGesturesEnabled,
                    palette = palette,
                    onCheckedChange = { checked -> onUpdate { it.copy(touchGesturesEnabled = checked) } }
                )

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "界面主题",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GameTheme.entries.forEach { theme ->
                        val selected = settings.theme == theme
                        val shape = RoundedCornerShape(10.dp)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .background(if (selected) palette.accent else palette.surfaceVariant)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) palette.accent else palette.boardBorder,
                                    shape = shape
                                )
                                .clickable { onUpdate { it.copy(theme = theme) } }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = theme.titleZh,
                                color = if (selected) palette.accentOn else palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    palette: TetrisPalette,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = palette.textSecondary, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.accentOn,
                checkedTrackColor = palette.accent,
                uncheckedTrackColor = palette.surfaceVariant
            )
        )
    }
}

@Composable
fun StatsAndBackupDialog(
    highScores: HighScores,
    matchHistory: List<MatchRecord>,
    lastBackupAtMs: Long?,
    backupFeedback: String?,
    backupFeedbackIsError: Boolean,
    palette: TetrisPalette,
    onExportFile: () -> Unit,
    onShareFile: () -> Unit,
    onImportFile: () -> Unit,
    onCopyTransferCode: () -> Unit,
    onParseTransferCode: (String) -> Unit,
    onReadClipboardText: () -> String?,
    onResetStats: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var confirmReset by remember { mutableStateOf(false) }
    var showCodeInputDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        containerColor = palette.surface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = {
            Column {
                Text(text = "战绩与数据备份", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DialogTabChip("总览", selectedTab == 0, palette, Modifier.weight(1f)) {
                        selectedTab = 0
                        confirmReset = false
                    }
                    DialogTabChip("对战记录", selectedTab == 1, palette, Modifier.weight(1f)) {
                        selectedTab = 1
                        confirmReset = false
                    }
                    DialogTabChip("备份迁移", selectedTab == 2, palette, Modifier.weight(1f)) {
                        selectedTab = 2
                        confirmReset = false
                    }
                }
            }
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 420.dp)
            ) {
                when (selectedTab) {
                    0 -> OverviewTab(highScores, confirmReset, palette)
                    1 -> MatchHistoryTab(matchHistory, palette)
                    2 -> BackupTab(
                        lastBackupAtMs = lastBackupAtMs,
                        matchCount = matchHistory.size,
                        feedback = backupFeedback,
                        feedbackIsError = backupFeedbackIsError,
                        palette = palette,
                        onExportFile = onExportFile,
                        onShareFile = onShareFile,
                        onImportFile = onImportFile,
                        onCopyTransferCode = onCopyTransferCode,
                        onOpenPasteCode = { showCodeInputDialog = true }
                    )
                }
            }
        },
        dismissButton = {
            if (selectedTab == 0) {
                if (confirmReset) {
                    TextButton(
                        onClick = {
                            onResetStats()
                            confirmReset = false
                        }
                    ) {
                        Text("确认清空", color = palette.danger, fontWeight = FontWeight.Bold)
                    }
                } else {
                    TextButton(onClick = { confirmReset = true }) {
                        Text("清空本地战绩", color = palette.textSecondary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        }
    )

    if (showCodeInputDialog) {
        TransferCodeInputDialog(
            palette = palette,
            onReadClipboardText = onReadClipboardText,
            onSubmit = { code ->
                showCodeInputDialog = false
                onParseTransferCode(code)
            },
            onDismiss = { showCodeInputDialog = false }
        )
    }
}

@Composable
private fun DialogTabChip(
    label: String,
    selected: Boolean,
    palette: TetrisPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) palette.accent else palette.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (selected) palette.accentOn else palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun OverviewTab(
    highScores: HighScores,
    confirmReset: Boolean,
    palette: TetrisPalette
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatLine("经典无尽最高分", "${highScores.classicBestScore}", palette, highlight = true)
        StatLine("经典最高等级", "LV ${highScores.classicBestLevel}", palette)
        StatLine("经典单局最多消行", "${highScores.classicBestLines} 行", palette)
        StatLine(
            "40行竞速最快",
            highScores.sprintBestTimeMs?.let { TetrisEngine.formatElapsed(it) } ?: "暂无",
            palette,
            highlight = true
        )
        StatLine("2分钟限时最高分", "${highScores.ultraBestScore}", palette, highlight = true)

        Spacer(modifier = Modifier.height(4.dp))
        StatLine("累计对局数", "${highScores.totalGames} 局", palette)
        StatLine("累计消行", "${highScores.totalLines} 行", palette)
        StatLine("累计四连消 (Tetris)", "${highScores.totalTetrises} 次", palette)

        if (confirmReset) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "确定要清空全部本地战绩和对战记录吗？建议先前往「备份迁移」导出存档。",
                color = palette.danger,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun MatchHistoryTab(
    matchHistory: List<MatchRecord>,
    palette: TetrisPalette
) {
    if (matchHistory.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = palette.textSecondary.copy(alpha = 0.55f),
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "暂无对战记录",
                color = palette.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "完成一局游戏后会自动保存详细战绩（最多保留 200 条）",
                color = palette.textSecondary,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(matchHistory, key = { it.id }) { record ->
            MatchRecordCard(record, palette)
        }
    }
}

@Composable
private fun MatchRecordCard(record: MatchRecord, palette: TetrisPalette) {
    val shape = RoundedCornerShape(12.dp)
    val outcomeLabel = when (record.outcome) {
        GameStatus.VICTORY -> "达成"
        else -> "结束"
    }
    val outcomeColor = if (record.outcome == GameStatus.VICTORY) palette.success else palette.textSecondary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.surfaceVariant.copy(alpha = 0.65f))
            .border(1.dp, palette.boardBorder, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = record.mode.titleZh,
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(outcomeColor.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = outcomeLabel,
                        color = outcomeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (record.isNewRecord) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.accent)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "新纪录",
                            color = palette.accentOn,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            Text(
                text = formatTimestampShort(record.timestampMs),
                color = palette.textSecondary,
                fontSize = 10.sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${record.score} 分",
                color = palette.accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Text(
                text = "${record.lines}行 · LV${record.level} · ${TetrisEngine.formatElapsed(record.elapsedMs)}",
                color = palette.textSecondary,
                fontSize = 11.sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
        if (record.maxCombo > 0 || record.tetrises > 0) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "最高连击 x${record.maxCombo} · 四连消 ${record.tetrises} 次",
                color = palette.textSecondary,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun BackupTab(
    lastBackupAtMs: Long?,
    matchCount: Int,
    feedback: String?,
    feedbackIsError: Boolean,
    palette: TetrisPalette,
    onExportFile: () -> Unit,
    onShareFile: () -> Unit,
    onImportFile: () -> Unit,
    onCopyTransferCode: () -> Unit,
    onOpenPasteCode: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // System auto backup info banner
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceVariant.copy(alpha = 0.72f))
                .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Backup,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "已开启系统自动备份与换机迁移",
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "登录系统账号或使用官方换机工具时可自动同步；同时建议定期手动备份一份文件或迁移码，确保 100% 离线可找回。",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                val backupText = lastBackupAtMs?.let {
                    "上次手动备份：${formatTimestampFull(it)}（当前 $matchCount 条记录）"
                } ?: "尚未手动备份（当前 $matchCount 条记录）"
                Text(
                    text = backupText,
                    color = palette.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (!feedback.isNullOrBlank()) {
            val tone = if (feedbackIsError) palette.danger else palette.success
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(tone.copy(alpha = 0.14f))
                    .border(1.dp, tone.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = feedback,
                    color = tone,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Section 1: File backup
        BackupSectionCard(
            title = "本地存档文件（推荐）",
            subtitle = "无联网/存储权限要求，通过系统文件选择器保存到手机或发送至新手机",
            palette = palette
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BackupActionButton(
                    icon = Icons.Rounded.FileDownload,
                    label = "导出文件",
                    palette = palette,
                    primary = true,
                    onClick = onExportFile,
                    modifier = Modifier.weight(1f)
                )
                BackupActionButton(
                    icon = Icons.Rounded.Share,
                    label = "分享换机",
                    palette = palette,
                    primary = false,
                    onClick = onShareFile,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            BackupActionButton(
                icon = Icons.Rounded.FileUpload,
                label = "从存档文件恢复",
                palette = palette,
                primary = false,
                onClick = onImportFile,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Section 2: Offline Transfer Code
        BackupSectionCard(
            title = "离线迁移码（复制粘贴）",
            subtitle = "压缩并带 CRC 校验的纯文本代码，可发给微信文件传输助手或备忘录留存",
            palette = palette
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BackupActionButton(
                    icon = Icons.Rounded.ContentCopy,
                    label = "复制迁移码",
                    palette = palette,
                    primary = true,
                    onClick = onCopyTransferCode,
                    modifier = Modifier.weight(1f)
                )
                BackupActionButton(
                    icon = Icons.Rounded.ContentPaste,
                    label = "粘贴恢复",
                    palette = palette,
                    primary = false,
                    onClick = onOpenPasteCode,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BackupSectionCard(
    title: String,
    subtitle: String,
    palette: TetrisPalette,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.surfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, palette.boardBorder, shape)
            .padding(12.dp)
    ) {
        Text(
            text = title,
            color = palette.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = palette.textSecondary,
            fontSize = 10.sp,
            lineHeight = 14.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun BackupActionButton(
    icon: ImageVector,
    label: String,
    palette: TetrisPalette,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(if (primary) palette.accent else palette.surface)
            .border(
                width = 1.dp,
                color = if (primary) palette.accent else palette.boardBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (primary) palette.accentOn else palette.textPrimary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = if (primary) palette.accentOn else palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun TransferCodeInputDialog(
    palette: TetrisPalette,
    onReadClipboardText: () -> String?,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var codeText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = {
            Text("粘贴离线迁移码", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "粘贴以 TETRIS1: 开头的离线迁移码（支持自动忽略换行与空格）",
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
                OutlinedTextField(
                    value = codeText,
                    onValueChange = { codeText = it },
                    placeholder = {
                        Text("TETRIS1:...", color = palette.textSecondary.copy(alpha = 0.6f), fontSize = 12.sp)
                    },
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.boardBorder,
                        cursorColor = palette.accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp)
                )
                OutlinedButton(
                    onClick = {
                        val clipped = onReadClipboardText()
                        if (!clipped.isNullOrBlank()) {
                            codeText = clipped
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("粘贴剪贴板", color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = palette.textSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(codeText) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.accentOn
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("解析恢复", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun ImportPreviewDialog(
    payload: TetrisBackupPayload,
    palette: TetrisPalette,
    onConfirm: (RestoreStrategy) -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = palette.surface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = {
            Text("确认恢复对战数据", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "校验通过！以下为备份中包含的数据摘要：",
                    color = palette.success,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (payload.exportedAtMs > 0L) {
                    StatLine("备份时间", formatTimestampFull(payload.exportedAtMs), palette)
                }
                StatLine("经典无尽最高分", "${payload.highScores.classicBestScore}", palette, highlight = true)
                StatLine(
                    "40行竞速最快",
                    payload.highScores.sprintBestTimeMs?.let { TetrisEngine.formatElapsed(it) } ?: "暂无",
                    palette
                )
                StatLine("2分钟限时最高分", "${payload.highScores.ultraBestScore}", palette)
                StatLine("对战记录数", "${payload.matchHistory.size} 条", palette, highlight = true)
                StatLine("累计对局数", "${payload.highScores.totalGames} 局", palette)
                StatLine(
                    "未完成对局存档",
                    if (payload.savedSnapshot != null) "${payload.savedSnapshot.mode.titleZh}（${payload.savedSnapshot.score}分）" else "无",
                    palette
                )

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { onConfirm(RestoreStrategy.MERGE) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.accentOn
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("智能合并恢复（推荐）", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = { onConfirm(RestoreStrategy.OVERWRITE) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("完全覆盖恢复", color = palette.danger, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Text(
                    text = "智能合并会保留双方更高记录并对对战记录按 ID 自动去重；完全覆盖将替换为备份中的数据与设置。",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onCancel) {
                Text("取消", color = palette.textSecondary)
            }
        }
    )
}

@Composable
private fun StatLine(
    label: String,
    value: String,
    palette: TetrisPalette,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.surfaceVariant.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = palette.textSecondary, fontSize = 12.sp)
        Text(
            text = value,
            color = if (highlight) palette.accent else palette.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

private fun formatTimestampShort(ms: Long): String {
    if (ms <= 0L) return ""
    return SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(ms))
}

private fun formatTimestampFull(ms: Long): String {
    if (ms <= 0L) return "未知"
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(ms))
}
