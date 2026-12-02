package com.family.sudoku.ui.levels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.family.sudoku.data.BoardSize
import com.family.sudoku.game.LevelDefinition
import com.family.sudoku.game.LevelProgress
import com.family.sudoku.game.Levels

/**
 * 闯关地图。
 *
 * 60 关平铺成一整片方块会很单调，也让人看不出"走了多远"；这里按盘面拆成三章，
 * 顶部只强调当前这一关，其余关卡压缩成小方块（一行 5 个），既保留全局视野，
 * 又把滚动长度砍掉一半以上。
 */
@Composable
fun LevelMapScreen(
    progress: List<LevelProgress>,
    onBack: () -> Unit,
    onPlayLevel: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progressByNumber = remember(progress) { progress.associateBy { it.levelNumber } }
    val chapters = remember { buildChapters() }
    val cleared = progress.count { it.bestStars > 0 }
    val stars = progress.sumOf { it.bestStars }
    val currentLevel = remember(progressByNumber) { resolveCurrentLevel(progressByNumber) }
    val fraction = if (Levels.total == 0) 0f else cleared.toFloat() / Levels.total

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Header(onBack = onBack)

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 60.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                CurrentLevelCard(
                    currentLevel = currentLevel,
                    bestStars = progressByNumber[currentLevel.number]?.bestStars ?: 0,
                    cleared = cleared,
                    stars = stars,
                    fraction = fraction,
                    allCleared = cleared == Levels.total,
                    onPlay = { onPlayLevel(currentLevel.number) },
                )
            }

            chapters.forEach { chapter ->
                item(span = { GridItemSpan(maxLineSpan) }, key = "chapter_${chapter.size.key}") {
                    ChapterHeader(
                        chapter = chapter,
                        cleared = chapter.levels.count { (progressByNumber[it.number]?.bestStars ?: 0) > 0 },
                    )
                }
                items(chapter.levels.size, key = { index -> chapter.levels[index].number }) { index ->
                    val level = chapter.levels[index]
                    LevelTile(
                        level = level,
                        bestStars = progressByNumber[level.number]?.bestStars ?: 0,
                        isUnlocked = isUnlocked(level, progressByNumber),
                        isCurrent = level.number == currentLevel.number,
                        onClick = { onPlayLevel(level.number) },
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/**
 * 当前该打的一关：第一个还没拿到三星的关卡。
 * 三星是解锁货币，所以"没满星"就等于"还没真正过去"。
 */
private fun resolveCurrentLevel(progressByNumber: Map<Int, LevelProgress>): LevelDefinition {
    return Levels.all.firstOrNull { (progressByNumber[it.number]?.bestStars ?: 0) < 3 }
        ?: Levels.all.last()
}

private fun isUnlocked(level: LevelDefinition, progressByNumber: Map<Int, LevelProgress>): Boolean =
    level.number == 1 || (progressByNumber[level.number - 1]?.bestStars ?: 0) >= 3

/** 按盘面分章：4×4 入门 → 6×6 进阶 → 9×9 标准，顺序即难度曲线。 */
private data class LevelChapter(
    val size: BoardSize,
    val levels: List<LevelDefinition>,
) {
    val range: String get() = "第 ${levels.first().number}–${levels.last().number} 关"
}

private fun buildChapters(): List<LevelChapter> =
    Levels.all.groupBy { it.size }.map { (size, levels) -> LevelChapter(size, levels) }

@Composable
private fun Header(onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "← 返回",
            style = MaterialTheme.typography.titleMedium,
            color = scheme.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onBack)
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("levels_back"),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = "闯关地图",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = scheme.onBackground,
        )
    }
}

@Composable
private fun CurrentLevelCard(
    currentLevel: LevelDefinition,
    bestStars: Int,
    cleared: Int,
    stars: Int,
    fraction: Float,
    allCleared: Boolean,
    onPlay: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        shape = RoundedCornerShape(24.dp),
        color = scheme.primaryContainer.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.2f)),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (allCleared) "全部通关啦 🎉" else "轮到第 ${currentLevel.number} 关",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Chip(text = "${currentLevel.size.emoji} ${currentLevel.size.title}")
                        Spacer(Modifier.width(6.dp))
                        Chip(text = "${currentLevel.difficulty.emoji} ${currentLevel.difficulty.title}")
                        Spacer(Modifier.width(8.dp))
                        StarRow(stars = bestStars)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(scheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${currentLevel.number}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onPlay,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("levels_continue"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                ),
            ) {
                Text(
                    text = if (allCleared) "随便挑一关玩" else "继续闯关",
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .testTag("levels_progress"),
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
                Spacer(Modifier.weight(1f))
                Text(
                    text = "⭐ $stars/${Levels.total * 3}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun Chip(text: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = scheme.surface.copy(alpha = 0.85f),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurface,
        )
    }
}

@Composable
private fun StarRow(stars: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        for (i in 1..3) {
            Text(
                text = if (i <= stars) "★" else "☆",
                fontSize = 14.sp,
                color = if (i <= stars) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            )
        }
    }
}

@Composable
private fun ChapterHeader(chapter: LevelChapter, cleared: Int) {
    val scheme = MaterialTheme.colorScheme
    val total = chapter.levels.size
    Column(modifier = Modifier.padding(top = 16.dp, bottom = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = chapter.size.emoji, fontSize = 18.sp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = chapter.size.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = chapter.range,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "$cleared/$total",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (cleared == total) scheme.tertiary else scheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
        // 章节条只表示"这一章通关了多少"，和右边的分数保持一致；解锁进度由格子本身表达。
        LinearProgressIndicator(
            progress = { cleared.toFloat() / total.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = if (cleared == total) scheme.tertiary else scheme.secondary,
            trackColor = scheme.surfaceVariant,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun LevelTile(
    level: LevelDefinition,
    bestStars: Int,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val container = when {
        !isUnlocked -> scheme.surfaceVariant.copy(alpha = 0.4f)
        isCurrent -> scheme.primary.copy(alpha = 0.14f)
        bestStars >= 3 -> scheme.primaryContainer.copy(alpha = 0.75f)
        bestStars > 0 -> scheme.secondaryContainer.copy(alpha = 0.55f)
        else -> scheme.surface
    }
    val borderColor = when {
        !isUnlocked -> scheme.outlineVariant.copy(alpha = 0.6f)
        isCurrent -> scheme.primary
        bestStars >= 3 -> scheme.primary.copy(alpha = 0.4f)
        else -> scheme.outlineVariant
    }
    val label = buildString {
        append("第 ${level.number} 关，${level.size.title} ${level.difficulty.title}")
        append(if (isUnlocked) "，已解锁" else "，未解锁")
        if (bestStars > 0) append("，最佳 $bestStars 星")
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .border(
                width = if (isCurrent) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp),
            )
            .then(
                if (isUnlocked) Modifier.clickable(onClick = onClick) else Modifier,
            )
            .semantics { contentDescription = label }
            .testTag("level_${level.number}"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "${level.number}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = when {
                    !isUnlocked -> scheme.onSurfaceVariant.copy(alpha = 0.65f)
                    isCurrent -> scheme.primary
                    else -> scheme.onSurface
                },
            )
            Spacer(Modifier.height(2.dp))
            if (isUnlocked) {
                StarRow(stars = bestStars)
            } else {
                // 锁住的关卡也把号码露出来：孩子能记住"我卡在 12 关"，而不是一片锁头。
                Text(text = "🔒", fontSize = 9.sp)
            }
        }
    }
}
