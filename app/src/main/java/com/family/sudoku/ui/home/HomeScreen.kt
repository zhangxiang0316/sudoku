package com.family.sudoku.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.family.sudoku.data.BoardSize
import com.family.sudoku.data.Difficulty
import com.family.sudoku.game.LevelProgress
import com.family.sudoku.game.Levels
import com.family.sudoku.game.PlayerStats
import com.family.sudoku.game.SavedGamePreview
import com.family.sudoku.ui.formatDuration
import com.family.sudoku.ui.game.Badge

/**
 * 首页：把"闯关"作为主路径，把自由练习收敛成一个区域，避免信息平铺造成的杂乱。
 * 继续游戏、闯关、自由练习、更多玩法按优先级从上到下排列。
 */
@Composable
fun HomeScreen(
    selectedSize: BoardSize,
    selectedDifficulty: Difficulty,
    stats: PlayerStats,
    savedPreview: SavedGamePreview?,
    levelProgress: List<LevelProgress> = emptyList(),
    onSelectSize: (BoardSize) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onStart: () -> Unit,
    onContinue: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenDrill: () -> Unit = {},
    onOpenPicture: () -> Unit = {},
    onOpenLevels: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Header(stats = stats, onOpenLeaderboard = onOpenLeaderboard)

        if (savedPreview != null) {
            Spacer(Modifier.height(16.dp))
            ContinueCard(preview = savedPreview, onContinue = onContinue)
        }

        Spacer(Modifier.height(16.dp))
        LevelHeroCard(progress = levelProgress, onOpenLevels = onOpenLevels)

        Spacer(Modifier.height(18.dp))
        FreePlaySection(
            selectedSize = selectedSize,
            selectedDifficulty = selectedDifficulty,
            stats = stats,
            onSelectSize = onSelectSize,
            onSelectDifficulty = onSelectDifficulty,
            onStart = onStart,
        )

        Spacer(Modifier.height(18.dp))
        MoreModesSection(onOpenDrill = onOpenDrill, onOpenPicture = onOpenPicture)

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Header(stats: PlayerStats, onOpenLeaderboard: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "数独乐园",
                style = MaterialTheme.typography.displaySmall,
                color = scheme.onBackground,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "每天动动脑，越玩越聪明",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Surface(
                onClick = onOpenLeaderboard,
                shape = RoundedCornerShape(16.dp),
                color = scheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.testTag("leaderboard_entry"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🏆", fontSize = 15.sp)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "排行榜",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSecondaryContainer,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "已通关 ${stats.totalWins} 局 · ${stats.totalStars}⭐",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ContinueCard(
    preview: SavedGamePreview,
    onContinue: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.tertiaryContainer.copy(alpha = 0.7f))
            .border(1.dp, scheme.tertiary.copy(alpha = 0.45f), shape)
            .clickable(onClick = onContinue)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("continue_button"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("⏳", fontSize = 24.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "继续上一局",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onTertiaryContainer,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${preview.size.title} ${preview.difficulty.title} · " +
                    "已完成 ${preview.filledCount}/${preview.totalCount} · " +
                    formatDuration(preview.seconds),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onTertiaryContainer.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = "继续",
            style = MaterialTheme.typography.labelLarge,
            color = scheme.onTertiaryContainer,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun LevelHeroCard(
    progress: List<LevelProgress>,
    onOpenLevels: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val cleared = progress.count { it.bestStars > 0 }
    val currentLevel = (cleared + 1).coerceAtMost(Levels.total)
    val unlocked = if (progress.isEmpty()) 1 else {
        var count = 1
        for (level in Levels.all.drop(1)) {
            val prevStars = progress.firstOrNull { it.levelNumber == level.number - 1 }?.bestStars ?: 0
            if (prevStars >= 3) count++ else break
        }
        count.coerceAtMost(Levels.total)
    }
    val fraction = if (Levels.total == 0) 0f else cleared.toFloat() / Levels.total.toFloat()
    val current = Levels.definition(currentLevel)
    val actionLabel = if (cleared == 0) "开始闯关" else "继续第 $currentLevel 关"

    Surface(
        onClick = onOpenLevels,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_level_progress"),
        shape = RoundedCornerShape(24.dp),
        color = scheme.primaryContainer.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.18f)),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🗺️", fontSize = 22.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "闯关地图",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "固定关卡，一关一关往前走。三星才能解锁下一关。",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = scheme.primary.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = "$currentLevel",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = scheme.primary,
                trackColor = scheme.surfaceVariant,
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "已通关 $cleared/${Levels.total}",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "已解锁 $unlocked 关",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                if (current != null) {
                    Text(
                        text = "${current.size.emoji}${current.size.title} · ${current.difficulty.emoji}${current.difficulty.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onOpenLevels,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FreePlaySection(
    selectedSize: BoardSize,
    selectedDifficulty: Difficulty,
    stats: PlayerStats,
    onSelectSize: (BoardSize) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onStart: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.8f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "自由练习",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "自己选盘面和难度，随时来一局",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Badge(
                    text = "${selectedSize.title} ${selectedDifficulty.title}",
                    background = scheme.secondaryContainer,
                    content = scheme.onSecondaryContainer,
                )
            }

            Spacer(Modifier.height(14.dp))
            Text("盘面", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BoardSize.entries.forEach { size ->
                    SizeChip(
                        size = size,
                        selected = size == selectedSize,
                        bestSeconds = stats.bestTimeFor(size, selectedDifficulty),
                        onClick = { onSelectSize(size) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("难度", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Difficulty.entries.forEach { difficulty ->
                    DifficultyChip(
                        difficulty = difficulty,
                        selected = difficulty == selectedDifficulty,
                        onClick = { onSelectDifficulty(difficulty) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                ),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "开始自由练习",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SizeChip(
    size: BoardSize,
    selected: Boolean,
    bestSeconds: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = when (size) {
        BoardSize.FOUR -> scheme.secondary
        BoardSize.SIX -> Color(0xFF4C8DD9)
        BoardSize.NINE -> Color(0xFF8E6BC8)
    }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.14f) else scheme.surfaceVariant.copy(alpha = 0.35f))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else scheme.outlineVariant.copy(alpha = 0.65f),
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
            .testTag("size_${size.key}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(size.emoji, fontSize = 20.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            text = size.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) accent else scheme.onSurface,
        )
        Text(
            text = bestSeconds?.let { formatDuration(it) } ?: "未通关",
            style = MaterialTheme.typography.labelSmall,
            color = if (bestSeconds != null) accent.copy(alpha = 0.9f) else scheme.onSurfaceVariant.copy(alpha = 0.55f),
            maxLines = 1,
        )
    }
}

@Composable
private fun DifficultyChip(
    difficulty: Difficulty,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = when (difficulty) {
        Difficulty.EASY -> scheme.secondary
        Difficulty.MEDIUM -> Color(0xFF4C8DD9)
        Difficulty.HARD -> scheme.primary
        Difficulty.EXPERT -> Color(0xFF8E6BC8)
    }
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.14f) else scheme.surfaceVariant.copy(alpha = 0.35f))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else scheme.outlineVariant.copy(alpha = 0.65f),
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag("difficulty_${difficulty.key}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(difficulty.emoji, fontSize = 16.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            text = difficulty.title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else scheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun MoreModesSection(onOpenDrill: () -> Unit, onOpenPicture: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Text(
            text = "更多玩法",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = scheme.onBackground,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ModeCard(
                emoji = "🎯",
                title = "专项练习",
                subtitle = "每题只填 1~2 格",
                accent = scheme.secondary,
                onClick = onOpenDrill,
                modifier = Modifier.weight(1f).testTag("mode_drill"),
            )
            ModeCard(
                emoji = "🐻",
                title = "图形数独",
                subtitle = "用图案代替数字",
                accent = Color(0xFF4C8DD9),
                onClick = onOpenPicture,
                modifier = Modifier.weight(1f).testTag("mode_picture"),
            )
        }
    }
}

@Composable
private fun ModeCard(
    emoji: String,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 24.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
